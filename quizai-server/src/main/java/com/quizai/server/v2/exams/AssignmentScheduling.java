package com.quizai.server.v2.exams;
import java.time.Instant;
import com.quizai.server.web.ApiException;
import static com.quizai.server.v2.exams.ExamDtos.*;
/** Converts optional UI intent to ordinary V6 timestamps; never persists a policy enum. */
final class AssignmentScheduling {
    static AssignmentRequest resolve(AssignmentRequest r,Instant now){
        if(r==null)return null;
        Instant open=Boolean.TRUE.equals(r.openImmediately())?now:r.opensAt(),close=r.closesAt();
        if(r.closesAfterMinutes()!=null){if(open==null||r.closesAfterMinutes()<1||r.closesAfterMinutes()>525600)throw new ApiException(400,"Invalid closing interval");close=open.plusSeconds(60L*r.closesAfterMinutes());}
        return new AssignmentRequest(r.classId(),r.quizId(),r.title(),open,close,r.durationMinutes(),r.maxAttempts(),time(r.scoreTiming(),r.scoreReleaseAt(),open,close,true),time(r.answerTiming(),r.answerReleaseAt(),open,close,false),r.answerReleaseMode(),r.studentIds());
    }
    private static Instant time(String mode,Instant fixed,Instant open,Instant close,boolean score){if(mode==null||"FIXED".equals(mode))return fixed;return switch(mode){case "OPEN"->{if(!score)throw new ApiException(400,"Answers cannot open with the exam");yield open;}case "CLOSE"->close;case "MANUAL"->null;default->throw new ApiException(400,"Invalid publication selection");};}
}
