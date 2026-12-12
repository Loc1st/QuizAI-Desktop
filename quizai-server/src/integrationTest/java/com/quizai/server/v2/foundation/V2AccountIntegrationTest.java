package com.quizai.server.v2.foundation;

import com.quizai.server.auth.*;
import com.quizai.server.identity.*;
import com.quizai.server.security.SecurityConfiguration;
import com.quizai.server.web.ApiExceptionHandler;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.context.transaction.*;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import javax.sql.DataSource;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

/** Real PostgreSQL + production MVC/security/services. Every fixture is rolled back, never deleted. */
@SpringJUnitWebConfig(V2AccountIntegrationTest.Config.class)
@ActiveProfiles("v2-test")
@Transactional
class V2AccountIntegrationTest {
    @Configuration @EnableWebMvc @EnableTransactionManagement
    @Import({SecurityConfiguration.class, AccountController.class, ApiExceptionHandler.class})
    static class Config {
        @Bean DataSource dataSource() {
            String url=System.getenv("QUIZAI_V2_TEST_DB_URL"), user=System.getenv("QUIZAI_V2_TEST_DB_USERNAME"), password=System.getenv("QUIZAI_V2_TEST_DB_PASSWORD");
            V2Target.validate("v2-test",url,user,password);
            var ds=new DriverManagerDataSource(url,user,password);
            V2Readiness.verify(ds,"quizai_v2_test");
            return ds;
        }
        @Bean JdbcTemplate jdbc(DataSource ds){return new JdbcTemplate(ds);}
        @Bean PlatformTransactionManager transactionManager(DataSource ds){return new DataSourceTransactionManager(ds);}
        @Bean Clock clock(){return Clock.systemUTC();}
        @Bean SessionTokens tokens(){return new SessionTokens();}
        @Bean UserRepository users(JdbcTemplate jdbc){return new V2UserRepository(jdbc);}
        @Bean AuthSessionRepository sessions(JdbcTemplate jdbc){return new V2SessionRepository(jdbc);}
        @Bean AccountStore store(JdbcTemplate jdbc){return new AccountStore(jdbc);}
        @Bean AuthService auth(UserRepository u,AuthSessionRepository s,PasswordEncoder p,SessionTokens t,Clock c){return new AuthService(u,s,p,t,c,Duration.ofHours(12));}
        @Bean AccountService account(AccountStore u,AuthSessionRepository s,PasswordEncoder p,SessionTokens t,Clock c){return new AccountService(u,s,p,t,c,Duration.ofHours(12));}
    }

    @Autowired DataSource ds;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwords;
    @Autowired WebApplicationContext context;
    private MockMvc mvc;
    private Map<String,String> before;
    private boolean passed;
    private final tools.jackson.databind.json.JsonMapper json = tools.jackson.databind.json.JsonMapper.builder().build();
    private final String secret="Fixture-"+UUID.randomUUID();

    @BeforeTransaction void preserveBaseline(){before=snapshot();}
    @AfterTransaction void verifyRollback() throws Exception {
        assertEquals(before,snapshot(),"TEST transaction must preserve every table's record count and UUIDs");
        if(passed) {
            String directory=System.getenv("QUIZAI_V2_ACCOUNT_EVIDENCE_DIR");
            if(directory!=null&&!directory.isBlank()) {
                Properties receipt=new Properties();
                receipt.setProperty("database","quizai_v2_test");
                receipt.setProperty("postgres_account_mvc_security","PASS");
                receipt.setProperty("java_readiness","PASS");
                receipt.setProperty("transaction_rollback_and_existing_ids","PASS");
                try(var out=Files.newOutputStream(Path.of(directory,"account-integration-pass.properties"),StandardOpenOption.CREATE_NEW)){receipt.store(out,"Real PostgreSQL; no fixture contacts, passwords or tokens");}
            }
            System.out.println("TASK011_REAL_POSTGRES_ACCOUNT_ACCEPTANCE_PASS; fixtures rolled back; no DEV/HMAC/Gemini access");
        }
    }

