package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** The same HTTP client now discovers/probes rather than trusting a pinned model. Offline only. */
class GeminiClientTest {
    @Test void sendsKeyOnlyInHeaderAndParsesCompletedCandidate()throws Exception{
        try(var f=new GeminiReliabilityTest.Fixture()){
            assertEquals("answer",f.client().generate("context",false));assertTrue(f.headerOK);assertFalse(f.urlContainsKey);assertEquals(1,f.probes.get());
        }
    }
    @Test void disabledConfigurationAndBlockedOutputAreClearSanitizedFailures(){
        var client=new GeminiClient(HttpClient.newHttpClient(),URI.create("https://example.invalid/models/"),"","gemini-test-flash",Duration.ofSeconds(1));
        assertEquals(503,assertThrows(ApiException.class,()->client.generate("private content",false)).status());
        assertEquals(422,assertThrows(ApiException.class,()->GeminiClient.parseResponse("{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}" )).status());
        assertEquals(502,assertThrows(ApiException.class,()->GeminiClient.parseResponse("{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\",\"content\":{\"parts\":[{\"text\":\"truncated\"}]}}]}" )).status());
    }
    @Test void stalledProviderIsBoundedAndErrorNeverEchoesPrivateContext()throws Exception{
        HttpServer s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        s.createContext("/",x->{try{Thread.sleep(300);}catch(InterruptedException e){Thread.currentThread().interrupt();}x.close();});s.start();
        try{var client=new GeminiClient(HttpClient.newHttpClient(),URI.create("http://127.0.0.1:"+s.getAddress().getPort()+"/models/"),"test-secret","gemini-test-flash",Duration.ofMillis(50));
            var e=assertThrows(ApiException.class,()->client.generate("private-content",false));assertEquals(504,e.status());assertFalse(e.getMessage().contains("test-secret"));assertFalse(e.getMessage().contains("private-content"));
        }finally{s.stop(0);}
    }
    @Test void httpClientTimeoutCompletionAlsoMapsToGatewayTimeout(){
        HttpClient http=mock(HttpClient.class);when(http.sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any())).thenReturn(CompletableFuture.failedFuture(new HttpTimeoutException("secret-provider-detail")));
        var client=new GeminiClient(http,URI.create("https://example.invalid/models/"),"unit-secret","gemini-test-flash",Duration.ofSeconds(1));
        var e=assertThrows(ApiException.class,()->client.generate("private-context",false));assertEquals(504,e.status());assertFalse(e.getMessage().contains("secret-provider-detail"));
    }
    @Test void callerBudgetBoundsDiscoveryAndCannotExtendPerCallTimeout()throws Exception{
        try(var f=new GeminiReliabilityTest.Fixture()){
            HttpClient real=HttpClient.newHttpClient(),http=spy(real);
            var client=new GeminiClient(http,f.endpoint,"secret-key",GeminiReliabilityTest.A,Duration.ofSeconds(2));
            assertEquals("answer",client.generate("context",false,Duration.ofSeconds(5)));
            var requests=org.mockito.ArgumentCaptor.forClass(HttpRequest.class);verify(http,atLeast(3)).sendAsync(requests.capture(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
            assertTrue(requests.getAllValues().stream().allMatch(r->r.timeout().orElseThrow().compareTo(Duration.ofSeconds(2))<=0));
            assertEquals(504,assertThrows(ApiException.class,()->client.generate("context",true,Duration.ZERO)).status());
        }
    }
}
