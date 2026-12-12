package com.quizai.server.v2.ai;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Real TransactionTemplate lifecycle, fake resource manager/JDBC. No database connectivity. */
class AiIsolationTest {
    JdbcTemplate jdbc;DocumentService documents;GeminiClient gemini;AiTransactions tx;AssignedExamAiGuard guard;
    AtomicLong epoch;Manager manager;SessionPrincipal student;UUID document;
    @BeforeEach void setup(){
        jdbc=mock(JdbcTemplate.class);documents=mock(DocumentService.class);gemini=mock(GeminiClient.class);AiTestTransactions.operations(gemini);
        manager=new Manager();tx=new AiTransactions(manager,jdbc);epoch=new AtomicLong();
        guard=new AssignedExamAiGuard(jdbc){
            @Override public void lockAndCheck(SessionPrincipal p){assertTrue(TransactionSynchronizationManager.isActualTransactionActive());}
            @Override public long epoch(SessionPrincipal p){return epoch.get();}
        };
        student=new SessionPrincipal(UUID.randomUUID(),"fixture@example.invalid","STUDENT",UUID.randomUUID(),Instant.now().plusSeconds(600));document=UUID.randomUUID();
        var source=new DocumentService.Source(document,"PDF","fixture-key");when(documents.ownedSource(student,document)).thenReturn(source);when(documents.text(student,source)).thenReturn("Private fixture source");
        when(jdbc.queryForObject(anyString(),eq(Boolean.class),any(Object[].class))).thenReturn(true);
    }
    StudyDtos.Generate request(){return new StudyDtos.Generate(document,"My practice",1,null,null,null,"MEDIUM");}
    @Test void studentGenerationSavesOnlyAfterProviderRunsOutsideTransactions(){
        when(gemini.questions(anyString(),eq(1),eq(0),any())).thenAnswer(i->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());return McqValidator.parse(GeminiReliabilityTest.MCQ,1);});
        var result=new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request());
        assertNotNull(result.quizId());assertEquals(1,result.questionVersionIds().size());assertEquals(2,manager.commits.get());
        verify(jdbc).update(startsWith("INSERT INTO quizzes"),any(),eq(student.userId()),eq("PRACTICE"),eq("My practice"));
        verify(documents,times(2)).ownedSource(student,document);
    }
    @Test void slowProviderDoesNotHoldTransactionAndExamStartFinishRaceDiscardsEverything()throws Exception{
        CountDownLatch provider=new CountDownLatch(1),release=new CountDownLatch(1);ExecutorService pool=Executors.newSingleThreadExecutor();
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenAnswer(i->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());provider.countDown();assertTrue(release.await(3,TimeUnit.SECONDS));return McqValidator.parse(GeminiReliabilityTest.MCQ,1);});
        try{var future=pool.submit(()->new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request()));assertTrue(provider.await(2,TimeUnit.SECONDS));
            // Simulates the same short transaction resource needed by start/autosave/submit.
            assertEquals(1,tx.shortWork(()->{epoch.incrementAndGet();return 1;}));release.countDown();
            var error=assertThrows(ExecutionException.class,()->future.get(3,TimeUnit.SECONDS));assertEquals(409,((ApiException)error.getCause()).status());verify(jdbc,never()).update(anyString(),any(Object[].class));assertEquals(1,manager.rollbacks.get());
        }finally{release.countDown();pool.shutdownNow();}
    }
    @Test void providerFailureAndInvalidOutputLeaveNoQuizRows(){
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenThrow(new ApiException(503,"Offline fixture failure"));
        assertEquals(503,assertThrows(ApiException.class,()->new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request())).status());verify(jdbc,never()).update(anyString(),any(Object[].class));assertEquals(1,manager.commits.get());
    }
    @Test void sourceChangeAndSessionRevocationAreRecheckedBeforeAnyPersistence(){
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenAnswer(i->{when(documents.ownedSource(student,document)).thenThrow(new ApiException(404,"Removed source"));return McqValidator.parse(GeminiReliabilityTest.MCQ,1);});
        assertEquals(404,assertThrows(ApiException.class,()->new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request())).status());verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void sessionExpiryDuringNetworkRejectsCommit(){
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenAnswer(i->{when(jdbc.queryForObject(anyString(),eq(Boolean.class),any(Object[].class))).thenReturn(false);return McqValidator.parse(GeminiReliabilityTest.MCQ,1);});
        assertEquals(401,assertThrows(ApiException.class,()->new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request())).status());verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void insertFailureRollsBackWholeGeneratedQuiz(){
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenReturn(McqValidator.parse(GeminiReliabilityTest.MCQ,1));
        doThrow(new org.springframework.dao.DataIntegrityViolationException("fixture")).when(jdbc).update(startsWith("INSERT INTO questions"),any(Object[].class));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->new GenerationService(jdbc,documents,guard,gemini,tx).generate(student,request()));assertEquals(1,manager.rollbacks.get());
    }
    @Test void pdfTutorAndCompletedPracticeExplanationsRunOutsideTransactionsAndRevalidate() {
        for(String type:List.of("PDF_TUTOR","PRACTICE_SESSION")){
            UUID conversationId=UUID.randomUUID(),practiceId=UUID.randomUUID();
            var conversation=new StudyDtos.Conversation(conversationId,type,type.equals("PDF_TUTOR")?document:null,type.equals("PDF_TUTOR")?null:practiceId,Instant.now());
            PracticeService practice=mock(PracticeService.class);
            when(practice.completedContext(eq(student),eq(practiceId),isNull())).thenReturn("Completed private practice fixture");
            when(jdbc.query(contains("FROM ai_conversations WHERE id=? AND owner_student_id=?"),org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<StudyDtos.Conversation>>any(),eq(conversationId),eq(student.userId()))).thenReturn(List.of(conversation));
            when(jdbc.query(startsWith("SELECT role,content"),org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<String>>any(),eq(conversationId))).thenReturn(new ArrayList<>());
            when(jdbc.queryForObject(startsWith("SELECT count(*) FROM ai_messages"),eq(Long.class),eq(conversationId))).thenReturn(0L);
            when(gemini.generate(anyString(),eq(false))).thenAnswer(i->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());return "Valid private study explanation";});
            when(jdbc.queryForObject(startsWith("INSERT INTO ai_messages"),org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<StudyDtos.Message>>any(),any(Object[].class))).thenAnswer(i->new StudyDtos.Message(i.getArgument(2),i.getArgument(4),i.getArgument(5),Instant.now(),i.getArgument(6)));
            var response=new TutorService(jdbc,documents,practice,guard,gemini,tx).message(student,conversationId,new StudyDtos.MessageRequest("Explain this",null));
            assertEquals("ASSISTANT",response.role());assertEquals("Valid private study explanation",response.content());
            if(!type.equals("PDF_TUTOR"))verify(practice,times(2)).completedContext(student,practiceId,null);
        }
    }
    @Test void teacherDocumentGenerationKeepsDraftApprovalAndTeacherOwnership(){
        var teacher=new SessionPrincipal(student.userId(),student.email(),"TEACHER",student.sessionId(),student.expiresAt());UUID bank=UUID.randomUUID();
        var source=new DocumentService.Source(document,"PDF","fixture-key");when(documents.ownedSource(teacher,document)).thenReturn(source);when(documents.text(teacher,source)).thenReturn("Teacher source");
        when(gemini.questions(anyString(),anyInt(),anyInt(),any())).thenAnswer(i->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());return McqValidator.parse(GeminiReliabilityTest.MCQ,1);});
        var result=new GenerationService(jdbc,documents,guard,gemini,tx).generate(teacher,new StudyDtos.Generate(document,"Teacher quiz",1,bank,null,null,"HARD"));
        assertNotNull(result.quizId());verify(jdbc).update(startsWith("INSERT INTO quizzes"),any(),eq(teacher.userId()),eq("TEACHER_QUIZ"),eq("Teacher quiz"));
        verify(jdbc,never()).update(contains("approval_status='APPROVED'"),any(Object[].class));
    }
    static final class Manager extends AbstractPlatformTransactionManager {
        final AtomicInteger commits=new AtomicInteger(),rollbacks=new AtomicInteger();
        protected Object doGetTransaction(){return new Object();}protected void doBegin(Object t,TransactionDefinition d){}
        protected void doCommit(DefaultTransactionStatus s){commits.incrementAndGet();}protected void doRollback(DefaultTransactionStatus s){rollbacks.incrementAndGet();}
    }
}
