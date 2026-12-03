package com.quizai.client.ui;
import com.quizai.client.ui.controllers.StudentStudyModel;
import com.quizai.common.api.StudyModels.*;
import java.util.*;
import java.time.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StudentStudyModelTest {
    Practice p(String state,Integer total,Integer correct) {
        return new Practice(UUID.randomUUID(),UUID.randomUUID(),state,Instant.now(),Instant.parse("2026-12-02T01:00:00Z"),correct,total,List.of());
    }

    @Test void weightedHistoryUsesOnlyValidCompletedAggregates() {
        var m=StudentStudyModel.summary(List.of(p("COMPLETED",1,1),p("COMPLETED",9,0),p("COMPLETED",5,null),p("IN_PROGRESS",100,100)));
        assertEquals(3,m.completed());
        assertEquals(1,m.inProgress());
        assertEquals(10,m.questions());
        assertEquals(1,m.correct());
        assertEquals("10%",StudentStudyModel.percent(m.accuracy()));
    }

    @Test void nullIsNotZeroAndZeroIsReal() {
        assertNull(StudentStudyModel.summary(List.of()).accuracy());
        assertNull(StudentStudyModel.summary(List.of(p("COMPLETED",0,0))).accuracy());
        assertEquals("0%",StudentStudyModel.percent(StudentStudyModel.summary(List.of(p("COMPLETED",4,0))).accuracy()));
    }

    @Test void completedPerDayUsesFinishedAtAndChosenTimezone() {
        var days=StudentStudyModel.days(List.of(p("COMPLETED",1,1),p("IN_PROGRESS",1,1)),LocalDate.of(2026,12,2),ZoneId.of("Asia/Ho_Chi_Minh"));
        assertEquals(7,days.size());
        assertEquals(1,days.getLast().count());
    }

    @Test void reviewNeedsCompletedFullCorrectnessProjection() {
        var m=StudentStudyModel.review(p("IN_PROGRESS",8,null));
        assertNull(m);
        assertNull(StudentStudyModel.review(p("COMPLETED",8,3)));
    }

    @Test void completedReviewSeparatesWrongFromSkipped() {
        UUID quiz=UUID.randomUUID(),a=UUID.randomUUID(),b=UUID.randomUUID();
        var options=List.of(new com.quizai.common.api.StudyModels.PracticeOption(a,1,"A",true),new com.quizai.common.api.StudyModels.PracticeOption(b,2,"B",false));
        var qs=List.of(new com.quizai.common.api.StudyModels.PracticeQuestion(UUID.randomUUID(),1,"Đúng",options,a),new com.quizai.common.api.StudyModels.PracticeQuestion(UUID.randomUUID(),2,"Chưa đúng",options,b),new com.quizai.common.api.StudyModels.PracticeQuestion(UUID.randomUUID(),3,"Bỏ trống",options,null));
        var session=new Practice(UUID.randomUUID(),quiz,"COMPLETED",Instant.now(),Instant.now(),1,3,qs);
        var review=StudentStudyModel.review(session);
        assertEquals(1,review.wrong());
        assertEquals(1,review.skipped());
        assertEquals("1 / 3 câu đúng",StudentStudyModel.score(session));
    }

    @Test void ackMustMatchSessionAndImmutableSnapshot() {
        var session=p("IN_PROGRESS",null,null);
        var wrongSession=p("IN_PROGRESS",null,null);
        assertTrue(StudentStudyModel.sameSnapshot(session,session));
        assertFalse(StudentStudyModel.sameSnapshot(session,wrongSession));
    }
}
