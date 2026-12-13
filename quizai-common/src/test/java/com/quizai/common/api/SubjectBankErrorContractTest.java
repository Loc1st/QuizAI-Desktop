package com.quizai.common.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SubjectBankErrorContractTest {
    @Test void mappingConflictHasActionableFixedCopyAndNeverEchoesResponse(){
        String result=QuizApiClient.apiErrorMessage("/api/v2/teacher/questions",409,"{\"code\":\"SUBJECT_BANK_MAPPING_CONFLICT\",\"message\":\"private provider/SQL data\"}");
        assertTrue(result.contains("bị trùng hoặc đã lưu trữ"));assertFalse(result.contains("private"));
    }
    @Test void otherEndpointsAndUnknownCodesKeepGenericSafeErrors(){
        assertFalse(QuizApiClient.apiErrorMessage("/api/classes",409,"{\"code\":\"SUBJECT_BANK_MAPPING_CONFLICT\"}").contains("Nơi lưu"));
        assertFalse(QuizApiClient.apiErrorMessage("/api/v2/teacher/questions",400,"not-json-private").contains("private"));
    }
}
