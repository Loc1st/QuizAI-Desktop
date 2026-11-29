package com.quizai.server.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.time.Clock;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ClassCodeRateLimitTest {
    @Test void codeVerificationCannotEvadeTheRateLimitByChangingClassIds() throws Exception {
        SecurityRateLimitFilter filter = new SecurityRateLimitFilter(Clock.systemUTC());
        for (int i=0; i<31; i++) {
            String path="/api/classes/"+UUID.randomUUID()+"/join-code/verify";
            var request=new MockHttpServletRequest("POST",path);
            request.setServletPath(path);
            var response=new MockHttpServletResponse();
            filter.doFilter(request,response,(req,res)->((MockHttpServletResponse)res).setStatus(204));
            assertEquals(i<30?204:429,response.getStatus());
            if(i==30) assertEquals("60",response.getHeader("Retry-After"));
        }
    }
}
