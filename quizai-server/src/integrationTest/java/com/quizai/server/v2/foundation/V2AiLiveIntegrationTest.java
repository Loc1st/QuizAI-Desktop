package com.quizai.server.v2.foundation;

import com.quizai.server.v2.ai.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.context.WebApplicationContext;
import java.nio.file.*;
import java.io.ByteArrayOutputStream;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

/** Opt-in real Google + real TEST, production MVC/security/services; synthetic TEST
 * fixtures retained, existing rows fingerprinted in DB. No DEV, schema, deletes or scheduler. */
@EnabledIfEnvironmentVariable(named="QUIZAI_TASK013_REAL_AI",matches="true")
@SpringJUnitWebConfig(V2AiLiveIntegrationTest.Config.class)
@ActiveProfiles("v2-test")
class V2AiLiveIntegrationTest {
    static final String RUN=UUID.randomUUID().toString();
    static final Path EVIDENCE=Path.of("../.gradle/task013-live/business-"+RUN).toAbsolutePath().normalize();
    @Configuration
    @Import({V2AccountIntegrationTest.Config.class,AiController.class,TeacherAuthoringController.class,
            DocumentController.class,PracticeController.class})
    static class Config {
        @Bean GeminiClient gemini(Environment env){return new GeminiClient(env);}
        @Bean AssignedExamAiGuard guard(JdbcTemplate jdbc){return new AssignedExamAiGuard(jdbc);}
        @Bean AiTransactions aiTransactions(PlatformTransactionManager manager,JdbcTemplate jdbc){return new AiTransactions(manager,jdbc);}
        @Bean DocumentExtractor extractor(){return new DocumentExtractor();}
        @Bean PrivateDocumentStore privateStore(){return new PrivateDocumentStore(new MockEnvironment().withProperty("QUIZAI_V2_DOCUMENT_DIR",EVIDENCE.resolve("synthetic-private-documents").toString()));}
        @Bean DocumentService documents(JdbcTemplate jdbc,DocumentExtractor extractor,PrivateDocumentStore store){return new DocumentService(jdbc,extractor,store);}
        @Bean PracticeService practice(JdbcTemplate jdbc){return new PracticeService(jdbc);}
        @Bean GenerationService generation(JdbcTemplate jdbc,DocumentService docs,AssignedExamAiGuard guard,GeminiClient gemini,AiTransactions tx){return new GenerationService(jdbc,docs,guard,gemini,tx);}
        @Bean TutorService tutor(JdbcTemplate jdbc,DocumentService docs,PracticeService practice,AssignedExamAiGuard guard,GeminiClient gemini,AiTransactions tx){return new TutorService(jdbc,docs,practice,guard,gemini,tx);}
        @Bean TeacherAuthoringService teacher(JdbcTemplate jdbc,DocumentService docs,GeminiClient gemini,Environment env,AiTransactions tx,AssignedExamAiGuard guard){return new TeacherAuthoringService(jdbc,docs,gemini,env,tx,guard);}
    }
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext context;
    private MockMvc mvc;
    private final tools.jackson.databind.json.JsonMapper json=tools.jackson.databind.json.JsonMapper.builder().build();
    private final Map<String,Object> evidence=new LinkedHashMap<>();
    private final Map<String,List<UUID>> existingIds=new LinkedHashMap<>();
    private final Map<String,String> existingContents=new LinkedHashMap<>();

