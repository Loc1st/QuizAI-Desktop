package com.quizai.client.ui.controllers;
import com.quizai.common.api.ApiModels.*;
import java.time.*;
import java.math.*;
import java.util.*;
public final class StudentExamModel {
 private StudentExamModel(){}
 public static String status(StudentAssignment a,Instant now){if(a.activeAttemptId()!=null)return "Đang có lượt làm";if(a.canStart())return "Có thể bắt đầu";if(a.closesAt()!=null&&!now.isBefore(a.closesAt()))return "Đã kết thúc thời gian mở";if(a.opensAt()!=null&&now.isBefore(a.opensAt()))return "Sắp mở";if(a.attemptsUsed()>=a.maxAttempts())return "Đã hết lượt";return "Hiện không thể bắt đầu";}
 public static String state(String s){return switch(s){case "IN_PROGRESS"->"Đang làm bài";case "SUBMITTED"->"Đã nộp bài";case "TIMED_OUT"->"Đã hết thời gian làm bài";default->"Trạng thái chưa xác định";};}
 public static BigDecimal released(StudentAssignment a){return a.scoreAvailable()&&valid(a.bestScore())?a.bestScore():null;}
 public static boolean valid(BigDecimal s){return s!=null&&s.signum()>=0&&s.compareTo(BigDecimal.ONE)<=0;}
 public static String score(BigDecimal s){return !valid(s)?"Chưa có dữ liệu":s.multiply(BigDecimal.TEN).setScale(2,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()+" / 10";}
 public record Scores(int total,int published,BigDecimal average,BigDecimal highest,int[] bins){}
 public static Scores scores(List<StudentAssignment> items){var unique=new LinkedHashMap<UUID,StudentAssignment>();items.forEach(a->unique.put(a.id(),a));var v=unique.values().stream().map(StudentExamModel::released).filter(Objects::nonNull).toList();int[] bins=new int[4];for(var s:v)bins[s.compareTo(new BigDecimal(".5"))<0?0:s.compareTo(new BigDecimal(".7"))<0?1:s.compareTo(new BigDecimal(".9"))<0?2:3]++;return new Scores(unique.size(),v.size(),v.isEmpty()?null:v.stream().reduce(BigDecimal.ZERO,BigDecimal::add).divide(BigDecimal.valueOf(v.size()),8,RoundingMode.HALF_UP),v.stream().max(BigDecimal::compareTo).orElse(null),bins);}
}
