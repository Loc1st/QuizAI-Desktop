package com.quizai.server.v2.ai;

import org.springframework.jdbc.core.JdbcTemplate;
import com.quizai.server.security.SessionPrincipal;
import java.util.function.Supplier;
import static org.mockito.Mockito.*;

/** Explicit offline boundary double; production always has a real transaction manager/session check. */
final class AiTestTransactions {
    static AiTransactions direct(){
        return new AiTransactions(mock(org.springframework.transaction.PlatformTransactionManager.class),mock(JdbcTemplate.class)){
            @Override <T>T shortWork(Supplier<T> action){return action.get();}
            @Override void session(SessionPrincipal p){}
        };
    }
    @SuppressWarnings("unchecked") static void operations(GeminiClient client){
        when(client.operation(anyInt(),any())).thenAnswer(i->((Supplier<?>)i.getArgument(1)).get());
    }
}