    @BeforeEach void baseline() throws Exception {
        Files.createDirectories(EVIDENCE);
        for(String table:jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname='public' AND tablename<>'flyway_schema_history' ORDER BY tablename",String.class)) {
            assertTrue(table.matches("[a-z_]+"));
            existingIds.put(table,jdbc.query("SELECT id FROM "+table,(r,n)->r.getObject(1,UUID.class)));
            existingContents.put(table,fingerprint(table));
        }
        assertEquals(24,existingIds.size());
        mvc=webAppContextSetup(context).apply(springSecurity()).build();
        evidence.put("Database","quizai_v2_test");evidence.put("Provider","REAL_GOOGLE");
        evidence.put("FixtureRun",RUN);evidence.put("Fixtures","SYNTHETIC_TEST_ONLY_RETAINED");
        evidence.put("Stage","INITIALIZED");evidence.put("RealDesktopBusinessClicks","NOT_RUN");
    }
    private String fingerprint(String table) {
        var ids=existingIds.get(table);
        if(ids.isEmpty())return "EMPTY_BASELINE";
        // Only aggregate digests leave PostgreSQL; no contact/password/token row is read/logged.
        String placeholders=String.join(",",Collections.nCopies(ids.size(),"?"));
        return jdbc.queryForObject("SELECT count(*)::text||':'||md5(coalesce(string_agg(md5(to_jsonb(t)::text),'' ORDER BY id),'')) FROM "+table+" t WHERE id IN ("+placeholders+")",String.class,ids.toArray());
    }
    @AfterEach void preserveExistingData() throws Exception {
        boolean same=true;
        for(String table:existingIds.keySet())same &= existingContents.get(table).equals(fingerprint(table));
        evidence.put("ExistingRowsUuidsContentsPreserved",same);
        evidence.put("SecretsOrRawContentInReport",false);
        Files.writeString(EVIDENCE.resolve("summary.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(evidence));
        assertTrue(same,"Existing TEST record counts/UUID/content changed; fingerprints withheld");
    }
    @Test void teacherStudentTutorOwnershipAndSessionUseRealProviderAndPostgres() throws Exception {
        String teacher=account("TEACHER"),student=account("STUDENT");
        evidence.put("Stage","AUTHENTICATED_FIXTURES");
        UUID subject=UUID.randomUUID(),topic=UUID.randomUUID();
        jdbc.update("INSERT INTO subjects(id,code,name) VALUES(?,?,?)",subject,"T13_"+RUN.replace("-",""),"TASK013 synthetic Java");
        jdbc.update("INSERT INTO topics(id,subject_id,code,name) VALUES(?,?,?,?)",topic,subject,"T13_TOPIC","Java basics");
        long questionCount=jdbc.queryForObject("SELECT count(*) FROM questions",Long.class);
        var preview=call(post("/api/v2/teacher/generation/preview"),teacher,Map.of("subjectId",subject,"chapters",List.of(Map.of("topicId",topic,"count",5)),"difficulty","EASY","prompt","Beginner Java fundamentals; synthetic acceptance material only."),200);
        assertEquals(5,preview.path("questions").size());
        assertEquals(questionCount,jdbc.queryForObject("SELECT count(*) FROM questions",Long.class));
        evidence.put("TeacherPreview","PASS_5_REAL_MCQS_NO_PERSISTENCE");
        call(post("/api/v2/teacher/generation/preview"),student,Map.of("subjectId",subject,"chapters",List.of(Map.of("topicId",topic,"count",1))),403);
        evidence.put("RoleSeparation","PASS");

        byte[] pdf=pdf();
        var upload=multipart("/api/v2/documents/upload").file(new MockMultipartFile("file","task013-synthetic.pdf","application/pdf",pdf));
        UUID document=UUID.fromString(call(upload,student,null,200).path("id").asText());
        UUID quiz=UUID.fromString(call(post("/api/v2/ai/generate"),student,Map.of("documentId",document,"title","TASK013 synthetic practice "+RUN,"count",5,"difficulty","EASY"),200).path("quizId").asText());
        var quizzes=call(get("/api/v2/practice/quizzes"),student,null,200);
        boolean saved=false;for(var q:quizzes)if(q.path("id").asText().equals(quiz.toString()))saved=q.path("questionCount").asInt()==5;
        assertTrue(saved);evidence.put("StudentPdfGenerationAndSavedQuiz","PASS_5_REAL_MCQS");
        long before=jdbc.queryForObject("SELECT count(*) FROM quizzes",Long.class);
        call(post("/api/v2/ai/generate"),teacher,Map.of("documentId",document,"title","Must not save","count",5,"bankId",UUID.randomUUID()),404);
        assertEquals(before,jdbc.queryForObject("SELECT count(*) FROM quizzes",Long.class));
        evidence.put("ForeignOwnershipAndRejectedWrite","PASS_NO_QUIZ_CREATED");

        var practice=call(post("/api/v2/practice/"+quiz+"/start"),student,null,200);
        UUID practiceId=UUID.fromString(practice.path("id").asText());
        for(var question:practice.path("questions")) {
            assertFalse(question.path("options").get(0).hasNonNull("correct"));
            call(put("/api/v2/practice/"+practiceId+"/answers/"+question.path("id").asText()),student,Map.of("selectedOptionId",question.path("options").get(0).path("id").asText()),200);
        }
        var complete=call(post("/api/v2/practice/"+practiceId+"/complete"),student,null,200);
        assertEquals("COMPLETED",complete.path("status").asText());assertEquals(5,complete.path("totalQuestions").asInt());
        evidence.put("PracticeSaveAnswersAndCompletion","PASS_SERVER_ACK");
        UUID conversation=UUID.fromString(call(post("/api/v2/ai/conversations"),student,Map.of("type","PRACTICE_SESSION","practiceSessionId",practiceId),200).path("id").asText());
        var explanation=call(post("/api/v2/ai/conversations/"+conversation+"/messages"),student,Map.of("message","Explain the first question briefly in at most 80 words."),200);
        assertFalse(explanation.path("content").asText().isBlank());
        assertEquals(2,call(get("/api/v2/ai/conversations/"+conversation+"/messages"),student,null,200).size());
        evidence.put("CompletedPracticeAiExplanation","PASS_REAL_TEXT_ATOMIC_PAIR");
        UUID pdfConversation=UUID.fromString(call(post("/api/v2/ai/conversations"),student,Map.of("type","PDF_TUTOR","documentId",document),200).path("id").asText());
        var reply=call(post("/api/v2/ai/conversations/"+pdfConversation+"/messages"),student,Map.of("message","What does the JVM do? Answer in at most 60 words."),200);
        assertFalse(reply.path("content").asText().isBlank());evidence.put("PdfTutor","PASS_REAL_TEXT");
        call(post("/api/v2/auth/logout"),student,null,204);
        call(get("/api/v2/ai/status"),student,null,401);
        evidence.put("LogoutSessionRevocation","PASS");evidence.put("Stage","PASS_REAL_BUSINESS_SERVICES");
        System.out.println("TASK013_REAL_GOOGLE_POSTGRES_MVC_PASS; synthetic TEST fixtures retained; existing rows preserved; no DEV/schema change");
    }
    private String account(String role) throws Exception {
        String unique=UUID.randomUUID().toString().replace("-","");
        String password="Fixture-"+UUID.randomUUID();
        String username="t13_"+unique.substring(0,20),email=username+"@task013-test.invalid";
        String phone="09"+String.format(Locale.ROOT,"%08d",new java.security.SecureRandom().nextInt(100_000_000));
        call(post("/api/v2/auth/register"),null,Map.of("displayName","TASK013 synthetic "+role,"username",username,"email",email,"phone",phone,"password",password,"role",role),201);
        return call(post("/api/v2/auth/login"),null,Map.of("identifier",username,"password",password,"deviceSessionId","TASK013-"+RUN+"-"+role),200).path("token").asText();
    }
    private tools.jackson.databind.JsonNode call(AbstractMockHttpServletRequestBuilder<?> request,String token,Object body,int expected) throws Exception {
        if(token!=null)request.header("Authorization","Bearer "+token);
        if(body!=null)request.contentType("application/json").content(json.writeValueAsBytes(body));
        var response=mvc.perform(request).andReturn().getResponse();
        assertEquals(expected,response.getStatus(),"REST status mismatch; response content withheld");
        return expected==204?json.nullNode():json.readTree(response.getContentAsByteArray());
    }
    private static byte[] pdf() throws Exception {
        try(var document=new PDDocument();var bytes=new ByteArrayOutputStream()) {
            var page=new PDPage();document.addPage(page);
            try(var stream=new PDPageContentStream(document,page)) {
                stream.beginText();stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);stream.newLineAtOffset(40,700);
                for(String line:List.of("Java fundamentals for a synthetic academic test.","The JVM executes Java bytecode. A class defines objects.","An int stores whole numbers. A boolean stores true or false.","A loop repeats statements. An if statement selects a branch.","An array stores multiple values. A method groups instructions.")){stream.showText(line);stream.newLineAtOffset(0,-20);}
                stream.endText();
            }
            document.save(bytes);return bytes.toByteArray();
        }
    }
}
