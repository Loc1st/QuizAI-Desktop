package com.quizai.server.v2.exams;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.*;

/** V6 storage convention. Called only while saving new teacher questions, inside their transaction. */
public final class SubjectQuestionBankResolver {
    private static final String PREFIX="QUIZAI_SUBJECT_BANK:";
    private final JdbcTemplate jdbc;
    public SubjectQuestionBankResolver(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public static String name(UUID subject){return PREFIX+Objects.requireNonNull(subject);}
    public static boolean reserved(String value){return value!=null&&value.strip().toUpperCase(Locale.ROOT).startsWith(PREFIX);}
    public UUID resolve(SessionPrincipal actor,UUID subject){
        ExamStore.role(actor,"TEACHER");
        if(subject==null)throw new ApiException(400,"SUBJECT_REQUIRED","Chọn môn học trước khi lưu câu hỏi.");
        if(!TransactionSynchronizationManager.isActualTransactionActive()||TransactionSynchronizationManager.isCurrentTransactionReadOnly())
            throw new IllegalStateException("Subject bank resolution requires a writable business transaction");
        // Same transaction lock/order as V5 and ExamStore; held only through the short DB write.
        jdbc.query("SELECT pg_advisory_xact_lock(81722024001)",rs->{while(rs.next()){}return null;});
        if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM subjects WHERE id=? AND active)",Boolean.class,subject)))
            throw new ApiException(400,"SUBJECT_INACTIVE","Môn học không tồn tại hoặc đã ngừng sử dụng.");
        String name=name(subject);
        // Include archived and noncanonical collisions so none can be silently replaced/adopted.
        var rows=jdbc.queryForList("SELECT id,name,archived_at FROM question_banks WHERE owner_teacher_id=? AND lower(btrim(name))=lower(?) ORDER BY id",actor.userId(),name);
        if(rows.size()>1||rows.size()==1&&(rows.getFirst().get("archived_at")!=null||!name.equals(rows.getFirst().get("name"))))
            throw new ApiException(409,"SUBJECT_BANK_MAPPING_CONFLICT","Nơi lưu câu hỏi của môn học bị trùng hoặc đã lưu trữ. Dữ liệu cũ được giữ nguyên; liên hệ người quản lý dự án.");
        if(rows.size()==1){
            UUID id=(UUID)rows.getFirst().get("id");
            if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM audit_events WHERE actor_id=? AND resource_id=? AND resource_type='QUESTION_BANK' AND event_type='SUBJECT_BANK_CREATED' AND outcome='SUCCESS')",Boolean.class,actor.userId(),id)))
                throw new ApiException(409,"SUBJECT_BANK_MAPPING_CONFLICT","Tên nơi lưu trùng với dữ liệu có sẵn nhưng chưa có xác nhận tạo bởi hệ thống. Dữ liệu cũ được giữ nguyên.");
            return id;
        }
        UUID id=UUID.randomUUID();
        jdbc.update("INSERT INTO question_banks(id,owner_teacher_id,name) VALUES (?,?,?)",id,actor.userId(),name);
        jdbc.update("INSERT INTO audit_events(actor_id,event_type,resource_type,resource_id,outcome) VALUES (?,?,?,?,'SUCCESS')",actor.userId(),"SUBJECT_BANK_CREATED","QUESTION_BANK",id);
        return id;
    }
}
