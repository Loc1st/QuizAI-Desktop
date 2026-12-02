package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.TeacherAnalyticsModel;
import com.quizai.common.api.ApiModels.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TeacherAnalyticsModelTest {
    StudentResult result(String score){return new StudentResult(UUID.randomUUID(),"test@fixture.invalid",0,score==null?null:new BigDecimal(score),List.of());}
    StudentStudySummary study(long sessions,long total,long correct,String accuracy){return new StudentStudySummary(UUID.randomUUID(),"test@fixture.invalid",sessions,total,correct,accuracy==null?null:new BigDecimal(accuracy));}
    @Test void countsEachRecipientBestScoreOnceAndUsesExclusiveBoundaries(){
        var model=TeacherAnalyticsModel.results(Arrays.asList(null,"0",".499999",".5",".699999",".7",".899999",".9","1").stream().map(this::result).toList());
        assertEquals(9,model.recipients());assertEquals(8,model.graded());
        assertEquals(List.of(2L,2L,2L,2L),model.bins());
        assertEquals(BigDecimal.ONE,model.highest());
        assertEquals("10 / 10",TeacherAnalyticsModel.score(model.highest()));
        assertEquals("0 / 10",TeacherAnalyticsModel.score(BigDecimal.ZERO));
    }
    @Test void nullAndEmptyScoresNeverBecomeZeroOrDivideByZero(){
        var empty=TeacherAnalyticsModel.results(List.of());assertNull(empty.average());assertNull(empty.highest());
        var rows=TeacherAnalyticsModel.results(List.of(result(null),result(".5"),result("1")));
        assertEquals(0,new BigDecimal(".75").compareTo(rows.average()));
        assertEquals("7.5 / 10",TeacherAnalyticsModel.score(rows.average()));
        assertEquals("Chưa có điểm",TeacherAnalyticsModel.score(null));
        assertEquals(List.of(0L,1L,0L,1L),rows.bins());
    }
    @Test void weightedAccuracyUsesQuestionCountsInsteadOfMeanOfStudentRatios(){
        var model=TeacherAnalyticsModel.learning(List.of(study(1,1,1,"1"),study(2,9,0,"0"),study(0,0,0,null)));
        assertEquals(3,model.members());assertEquals(2,model.participating());assertEquals(3,model.sessions());
        assertEquals(10,model.questions());assertEquals(1,model.correct());assertEquals(9,model.remainder());
        assertEquals(0,new BigDecimal(".1").compareTo(model.weightedAccuracy()));
        assertEquals("10%",TeacherAnalyticsModel.percent(model.weightedAccuracy()));
        assertEquals("0%",TeacherAnalyticsModel.percent(BigDecimal.ZERO));
        assertEquals("Chưa có dữ liệu",TeacherAnalyticsModel.percent(null));
    }
    @Test void zeroPracticeAndNoMembersRemainEmptyRatherThanPerfectOrFailed(){
        assertNull(TeacherAnalyticsModel.learning(List.of()).weightedAccuracy());
        var model=TeacherAnalyticsModel.learning(List.of(study(0,0,0,null)));
        assertEquals(0,model.participating());assertNull(model.weightedAccuracy());assertEquals(0,model.remainder());
    }
    @Test void invalidRatiosAndCountsAreRejectedInsteadOfDrawingInventedMetrics(){
        assertThrows(IllegalArgumentException.class,()->TeacherAnalyticsModel.results(List.of(result("10"))));
        assertThrows(IllegalArgumentException.class,()->TeacherAnalyticsModel.learning(List.of(study(1,2,3,".5"))));
        assertThrows(IllegalArgumentException.class,()->TeacherAnalyticsModel.learning(List.of(study(-1,0,0,null))));
    }
}
