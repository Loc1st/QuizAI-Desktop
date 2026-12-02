package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Presentation aggregates only. The backend remains authoritative for eligible/best exam scores. */
public final class TeacherAnalyticsModel {
    private TeacherAnalyticsModel() {}
    public record Results(int recipients,int graded,BigDecimal average,BigDecimal highest,List<Long> bins) {}
    public record Learning(int members,int participating,long sessions,long questions,long correct,BigDecimal weightedAccuracy) {
        public long remainder(){return questions-correct;}
    }
    public static Results results(List<StudentResult> rows) {
        List<BigDecimal> scores=rows.stream().map(StudentResult::bestScore).filter(Objects::nonNull).toList();
        long[] bins=new long[4];BigDecimal sum=BigDecimal.ZERO,highest=null;
        for(BigDecimal score:scores){
            validateRatio(score);sum=sum.add(score);highest=highest==null?score:highest.max(score);
            int bin=score.compareTo(new BigDecimal(".5"))<0?0:score.compareTo(new BigDecimal(".7"))<0?1:score.compareTo(new BigDecimal(".9"))<0?2:3;
            bins[bin]++;
        }
        return new Results(rows.size(),scores.size(),scores.isEmpty()?null:sum.divide(BigDecimal.valueOf(scores.size()),8,RoundingMode.HALF_UP),
                highest,List.of(bins[0],bins[1],bins[2],bins[3]));
    }
    public static Learning learning(List<StudentStudySummary> rows) {
        long sessions=0,questions=0,correct=0;int participating=0;
        for(StudentStudySummary row:rows){
            if(row.completedSessions()<0||row.totalQuestions()<0||row.correctAnswers()<0||row.correctAnswers()>row.totalQuestions())
                throw new IllegalArgumentException("Aggregate outside contract");
            if(row.accuracy()!=null)validateRatio(row.accuracy());
            sessions=Math.addExact(sessions,row.completedSessions());questions=Math.addExact(questions,row.totalQuestions());
            correct=Math.addExact(correct,row.correctAnswers());if(row.completedSessions()>0)participating++;
        }
        return new Learning(rows.size(),participating,sessions,questions,correct,questions==0?null:
                BigDecimal.valueOf(correct).divide(BigDecimal.valueOf(questions),8,RoundingMode.HALF_UP));
    }
    public static BigDecimal score10(BigDecimal normalized) {
        if(normalized==null)return null;validateRatio(normalized);return normalized.multiply(BigDecimal.TEN);
    }
    public static String score(BigDecimal normalized){return normalized==null?"Chưa có điểm":number(score10(normalized),5)+" / 10";}
    public static String percent(BigDecimal fraction){return fraction==null?"Chưa có dữ liệu":number(fraction.multiply(BigDecimal.valueOf(100)),1)+"%";}
    public static String number(BigDecimal value,int scale){return value.setScale(scale,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
    public static String attemptStatus(String status){return switch(status){
        case "IN_PROGRESS"->"Đang làm";case "SUBMITTED"->"Đã nộp";case "TIMED_OUT"->"Đã hết giờ";default->"Trạng thái chưa hỗ trợ";
    };}
    public static String resultStatus(StudentResult row){
        return row.bestScore()!=null?"Đã có điểm":row.attempts().stream().anyMatch(a->"IN_PROGRESS".equals(a.status()))?"Đang làm":"Chưa có điểm";
    }
    public static boolean terminalScore(ResultAttempt row){return row.normalizedScore()!=null&&("SUBMITTED".equals(row.status())||"TIMED_OUT".equals(row.status()));}
    private static void validateRatio(BigDecimal value){if(value.signum()<0||value.compareTo(BigDecimal.ONE)>0)throw new IllegalArgumentException("Ratio outside 0–1");}
}
