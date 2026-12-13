package com.quizai.server.v2.foundation;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.v2.exams.*;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.context.transaction.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.quizai.server.v2.exams.ExamDtos.*;

/** Real V6 constraints/triggers/services, dedicated TEST only. Fixtures roll back; no provider calls. */
@SpringJUnitWebConfig(V2SubjectBankIntegrationTest.Config.class)
@ActiveProfiles("v2-test") @Transactional
class V2SubjectBankIntegrationTest {
    @Configuration @Import({V2AccountIntegrationTest.Config.class,ExamStore.class,TeacherExamService.class,StudentExamService.class,ExamController.class}) static class Config{}
    @Autowired JdbcTemplate jdbc;
    @Autowired TeacherExamService service;
    @Autowired WebApplicationContext context;
    SessionPrincipal teacher,other;
    UUID subject,topic;
    Map<String,String> baseline;
    @BeforeTransaction void capture(){baseline=snapshot();}
    @AfterTransaction void preserved(){assertEquals(baseline,snapshot(),"All existing TEST counts, UUIDs and content fingerprints must survive rollback");}
    Map<String,String> snapshot(){Map<String,String> result=new TreeMap<>();for(String table:jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname='public' AND tablename<>'flyway_schema_history' ORDER BY tablename",String.class)){if(!table.matches("[a-z_]+"))throw new IllegalStateException("Unexpected table identifier");result.put(table,jdbc.queryForObject("SELECT count(*)::text || ':' || coalesce(md5(string_agg(md5(to_jsonb(t)::text),'' ORDER BY id)),'empty') FROM public."+table+" t",String.class));}return result;}
    @BeforeEach void fixtures(){teacher=teacher();other=teacher();subject=subject();topic=UUID.randomUUID();jdbc.update("INSERT INTO topics(id,subject_id,code,name) VALUES(?,?,?,?)",topic,subject,"TASK014_"+topic,"Fixture chapter");}
    SessionPrincipal teacher(){UUID id=UUID.randomUUID();jdbc.update("INSERT INTO users(id,email_normalized,password_hash,display_name,role) VALUES(?,?,?,'TASK014 fixture','TEACHER')",id,"task014-"+id+"@fixture.invalid","$2a$10$fixture-not-for-login-not-a-secret");return new SessionPrincipal(id,"fixture@example.invalid","TEACHER",UUID.randomUUID(),Instant.MAX);}
    UUID subject(){UUID id=UUID.randomUUID();jdbc.update("INSERT INTO subjects(id,code,name) VALUES(?,?,'TASK014 shared subject')",id,"TASK014_"+id);return id;}
    QuestionRequest request(UUID bank,UUID subject,UUID topic){return new QuestionRequest(bank,"Fixture question",subject,topic,"MEDIUM",List.of(new OptionInput("First",true),new OptionInput("Second",false)));}
    String token(SessionPrincipal actor){String token=new com.quizai.server.auth.SessionTokens().issue();jdbc.update("INSERT INTO auth_sessions(user_id,token_hash,expires_at) VALUES(?,?,clock_timestamp()+interval '1 hour')",actor.userId(),new com.quizai.server.auth.SessionTokens().hash(token));return token;}
    @Test void realAuthenticatedMvcAcceptsOmittedBankAndRejectsCrossTeacherAndStudentAccess()throws Exception{
        var mvc=webAppContextSetup(context).apply(springSecurity()).build();String token=token(teacher);
        var json=tools.jackson.databind.json.JsonMapper.builder().build();
        Map<String,Object> body=new LinkedHashMap<>();body.put("stem","REST fixture question");body.put("subjectId",subject);body.put("topicId",topic);body.put("difficulty","MEDIUM");body.put("options",List.of(Map.of("text","One","correct",true),Map.of("text","Two","correct",false)));
        String response=mvc.perform(post("/api/v2/teacher/questions").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID question=UUID.fromString(json.readTree(response).path("questionId").asText());
        assertEquals(teacher.userId(),jdbc.queryForObject("SELECT owner_id FROM questions WHERE id=?",UUID.class,question));
        Bank foreign=service.createBank(other,new BankRequest("java"));body.put("bankId",foreign.id());
        mvc.perform(post("/api/v2/teacher/questions").header("Authorization","Bearer "+token).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isNotFound());
        UUID student=UUID.randomUUID();jdbc.update("INSERT INTO users(id,email_normalized,password_hash,role) VALUES(?,?,?,'STUDENT')",student,"task014-"+student+"@fixture.invalid","$2a$10$fixture-not-for-login-not-a-secret");
        String studentToken=token(new SessionPrincipal(student,"fixture@example.invalid","STUDENT",UUID.randomUUID(),Instant.MAX));
        mvc.perform(get("/api/v2/teacher/questions").header("Authorization","Bearer "+studentToken)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/teacher/questions")).andExpect(status().isUnauthorized());
        assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM questions WHERE owner_id=?",Integer.class,teacher.userId()));
    }
    @Test void resolvesByTeacherAndSubjectPreservingLegacyBanksVersionsAndQuizzes(){
        Bank java=service.createBank(teacher,new BankRequest("java")),old=service.createBank(teacher,new BankRequest("bài đầu tiên"));
        Question legacy=service.createQuestion(teacher,request(java.id(),subject,topic));legacy=service.approve(teacher,legacy.questionId(),legacy.versionId());
        Quiz quiz=service.createQuiz(teacher,new QuizRequest("Before",List.of(legacy.versionId())));
        Question first=service.createQuestion(teacher,request(null,subject,topic)),second=service.createQuestion(teacher,request(null,subject,topic));
        assertEquals(first.bankId(),second.bankId());assertNotEquals(java.id(),first.bankId());assertNotEquals(old.id(),first.bankId());
        assertEquals(SubjectQuestionBankResolver.name(subject),jdbc.queryForObject("SELECT name FROM question_banks WHERE id=?",String.class,first.bankId()));
        Question foreign=service.createQuestion(other,request(null,subject,topic));assertNotEquals(first.bankId(),foreign.bankId());
        UUID another=subject();Question different=service.createQuestion(teacher,request(null,another,null));assertNotEquals(first.bankId(),different.bankId());
        Question version=service.newVersion(teacher,legacy.questionId(),request(null,another,null));assertEquals(java.id(),version.bankId());
        assertEquals(List.of(legacy.versionId()),service.getQuiz(teacher,quiz.id()).questionVersionIds());
        assertEquals("APPROVED",service.versions(teacher,legacy.questionId()).stream().filter(q->q.versionId().equals(quiz.questionVersionIds().getFirst())).findFirst().orElseThrow().approvalStatus());
        assertEquals("java",jdbc.queryForObject("SELECT name FROM question_banks WHERE id=?",String.class,java.id()));assertEquals("bài đầu tiên",jdbc.queryForObject("SELECT name FROM question_banks WHERE id=?",String.class,old.id()));
        assertTrue(service.questions(teacher,null).stream().anyMatch(q->q.questionId().equals(version.questionId())));
    }
    @Test void rejectsForeignArchivedDuplicateInactiveAndMissingMappingsWithoutRepair(){
        Bank foreign=service.createBank(other,new BankRequest("java"));assertEquals(404,assertThrows(ApiException.class,()->service.createQuestion(teacher,request(foreign.id(),subject,topic))).status());
        assertEquals(400,assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,null,null))).status());
        assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,UUID.randomUUID(),null)));
        UUID inactive=subject();jdbc.update("UPDATE subjects SET active=false WHERE id=?",inactive);assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,inactive,null)));
        UUID archived=UUID.randomUUID();jdbc.update("INSERT INTO question_banks(id,owner_teacher_id,name,archived_at) VALUES(?,?,?,clock_timestamp())",archived,teacher.userId(),SubjectQuestionBankResolver.name(subject));
        assertEquals(409,assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,subject,topic))).status());
        UUID duplicate=UUID.randomUUID();jdbc.update("INSERT INTO question_banks(id,owner_teacher_id,name) VALUES(?,?,?)",duplicate,teacher.userId(),SubjectQuestionBankResolver.name(subject));
        assertEquals(409,assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,subject,topic))).status());
        assertEquals(0,jdbc.queryForObject("SELECT count(*) FROM questions WHERE owner_id=?",Integer.class,teacher.userId()));
        UUID collisionSubject=subject();jdbc.update("INSERT INTO question_banks(owner_teacher_id,name) VALUES(?,?)",teacher.userId(),SubjectQuestionBankResolver.name(collisionSubject));
        assertEquals(409,assertThrows(ApiException.class,()->service.createQuestion(teacher,request(null,collisionSubject,null))).status());
    }
}
