package com.quizai.server.db;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class V6CatalogCountRegressionTest {
    static Map<String,String> archivedV5()throws Exception{
        var p=new Properties();try(var in=Files.newInputStream(Path.of("src/v2Schema/resources/db/v2-release-v5.properties"))){p.load(in);}
        Map<String,String> objects=new TreeMap<>();p.forEach((k,v)->{if(k.toString().startsWith("object."))objects.put(k.toString().substring(7),v.toString());});return objects;
    }
    @Test void realV5ObjectMapMustNotCountFunctionsAsForeignKeys()throws Exception{
        V2ReleaseManifest.frozen(); // Verify the signed source and archive before using this fixture.
        var objects=archivedV5();
        assertEquals(70,objects.values().stream().filter("f"::equals).count(),"Former guard included 28 functions");
        assertEquals(42,V6CatalogCounts.count(objects,"constraint","f"));
        assertEquals(28,V6CatalogCounts.count(objects,"function",null));
    }
    @Test void v5AndV6ContractsComeFromSignedSqlAndKeepAllCategoriesSeparate()throws Exception{
        var release=V2ReleaseManifest.frozen();
        assertEquals(archivedV5(),V6CatalogCounts.sourceObjects(release,5));
        assertEquals(release.objects(),V6CatalogCounts.sourceObjects(release,6));
        for(int version:List.of(5,6)){
            var objects=V6CatalogCounts.sourceObjects(release,version);var report=new V6DevPreflight.Report();
            V6CatalogCounts.validate(objects,objects,report,"V"+version);
            assertEquals(24,V6CatalogCounts.count(objects,"table",null));
            for(var expected:Map.of("p",24L,"f",42L,"u",28L,"c",version==5?62L:64L).entrySet())assertEquals(expected.getValue().longValue(),V6CatalogCounts.count(objects,"constraint",expected.getKey()));
            assertEquals(28,V6CatalogCounts.count(objects,"function",null));assertEquals(73,V6CatalogCounts.count(objects,"trigger",null));
            assertEquals(version==5?"156":"158",report.values.getProperty("count.V"+version+"_CONSTRAINT_TOTAL.actual"));
        }
    }
    @Test void unrelatedFunctionsAndProceduresCannotInflateFkOrPk()throws Exception{
        var actual=new TreeMap<>(archivedV5());actual.put("function:extra_function","f");actual.put("function:extra_procedure","p");
        assertEquals(42,V6CatalogCounts.count(actual,"constraint","f"));assertEquals(24,V6CatalogCounts.count(actual,"constraint","p"));
        assertThrows(V6DevPreflight.GuardFailure.class,()->V6CatalogCounts.validate(archivedV5(),actual,new V6DevPreflight.Report(),"V5"));
    }
    @Test void allIndependentCountsAreRecordedButBothModesStillRejectFailures()throws Exception{
        var expected=archivedV5();var actual=new TreeMap<>(expected);String fk=actual.entrySet().stream().filter(e->e.getKey().startsWith("constraint:")&&"f".equals(e.getValue())).findFirst().orElseThrow().getKey();actual.remove(fk);
        for(boolean collect:List.of(false,true)){
            var report=new V6DevPreflight.Report(collect);
            if(collect)V6CatalogCounts.validate(expected,actual,report,"V5");
            else assertThrows(V6DevPreflight.GuardFailure.class,()->V6CatalogCounts.validate(expected,actual,report,"V5"));
            assertEquals("42",report.values.getProperty("count.V5_CONSTRAINT_COUNT_f.expected"));assertEquals("41",report.values.getProperty("count.V5_CONSTRAINT_COUNT_f.actual"));
            assertEquals("FAIL",report.values.getProperty("guard.V5_CONSTRAINT_COUNT_f"));assertEquals("PASS",report.values.getProperty("guard.V5_TRIGGER_COUNT"));
            assertThrows(V6DevPreflight.GuardFailure.class,report::rejectFailures);
        }
    }
    @Test void readOnlyCollectionReportsAllTableComponentsAndCannotBecomePass(){
        var report=new V6DevPreflight.Report(true);
        V6DevPreflight.compareFingerprints(Map.of("users","1|"+"a".repeat(32)+"|"+"b".repeat(32)),Map.of("users","2|"+"c".repeat(32)+"|"+"d".repeat(32)),report);
        assertEquals("1",report.values.getProperty("count.TABLE_users_RECORD_COUNT.expected"));assertEquals("2",report.values.getProperty("count.TABLE_users_RECORD_COUNT.actual"));
        for(String component:List.of("RECORD_COUNT","UUID_ORDER_DIGEST","ROW_CONTENT_DIGEST"))assertEquals("FAIL",report.values.getProperty("guard.TABLE_users_"+component));
        assertThrows(V6DevPreflight.GuardFailure.class,report::rejectFailures);
    }
    @Test void numericalCountDiagnosticsDoNotWeakenExactReceiptComparison(){
        var error=assertThrows(V6DevPreflight.GuardFailure.class,()->V6DevPreflight.compareFingerprints(Map.of("users","01|"+"a".repeat(32)+"|"+"b".repeat(32)),Map.of("users","1|"+"a".repeat(32)+"|"+"b".repeat(32)),new V6DevPreflight.Report()));
        assertEquals("TABLE_users_RECORD_COUNT_TEXT",error.code);
    }
    @Test void v5AndV6AreNotInterchangeable()throws Exception{
        var release=V2ReleaseManifest.frozen();var v5=V6CatalogCounts.sourceObjects(release,5);var v6=V6CatalogCounts.sourceObjects(release,6);
        assertThrows(V6DevPreflight.GuardFailure.class,()->V6CatalogCounts.validate(v6,v5,new V6DevPreflight.Report(),"V6"));
        assertThrows(V6DevPreflight.GuardFailure.class,()->V6CatalogCounts.validate(v5,v6,new V6DevPreflight.Report(),"V5"));
    }
}
