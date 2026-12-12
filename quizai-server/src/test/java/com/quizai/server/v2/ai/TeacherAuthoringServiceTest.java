package com.quizai.server.v2.ai;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TeacherAuthoringServiceTest {
    private final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    private final DocumentService documents=mock(DocumentService.class);
    private final GeminiClient gemini=mock(GeminiClient.class);
    private final UUID subject=UUID.randomUUID(),topic=UUID.randomUUID(),document=UUID.randomUUID();
    private final SessionPrincipal teacher=actor("TEACHER");
    private TeacherAuthoringService service;
    @BeforeEach void setup(){
        service=new TeacherAuthoringService(jdbc,documents,gemini,new MockEnvironment().withProperty("QUIZAI_TEACHER_AI_ACCEPTED","true"),AiTestTransactions.direct(),mock(AssignedExamAiGuard.class));
        when(gemini.configured()).thenReturn(true);AiTestTransactions.operations(gemini);
        when(jdbc.queryForList(contains("FROM subjects"),eq(subject))).thenReturn(List.of(Map.of("name","Real subject")));
        when(jdbc.queryForList(contains("FROM topics"),eq(topic),eq(subject))).thenReturn(List.of(Map.of("name","Real chapter")));
        when(documents.ownedSource(teacher,document)).thenReturn(new DocumentService.Source(document,"PDF","text-key"));
        when(documents.text(eq(teacher),any())).thenReturn("Question 1. Source only\nA. One\nB. Two\nAnswer key: 1-A");
    }
    @Test void pdfPreviewUsesOwnedPdfTextWithoutAnyQuestionOrQuizWrites(){
        var preview=service.pdfPreview(teacher,new TeacherAuthoringDtos.PdfPreviewRequest(document,subject));
        assertEquals("Source only",preview.questions().getFirst().stem());
        assertTrue(preview.questions().getFirst().options().getFirst().correct());
        verify(jdbc,never()).update(anyString(),any(Object[].class));verifyNoInteractions(gemini);
    }
    @Test void previewRejectsForeignDocumentsNonPdfAndStudentRole(){
        when(documents.ownedSource(teacher,document)).thenThrow(new ApiException(404,"Not found"));
        assertStatus(404,()->service.pdfPreview(teacher,new TeacherAuthoringDtos.PdfPreviewRequest(document,subject)));
        doReturn(new DocumentService.Source(document,"TXT","text-key")).when(documents).ownedSource(teacher,document);
        assertStatus(400,()->service.pdfPreview(teacher,new TeacherAuthoringDtos.PdfPreviewRequest(document,subject)));
        assertStatus(403,()->service.pdfPreview(actor("STUDENT"),new TeacherAuthoringDtos.PdfPreviewRequest(document,subject)));
    }
    @Test void keyAloneDoesNotEnableUnacceptedTeacherAiAndNoProviderCallOccurs(){
        service=new TeacherAuthoringService(jdbc,documents,gemini,new MockEnvironment(),AiTestTransactions.direct(),mock(AssignedExamAiGuard.class));
        assertFalse(service.availability(teacher).available());
        assertStatus(503,()->service.generationPreview(teacher,request(1)));
        verify(gemini,never()).questions(anyString(),anyInt(),anyInt(),any(Duration.class));
    }
    @Test void chapterPreviewUsesRealCatalogNamesPromptsAndMetadataWithExactlyFourChoices(){
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenReturn(McqValidator.parse(mcq("Generated question",4),1));
        var preview=service.generationPreview(teacher,request(1));
        assertEquals(1,preview.questions().size());assertEquals(topic,preview.questions().getFirst().topicId());
        assertEquals(subject,preview.questions().getFirst().subjectId());assertEquals("HARD",preview.questions().getFirst().difficulty());
        assertNull(preview.sourceDocumentId());
        verify(gemini).questions(argThat(p->p.contains("Real subject")&&p.contains("Real chapter")&&p.contains("Common prompt")&&p.contains("Chapter prompt")),eq(1),eq(4),any(Duration.class));
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void batchingIsBoundedAndDuplicateQuestionsAcrossBatchesFailTheWholePreview(){
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenReturn(McqValidator.parse(mcqs(20),20),McqValidator.parse(mcq("Question 1",4),1));
        assertStatus(502,()->service.generationPreview(teacher,request(21)));
        verify(gemini,times(2)).questions(anyString(),anyInt(),eq(4),any(Duration.class));
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void laterBatchesReceiveTheirRangeAndPreviouslyGeneratedStems(){
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenReturn(McqValidator.parse(mcqs(20),20),McqValidator.parse(mcq("Question 21",4),1));
        assertEquals(21,service.generationPreview(teacher,request(21)).questions().size());
        var prompts=org.mockito.ArgumentCaptor.forClass(String.class);
        verify(gemini,times(2)).questions(prompts.capture(),anyInt(),eq(4),any(Duration.class));
        assertTrue(prompts.getAllValues().getLast().contains("Question 1"),"The next batch must receive earlier stems so it can avoid them");
        assertTrue(prompts.getAllValues().getLast().contains("21–21"));
    }
    @Test void invalidCatalogCountsAndNonFourOptionOutputAreRejected(){
        assertStatus(400,()->service.generationPreview(teacher,request(201)));
        when(jdbc.queryForList(contains("FROM topics"),eq(topic),eq(subject))).thenReturn(List.of());
        assertStatus(400,()->service.generationPreview(teacher,request(1)));
        verify(gemini,never()).questions(anyString(),anyInt(),anyInt(),any(Duration.class));
        when(jdbc.queryForList(contains("FROM topics"),eq(topic),eq(subject))).thenReturn(List.of(Map.of("name","Chapter")));
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenReturn(McqValidator.parse(mcq("Wrong choice count",2),1));
        assertStatus(502,()->service.generationPreview(teacher,request(1)));
    }
    @Test void optionalDocumentIsOwnerValidatedBeforeAnyProviderCall(){
        when(documents.ownedSource(teacher,document)).thenThrow(new ApiException(404,"Not found"));
        var request=new TeacherAuthoringDtos.GenerationPreviewRequest(subject,List.of(new TeacherAuthoringDtos.Chapter(topic,1,"")),"","MEDIUM",document);
        assertStatus(404,()->service.generationPreview(teacher,request));
        verify(gemini,never()).questions(anyString(),anyInt(),anyInt(),any(Duration.class));
    }
    @Test void previewPreservesDistinctChapterAllocationAndRejectsRepeatedChapterIds(){
        UUID other=UUID.randomUUID();
        when(jdbc.queryForList(contains("FROM topics"),eq(other),eq(subject))).thenReturn(List.of(Map.of("name","Second real chapter")));
        var chapters=List.of(new TeacherAuthoringDtos.Chapter(topic,1,"first"),new TeacherAuthoringDtos.Chapter(other,1,"second"));
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenReturn(McqValidator.parse(mcq("First chapter question",4),1),McqValidator.parse(mcq("Second chapter question",4),1));
        var result=service.generationPreview(teacher,new TeacherAuthoringDtos.GenerationPreviewRequest(subject,chapters,"","MEDIUM",null));
        assertEquals(List.of(topic,other),result.questions().stream().map(TeacherAuthoringDtos.PreviewQuestion::topicId).toList());
        assertStatus(400,()->service.generationPreview(teacher,new TeacherAuthoringDtos.GenerationPreviewRequest(subject,List.of(chapters.getFirst(),chapters.getFirst()),"","MEDIUM",null)));
    }
    @Test void malformedProviderDataAndProviderFailureNeverWritePartialResults(){
        when(gemini.questions(anyString(),anyInt(),eq(4),any(Duration.class))).thenThrow(new ApiException(502,"Invalid MCQ"));
        assertStatus(502,()->service.generationPreview(teacher,request(1)));
        doThrow(new ApiException(429,"Provider quota unavailable")).when(gemini).questions(anyString(),anyInt(),eq(4),any(Duration.class));
        assertStatus(429,()->service.generationPreview(teacher,request(1)));
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void acceptedFlagStillRequiresAConfiguredProvider(){
        when(gemini.configured()).thenReturn(false);
        assertFalse(service.availability(teacher).available());
        assertStatus(503,()->service.generationPreview(teacher,request(1)));
        assertStatus(403,()->service.availability(actor("STUDENT")));
        verify(gemini,never()).questions(anyString(),anyInt(),anyInt(),any(Duration.class));
    }
    private TeacherAuthoringDtos.GenerationPreviewRequest request(int count){return new TeacherAuthoringDtos.GenerationPreviewRequest(subject,List.of(new TeacherAuthoringDtos.Chapter(topic,count,"Chapter prompt")),"Common prompt","HARD",null);}
    private static String mcqs(int count){return "{\"questions\":["+java.util.stream.IntStream.rangeClosed(1,count).mapToObj(n->mcq("Question "+n,4).substring(14,mcq("Question "+n,4).length()-2)).collect(java.util.stream.Collectors.joining(","))+"]}";}
    private static String mcq(String stem,int count){return "{\"questions\":[{\"stem\":\""+stem+"\",\"options\":["+java.util.stream.IntStream.range(0,count).mapToObj(i->"{\"text\":\"Option "+i+"\",\"correct\":"+(i==0)+"}").collect(java.util.stream.Collectors.joining(","))+"]}]}";}
    private static SessionPrincipal actor(String role){return new SessionPrincipal(UUID.randomUUID(),"fixture@example.invalid",role,UUID.randomUUID(),Instant.now().plusSeconds(3600));}
    private static void assertStatus(int status,org.junit.jupiter.api.function.Executable action){assertEquals(status,assertThrows(ApiException.class,action).status());}
}