    @Test void v6AuthenticationProfileSecurityAndRollbackUseRealPostgres() throws Exception {
        jdbc.execute("SET LOCAL statement_timeout='20s'");
        mvc=webAppContextSetup(context).apply(springSecurity()).build();
        UUID legacy=UUID.randomUUID();
        String legacyEmail=legacy+"@account-test.invalid";
        jdbc.update("INSERT INTO users(id,email_normalized,password_hash,role) VALUES(?,?,?,'STUDENT')",legacy,legacyEmail,passwords.encode(secret));
        var legacyLogin=login(legacyEmail,secret,200);
        String legacyToken=(String)legacyLogin.get("token");
        var oldProfile=call("GET","/api/v2/account/profile",null,legacyToken,200);
        assertEquals(legacy.toString(),oldProfile.get("id"));
        assertNull(oldProfile.get("username")); assertNull(oldProfile.get("phone"));
        call("PATCH","/api/v2/account/profile",Map.of("displayName","Legacy fixture","expectedUpdatedAt",oldProfile.get("updatedAt")),legacyToken,200);

        String username="s"+UUID.randomUUID().toString().replace("-","").substring(0,20);
        String email=UUID.randomUUID()+"@account-test.invalid", phone=unusedPhone();
        var registered=register(" "+username.toUpperCase(Locale.ROOT)+" ",email,"0"+phone.substring(3),"STUDENT",201);
        String id=(String)registered.get("id");
        assertEquals(username,registered.get("username")); assertEquals(phone,registered.get("phone"));
        var first=login(username.toUpperCase(Locale.ROOT),secret,200);
        String token=(String)first.get("token");
        assertEquals(id,((Map<?,?>)login(email,secret,200).get("user")).get("id"));
        assertEquals(id,((Map<?,?>)login("0"+phone.substring(3),secret,200).get("user")).get("id"));
        assertEquals(id,((Map<?,?>)login(phone,secret,200).get("user")).get("id"));
        String secondToken=(String)login(username,secret,200).get("token");
        call("GET","/api/v2/account/profile",null,null,401);
        assertEquals(id,call("GET","/api/v2/account/profile?userId="+legacy,null,token,200).get("id"));
        call("GET","/api/v2/teacher/banks",null,token,403);
        call("PATCH","/api/v2/account/profile",Map.of("userId",legacy.toString()),token,400);
        call("PATCH","/api/v2/account/profile",Map.of("role","TEACHER"),token,400);

        expectDatabaseConflict(() -> register(username,email+".other",unusedPhone(),"STUDENT",409));
        expectDatabaseConflict(() -> register("u"+UUID.randomUUID().toString().replace("-","").substring(0,10),email,unusedPhone(),"STUDENT",409));
        expectDatabaseConflict(() -> register("u"+UUID.randomUUID().toString().replace("-","").substring(0,10),UUID.randomUUID()+"@account-test.invalid",phone,"STUDENT",409));
        String teacherName="t"+UUID.randomUUID().toString().replace("-","").substring(0,20);
        var teacher=register(teacherName,UUID.randomUUID()+"@account-test.invalid",unusedPhone(),"TEACHER",201);
        assertEquals("TEACHER",teacher.get("role"));
        String teacherToken=(String)login(teacherName,secret,200).get("token");
        call("GET","/api/v2/student/assignments",null,teacherToken,403);

        var profile=call("GET","/api/v2/account/profile",null,token,200);
        call("PATCH","/api/v2/account/profile",Map.of("email","next-"+email,"expectedUpdatedAt",profile.get("updatedAt"),"currentPassword","incorrect"),token,422);
        assertEquals(email,call("GET","/api/v2/account/profile",null,token,200).get("email"));
        String changedName="Changed fixture";
        var changed=call("PATCH","/api/v2/account/profile",Map.of("displayName",changedName,"expectedUpdatedAt",profile.get("updatedAt")),token,200);
        assertEquals(changedName,changed.get("displayName"));
        for(var field:Map.of("username",teacherName,"email",teacher.get("email"),"phone",teacher.get("phone")).entrySet()) {
            expectDatabaseConflict(() -> call("PATCH","/api/v2/account/profile",Map.of(field.getKey(),field.getValue(),"currentPassword",secret,"expectedUpdatedAt",changed.get("updatedAt")),token,409));
        }
        assertEquals(email,call("GET","/api/v2/account/profile",null,token,200).get("email"));
        var renamed=call("PATCH","/api/v2/account/profile",Map.of("username",username+".new","email","next-"+email,"phone",unusedPhone(),"currentPassword",secret,"expectedUpdatedAt",changed.get("updatedAt")),token,200);
        assertEquals(id,renamed.get("id"));
        call("PATCH","/api/v2/account/profile",Map.of("displayName","stale","expectedUpdatedAt",profile.get("updatedAt")),token,409);
        call("POST","/api/v2/account/password",Map.of("currentPassword","incorrect","newPassword","New-"+secret),token,422);
        call("GET","/api/v2/account/profile",null,token,200);
        call("POST","/api/v2/account/password",Map.of("currentPassword",secret,"newPassword","New-"+secret),token,204);
        call("GET","/api/v2/account/profile",null,token,401);
        call("GET","/api/v2/account/profile",null,secondToken,401);
        login((String)renamed.get("username"),secret,401);
        login((String)renamed.get("username"),"New-"+secret,200);
        passed=true;
    }

