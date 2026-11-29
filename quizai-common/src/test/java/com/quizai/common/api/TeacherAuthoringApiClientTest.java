package com.quizai.common.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class TeacherAuthoringApiClientTest {
    @Test void previewsUseAuthenticatedTeacherPathsAndRetainUnknownAnswers()throws Exception{
        UUID id=UUID.randomUUID();AtomicReference<String> request=new AtomicReference<>();
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",exchange->{
            String path=exchange.getRequestURI().getPath();String body;
            if(path.equals("/api/auth/login"))body="{\"token\":\"fixture\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"user\":{\"id\":\""+id+"\",\"email\":\"fixture@test.invalid\",\"role\":\"TEACHER\"}}";
            else {assertEquals("Bearer fixture",exchange.getRequestHeaders().getFirst("Authorization"));request.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                body=path.endsWith("availability")?"{\"available\":false,\"reason\":\"Not accepted\"}":"{\"sourceDocumentId\":\""+id+"\",\"warnings\":[],\"questions\":[{\"sourceIndex\":1,\"stem\":\"Source\",\"difficulty\":\"MEDIUM\",\"options\":[{\"text\":\"A\",\"correct\":false},{\"text\":\"B\",\"correct\":false}],\"warnings\":[\"Missing key\"]}]}";
            }
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();
        });server.start();
        try{QuizApiClient client=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");client.login("fixture@test.invalid","fixture").join();TeacherAuthoringApiClient api=new TeacherAuthoringApiClient(client);
            assertFalse(api.availability().join().available());var preview=api.pdf(id,id).join();assertEquals(id,preview.sourceDocumentId());assertTrue(request.get().contains("\"documentId\":\""+id+"\""));assertTrue(preview.questions().getFirst().options().stream().noneMatch(TeacherAuthoringApiClient.Option::correct));assertEquals(List.of("Missing key"),preview.questions().getFirst().warnings());
            assertEquals(1,api.generate(Map.of("subjectId",id,"chapters",List.of(Map.of("topicId",id,"count",1,"prompt","chapter")))).join().questions().size());assertTrue(request.get().contains("chapter"));
        }finally{server.stop(0);}
    }
    @Test void teacherPreviewAllowsBoundedServerWorkAndDoesNotClaimPersistenceAfterTimeout(){
        assertEquals(Duration.ofSeconds(60),QuizApiClient.requestTimeout("POST","/api/v2/teacher/generation/preview"));
        assertEquals(Duration.ofSeconds(20),QuizApiClient.requestTimeout("GET","/api/v2/teacher/generation/availability"));
        assertTrue(QuizApiClient.transportFailure("POST","/api/v2/teacher/generation/preview",new java.net.http.HttpTimeoutException("fixture")).getMessage().contains("không lưu câu hỏi"));
    }
}
