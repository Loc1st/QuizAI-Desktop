package com.quizai.server.v2.foundation;
import com.quizai.server.v2.exams.*;
import com.quizai.server.security.SessionPrincipal;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.transaction.*;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.quizai.server.v2.exams.ExamDtos.*;

/** Real V6 TEST only, fixtures rolled back; no Gemini calls. */
@SpringJUnitWebConfig(V2SubjectBankIntegrationTest.Config.class) @ActiveProfiles("v2-test") @Transactional
class V2AssignmentPublicationIntegrationTest {
    @Autowired JdbcTemplate jdbc;@Autowired TeacherExamService teacher;@Autowired StudentExamService student;
    @Autowired WebApplicationContext context;
    final Map<UUID,String> tokens=new HashMap<>();
    Map<String,String> before;
    @BeforeTransaction void capture(){before=snapshot();}
    @AfterTransaction void verifyPreservation(){assertEquals(before,snapshot(),"TEST rollback must preserve existing counts, UUIDs and content fingerprints");}
    Map<String,String> snapshot(){Map<String,String> values=new TreeMap<>();for(String table:jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname='public' AND tablename<>'flyway_schema_history'",String.class)){if(!table.matches("[a-z_]+"))throw new IllegalStateException("Unexpected table identifier");values.put(table,jdbc.queryForObject("SELECT count(*)::text || ':' || coalesce(md5(string_agg(md5(to_jsonb(t)::text),'' ORDER BY id)),'empty') FROM public."+table+" t",String.class));}return values;}
    SessionPrincipal user(String role){UUID id=UUID.randomUUID(),session=UUID.randomUUID();String token=new com.quizai.server.auth.SessionTokens().issue();tokens.put(id,token);jdbc.update("INSERT INTO users(id,email_normalized,password_hash,role) VALUES(?,?,?,?)",id,id+"@task015.invalid","$2a$10$fixture-not-for-login-not-a-secret",role);jdbc.update("INSERT INTO auth_sessions(id,user_id,token_hash,expires_at) VALUES(?,?,?,clock_timestamp()+interval '1 hour')",session,id,new com.quizai.server.auth.SessionTokens().hash(token));return new SessionPrincipal(id,"fixture@task015.invalid",role,session,Instant.now().plusSeconds(3600));}
    @Test void submitBeforeCloseShowsOnlyGradedTotalWhileAnotherStudentIsStillTakingExam()throws Exception{
        var t=user("TEACHER");var first=user("STUDENT");var second=user("STUDENT");UUID group=UUID.randomUUID(),subject=UUID.randomUUID();
        jdbc.update("INSERT INTO classes(id,teacher_id,name) VALUES(?,?,'TASK015 fixture')",group,t.userId());
        for(var p:List.of(first,second))jdbc.update("INSERT INTO class_members(class_id,student_id) VALUES(?,?)",group,p.userId());
        jdbc.update("INSERT INTO subjects(id,code,name) VALUES(?,?,'TASK015 fixture')",subject,"TASK015_"+subject);
        var question=teacher.createQuestion(t,new QuestionRequest(null,"Fixture",subject,null,"MEDIUM",List.of(new OptionInput("Correct",true),new OptionInput("Other",false))));
        teacher.approve(t,question.questionId(),question.versionId());var quiz=teacher.createQuiz(t,new QuizRequest("Fixture",List.of(question.versionId())));
        var request=new AssignmentRequest(group,quiz.id(),"TASK015 fixture",null,null,20,2,null,null,"AFTER_ASSIGNMENT_CLOSE",null,true,60,"OPEN","CLOSE");
        var json=tools.jackson.databind.json.JsonMapper.builder().build();var mvc=webAppContextSetup(context).apply(springSecurity()).build();String response=mvc.perform(post("/api/v2/teacher/assignments").header("Authorization","Bearer "+tokens.get(t.userId())).contentType("application/json").content(json.writeValueAsString(request))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();UUID assignmentId=UUID.fromString(json.readTree(response).path("id").asText());var assignment=teacher.assignments(t).stream().filter(a->a.id().equals(assignmentId)).findFirst().orElseThrow();
        assertEquals(assignment.opensAt(),assignment.scoreReleaseAt());assertEquals(assignment.closesAt(),assignment.answerReleaseAt());assertEquals(3600,java.time.Duration.between(assignment.opensAt(),assignment.closesAt()).toSeconds());
        teacher.publish(t,assignment.id());var other=student.start(second,assignment.id(),new StartRequest(UUID.randomUUID()));var attempt=student.start(first,assignment.id(),new StartRequest(UUID.randomUUID()));
        var q=attempt.questions().getFirst();student.save(first,attempt.id(),q.id(),new AnswerRequest(q.options().getFirst().key(),1L));UUID submit=UUID.randomUUID();var result=student.submit(first,attempt.id(),new SubmitRequest(submit));
        assertTrue(result.scoreAvailable());assertEquals(0,java.math.BigDecimal.ONE.compareTo(result.normalizedScore()));assertFalse(result.answerAvailable());assertNull(result.questions().getFirst().correctOptionKey());assertEquals(result.id(),student.submit(first,attempt.id(),new SubmitRequest(submit)).id());assertEquals("IN_PROGRESS",student.get(second,other.id()).status());
        assertThrows(com.quizai.server.web.ApiException.class,()->teacher.releases(t,assignment.id(),new ReleasesRequest(assignment.scoreReleaseAt(),assignment.answerReleaseAt(),"AFTER_ASSIGNMENT_CLOSE",false,true)));
        var shortWindow=teacher.createAssignment(t,new AssignmentRequest(group,quiz.id(),"Short window",null,null,20,1,null,null,"AFTER_ASSIGNMENT_CLOSE",null,true,1,"OPEN","CLOSE"));teacher.publish(t,shortWindow.id());var lateStart=student.start(first,shortWindow.id(),new StartRequest(UUID.randomUUID()));assertEquals(shortWindow.closesAt(),lateStart.deadlineAt());
    }
}
