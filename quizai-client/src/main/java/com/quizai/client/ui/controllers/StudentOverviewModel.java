package com.quizai.client.ui.controllers;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.StudyModels.*;
import java.time.*;
import java.util.*;
public final class StudentOverviewModel {
    private StudentOverviewModel(){}
    private static int priority(StudentAssignment a){return a.activeAttemptId()!=null?0:a.canStart()?1:2;}
    public static List<StudentAssignment> attention(List<StudentAssignment> data,Instant now){
        Map<UUID,StudentAssignment> unique=new LinkedHashMap<>();data.forEach(a->unique.put(a.id(),a));
        return unique.values().stream().filter(a->a.activeAttemptId()!=null||a.canStart()||(a.opensAt()!=null&&now.isBefore(a.opensAt())))
            .sorted(Comparator.comparingInt(StudentOverviewModel::priority).thenComparing(a->priority(a)==2?a.opensAt():a.closesAt(),Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(StudentAssignment::title))
            .limit(5).toList();
    }
    public static List<Practice> continuation(List<Practice> history){return history.stream().filter(p->"IN_PROGRESS".equals(p.status())).sorted(Comparator.comparing(Practice::startedAt,Comparator.nullsLast(Comparator.reverseOrder()))).limit(3).toList();}
    public static List<Document> documents(List<Document> documents){return documents.stream().sorted(Comparator.comparing(Document::createdAt,Comparator.nullsLast(Comparator.reverseOrder()))).limit(3).toList();}
    public static String quizTitle(UUID id,List<PrivateQuiz> list){return list.stream().filter(q->q.id().equals(id)).map(PrivateQuiz::title).findFirst().orElse("Bộ đề trong lịch sử luyện tập");}
    public static String className(UUID id,List<ClassView> list){return list.stream().filter(c->c.id().equals(id)).map(ClassView::name).findFirst().orElse("Lớp của bài giao");}
}
