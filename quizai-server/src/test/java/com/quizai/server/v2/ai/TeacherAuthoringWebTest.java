package com.quizai.server.v2.ai;

import com.quizai.server.auth.AuthService;
import com.quizai.server.security.*;
import com.quizai.server.web.ApiExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.time.*;
import java.util.*;
import static com.quizai.server.v2.ai.TeacherAuthoringDtos.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(TeacherAuthoringWebTest.Config.class) @ActiveProfiles("v2-test")
class TeacherAuthoringWebTest {
    private static final SessionPrincipal TEACHER=actor("TEACHER"),STUDENT=actor("STUDENT");
    private static final UUID DOC=UUID.randomUUID(),SUBJECT=UUID.randomUUID(),TOPIC=UUID.randomUUID();
    @Autowired WebApplicationContext context;@Autowired AuthService auth;@Autowired TeacherAuthoringService service;
    private MockMvc mvc;
    @BeforeEach void setup(){reset(auth,service);when(auth.authenticate("teacher")).thenReturn(TEACHER);when(auth.authenticate("student")).thenReturn(STUDENT);mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();}
    @Test void pdfRoutePassesAuthenticatedActorAndReturnsReviewDataWithoutCache() throws Exception {
        when(service.pdfPreview(TEACHER,new PdfPreviewRequest(DOC,SUBJECT))).thenReturn(preview());
        mvc.perform(post("/api/v2/teacher/import/pdf-preview").header("Authorization","Bearer teacher").contentType("application/json").content("{\"documentId\":\""+DOC+"\",\"subjectId\":\""+SUBJECT+"\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(jsonPath("$.sourceDocumentId").value(DOC.toString())).andExpect(jsonPath("$.questions[0].sourceIndex").value(1))
                .andExpect(jsonPath("$.questions[0].options[0].correct").value(true)).andExpect(jsonPath("$.questions[0].warnings").isArray());
    }
    @Test void availabilityAndGenerationUseTeacherRoutesAndExactChapterContract() throws Exception {
        when(service.availability(TEACHER)).thenReturn(new Availability(false,"Not accepted"));
        mvc.perform(get("/api/v2/teacher/generation/availability").header("Authorization","Bearer teacher"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.available").value(false)).andExpect(jsonPath("$.reason").value("Not accepted"));
        var request=new GenerationPreviewRequest(SUBJECT,List.of(new Chapter(TOPIC,1,"chapter prompt")),"common","MEDIUM",null);
        when(service.generationPreview(TEACHER,request)).thenReturn(preview());
        mvc.perform(post("/api/v2/teacher/generation/preview").header("Authorization","Bearer teacher").contentType("application/json")
                        .content("{\"subjectId\":\""+SUBJECT+"\",\"chapters\":[{\"topicId\":\""+TOPIC+"\",\"count\":1,\"prompt\":\"chapter prompt\"}],\"prompt\":\"common\",\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.questions[0].stem").value("Source question"));
        verify(service).generationPreview(TEACHER,request);
    }
    @Test void studentAndAnonymousRequestsCannotReachAnyTeacherPreviewRoute() throws Exception {
        for(String path:List.of("/api/v2/teacher/import/pdf-preview","/api/v2/teacher/generation/preview")){
            mvc.perform(post(path).header("Authorization","Bearer student").contentType("application/json").content("{}")) .andExpect(status().isForbidden());
            mvc.perform(post(path).contentType("application/json").content("{}")) .andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/v2/teacher/generation/availability").header("Authorization","Bearer student")) .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    private static Preview preview(){return new Preview(DOC,List.of(new PreviewQuestion(1,"Source question",List.of(new PreviewOption("One",true),new PreviewOption("Two",false)),SUBJECT,null,"MEDIUM",List.of())),List.of("Review"));}
    private static SessionPrincipal actor(String role){return new SessionPrincipal(UUID.randomUUID(),"fixture@example.invalid",role,UUID.randomUUID(),Instant.now().plusSeconds(3600));}
    @Configuration(proxyBeanMethods=false) @EnableWebMvc @Import({SecurityConfiguration.class,TeacherAuthoringController.class,ApiExceptionHandler.class})
    static class Config {
        @Bean AuthService auth(){return mock(AuthService.class);}
        @Bean TeacherAuthoringService service(){return mock(TeacherAuthoringService.class);}
        @Bean Clock clock(){return Clock.systemUTC();}
    }
}
