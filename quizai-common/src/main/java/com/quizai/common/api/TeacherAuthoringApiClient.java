package com.quizai.common.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Teacher-only preview transport; no provider key or server implementation is exposed. */
public final class TeacherAuthoringApiClient {
    public record Option(String text,boolean correct) {}
    public record Item(int sourceIndex,String stem,List<Option> options,UUID subjectId,UUID topicId,String difficulty,List<String> warnings) {}
    public record Preview(UUID sourceDocumentId,List<Item> questions,List<String> warnings) {}
    public record Availability(boolean available,String reason) {}
    private final QuizApiClient client;
    public TeacherAuthoringApiClient(QuizApiClient client){this.client=client;}
    public CompletableFuture<Preview> pdf(UUID document,UUID subject){return client.authenticated("POST","/api/v2/teacher/import/pdf-preview",Map.of("documentId",document,"subjectId",subject)).thenApply(this::preview);}
    public CompletableFuture<Availability> availability(){return client.authenticated("GET","/api/v2/teacher/generation/availability",null).thenApply(n->new Availability(n.path("available").asBoolean(),n.path("reason").asText()));}
    public CompletableFuture<Preview> generate(Map<String,Object> request){return client.authenticated("POST","/api/v2/teacher/generation/preview",request).thenApply(this::preview);}
    private Preview preview(JsonNode root){
        List<Item> items=new ArrayList<>();JsonNode questions=root.path("questions");if(!questions.isArray()||questions.size()>200)throw new ApiException(0,"Phản hồi xem trước không hợp lệ.");
        for(JsonNode q:questions){List<Option> options=new ArrayList<>();if(!q.path("options").isArray())throw new ApiException(0,"Thiếu lựa chọn xem trước.");for(JsonNode o:q.path("options"))options.add(new Option(o.path("text").asText(),o.path("correct").asBoolean()));items.add(new Item(q.path("sourceIndex").asInt(),q.path("stem").asText(),List.copyOf(options),id(q,"subjectId"),id(q,"topicId"),q.path("difficulty").asText("MEDIUM"),strings(q.path("warnings"))));}
        return new Preview(id(root,"sourceDocumentId"),List.copyOf(items),strings(root.path("warnings")));
    }
    private static UUID id(JsonNode n,String field){return n.hasNonNull(field)?UUID.fromString(n.get(field).asText()):null;}
    private static List<String> strings(JsonNode n){List<String> values=new ArrayList<>();if(n.isArray())n.forEach(v->values.add(v.asText()));return List.copyOf(values);}
}
