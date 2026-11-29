package com.quizai.server.v2.foundation;

import com.quizai.server.auth.AuthService;
import com.quizai.server.classes.*;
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
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real MVC, auth filters and class service, without datasource/application scanning. */
@SpringJUnitWebConfig(V2ClassCodeSecurityTest.Config.class)
@ActiveProfiles("v2-test")
class V2ClassCodeSecurityTest {
    private static final UUID CLASS=UUID.randomUUID();
    private static final SessionPrincipal OWNER=actor("TEACHER"), FOREIGN=actor("TEACHER"), STUDENT=actor("STUDENT");
    private static final String CODE="0123456789ABCDEF0123456789ABCDEF";
    private static final JoinCodeCodec CODES=new JoinCodeCodec("0123456789abcdef0123456789abcdef");
    @Autowired WebApplicationContext context;
    @Autowired ClassRepository repository;
    @Autowired AuthService auth;
    private MockMvc mvc;
    @BeforeEach void setup(){
        reset(repository,auth);
        when(auth.authenticate("owner")).thenReturn(OWNER);
        when(auth.authenticate("foreign")).thenReturn(FOREIGN);
        when(auth.authenticate("student")).thenReturn(STUDENT);
        when(repository.findClass(CLASS)).thenReturn(Optional.of(new Classroom(CLASS,OWNER.userId(),"Class",CODES.digest(CODE),true,"ACTIVE",Instant.now())));
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void ownerReceivesOnlyBooleanValidityWithoutCodeOrDigest() throws Exception {
        mvc.perform(post(route()).header("Authorization","Bearer owner").contentType("application/json").content("{\"code\":\""+CODE+"\"}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"valid\":true}"));
    }
    @Test void foreignOwnerIsNotFoundAndStudentIsForbidden() throws Exception {
        mvc.perform(post(route()).header("Authorization","Bearer foreign").contentType("application/json").content("{\"code\":\""+CODE+"\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post(route()).header("Authorization","Bearer student").contentType("application/json").content("{\"code\":\""+CODE+"\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post(route()).contentType("application/json").content("{}")) .andExpect(status().isUnauthorized());
    }
    private static String route(){return "/api/classes/"+CLASS+"/join-code/verify";}
    private static SessionPrincipal actor(String role){return new SessionPrincipal(UUID.randomUUID(),"fixture@example.invalid",role,UUID.randomUUID(),Instant.now().plusSeconds(3600));}
    @Configuration(proxyBeanMethods=false) @EnableWebMvc
    @Import({SecurityConfiguration.class,V2ClassController.class,ApiExceptionHandler.class})
    static class Config {
        @Bean AuthService auth(){return mock(AuthService.class);}
        @Bean ClassRepository repository(){return mock(ClassRepository.class);}
        @Bean V2ClassRepository v2Repository(){return mock(V2ClassRepository.class);}
        @Bean ClassService service(ClassRepository repository){return new ClassService(repository,CODES,Clock.systemUTC());}
        @Bean Clock clock(){return Clock.systemUTC();}
    }
}
