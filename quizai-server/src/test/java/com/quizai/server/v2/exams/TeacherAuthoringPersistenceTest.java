package com.quizai.server.v2.exams;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import java.time.Instant;
import java.util.*;
import static com.quizai.server.v2.exams.ExamDtos.*;
import static org.junit.jupiter.api.Assertions.*;

class TeacherAuthoringPersistenceTest {
    private static final UUID OWNER=UUID.randomUUID(),BANK=UUID.randomUUID(),DOCUMENT=UUID.randomUUID(),VERSION=UUID.randomUUID(),QUESTION=UUID.randomUUID();
    private static final SessionPrincipal TEACHER=new SessionPrincipal(OWNER,"fixture@example.invalid","TEACHER",UUID.randomUUID(),Instant.now().plusSeconds(3600));
    @Test void importedSourceAndAiOriginAreStoredUsingTheExistingColumnsAfterOwnerCheck(){
        var store=new Store();store.sourceOwned=true;
        new TeacherExamService(store).createQuestion(TEACHER,request(DOCUMENT,"AI"));
        assertNotNull(store.jdbc.questionInsert);
        assertTrue(store.jdbc.questionInsert.contains("source_document_id"));
        assertTrue(Arrays.asList(store.jdbc.questionArgs).contains(DOCUMENT));
        assertTrue(Arrays.asList(store.jdbc.questionArgs).contains("AI"));
        assertEquals(OWNER,store.sourceOwnerChecked);
    }
    @Test void foreignSourceIsRejectedBeforeQuestionInsert(){
        var store=new Store();
        assertEquals(404,assertThrows(ApiException.class,()->new TeacherExamService(store).createQuestion(TEACHER,request(DOCUMENT,"MANUAL"))).status());
        assertNull(store.jdbc.questionInsert);
    }
    @Test void invalidOriginCannotWriteAndNewVersionCannotReplaceQuestionProvenance(){
        var store=new Store();
        assertEquals(400,assertThrows(ApiException.class,()->new TeacherExamService(store).createQuestion(TEACHER,request(null,"IMPORTED"))).status());
        assertNull(store.jdbc.questionInsert);
        assertEquals(400,assertThrows(ApiException.class,()->new TeacherExamService(store).newVersion(TEACHER,QUESTION,request(DOCUMENT,"AI"))).status());
    }
    @Test void teacherQuizRejectsDraftVersionsAndAcceptsApprovedVersions(){
        var store=new Store();store.draft=true;
        var service=new TeacherExamService(store);
        assertEquals(404,assertThrows(ApiException.class,()->service.createQuiz(TEACHER,new QuizRequest("Quiz",List.of(VERSION)))).status());
        assertFalse(store.jdbc.quizInserted);
        store.draft=false;
        assertEquals(List.of(VERSION),service.createQuiz(TEACHER,new QuizRequest("Quiz",List.of(VERSION))).questionVersionIds());
        assertTrue(store.jdbc.quizInserted);
    }
    private static QuestionRequest request(UUID source,String origin){return new QuestionRequest(BANK,"Question",null,null,"MEDIUM",List.of(new OptionInput("One",true),new OptionInput("Two",false)),source,origin);}
    private static final class Store extends ExamStore {
        final RecordingJdbc jdbc;boolean sourceOwned,draft;UUID sourceOwnerChecked;
        Store(){this(new RecordingJdbc());}Store(RecordingJdbc jdbc){super(jdbc);this.jdbc=jdbc;}
        @Override void lock(){}
        @Override void audit(UUID actor,String type,String resource,UUID id){}
        @Override void exists(String sql,Object... args){
            if(sql.contains("FROM documents")){
                assertTrue(sql.contains("owner_id=?"));assertEquals(DOCUMENT,args[0]);sourceOwnerChecked=(UUID)args[1];
                if(!sourceOwned)throw new ApiException(404,"Not found");
            }
            if(sql.contains("FROM question_versions")&&sql.contains("approval_status='APPROVED'")&&draft)throw new ApiException(404,"Not found");
        }
        @Override Map<String,Object> one(String sql,Object... args){
            if(sql.contains("FROM questions"))return Map.of("id",QUESTION,"bank_id",BANK,"origin","MANUAL");
            return Map.of("id",UUID.randomUUID(),"title","Quiz","status","READY");
        }
    }
    private static final class RecordingJdbc extends JdbcTemplate {
        String questionInsert;Object[] questionArgs;boolean quizInserted;
        @Override public int update(String sql,Object... args){if(sql.startsWith("INSERT INTO questions(")){questionInsert=sql;questionArgs=args;}if(sql.startsWith("INSERT INTO quizzes("))quizInserted=true;return 1;}
        @Override public List<Map<String,Object>> queryForList(String sql,Object... args){Map<String,Object> row=new HashMap<>();row.put("id",VERSION);row.put("question_id",QUESTION);row.put("bank_id",BANK);row.put("version_no",1);row.put("stem","Question");row.put("difficulty","MEDIUM");row.put("approval_status","DRAFT");row.put("origin","AI");return List.of(row);}
        @Override public <T> List<T> query(String sql,RowMapper<T> mapper,Object... args){return List.of();}
        @Override public <T> List<T> queryForList(String sql,Class<T> type,Object... args){return List.of(type.cast(VERSION));}
    }
}
