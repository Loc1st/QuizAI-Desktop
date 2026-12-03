package com.quizai.client.ui.controllers;
import com.quizai.common.api.StudyModels.*;
import java.math.*;
import java.time.*;
import java.util.*;

public final class StudentStudyModel {
    private StudentStudyModel(){}
    public record Summary(long completed,long inProgress,long questions,long correct,BigDecimal accuracy){}
    public record Day(LocalDate date,long count){}
    public record Review(long wrong,long skipped){}
    public static boolean valid(Practice p) {
        return "COMPLETED".equals(p.status())&&p.totalQuestions()!=null&&p.correctCount()!=null&&p.totalQuestions()>=0&&p.correctCount()>=0&&p.correctCount()<=p.totalQuestions();
    }

    public static Summary summary(List<Practice> history) {
        long total=0,correct=0;
        for(Practice p:history)if(valid(p)) {
            total+=p.totalQuestions();
            correct+=p.correctCount();
        }
        return new Summary(history.stream().filter(p->"COMPLETED".equals(p.status())).count(),history.stream().filter(p->"IN_PROGRESS".equals(p.status())).count(),total,correct,total==0?null:BigDecimal.valueOf(correct).divide(BigDecimal.valueOf(total),8,RoundingMode.HALF_UP));
    }

    public static List<Day> days(List<Practice> history,LocalDate today,ZoneId zone) {
        List<Day> out=new ArrayList<>();
        for(int n=6;n>=0;n--) {
            LocalDate d=today.minusDays(n);
            out.add(new Day(d,history.stream().filter(p->"COMPLETED".equals(p.status())&&p.finishedAt()!=null&&p.finishedAt().atZone(zone).toLocalDate().equals(d)).count()));
        }
        return List.copyOf(out);
    }

    public static String percent(BigDecimal n) {
        return n==null?"Chưa có dữ liệu":n.multiply(BigDecimal.valueOf(100)).setScale(1,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()+"%";
    }

    public static BigDecimal ratio(Practice p) {
        return !valid(p)||p.totalQuestions()==0?null:BigDecimal.valueOf(p.correctCount()).divide(BigDecimal.valueOf(p.totalQuestions()),8,RoundingMode.HALF_UP);
    }

    public static String score(Practice p) {
        return !valid(p)?"Chưa có điểm":p.correctCount()+" / "+p.totalQuestions()+" câu đúng";
    }

    public static String state(String status) {
        return switch(status) {
            case "IN_PROGRESS"->"Đang luyện tập";
            case "COMPLETED"->"Hoàn thành";
            case "READY"->"Sẵn sàng luyện tập";
            case "DRAFT"->"Bản nháp";
            default->"Trạng thái chưa hỗ trợ";
        };
    }

    public static long answered(Practice p) {
        return p.questions().stream().filter(q->q.selectedOptionId()!=null).count();
    }

    public static Review review(Practice p) {
        if(!valid(p)||p.questions().size()!=p.totalQuestions()||p.questions().stream().flatMap(q->q.options().stream()).anyMatch(o->o.correct()==null))return null;
        long skipped=p.questions().stream().filter(q->q.selectedOptionId()==null).count();
        long wrong=p.questions().stream().filter(q->q.selectedOptionId()!=null&&q.options().stream().anyMatch(o->o.id().equals(q.selectedOptionId())&&Boolean.FALSE.equals(o.correct()))).count();
        return new Review(wrong,skipped);
    }

    public static boolean sameSnapshot(Practice a,Practice b) {
        if(!a.id().equals(b.id())||!a.quizId().equals(b.quizId())||a.questions().size()!=b.questions().size())return false;
        for(int i=0;i<a.questions().size();i++) {
            PracticeQuestion x=a.questions().get(i),y=b.questions().get(i);
            if(!x.id().equals(y.id())||!x.stem().equals(y.stem())||!x.options().stream().map(o->o.id().toString()+o.text()).toList().equals(y.options().stream().map(o->o.id().toString()+o.text()).toList()))return false;
        }
        return true;
    }
}
