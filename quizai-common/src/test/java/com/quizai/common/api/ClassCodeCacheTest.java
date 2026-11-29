package com.quizai.common.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ClassCodeCacheTest {
    private static final UUID OWNER=UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CLASS=UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String FIRST="0123456789ABCDEF0123456789ABCDEF", NEXT="F".repeat(32);
    private final ObjectMapper json=new ObjectMapper();
    private HttpServer server;
    private QuizApiClient api;
    private boolean enabled=true, valid=true, malformed, unauthorized;
    private String code=FIRST;
    private final AtomicInteger rotations=new AtomicInteger(),validations=new AtomicInteger();
    private String verifiedBody;
    private volatile CountDownLatch createStarted, releaseCreate, verifyStarted, releaseVerify;
    private final ExecutorService requests=Executors.newCachedThreadPool();

    @BeforeEach void start() throws IOException {
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/api/",this::respond);
        server.setExecutor(requests);
        server.start();
        api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");
        api.login("teacher@fixture.invalid","fixture").join();
    }
    @AfterEach void stop(){if(releaseCreate!=null)releaseCreate.countDown();if(releaseVerify!=null)releaseVerify.countDown();server.stop(0);requests.shutdownNow();}

    @Test void codeSurvivesRefreshAndRenameButIsVerifiedEveryTimeBeforeUse() throws Exception {
        api.createClass("Class").join();
        api.listClasses().join();
        api.updateClass(CLASS,"Renamed","ACTIVE").join();
        assertEquals(Optional.of(FIRST),api.verifiedJoinCode(CLASS).join());
        assertEquals(FIRST,json.readTree(verifiedBody).get("code").asText());
        assertEquals(Optional.of(FIRST),api.verifiedJoinCode(CLASS).join());
        assertEquals(2,validations.get());
        assertEquals(0,rotations.get());
    }
    @Test void disabledCodeIsDiscardedAndEnableCachesOnlyTheNewCode() {
        api.createClass("Class").join();
        api.setJoinEnabled(CLASS,false).join();
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
        assertEquals(0,validations.get());
        api.setJoinEnabled(CLASS,true).join();
        assertEquals(Optional.of(NEXT),api.verifiedJoinCode(CLASS).join());
    }
    @Test void foreignRotationEvictsStaleCodeWithoutRotatingAgain() {
        api.createClass("Class").join();
        valid=false;
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
        valid=true;
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
        assertEquals(1,validations.get());
        assertEquals(0,rotations.get());
    }
    @Test void explicitRotationReplacesTheCachedCode() {
        api.createClass("Class").join();
        api.rotateJoinCode(CLASS).join();
        assertEquals(Optional.of(NEXT),api.verifiedJoinCode(CLASS).join());
        assertEquals(1,rotations.get());
    }
    @Test void logoutAndLoginAgainCannotRecoverThePreviousPlaintext() {
        api.createClass("Class").join();
        api.logout().join();
        api.login("teacher@fixture.invalid","fixture").join();
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
        assertEquals(0,validations.get());
    }
    @Test void invalidValidationResponseDoesNotExposeCode() {
        api.createClass("Class").join();
        malformed=true;
        assertThrows(CompletionException.class,()->api.verifiedJoinCode(CLASS).join());
    }
    @Test void unauthorizedValidationExpiresTheSessionAndItsCode() {
        api.createClass("Class").join();
        unauthorized=true;
        assertThrows(CompletionException.class,()->api.verifiedJoinCode(CLASS).join());
        assertNull(api.currentUser());
        unauthorized=false;
        api.login("teacher@fixture.invalid","fixture").join();
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
    }

    @Test void lateCreateFromPreviousSessionCannotRepopulateTheNewSessionCache() throws Exception {
        createStarted=new CountDownLatch(1);releaseCreate=new CountDownLatch(1);
        var pending=api.createClass("Class");assertTrue(createStarted.await(5,TimeUnit.SECONDS));
        api.logout().join();api.login("teacher@fixture.invalid","fixture").join();
        releaseCreate.countDown();pending.join();
        assertTrue(api.verifiedJoinCode(CLASS).join().isEmpty());
        assertEquals(0,validations.get());
    }

    @Test void validationCompletingAfterLogoutCannotReturnThePreviousCode() throws Exception {
        api.createClass("Class").join();
        verifyStarted=new CountDownLatch(1);releaseVerify=new CountDownLatch(1);
        var pending=api.verifiedJoinCode(CLASS);assertTrue(verifyStarted.await(5,TimeUnit.SECONDS));
        api.logout().join();api.login("teacher@fixture.invalid","fixture").join();
        releaseVerify.countDown();assertTrue(pending.join().isEmpty());
    }

    private void respond(HttpExchange exchange) throws IOException {
        String path=exchange.getRequestURI().getPath(), method=exchange.getRequestMethod();
        int status=200;
        Object body;
        if(path.equals("/api/auth/login")) body=Map.of("token","fixture-token","expiresAt","2099-01-01T00:00:00Z",
                "user",Map.of("id",OWNER,"email","teacher@fixture.invalid","role","TEACHER"));
        else if(path.equals("/api/auth/logout")){status=204;body=null;}
        else if(path.equals("/api/classes")&&method.equals("POST")){hold(createStarted,releaseCreate);body=group(true);}
        else if(path.equals("/api/classes")&&method.equals("GET"))body=List.of(group(false));
        else if(path.endsWith("/join-code/verify")){
            validations.incrementAndGet();verifiedBody=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            hold(verifyStarted,releaseVerify);
            status=unauthorized?401:200;body=malformed?Map.of("valid","yes"):Map.of("valid",valid);
        }else if(path.endsWith("/join-code/rotate")){rotations.incrementAndGet();code=NEXT;body=group(true);}
        else if(path.endsWith("/join-code")){
            enabled=json.readTree(exchange.getRequestBody()).get("enabled").asBoolean();code=NEXT;body=group(enabled);
        }else if(path.equals("/api/classes/"+CLASS)&&method.equals("PATCH"))body=group(false);
        else{status=404;body=Map.of();}
        byte[] bytes=json.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type","application/json");
        exchange.sendResponseHeaders(status,status==204?-1:bytes.length);
        if(status!=204)exchange.getResponseBody().write(bytes);
        exchange.close();
    }
    private static void hold(CountDownLatch started,CountDownLatch release) throws IOException {
        if(started==null)return;started.countDown();
        try{if(!release.await(5,TimeUnit.SECONDS))throw new IOException("Fixture gate timeout");}
        catch(InterruptedException error){Thread.currentThread().interrupt();throw new IOException(error);}
    }
    private Map<String,Object> group(boolean includeCode){
        Map<String,Object> result=new HashMap<>();
        result.put("id",CLASS);result.put("teacherId",OWNER);result.put("name","Class");result.put("status","ACTIVE");
        result.put("joinEnabled",enabled);result.put("joinCode",includeCode?code:null);return result;
    }
}
