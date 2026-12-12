package com.quizai.server.v2.exams;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import static com.quizai.server.v2.exams.ExamDtos.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class V6PublicationTest {
    static final Instant NOW=Instant.parse("2026-12-12T08:00:00Z");
    static final UUID ID=UUID.randomUUID(),ACTOR=UUID.randomUUID();
    static SessionPrincipal actor(String role){return new SessionPrincipal(ACTOR,"fixture@example.test",role,UUID.randomUUID(),NOW.plusSeconds(600));}

    @Test void aggregateStatesAreIndependentAndDoNotConfusePastScheduleWithValidGrade(){
        Store db=new Store();db.graded=0;
        db.row.put("score_release_at",Timestamp.from(NOW));db.row.put("answer_release_at",Timestamp.from(NOW));
        var state=db.releaseStatus(db.row);
        assertEquals("WAITING_GRADING",state.scoreState());assertEquals("PUBLISHED",state.answerState());
        assertFalse(state.canPublishScore());assertTrue(state.answerLocked());
        db.row.put("score_release_at",Timestamp.from(NOW.plusSeconds(1)));
        assertEquals("WAITING_SCHEDULE",db.releaseStatus(db.row).scoreState());
        db.graded=1;db.row.put("score_release_at",Timestamp.from(NOW));
        assertEquals("PUBLISHED",db.releaseStatus(db.row).scoreState());
    }
    @Test void legacyEarlyScheduleIsPreservedAndLockedWhileVisibilityIsSafelyHeld(){
        Store db=new Store();db.row.put("closes_at",Timestamp.from(NOW.plusSeconds(600)));
        db.row.put("answer_release_at",Timestamp.from(NOW.minusSeconds(20)));db.row.put("answer_release_mode","AFTER_VALID_SUBMISSION");
        var state=db.releaseStatus(db.row);assertEquals("WAITING_CLOSE",state.answerState());assertTrue(state.answerLocked());assertFalse(state.canPublishAnswers());
        new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(NOW.plusSeconds(60),NOW.minusSeconds(20),"AFTER_VALID_SUBMISSION"));
        verify(db.jdbc()).update(startsWith("UPDATE assignments SET"),eq(Timestamp.from(NOW.plusSeconds(60))),eq(Timestamp.from(NOW.minusSeconds(20))),eq("AFTER_VALID_SUBMISSION"),eq(ID));
    }
    @Test void newUnsafeAnswerScheduleAndEarlyImmediateReleaseAreRejectedBeforeWrite(){
        Store db=new Store();db.row.put("closes_at",Timestamp.from(NOW.plusSeconds(600)));
        assertEquals(400,assertThrows(ApiException.class,()->new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(null,NOW,"AFTER_ASSIGNMENT_CLOSE"))).status());
        assertEquals(409,assertThrows(ApiException.class,()->new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(null,null,"AFTER_ASSIGNMENT_CLOSE",true,true))).status());
        verifyNoInteractions(db.jdbc());
    }
    @Test void immediatePublicationUsesServerClockForBothInOneWrite(){
        Store db=new Store();
        new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(null,null,"AFTER_ASSIGNMENT_CLOSE",true,true));
        verify(db.jdbc()).update(startsWith("UPDATE assignments SET"),eq(Timestamp.from(NOW)),eq(Timestamp.from(NOW)),eq("AFTER_ASSIGNMENT_CLOSE"),eq(ID));
    }
    @Test void oneCapturedServerTimeIsUsedAtCloseBoundary(){
        Store db=new Store();
        assertFalse(db.releaseStatus(db.row,NOW.minusNanos(1)).canPublishAnswers());
        assertTrue(db.releaseStatus(db.row,NOW).canPublishAnswers());
        assertTrue(db.releaseStatus(db.row,NOW.plusNanos(1)).canPublishAnswers());
    }
    @Test void validOpenAttemptBlocksImmediateAnswersAndReadOnlyReview(){
        Store db=new Store();db.open=true;
        assertEquals(409,assertThrows(ApiException.class,()->new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(null,null,"AFTER_ASSIGNMENT_CLOSE",false,true))).status());
        db.row.put("answer_release_at",Timestamp.from(NOW));
        when(db.jdbc().queryForObject(contains("recipient_id=?"),eq(Boolean.class),any())).thenReturn(true);
        assertEquals(403,assertThrows(ApiException.class,()->new StudentExamService(db).review(actor("STUDENT"),ID)).status());
        verify(db.jdbc(),never()).query(contains("correct_option_key"),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class));
    }
    @Test void crossTeacherAndStudentWriteRequestsCannotReachMutation(){
        Store db=new Store();db.owned=false;
        assertEquals(404,assertThrows(ApiException.class,()->new TeacherExamService(db).releases(actor("TEACHER"),ID,new ReleasesRequest(null,null,"AFTER_ASSIGNMENT_CLOSE"))).status());
        assertEquals(403,assertThrows(ApiException.class,()->new TeacherExamService(db).releases(actor("STUDENT"),ID,new ReleasesRequest(null,null,"AFTER_ASSIGNMENT_CLOSE"))).status());
        verifyNoInteractions(db.jdbc());
    }
    @Test void serverRejectsUnsafeAnswerScheduleForNewAssignmentWithoutDatabaseUse(){
        JdbcTemplate jdbc=mock(JdbcTemplate.class);
        assertEquals(400,assertThrows(ApiException.class,()->new TeacherExamService(new ExamStore(jdbc)).createAssignment(actor("TEACHER"),new AssignmentRequest(UUID.randomUUID(),UUID.randomUUID(),"Fixture",NOW,NOW.plusSeconds(60),10,2,null,NOW,"AFTER_VALID_SUBMISSION",null))).status());
        verifyNoInteractions(jdbc);
    }
    static final class Store extends ExamStore {
        final Map<String,Object> row=new HashMap<>();long graded=1,terminal=1;boolean open,owned=true;
        Store(){super(mock(JdbcTemplate.class));row.putAll(Map.of("id",ID,"class_id",UUID.randomUUID(),"quiz_id",UUID.randomUUID(),"title","Fixture","status","PUBLISHED","opens_at",Timestamp.from(NOW.minusSeconds(3600)),"closes_at",Timestamp.from(NOW),"duration_minutes",10,"max_attempts",2,"answer_release_mode","AFTER_ASSIGNMENT_CLOSE"));row.put("recipient_id",UUID.randomUUID());}
        @Override void lock(){}
        @Override Instant now(){return NOW;}
        @Override boolean validOpenAttempt(UUID id,Instant now){assertEquals(ID,id);return open;}
        @Override void audit(UUID actor,String type,String resource,UUID id){}
        @Override void finalizeExpired(UUID student,UUID assignment){}
        @Override Map<String,Object> one(String sql,Object... args){
            if(sql.contains("FROM assignments")){assertEquals(ID,args[0]);assertEquals(ACTOR,args[1]);if(!owned)throw new ApiException(404,"Resource not found");return row;}
            if(sql.contains("AS terminal"))return Map.of("terminal",terminal,"graded",graded);
            throw new AssertionError(sql);
        }
    }
}
