package com.quizai.server.v2.exams;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class AssignmentSchedulingTest {
    @Test void serverClockAndRelativePublicationUseRealInstants(){var now=Instant.parse("2026-12-14T08:00:00Z");var r=new ExamDtos.AssignmentRequest(UUID.randomUUID(),UUID.randomUUID(),"Quiz",null,null,20,1,null,null,"AFTER_ASSIGNMENT_CLOSE",null,true,60,"OPEN","CLOSE");var value=AssignmentScheduling.resolve(r,now);assertEquals(now,value.opensAt());assertEquals(now,value.scoreReleaseAt());assertEquals(now.plusSeconds(3600),value.closesAt());assertEquals(value.closesAt(),value.answerReleaseAt());}
    @Test void legacyFixedSchedulesAndManualNullArePreserved(){var now=Instant.now();var r=new ExamDtos.AssignmentRequest(null,null,"Quiz",now,now.plusSeconds(60),20,1,null,null,"AFTER_ASSIGNMENT_CLOSE",null);assertEquals(r,AssignmentScheduling.resolve(r,now.plusSeconds(5)));}
    @Test void fixedPublicationNeverMovesWithRelativeClosingAndManualClearsOldSchedule(){
        var now=Instant.parse("2026-12-14T08:00:00Z");var fixed=now.plusSeconds(7200);
        var r=new ExamDtos.AssignmentRequest(null,null,"Quiz",now,now.plusSeconds(60),20,1,fixed,fixed,"AFTER_ASSIGNMENT_CLOSE",null,false,60,"FIXED","MANUAL");
        var value=AssignmentScheduling.resolve(r,now.plusSeconds(5));assertEquals(now,value.opensAt());assertEquals(fixed,value.scoreReleaseAt());assertNull(value.answerReleaseAt());assertEquals(now.plusSeconds(3600),value.closesAt());
    }
    @Test void invalidIntentCannotBypassAnswerSafetyOrCreateAnUnboundedWindow(){
        var now=Instant.parse("2026-12-14T08:00:00Z");
        for(var args:List.of(new Object[]{60,"OPEN"},new Object[]{0,"CLOSE"},new Object[]{525601,"CLOSE"},new Object[]{60,"unknown"})){
            var r=new ExamDtos.AssignmentRequest(null,null,"Quiz",now,now.plusSeconds(60),20,1,null,null,"AFTER_ASSIGNMENT_CLOSE",null,false,(Integer)args[0],"OPEN",(String)args[1]);
            assertThrows(com.quizai.server.web.ApiException.class,()->AssignmentScheduling.resolve(r,now));
        }
    }
}
