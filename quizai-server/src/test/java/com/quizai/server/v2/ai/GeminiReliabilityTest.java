package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import com.sun.net.httpserver.*;
import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

/** Loopback only: no real keys, documents, billing or Google calls. */
class GeminiReliabilityTest {
    static final String A="gemini-3.1-flash-lite",B="gemini-3.5-flash-lite";
    static final String MCQ="{\"questions\":[{\"stem\":\"Q?\",\"options\":[{\"text\":\"A\",\"correct\":true},{\"text\":\"B\",\"correct\":false}]}]}";
    Fixture f;
    @BeforeEach void start()throws Exception{f=new Fixture();}
    @AfterEach void stop(){f.close();}
    @Test void discoveryPaginationProbeCacheAndKeyHeaderAreBounded(){
        var c=f.client();assertEquals("answer",c.generate("private-context",false));assertEquals("answer",c.generate("private-context",false));
        assertEquals(2,f.list.get());assertEquals(1,f.probes.get());assertEquals(2,f.work.get());
        assertTrue(f.correctListPath,"models.list must target /models, not /models/; redirects are disabled");
        assertFalse(f.urlContainsKey);assertTrue(f.headerOK);assertFalse(f.probeContainsPrivate);assertEquals("LAST_CHECK_SUCCEEDED",c.status().state());assertEquals(A,c.status().model());
    }
    @Test void model404FallsBackToAnotherApprovedDiscoveredProbedModel(){
        f.failModel=A;f.code=404;var c=f.client();assertEquals("answer",c.generate("private-context",false));assertEquals(B,c.status().model());assertTrue(f.work.get()<=3);assertEquals(2,f.list.get());
    }
    @Test void model503FallsBackAndRecoversAfterCooldown(){
        f.failModel=A;f.code=503;var c=f.client();assertEquals("answer",c.generate("private-context",false));int first=f.probes.get();
        f.code=0;f.clock.advance(61);assertEquals("answer",c.generate("private-context",false));assertEquals(A,c.status().model());assertTrue(f.probes.get()>first);
    }
    @Test void keyFailureDoesNotRotateOrLeakProviderDetails(){
        f.code=401;f.failModel=A;var c=f.client();ApiException e=assertThrows(ApiException.class,()->c.generate("private-context",false));
        assertEquals(503,e.status());assertFalse(e.getMessage().contains("secret"));assertEquals(1,f.probes.get());assertEquals(0,f.work.get());
    }
    @Test void bothModelAndProjectQuotaStopAllRotationAndHonorRetryAfter(){
        for(String scope:List.of("model","project")){
            f.code=429;f.failModel=A;f.scope=scope;var c=f.client();int before=f.probes.get();
            assertEquals(429,assertThrows(ApiException.class,()->c.generate("private",false)).status());
            f.clock.advance(61);assertEquals(429,assertThrows(ApiException.class,()->c.generate("private",false)).status());assertEquals(before+1,f.probes.get());
            f.code=0;f.clock.advance(60);assertEquals("answer",c.generate("private",false));
        }
    }
    @Test void invalidOutputRegeneratesWithinThreeCallsAndNeverAcceptsEmptyOrDuplicateMcq(){
        f.invalidRemaining.set(2);var c=f.client();assertEquals(1,c.questions("private",1,0,Duration.ofSeconds(20)).size());assertEquals(3,f.work.get());
        f.invalidRemaining.set(9);int before=f.work.get();assertEquals(502,assertThrows(ApiException.class,()->c.questions("private",1,0,Duration.ofSeconds(20))).status());assertEquals(3,f.work.get()-before);
    }
    @Test void safetyBlockNeverRetriesOrSwitchesModel(){
        f.safety=true;var c=f.client();assertEquals(422,assertThrows(ApiException.class,()->c.generate("private",false)).status());assertEquals(1,f.work.get());assertEquals(1,f.probes.get());
    }
    @Test void schemaUnsupportedDowngradesOnlyAfterSmallJsonProbeAndValidatesWork(){
        f.noSchema=true;var c=f.client();assertEquals(1,c.questions("private",1,0,Duration.ofSeconds(20)).size());assertEquals(2,f.probes.get());assertEquals(1,f.work.get());
    }
    @Test void mcqSchemaAvoidsProviderArrayStateExplosionWithoutWeakeningLocalValidation(){
        f.rejectArrayBounds=true;
        assertEquals(1,f.client().questions("private",1,0,Duration.ofSeconds(20)).size());
        assertThrows(ApiException.class,()->McqValidator.parse("{\"questions\":[]}",1));
        assertThrows(ApiException.class,()->McqValidator.parse(MCQ,2));
        assertThrows(ApiException.class,()->McqValidator.parse(MCQ.replace("\"correct\":false","\"correct\":true"),1));
    }
    @Test void general400IsNotBlindlyRetried(){f.code=400;f.failModel=A;var client=f.client();assertEquals(502,assertThrows(ApiException.class,()->client.generate("private",false)).status());assertEquals(1,f.probes.get());assertEquals(400,client.failureDiagnostic().status());assertEquals("PROBE_TEXT",client.failureDiagnostic().phase());assertEquals("HTTP_400",client.failureDiagnostic().category());}
    @Test void unknown403IsProjectFailureButExplicitModel403CanFallback(){
        f.code=403;f.failModel=A;assertEquals(503,assertThrows(ApiException.class,()->f.client().generate("private",false)).status());
        f.scope="MODEL_ACCESS_DENIED";assertEquals("answer",f.client().generate("private",false));
    }
    @Test void noUnapprovedModelOrModalityIsEverSelected(){
        var c=new GeminiClient(HttpClient.newHttpClient(),f.endpoint,"secret-key","",Duration.ofSeconds(1),"gemini-9-flash",f.clock);
        assertEquals(503,assertThrows(ApiException.class,()->c.generate("private",false)).status());assertEquals(0,f.probes.get());assertEquals(0,f.work.get());
        assertFalse(GeminiModelRegistry.safe("gemini-3.1-flash-lite-image"));assertFalse(GeminiModelRegistry.safe("gemini-3.5-pro"));
    }
    @Test void allModelsFailThenRecoverWithoutRestartAfterCooldown(){
        f.code=503;f.failModel="";var c=f.client();assertEquals(502,assertThrows(ApiException.class,()->c.generate("private",false)).status());
        int calls=f.probes.get();assertTrue(calls<=3);assertThrows(ApiException.class,()->c.generate("private",false));assertEquals(calls,f.probes.get());
        f.clock.advance(61);f.code=0;assertEquals("answer",c.generate("private",false));
    }
    @Test void missingKeyAndInvalidConfigurationNeverContactProviderAndDoNotPreventConstruction(){
        var c=new GeminiClient(HttpClient.newHttpClient(),f.endpoint,"","invalid/model",Duration.ofSeconds(1));assertFalse(c.configured());
        assertEquals("NOT_CONFIGURED",c.status().state());assertEquals(503,assertThrows(ApiException.class,()->c.generate("private",false)).status());assertEquals(0,f.list.get());
    }
    @Test void networkBoundaryRefusesAnyAccidentalDatabaseTransaction(){
        org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(true);
        try{assertEquals(503,assertThrows(ApiException.class,()->f.client().generate("private",false)).status());assertEquals(0,f.list.get());}
        finally{org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);}
    }
    @Test void registryRefreshIsSingleFlightAndCacheExpiresWithClock()throws Exception{
        var c=f.client();ExecutorService pool=Executors.newFixedThreadPool(2);
        try{java.util.concurrent.Callable<String> call=()->{try{return c.generate("private",false);}catch(ApiException e){return "busy";}};
            var one=pool.submit(call);var two=pool.submit(call);var results=List.of(one.get(8,TimeUnit.SECONDS),two.get(8,TimeUnit.SECONDS));assertTrue(results.contains("answer"));assertTrue(results.stream().allMatch(List.of("answer","busy")::contains));assertEquals(2,f.list.get());
            f.clock.advance(3601);c.generate("private",false);assertEquals(4,f.list.get());
        }finally{pool.shutdownNow();}
    }
    @Test void onlyTwoOperationsMayOccupyProviderAndThirdFailsFast()throws Exception{
        var c=f.client();ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch held=new CountDownLatch(2),release=new CountDownLatch(1);
        try{var one=pool.submit(()->c.operation(1,()->hold(held,release)));var two=pool.submit(()->c.operation(1,()->hold(held,release)));assertTrue(held.await(2,TimeUnit.SECONDS));assertEquals(429,assertThrows(ApiException.class,()->c.generate("private",false)).status());release.countDown();one.get();two.get();}
        finally{release.countDown();pool.shutdownNow();}
    }
    static String hold(CountDownLatch entered,CountDownLatch release){entered.countDown();try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}return "done";}
    static final class Time extends Clock{Instant now=Instant.parse("2026-12-12T00:00:00Z");public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId z){return this;}public Instant instant(){return now;}void advance(long s){now=now.plusSeconds(s);}}
    static final class Fixture implements AutoCloseable{
        final HttpServer server;final ExecutorService workers=Executors.newCachedThreadPool();final URI endpoint;final Time clock=new Time();
        final AtomicInteger list=new AtomicInteger(),probes=new AtomicInteger(),work=new AtomicInteger(),invalidRemaining=new AtomicInteger();
        volatile String failModel="",scope="";volatile int code;volatile boolean safety,noSchema,urlContainsKey,probeContainsPrivate,rejectArrayBounds;volatile boolean headerOK=true,correctListPath=true;
        Fixture()throws Exception{server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.setExecutor(workers);server.createContext("/models",this::respond);server.start();endpoint=URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/models/");}
        GeminiClient client(){return new GeminiClient(HttpClient.newHttpClient(),endpoint,"secret-key",A,Duration.ofSeconds(3),A+","+B,clock);}
        void respond(HttpExchange x)throws java.io.IOException{
            String uri=x.getRequestURI().toString();urlContainsKey|=uri.contains("secret-key");headerOK&="secret-key".equals(x.getRequestHeaders().getFirst("x-goog-api-key"));
            String body=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8),out;int status=200;
            if(x.getRequestMethod().equals("GET")){correctListPath&=x.getRequestURI().getPath().equals("/models");list.incrementAndGet();out=uri.contains("pageToken")?"{\"models\":["+model(B)+"]}":"{\"models\":["+model(A)+",{\"name\":\"models/gemini-9-pro\",\"supportedGenerationMethods\":[\"generateContent\"]}],\"nextPageToken\":\"next\"}";}
            else{
                boolean probe=body.contains("\"maxOutputTokens\":64");if(probe){probes.incrementAndGet();probeContainsPrivate|=body.contains("private-context");}else work.incrementAndGet();
                if(code!=0&&uri.contains(failModel)){status=code;out="{\"error\":{\"status\":\""+scope+"\",\"message\":\"secret provider detail\"}}";if(code==429)x.getResponseHeaders().add("Retry-After","120");}
                else if(probe&&noSchema&&body.contains("responseJsonSchema")){status=400;out="{\"error\":{\"message\":\"responseJsonSchema unsupported\"}}";}
                else if(!probe&&rejectArrayBounds&&(body.contains("minItems")||body.contains("maxItems"))){status=400;out="{\"error\":{\"status\":\"INVALID_ARGUMENT\",\"message\":\"Schema state space too complex; remove array minimum and maximum\"}}";}
                else if(!probe&&safety)out="{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}";
                else {String text=probe?(body.contains("responseMimeType")?"{\"ok\":true}":"OK"):body.contains("responseMimeType")?(invalidRemaining.getAndDecrement()>0?"{\"questions\":[]}":MCQ):"answer";out=wrap(text);}
            }
            byte[] bytes=out.getBytes(StandardCharsets.UTF_8);x.sendResponseHeaders(status,bytes.length);x.getResponseBody().write(bytes);x.close();
        }
        static String model(String n){return "{\"name\":\"models/"+n+"\",\"supportedGenerationMethods\":[\"generateContent\"]}";}
        static String wrap(String s){try{return "{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"text\":"+tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(s)+"}]}}]}";}catch(Exception e){throw new AssertionError(e);}}
        public void close(){server.stop(0);workers.shutdownNow();}
    }
}
