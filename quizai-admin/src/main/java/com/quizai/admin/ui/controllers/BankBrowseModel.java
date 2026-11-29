package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.Question;
import java.util.*;

/** Session snapshot of owner-scoped REST results, across every bank. Null is an explicit category. */
public record BankBrowseModel(List<Question> all) {
    public BankBrowseModel { all=List.copyOf(all); }
    public long subjectCount(UUID subject) { return all.stream().filter(q->Objects.equals(subject,q.subjectId())).count(); }
    public List<Question> questions(UUID subject,UUID topic,String difficulty,String search) {
        String query=search.strip().toLowerCase(Locale.ROOT);
        return all.stream().filter(q->Objects.equals(subject,q.subjectId())&&Objects.equals(topic,q.topicId()))
            .filter(q->difficulty.isEmpty()||difficulty.equals(q.difficulty()))
            .filter(q->q.stem().toLowerCase(Locale.ROOT).contains(query)).toList();
    }
    public static String difficulty(String value) { return switch(value){case "EASY"->"Dễ";case "HARD"->"Khó";default->"Trung bình";}; }
}
