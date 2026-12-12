package com.quizai.server.db;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class V6V5HistoryRegressionTest {
    @Test void validV5MustPassTheActualDeploymentPreflightHistoryCall() throws Exception {
        var v5=V2ReleaseManifest.frozen().history().subList(0,5);
        // Regression: the former exact call always failed even with identical V5 input.
        assertThrows(IllegalStateException.class,()->V2DatabaseSafety.history(v5,v5),"The original six-only guard must remain strict and frozen");
        assertDoesNotThrow(()->V6DevPreflight.verifyV5History(V2ReleaseManifest.frozen().history(),v5,new V6DevPreflight.Report()));
    }
    @Test void v5StillRejectsWrongChecksumRankScriptStatusAndAnAlreadyV6Database() throws Exception {
        var full=V2ReleaseManifest.frozen().history();
        assertThrows(V6DevPreflight.GuardFailure.class,()->V6DevPreflight.verifyV5History(full,full,new V6DevPreflight.Report()));
        var original=full.getFirst();
        for(var bad:List.of(new V2DatabaseSafety.History(2,"1","SQL",original.script(),original.checksum(),true),new V2DatabaseSafety.History(1,"1","SQL","other.sql",original.checksum(),true),new V2DatabaseSafety.History(1,"1","SQL",original.script(),0,true),new V2DatabaseSafety.History(1,"1","SQL",original.script(),original.checksum(),false))) {
            var rows=new ArrayList<>(full.subList(0,5));rows.set(0,bad);
            assertThrows(V6DevPreflight.GuardFailure.class,()->V6DevPreflight.verifyV5History(full,rows,new V6DevPreflight.Report()));
        }
    }
}