    private Map<String,Object> register(String username,String email,String phone,String role,int expected) {
        try{return call("POST","/api/v2/auth/register",Map.of("displayName","Account fixture","username",username,"email",email,"phone",phone,"password",secret,"role",role),null,expected);}
        catch(Exception e){throw new IllegalStateException("Account integration request failed; details withheld",e);}
    }
    private Map<String,Object> login(String identifier,String password,int expected) throws Exception {
        return call("POST","/api/v2/auth/login",Map.of("identifier",identifier,"password",password,"deviceSessionId","account-integration"),null,expected);
    }
    private Map<String,Object> call(String method,String path,Object body,String token,int expected) throws Exception {
        var request=switch(method){case "GET"->get(path);case "PATCH"->patch(path);default->post(path);};
        request.servletPath(path.split("\\?",2)[0]);
        if(token!=null)request.header("Authorization","Bearer "+token);
        if(body!=null)request.contentType("application/json").content(json.writeValueAsBytes(body));
        var response=mvc.perform(request).andReturn().getResponse();
        assertEquals(expected,response.getStatus(),"Unexpected status: "+method+" "+path);
        if(expected==204||response.getContentAsString().isBlank())return Map.of();
        return org.springframework.boot.json.JsonParserFactory.getJsonParser().parseMap(response.getContentAsString());
    }
    @FunctionalInterface private interface DatabaseAction {void run() throws Exception;}
    private void expectDatabaseConflict(DatabaseAction action) throws Exception {
        var connection=DataSourceUtils.getConnection(ds);
        var savepoint=connection.setSavepoint();
        try{action.run();}finally{connection.rollback(savepoint);connection.releaseSavepoint(savepoint);}
    }
    private String unusedPhone(){
        for(int i=0;i<100;i++){String p="+849"+String.format(Locale.ROOT,"%08d",Math.floorMod(UUID.randomUUID().hashCode(),100_000_000));if(Boolean.FALSE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM users WHERE phone_normalized=?)",Boolean.class,p)))return p;}
        throw new IllegalStateException("No free fixture identifier");
    }
    private Map<String,String> snapshot(){
        Map<String,String> result=new TreeMap<>();
        for(String table:new TreeSet<>(V2Readiness.TABLES))result.put(table,jdbc.queryForObject("SELECT count(*)::text||'|'||md5(coalesce(string_agg(id::text,',' ORDER BY id),''))||'|'||md5(coalesce(string_agg(md5(to_jsonb(t)::text),'' ORDER BY id),'')) FROM public."+table+" t",String.class));
        return result;
    }
}
