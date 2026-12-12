package com.quizai.common.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AiErrorPresentationTest {
    @Test void teacherAndStudentReceiveSpecificSafeAiErrors() {
        for(String path:new String[]{"/api/v2/teacher/generation/preview","/api/v2/ai/generate","/api/v2/ai/conversations/id/messages"}) {
            assertTrue(QuizApiClient.apiErrorMessage(path,503,"{\"code\":\"AI_NOT_CONFIGURED\"}").contains("cấu hình local"));
            assertTrue(QuizApiClient.apiErrorMessage(path,503,"{\"code\":\"AI_PROJECT_REJECTED\"}").contains("API Key"));
            assertTrue(QuizApiClient.apiErrorMessage(path,429,"{\"code\":\"AI_QUOTA\"}").contains("hạn mức"));
            assertTrue(QuizApiClient.apiErrorMessage(path,504,"{\"code\":\"AI_TIMEOUT\"}").contains("giảm số câu"));
            assertTrue(QuizApiClient.apiErrorMessage(path,504,"{}").contains("giảm số câu"));
        }
    }
    @Test void neverEchoesProviderSecretsOrChangesUnrelatedErrorPolicy() {
        String body="{\"code\":\"UNKNOWN\",\"message\":\"private-key-and-prompt\"}";
        assertFalse(QuizApiClient.apiErrorMessage("/api/v2/ai/generate",503,body).contains("private"));
        assertFalse(QuizApiClient.apiErrorMessage("/api/v2/ai/generate",503,"malformed-private-key").contains("private"));
        assertEquals("Máy chủ chưa sẵn sàng. Vui lòng thử lại sau.",QuizApiClient.apiErrorMessage("/api/classes",503,"{\"code\":\"AI_NOT_CONFIGURED\"}"));
    }
}
