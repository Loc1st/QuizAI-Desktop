package com.quizai.client.ui;
import com.quizai.client.ui.controllers.StudentExamModel;
import com.quizai.common.api.ApiModels.StudentAssignment;
import org.junit.jupiter.api.Test;
import java.math.*;import java.time.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class StudentExamModelTest {
 static StudentAssignment value(int id,String score,boolean visible){return new StudentAssignment(new UUID(0,id),new UUID(0,id),new UUID(1,1),"Exam",Instant.parse("2026-01-01T00:00:00Z"),Instant.parse("2027-01-01T00:00:00Z"),30,2,1,false,null,score==null?null:new BigDecimal(score),visible,false);}
 @Test void hiddenZeroAndNullStayDistinct(){assertNull(StudentExamModel.released(value(1,".9",false)));assertNull(StudentExamModel.released(value(2,null,true)));assertEquals(BigDecimal.ZERO,StudentExamModel.released(value(3,"0",true)));assertEquals("0 / 10",StudentExamModel.score(BigDecimal.ZERO));}
 @Test void boundariesAreDisjointAndDeduplicated(){var data=new ArrayList<StudentAssignment>();String[] scores={"0",".4999",".5",".6999",".7",".8999",".9","1"};for(int i=0;i<scores.length;i++)data.add(value(i,scores[i],true));data.add(data.getFirst());data.add(value(99,"1",false));var s=StudentExamModel.scores(data);assertEquals(9,s.total());assertEquals(8,s.published());assertArrayEquals(new int[]{2,2,2,2},s.bins());assertEquals(BigDecimal.ONE,s.highest());}
 @Test void bestScoresCountOnePerAssignment(){var s=StudentExamModel.scores(List.of(value(1,"0",true),value(2,".8",true),value(3,null,false)));assertEquals(0,new BigDecimal(".4").compareTo(s.average()));assertEquals("4 / 10",StudentExamModel.score(s.average()));}
 @Test void noScoresIsUnknownNotZero(){var s=StudentExamModel.scores(List.of(value(1,null,false)));assertNull(s.average());assertNull(s.highest());assertEquals(0,s.published());}
 @Test void invalidScoresAreExcluded(){for(String v:List.of("-1","1.1"))assertNull(StudentExamModel.released(value(1,v,true)));}
 @Test void clientTimeDoesNotOverrideCanStart(){var a=value(1,null,false);StudentAssignment permitted=new StudentAssignment(a.id(),a.recipientId(),a.classId(),a.title(),a.opensAt(),a.closesAt(),30,2,0,true,null,null,false,false);assertEquals("Có thể bắt đầu",StudentExamModel.status(permitted,Instant.parse("2099-01-01T00:00:00Z")));assertEquals("Đã kết thúc thời gian mở",StudentExamModel.status(a,a.closesAt()));assertEquals("Sắp mở",StudentExamModel.status(a,a.opensAt().minusNanos(1)));}
}
