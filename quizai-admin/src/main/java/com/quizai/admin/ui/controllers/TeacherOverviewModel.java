package com.quizai.admin.ui.controllers;
import com.quizai.common.api.ApiModels.*;
import java.time.Instant;
import java.util.*;
/** REST-derived presentation only; no creation, release or scoring decisions. */
public final class TeacherOverviewModel {
 private TeacherOverviewModel(){}
 public record Questions(int total,long pending,long unclassified,List<Long> difficulties){}
 public static Questions questions(List<Question> rows){
  Map<UUID,Question> latest=new LinkedHashMap<>();for(Question q:rows)latest.merge(q.questionId(),q,(a,b)->a.versionNo()>=b.versionNo()?a:b);
  long[] difficulty=new long[4];long pending=0,unclassified=0;
  for(Question q:latest.values()){if("DRAFT".equals(q.approvalStatus()))pending++;if(q.subjectId()==null||q.topicId()==null)unclassified++;
   difficulty[switch(q.difficulty()==null?"":q.difficulty()){case "EASY"->0;case "MEDIUM"->1;case "HARD"->2;default->3;}]++;}
  return new Questions(latest.size(),pending,unclassified,List.of(difficulty[0],difficulty[1],difficulty[2],difficulty[3]));
 }
 public static String state(Assignment a,Instant now){
  if("DRAFT".equals(a.status()))return "Bản nháp";
  if(!"PUBLISHED".equals(a.status()))return "Chưa xác định";
  if(now==null||a.opensAt()==null||a.closesAt()==null)return "Chưa xác định giờ";
  return now.isBefore(a.opensAt())?"Sắp mở":!now.isBefore(a.closesAt())?"Đã kết thúc":"Đang mở";
 }
 public static List<Long> assignmentBins(List<Assignment> rows,Instant now){
  if(now==null)return List.of(rows.stream().filter(a->"DRAFT".equals(a.status())).count(),rows.stream().filter(a->"PUBLISHED".equals(a.status())).count());
  return List.of("Bản nháp","Sắp mở","Đang mở","Đã kết thúc").stream().map(s->rows.stream().filter(a->state(a,now).equals(s)).count()).toList();
 }
 public static List<Assignment> deadlines(List<Assignment> rows,Instant now){
  List<Assignment> published=rows.stream().filter(a->"PUBLISHED".equals(a.status())&&a.closesAt()!=null).toList();
  List<Assignment> upcoming=now==null?List.of():published.stream().filter(a->a.closesAt().isAfter(now)).sorted(Comparator.comparing(Assignment::closesAt)).toList();
  return (upcoming.isEmpty()?published.stream().sorted(Comparator.comparing(Assignment::closesAt).reversed()):upcoming.stream()).limit(5).toList();
 }
}
