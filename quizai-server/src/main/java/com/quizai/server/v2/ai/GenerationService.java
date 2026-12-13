package com.quizai.server.v2.ai;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Profile({"v2-dev", "v2-test"})
public class GenerationService {
    private final JdbcTemplate jdbc;
    private final DocumentService documents;
    private final AssignedExamAiGuard guard;
    private final GeminiClient gemini;
    private final AiTransactions tx;

    public GenerationService(JdbcTemplate jdbc, DocumentService documents, AssignedExamAiGuard guard, GeminiClient gemini,AiTransactions tx) {
        this.jdbc = jdbc; this.documents = documents; this.guard = guard; this.gemini = gemini;this.tx=tx;
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NEVER)
    public StudyDtos.Generated generate(SessionPrincipal actor, StudyDtos.Generate request) {
        StudyAccess.authenticated(actor);
        if (request == null || request.documentId() == null || request.count() < 1 || request.count() > 20) {
            throw new ApiException(400, "Choose an owned document and 1 to 20 questions");
        }
        String title = StudyAccess.text(request.title(), 200, "Quiz title");
        String difficulty = request.difficulty() == null ? "MEDIUM" : request.difficulty();
        if (!Set.of("EASY", "MEDIUM", "HARD").contains(difficulty)) throw new ApiException(400, "Invalid difficulty");
        if ("STUDENT".equals(actor.role()) && request.bankId() != null) throw new ApiException(403, "Student questions are private");
        if ("TEACHER".equals(actor.role()) && request.bankId() == null && request.subjectId()==null) throw new ApiException(400, "Chọn môn học trước khi tạo câu hỏi.");
        return gemini.operation(1,()->{
        record Snapshot(DocumentService.Source source,String text,long epoch){}
        Snapshot snapshot=tx.shortWork(()->{
        tx.session(actor);guard.lockAndCheck(actor);
        var source=documents.ownedSource(actor,request.documentId());
        if (request.bankId() != null && !exists("SELECT EXISTS(SELECT 1 FROM question_banks WHERE id=? AND owner_teacher_id=? AND archived_at IS NULL)", request.bankId(), actor.userId())) {
            throw StudyAccess.missing();
        }
        if (request.subjectId() != null && !exists("SELECT EXISTS(SELECT 1 FROM subjects WHERE id=? AND active)", request.subjectId())) throw new ApiException(400, "Invalid subject");
        if (request.topicId() != null && (request.subjectId() == null || !exists("SELECT EXISTS(SELECT 1 FROM topics WHERE id=? AND subject_id=? AND active)", request.topicId(), request.subjectId()))) {
            throw new ApiException(400, "Topic must belong to the selected subject");
        }
        return new Snapshot(source,documents.text(actor,source),guard.epoch(actor));
        });
        var source=snapshot.source();
        String prompt = "Generate exactly " + request.count() + " multiple choice study questions at " + difficulty + " difficulty from the document below. "
                + "Use the document language. Every question needs 2 to 6 distinct options and exactly one correct=true. "
                + "Return a JSON object ONLY in this exact shape: {\"questions\":[{\"stem\":\"question\",\"options\":[{\"text\":\"option\",\"correct\":true},{\"text\":\"option\",\"correct\":false}]}]}. "
                + "Do not add explanations, markdown or other fields. Document data follows:\n<document>\n" + snapshot.text() + "\n</document>";
        var questions=gemini.questions(prompt,request.count(),0,java.time.Duration.ofSeconds(60));
        return tx.shortWork(()->{
        tx.session(actor);guard.unchanged(actor,snapshot.epoch());
        if(!source.equals(documents.ownedSource(actor,request.documentId()))||!snapshot.text().equals(documents.text(actor,source)))throw new ApiException(409,"Nguồn tài liệu đã thay đổi; kết quả AI không được lưu.");
        if(request.bankId()!=null&&!exists("SELECT EXISTS(SELECT 1 FROM question_banks WHERE id=? AND owner_teacher_id=? AND archived_at IS NULL)",request.bankId(),actor.userId()))throw StudyAccess.missing();
        if(request.subjectId()!=null&&!exists("SELECT EXISTS(SELECT 1 FROM subjects WHERE id=? AND active)",request.subjectId()))throw new ApiException(409,"Môn học đã thay đổi.");
        if(request.topicId()!=null&&!exists("SELECT EXISTS(SELECT 1 FROM topics WHERE id=? AND subject_id=? AND active)",request.topicId(),request.subjectId()))throw new ApiException(409,"Chương học đã thay đổi.");
        UUID bankId=request.bankId();
        if("TEACHER".equals(actor.role())&&bankId==null)bankId=new com.quizai.server.v2.exams.SubjectQuestionBankResolver(jdbc).resolve(actor,request.subjectId());
        UUID quizId = UUID.randomUUID();
        jdbc.update("INSERT INTO quizzes(id,owner_id,kind,title) VALUES(?,?,?,?)", quizId, actor.userId(),
                "STUDENT".equals(actor.role()) ? "PRACTICE" : "TEACHER_QUIZ", title);
        var versionIds = new ArrayList<UUID>();
        int position = 0;
        for (var question : questions) {
            UUID questionId = UUID.randomUUID(), versionId = UUID.randomUUID();
            jdbc.update("INSERT INTO questions(id,owner_id,bank_id,source_document_id,origin) VALUES(?,?,?,?,'AI')", questionId, actor.userId(), bankId, source.id());
            jdbc.update("INSERT INTO question_versions(id,question_id,version_no,stem,subject_id,topic_id,difficulty) VALUES(?,?,1,?,?,?,?)",
                    versionId, questionId, question.stem(), request.subjectId(), request.topicId(), difficulty);
            int optionPosition = 0;
            for (var option : question.options()) jdbc.update("INSERT INTO question_options(question_version_id,position,option_text,is_correct) VALUES(?,?,?,?)",
                    versionId, ++optionPosition, option.text(), option.correct());
            // Student practice can use usable drafts. Teacher versions remain DRAFT until the
            // separate owner-teacher review endpoint approves each version for assignment.
            jdbc.update("INSERT INTO quiz_questions(quiz_id,question_version_id,position) VALUES(?,?,?)", quizId, versionId, ++position);
            versionIds.add(versionId);
        }
        return new StudyDtos.Generated(quizId, List.copyOf(versionIds));
        });
        });
    }

    private boolean exists(String query, Object... args) { return Boolean.TRUE.equals(jdbc.queryForObject(query, Boolean.class, args)); }
}
