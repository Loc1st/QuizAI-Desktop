package com.quizai.server.v2.exams;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SubjectQuestionBankResolverTest {
    final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    final UUID teacher=UUID.randomUUID(), subject=UUID.randomUUID(), bank=UUID.randomUUID();
    final SessionPrincipal actor=new SessionPrincipal(teacher,"fixture@example.invalid","TEACHER",UUID.randomUUID(),Instant.MAX);
    @BeforeEach void transaction(){TransactionSynchronizationManager.setActualTransactionActive(true);}
    @AfterEach void cleanup(){TransactionSynchronizationManager.clear();}
    void active(){when(jdbc.queryForObject(contains("FROM subjects"),eq(Boolean.class),eq(subject))).thenReturn(true);when(jdbc.queryForObject(contains("FROM audit_events"),eq(Boolean.class),eq(teacher),any(UUID.class))).thenReturn(true);}
    @Test void firstQuestionCreatesOnlyNamespacedOwnedBank(){
        active();when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of());
        UUID id=new SubjectQuestionBankResolver(jdbc).resolve(actor,subject);
        verify(jdbc).update(startsWith("INSERT INTO question_banks"),eq(id),eq(teacher),eq(SubjectQuestionBankResolver.name(subject)));
        var order=inOrder(jdbc);order.verify(jdbc).query(contains("pg_advisory_xact_lock"),any(org.springframework.jdbc.core.ResultSetExtractor.class));
        order.verify(jdbc).queryForObject(contains("FROM subjects"),eq(Boolean.class),eq(subject));
        order.verify(jdbc).queryForList(contains("FROM question_banks"),eq(teacher),eq(SubjectQuestionBankResolver.name(subject)));
    }
    @Test void existingBankIsReusedWithoutAnyInsert(){
        active();when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of(Map.of("id",bank,"name",SubjectQuestionBankResolver.name(subject))));
        assertEquals(bank,new SubjectQuestionBankResolver(jdbc).resolve(actor,subject));verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void archivedAndDuplicateMappingsFailClosed(){
        active();var resolver=new SubjectQuestionBankResolver(jdbc);
        when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of(Map.of("id",bank,"name",SubjectQuestionBankResolver.name(subject),"archived_at",Instant.now())));
        assertEquals("SUBJECT_BANK_MAPPING_CONFLICT",assertThrows(ApiException.class,()->resolver.resolve(actor,subject)).code());
        when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of(Map.of("id",bank),Map.of("id",UUID.randomUUID())));
        assertEquals(409,assertThrows(ApiException.class,()->resolver.resolve(actor,subject)).status());
    }
    @Test void noncanonicalCollisionFailsInsteadOfAdoptingOldBank(){
        active();when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of(Map.of("id",bank,"name",SubjectQuestionBankResolver.name(subject).toLowerCase(Locale.ROOT))));
        assertEquals(409,assertThrows(ApiException.class,()->new SubjectQuestionBankResolver(jdbc).resolve(actor,subject)).status());
    }
    @Test void exactHistoricalNamespaceCollisionWithoutInternalCreationAckFails(){
        active();when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenReturn(List.of(Map.of("id",bank,"name",SubjectQuestionBankResolver.name(subject))));
        when(jdbc.queryForObject(contains("FROM audit_events"),eq(Boolean.class),eq(teacher),eq(bank))).thenReturn(false);
        assertEquals(409,assertThrows(ApiException.class,()->new SubjectQuestionBankResolver(jdbc).resolve(actor,subject)).status());
    }
    @Test void invalidSubjectRoleAndMissingTransactionCannotCreateBanks(){
        var resolver=new SubjectQuestionBankResolver(jdbc);
        assertEquals(400,assertThrows(ApiException.class,()->resolver.resolve(actor,null)).status());
        assertEquals(400,assertThrows(ApiException.class,()->resolver.resolve(actor,subject)).status());
        assertEquals(403,assertThrows(ApiException.class,()->resolver.resolve(new SessionPrincipal(teacher,"fixture@example.invalid","STUDENT",UUID.randomUUID(),Instant.MAX),subject)).status());
        TransactionSynchronizationManager.setActualTransactionActive(false);
        assertThrows(IllegalStateException.class,()->resolver.resolve(actor,subject));
    }
    @Test void manualNamespaceIsReservedButHistoricalNamesRemainAllowed(){
        var service=new TeacherExamService(new ExamStore(jdbc));
        assertEquals(400,assertThrows(ApiException.class,()->service.createBank(actor,new ExamDtos.BankRequest(" quizai_subject_bank:"+subject))).status());
        assertFalse(SubjectQuestionBankResolver.reserved("java"));assertFalse(SubjectQuestionBankResolver.reserved("bài đầu tiên"));
    }
    @Test void parallelSavesResolveAfterSerializationAndCreateExactlyOneMapping()throws Exception{
        active();ReentrantLock lock=new ReentrantLock();Map<String,UUID> rows=new HashMap<>();AtomicInteger inserts=new AtomicInteger();
        when(jdbc.query(contains("pg_advisory_xact_lock"),any(org.springframework.jdbc.core.ResultSetExtractor.class))).thenAnswer(call->{lock.lock();return null;});
        when(jdbc.queryForList(contains("FROM question_banks"),eq(teacher),anyString())).thenAnswer(call->{String name=call.getArgument(2);UUID id=rows.get(name);return id==null?List.of():List.of(Map.of("id",id,"name",name));});
        when(jdbc.update(startsWith("INSERT INTO question_banks"),any(UUID.class),eq(teacher),anyString())).thenAnswer(call->{rows.put(call.getArgument(3),call.getArgument(1));inserts.incrementAndGet();return 1;});
        var resolver=new SubjectQuestionBankResolver(jdbc);CyclicBarrier ready=new CyclicBarrier(2);
        Callable<UUID> save=()->{TransactionSynchronizationManager.setActualTransactionActive(true);try{ready.await(3,TimeUnit.SECONDS);return resolver.resolve(actor,subject);}finally{if(lock.isHeldByCurrentThread())lock.unlock();TransactionSynchronizationManager.clear();}};
        try(var pool=Executors.newFixedThreadPool(2)){var first=pool.submit(save);var second=pool.submit(save);assertEquals(first.get(5,TimeUnit.SECONDS),second.get(5,TimeUnit.SECONDS));}
        assertEquals(1,inserts.get());
    }
}
