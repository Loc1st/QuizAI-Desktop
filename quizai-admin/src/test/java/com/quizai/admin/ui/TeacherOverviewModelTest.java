package com.quizai.admin.ui;
import com.quizai.admin.ui.controllers.TeacherOverviewModel;
import com.quizai.common.api.ApiModels.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TeacherOverviewModelTest {
 static final Instant NOW=Instant.parse("2026-12-02T00:00:00Z");
 Assignment assignment(String status,Instant open,Instant close){return new Assignment(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"Bài kiểm tra",open,close,30,3,status,null,null,"AFTER_ASSIGNMENT_CLOSE");}
 Question question(UUID id,int version,String status,String difficulty,UUID subject,UUID topic){return new Question(id,UUID.randomUUID(),null,version,"Q",subject,topic,difficulty,status,"MANUAL",List.of());}
 @Test void timeGroupsAreExclusiveAndRespectExactBoundaries(){
  var rows=List.of(assignment("DRAFT",NOW.minusSeconds(10),NOW),assignment("PUBLISHED",NOW,NOW.plusSeconds(1)),assignment("PUBLISHED",NOW.plusSeconds(1),NOW.plusSeconds(10)),assignment("PUBLISHED",NOW.minusSeconds(1),NOW));
  assertEquals(List.of(1L,1L,1L,1L),TeacherOverviewModel.assignmentBins(rows,NOW));
  assertEquals("Đang mở",TeacherOverviewModel.state(rows.get(1),NOW));assertEquals("Đã kết thúc",TeacherOverviewModel.state(rows.get(3),NOW));
 }
 @Test void missingClockNeverInventsOpenOrClosed(){
  assertEquals("Chưa xác định giờ",TeacherOverviewModel.state(assignment("PUBLISHED",NOW,NOW.plusSeconds(1)),null));
  assertEquals(List.of(1L,1L),TeacherOverviewModel.assignmentBins(List.of(assignment("DRAFT",NOW,NOW),assignment("PUBLISHED",NOW,NOW.plusSeconds(1))),null));
 }
 @Test void latestVersionsAreCountedOnceByQuestionId(){
  UUID a=UUID.randomUUID(),b=UUID.randomUUID(),subject=UUID.randomUUID();
  var stats=TeacherOverviewModel.questions(List.of(question(a,1,"DRAFT","EASY",null,null),question(a,2,"APPROVED","HARD",subject,subject),question(b,1,"DRAFT","MEDIUM",subject,null)));
  assertEquals(2,stats.total());assertEquals(1,stats.pending());assertEquals(1,stats.unclassified());assertEquals(List.of(0L,1L,1L,0L),stats.difficulties());
 }
 @Test void deadlineListUsesUpcomingThenFallbackAndIsBounded(){
  Assignment old=assignment("PUBLISHED",NOW.minusSeconds(3),NOW.minusSeconds(1)),next=assignment("PUBLISHED",NOW,NOW.plusSeconds(10));
  assertEquals(List.of(next),TeacherOverviewModel.deadlines(List.of(old,next),NOW));
  assertEquals(List.of(old),TeacherOverviewModel.deadlines(List.of(old),NOW));
  assertTrue(TeacherOverviewModel.deadlines(List.of(assignment("DRAFT",NOW,NOW)),NOW).isEmpty());
 }
}
