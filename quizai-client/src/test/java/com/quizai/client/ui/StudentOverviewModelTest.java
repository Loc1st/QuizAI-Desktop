package com.quizai.client.ui;
import com.quizai.client.ui.controllers.StudentOverviewModel;
import com.quizai.common.api.ApiModels.StudentAssignment;
import com.quizai.common.api.StudyModels.*;
import org.junit.jupiter.api.Test;
import java.math.*;import java.time.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class StudentOverviewModelTest {
 static UUID id(int n){return new UUID(0,n);}
 static StudentAssignment exam(int n,boolean start,UUID active,Instant open,Instant close){return new StudentAssignment(id(n),id(n),id(1),"Exam",open,close,20,3,1,start,active,null,false,false);}
 @Test void attentionPrioritizesActiveThenPermittedThenUpcoming(){Instant now=Instant.parse("2026-12-03T00:00:00Z");var closed=exam(1,false,null,now.minusSeconds(100),now.minusSeconds(1));var soon=exam(2,false,null,now.plusSeconds(100),now.plusSeconds(200));var permitted=exam(3,true,null,now.minusSeconds(100),now.plusSeconds(50));var active=exam(4,false,id(44),now.minusSeconds(100),now.plusSeconds(80));assertEquals(List.of(id(4),id(3),id(2)),StudentOverviewModel.attention(List.of(closed,soon,permitted,active),now).stream().map(StudentAssignment::id).toList());}
 @Test void eligibilityRemainsServerAuthorityAtDisplayBoundary(){Instant now=Instant.now();var permitted=exam(1,true,null,now.minusSeconds(30),now);assertEquals(1,StudentOverviewModel.attention(List.of(permitted),now).size());}
 @Test void attentionIsBoundedAndUnique(){Instant now=Instant.now();List<StudentAssignment> data=new ArrayList<>();for(int i=0;i<10;i++)data.add(exam(i,true,null,now,now.plusSeconds(i+1)));data.add(data.getFirst());assertEquals(5,StudentOverviewModel.attention(data,now).size());assertEquals(5,StudentOverviewModel.attention(data,now).stream().map(StudentAssignment::id).distinct().count());}
 @Test void continuationKeepsExactSessionAndDoesNotUseQuizCounts(){var a=new Practice(id(1),id(9),"IN_PROGRESS",Instant.EPOCH,null,null,null,List.of());var b=new Practice(id(2),id(9),"IN_PROGRESS",Instant.EPOCH.plusSeconds(20),null,null,null,List.of());assertEquals(List.of(id(2),id(1)),StudentOverviewModel.continuation(List.of(a,b)).stream().map(Practice::id).toList());}
 @Test void recentDocumentsUseActualCreatedAtAndKeepUnknownLast(){var a=new Document(id(1),"PDF","A",null,1,"READY",null);var b=new Document(id(2),"TXT","B",null,1,"READY",Instant.EPOCH);assertEquals(id(2),StudentOverviewModel.documents(List.of(a,b)).getFirst().id());}
 @Test void namesFallBackWithoutInventingMetadata(){assertEquals("Bộ đề trong lịch sử luyện tập",StudentOverviewModel.quizTitle(id(2),List.of()));assertEquals("Lớp của bài giao",StudentOverviewModel.className(id(2),List.of()));}
}
