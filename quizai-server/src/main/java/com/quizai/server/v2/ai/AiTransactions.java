package com.quizai.server.v2.ai;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;

/** Database work only. Never encloses provider discovery, retry, sleep or generation. */
@Component @Profile({"v2-dev","v2-test"})
public class AiTransactions {
    private final TransactionTemplate transaction;
    private final JdbcTemplate jdbc;
    public AiTransactions(PlatformTransactionManager manager,JdbcTemplate jdbc){
        this.jdbc=jdbc;transaction=new TransactionTemplate(manager);transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);transaction.setTimeout(5);
    }
    <T>T shortWork(Supplier<T> action){return transaction.execute(ignored->action.get());}
    void session(SessionPrincipal p){
        if(!Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM auth_sessions s JOIN users u ON u.id=s.user_id
            WHERE s.id=? AND s.user_id=? AND s.revoked_at IS NULL AND s.expires_at>clock_timestamp()
              AND u.status='ACTIVE' AND u.role=?)
            """,Boolean.class,p.sessionId(),p.userId(),p.role())))throw new ApiException(401,"Phiên đăng nhập AI không còn hiệu lực.");
    }
}
