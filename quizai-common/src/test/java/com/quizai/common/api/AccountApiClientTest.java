package com.quizai.common.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class AccountApiClientTest {
    private HttpServer server;
    private QuizApiClient api;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> method = new AtomicReference<>();
    private int profileStatus = 200;
    private int passwordStatus = 204;
    private static final String ID = "11111111-1111-1111-1111-111111111111";
    private static final Instant VERSION = Instant.parse("2026-12-03T00:00:00Z");
    private String profile = user("Fixture Student");

    private static String user(String name) {
        return "{\"id\":\""+ID+"\",\"email\":\"fixture@example.com\",\"role\":\"STUDENT\",\"displayName\":\""+name+"\",\"username\":\"fixture.user\",\"phone\":\"+84912345678\",\"createdAt\":\"2026-01-01T00:00:00Z\",\"updatedAt\":\"2026-12-03T00:00:00Z\"}";
    }
    @BeforeEach void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/api/v2/auth/login", e -> {
            capture(e); reply(e,200,"{\"token\":\"fixture-session\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"user\":"+profile+"}");
        });
        server.createContext("/api/v2/auth/register",e -> { capture(e); reply(e,201,profile); });
        server.createContext("/api/v2/auth/logout",e -> reply(e,204,""));
        server.createContext("/api/v2/account/profile",e -> { capture(e); reply(e,profileStatus,profile); });
        server.createContext("/api/v2/account/password",e -> { capture(e); reply(e,passwordStatus,"{}"); });
        server.start();
        api = new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"STUDENT");
    }
    @AfterEach void stop() { server.stop(0); }
    private void capture(HttpExchange e) throws IOException {
        body.set(new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8)); method.set(e.getRequestMethod());
    }
    private void reply(HttpExchange e,int status,String value) throws IOException {
        byte[] data=value.getBytes(StandardCharsets.UTF_8); e.sendResponseHeaders(status,status==204?-1:data.length);
        if(status!=204)e.getResponseBody().write(data); e.close();
    }
    @Test void completeRegistrationDoesNotAuthenticateAndLoginUsesIdentifier() {
        var registered=api.register("Fixture Student","fixture.user","fixture@example.com","0912345678","password").join();
        assertEquals("Fixture Student",registered.displayName()); assertNull(api.currentUser());
        assertTrue(body.get().contains("\"phone\":\"0912345678\""));
        assertTrue(body.get().contains("\"role\":\"STUDENT\""));
        api.loginV2("0912345678","password").join();
        assertTrue(body.get().contains("\"identifier\":\"0912345678\""));
        assertEquals(VERSION,api.currentUser().updatedAt()); assertFalse(api.currentUser().profileIncomplete());
    }
    @Test void profileAckUpdatesMemoryWhileWrongReauthenticationKeepsSessionAndDraft() {
        api.loginV2("fixture.user","password").join(); profile=user("Changed Name");
        var ack=api.updateProfile(Map.of("displayName","Changed Name"),VERSION,null).join();
        assertEquals("PATCH",method.get()); assertFalse(body.get().contains("phone"));
        assertEquals(ack,api.currentUser()); assertEquals("Changed Name",api.currentUser().label());
        profileStatus=422;
        var failure=assertThrows(CompletionException.class,()->api.updateProfile(Map.of("email","next@example.com"),VERSION,"wrong").join());
        assertEquals(422,((ApiException)failure.getCause()).status()); assertEquals(ack,api.currentUser());
    }
    @Test void passwordChangeOnlyClearsSessionAfterAcknowledgement() {
        api.loginV2("fixture.user","password").join(); passwordStatus=422;
        assertThrows(CompletionException.class,()->api.changePassword("wrong","new-password").join()); assertNotNull(api.currentUser());
        passwordStatus=204; api.changePassword("password","new-password").join(); assertNull(api.currentUser());
        assertTrue(body.get().contains("\"newPassword\":\"new-password\""));
    }
    @Test void profilePatchRejectsPrivilegeFieldsBeforeTransport() {
        api.loginV2("fixture.user","password").join(); String previous=body.get();
        assertThrows(IllegalArgumentException.class,()->api.updateProfile(Map.of("role","TEACHER"),VERSION,null));
        assertEquals(previous,body.get());
    }
}
