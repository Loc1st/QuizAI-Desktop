package com.quizai.server.db;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Object type codes have meaning only inside their catalog namespace. */
final class V6CatalogCounts {
    private V6CatalogCounts() { }
    static long count(Map<String,String> objects,String namespace,String type){
        return objects.entrySet().stream().filter(e->e.getKey().startsWith(namespace+":")&&(type==null||type.equals(e.getValue()))).count();
    }
    static Map<String,String> sourceObjects(V2ReleaseManifest release,int version){
        if(version!=5&&version!=6)throw new IllegalArgumentException("Only accepted V5/V6 contracts");
        Map<String,String> objects=new TreeMap<>();
        for(var migration:release.history().subList(0,version))objects.putAll(V2ReleaseManifest.expectedObjects(new String(release.bytes(V2ReleaseManifest.MIGRATIONS.resolve(migration.script())),StandardCharsets.UTF_8)));
        return Map.copyOf(objects);
    }
    static Map<String,String> fromDefinitions(Map<String,String> definitions){
        Map<String,String> objects=new TreeMap<>();
        definitions.forEach((key,definition)->{
            String sql=definition.toUpperCase(Locale.ROOT);String type=null;
            if(key.startsWith("constraint:"))type=sql.startsWith("PRIMARY KEY")?"p":sql.startsWith("FOREIGN KEY")?"f":sql.startsWith("UNIQUE")?"u":sql.startsWith("CHECK")?"c":null;
            else if(key.startsWith("table:"))type=definition.split("\\|",2)[0];
            else if(key.startsWith("function:"))type=sql.startsWith("CREATE OR REPLACE FUNCTION")||sql.startsWith("CREATE FUNCTION")?"f":sql.startsWith("CREATE OR REPLACE PROCEDURE")||sql.startsWith("CREATE PROCEDURE")?"p":null;
            else if(key.startsWith("index:"))type="i";
            else if(key.startsWith("trigger:"))type="t";
            else return; // Column/default/NOT NULL/history signatures are validated separately.
            if(type==null)throw new V6DevPreflight.GuardFailure("CATALOG_DEFINITION_KIND");
            objects.put(key,type);
        });
        return Map.copyOf(objects);
    }
    static void validate(Map<String,String> expected,Map<String,String> actual,V6DevPreflight.Report report,String version){
        for(String type:List.of("p","f","u","c"))report.count(version+"_CONSTRAINT_COUNT_"+type,count(expected,"constraint",type),count(actual,"constraint",type));
        report.count(version+"_CONSTRAINT_TOTAL",countConstraints(expected),countConstraints(actual));
        report.count(version+"_BUSINESS_TABLE_COUNT",count(expected,"table",null),count(actual,"table",null));
        report.count(version+"_FUNCTION_COUNT",count(expected,"function",null),count(actual,"function",null));
        report.count(version+"_TRIGGER_COUNT",count(expected,"trigger",null),count(actual,"trigger",null));
        report.count(version+"_STANDALONE_INDEX_COUNT",count(expected,"index",null),count(actual,"index",null));
        // Complete all independent metadata counts, then fail closed before migration.
        if(!report.collectIndependent)report.rejectFailures();
    }
    private static long countConstraints(Map<String,String> objects){return List.of("p","f","u","c").stream().mapToLong(t->count(objects,"constraint",t)).sum();}
}
