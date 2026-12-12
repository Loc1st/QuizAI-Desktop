package com.quizai.server.v2.ai;

import com.quizai.server.auth.AuthService;
import com.quizai.server.security.*;
import com.quizai.server.web.ApiExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.time.*;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(AiStatusWebTest.Config.class) @ActiveProfiles("v2-test")
class AiStatusWebTest {
    @Autowired WebApplicationContext context;@Autowired AuthService auth;@Autowired GeminiClient gemini;
    @Autowired GenerationService generation;@Autowired TutorService tutor;
    @Test void passiveStatusNeedsAuthenticationNeverExposesKeyOrInvokesGeneration()throws Exception{
        reset(auth,gemini,generation,tutor);var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/api/v2/ai/status")).andExpect(status().isUnauthorized());
        for(String role:new String[]{"STUDENT","TEACHER"}){
            when(auth.authenticate(role)).thenReturn(new SessionPrincipal(UUID.randomUUID(),"fixture@example.invalid",role,UUID.randomUUID(),Instant.now().plusSeconds(60)));
            when(gemini.status()).thenReturn(new GeminiClient.Status("LAST_CHECK_SUCCEEDED","gemini-3.1-flash-lite",Instant.parse("2026-12-12T00:00:00Z"),2));
            mvc.perform(get("/api/v2/ai/status").header("Authorization","Bearer "+role)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(jsonPath("$.verifiedModels").value(2)).andExpect(jsonPath("$.key").doesNotExist()).andExpect(jsonPath("$.apiKey").doesNotExist());
        }
        verifyNoInteractions(generation,tutor);verify(gemini,times(2)).status();verifyNoMoreInteractions(gemini);
    }
    @Configuration(proxyBeanMethods=false) @EnableWebMvc @Import({SecurityConfiguration.class,AiController.class,ApiExceptionHandler.class})
    static class Config {
        @Bean AuthService auth(){return mock(AuthService.class);}@Bean GeminiClient gemini(){return mock(GeminiClient.class);}
        @Bean GenerationService generation(){return mock(GenerationService.class);}@Bean TutorService tutor(){return mock(TutorService.class);}
        @Bean Clock clock(){return Clock.systemUTC();}
    }
}
