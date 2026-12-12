package com.quizai.server.db;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** The single live, read-only pipeline used by preflight and the real DEV deployment. */
final class V6DevPreflight {
    record Snapshot(Map<String,String> data,V2DatabaseRunner.Catalog catalog) { }
    static final class GuardFailure extends IllegalStateException {
        final String code;
        GuardFailure(String code){super(code);this.code=code;}
        GuardFailure(String code,Throwable cause){super(code,cause);this.code=code;}
    }
    @FunctionalInterface interface Read<T>{T get()throws Exception;}
    static final class Report {
        final Properties values=new Properties();
        final boolean collectIndependent;
        Report(){this(false);}
        Report(boolean collectIndependent){
            this.collectIndependent=collectIndependent;
            for(String code:List.of("TEST_EVIDENCE","BACKUP_RECEIPT_JSON","BACKUP_METADATA_HASH_SIZE_SOURCE","BACKUP_ARCHIVE_PG18_TOC","DEV_TARGET_CONFIGURATION","DEV_CONNECT","READ_ONLY_TRANSACTION","TRANSACTION_READ_ONLY","IDENTITY_SCHEMA_QUERY","IDENTITY_ROW","POSTGRESQL_18","HOST_LOOPBACK","PORT_5432","DATABASE_IDENTITY","CURRENT_ROLE","SESSION_ROLE","DATABASE_OWNER","SCHEMA_PUBLIC","SCHEMA_OWNER","SCHEMA_USAGE","SCHEMA_CREATE","NO_UNEXPECTED_SCHEMA_CREATE_GRANT","IDENTITY_UNAMBIGUOUS","ROLE_ATTRIBUTES_QUERY","ROLE_EXISTS","NO_SUPERUSER","NO_CREATEDB","NO_CREATEROLE","NO_REPLICATION","NO_BYPASSRLS","ROLE_CAN_LOGIN","NO_INHERITED_ROLE","NO_UNEXPECTED_DATABASE_CREATE_GRANT","V5_HISTORY_QUERY","ACCEPTED_RELEASE_VERSIONS_6","V5_HISTORY_COUNT","CATALOG_READ_OWNERS_AND_CATEGORIES","V5_CATALOG_OBJECT_KEY_SET","V5_CATALOG_DEFINITIONS","FINGERPRINT_TABLE_SET","LIVE_PREFLIGHT_COMPLETE")) values.setProperty("guard."+code,"NOT_RUN");
            for(int i=1;i<=5;i++)for(String field:List.of("RANK","VERSION","TYPE","SCRIPT","CHECKSUM","SUCCESS"))values.setProperty("guard.V5_HISTORY_"+i+"_"+field,"NOT_RUN");
        }
        void check(String code,boolean valid){status(code,valid?"PASS":"FAIL");if(!valid)throw new GuardFailure(code);}
        void independent(String code,boolean valid){status(code,valid?"PASS":"FAIL");if(!valid&&!collectIndependent)throw new GuardFailure(code);}
        void count(String code,long expected,long actual){
            values.setProperty("count."+code+".expected",Long.toString(expected));values.setProperty("count."+code+".actual",Long.toString(actual));
            values.setProperty("guard."+code,expected==actual?"PASS":"FAIL");
            System.out.println("TASK011_DEV_GUARD="+code+"; EXPECTED="+expected+"; ACTUAL="+actual+"; STATUS="+(expected==actual?"PASS":"FAIL"));
        }
        void requireCount(String code,long expected,long actual){count(code,expected,actual);if(expected!=actual)throw new GuardFailure(code);}
        void rejectFailures(){
            values.stringPropertyNames().stream().filter(k->k.startsWith("guard.")&&"FAIL".equals(values.getProperty(k))).sorted().findFirst().ifPresent(k->{throw new GuardFailure(k.substring(6));});
        }
        <T>T read(String code,Read<T> action)throws Exception{
            try{T result=action.get();status(code,"PASS");return result;}
            catch(GuardFailure e){status(code,"FAIL");throw e;}
            catch(Exception e){
                status(code,"FAIL");
                var state=java.util.regex.Pattern.compile("SQLSTATE=([0-9A-Z]{5})").matcher(V6DevDeployment.sqlFailureSummary(e));
                if(state.find())values.setProperty("sqlstate."+code,state.group(1));
                String detail=switch(Objects.toString(e.getMessage(),"")){
                    case "Duplicate or overloaded catalog object" -> "_DUPLICATE_OBJECT";
                    case "Unexpected non-V2 user object category" -> "_UNEXPECTED_CATEGORY";
                    case "Unexpected object owner" -> "_OBJECT_OWNER";
                    default -> "";
                };
                if(!detail.isEmpty())status(code+detail,"FAIL");
                throw new GuardFailure(code+detail,e);
            }
        }
        void status(String code,String status){values.setProperty("guard."+code,status);System.out.println("TASK011_DEV_GUARD="+code+"; STATUS="+status);}
        void save(Path file)throws Exception{try(var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)){values.store(out,"Guard statuses and aggregate counts only; no row values or fingerprints");}}
    }

    static Snapshot verify(Map<String,String> env,V2ReleaseManifest release,Path test,Map<String,Object> backup,Report report)throws Exception{
        return verify(env,release,test,backup,report,null);
    }
    static Snapshot verify(Map<String,String> env,V2ReleaseManifest release,Path test,Map<String,Object> backup,Report report,Read<Connection> connector)throws Exception{
        for(String type:List.of("p","f","u","c"))report.values.setProperty("guard.V5_CONSTRAINT_COUNT_"+type,"NOT_RUN");
        for(String table:V2SchemaPreparation.inventory().tables()){
            for(String key:List.of("FINGERPRINT_QUERY_","FINGERPRINT_ROW_","FINGERPRINT_FORMAT_"))report.values.setProperty("guard."+key+table,"NOT_RUN");
            for(String key:List.of("RECORD_COUNT","RECORD_COUNT_TEXT","UUID_ORDER_DIGEST","ROW_CONTENT_DIGEST"))report.values.setProperty("guard.TABLE_"+table+"_"+key,"NOT_RUN");
        }
        var target=report.read("DEV_TARGET_CONFIGURATION",()->V2DatabaseRunner.credentials(env,"DEV"));
        Properties options=new Properties();
        options.setProperty("user",env.get("QUIZAI_V2_DEV_DB_USERNAME"));options.setProperty("password",env.get("QUIZAI_V2_DEV_DB_PASSWORD"));
        options.setProperty("ApplicationName","QuizAI-V6-read-only-preflight");options.setProperty("connectTimeout","5");options.setProperty("socketTimeout","90");
        try(Connection c=report.read("DEV_CONNECT",connector!=null?connector:()->DriverManager.getConnection(env.get("QUIZAI_V2_DEV_DB_URL"),options))){
            try {
                c.setReadOnly(true);c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setAutoCommit(false);
                try(var s=c.createStatement()){s.execute("SET LOCAL TIME ZONE 'UTC'");s.execute("SET LOCAL statement_timeout='60s'");}
                report.read("READ_ONLY_TRANSACTION",()->{try(var s=c.createStatement();var r=s.executeQuery("SELECT current_setting('transaction_read_only')='on'")){report.check("TRANSACTION_READ_ONLY",r.next()&&r.getBoolean(1));}return true;});
                identity(c,target.target(),report);
                var history=report.read("V5_HISTORY_QUERY",()->V2DatabaseRunner.history(c));
                verifyV5History(release.history(),history,report);
                var catalog=report.read("CATALOG_READ_OWNERS_AND_CATEGORIES",()->V2DatabaseRunner.catalog(c));
                compareCatalog(V6DevDeployment.catalogDefinitions(test.resolve("before-catalog.properties")),catalog.signatures(),report,"V5_CATALOG");
                V6CatalogCounts.validate(V6CatalogCounts.sourceObjects(release,5),catalog.names(),report,"V5");
                Map<String,String> data=new TreeMap<>();
                for(String table:new TreeSet<>(V2SchemaPreparation.inventory().tables())){
                    String value=report.read("FINGERPRINT_QUERY_"+table,()->{try(var s=c.createStatement();var r=s.executeQuery(fingerprintSql(table))){report.check("FINGERPRINT_ROW_"+table,r.next());return r.getString(1);}});
                    data.put(table,value);
                }
                compareFingerprints(V6DevDeployment.stringMap(backup.get("DataFingerprints")),data,report);
                report.rejectFailures();
                return new Snapshot(Map.copyOf(data),catalog);
            } finally {c.rollback();}
        }
    }

    static void verifyV5History(List<V2DatabaseSafety.History> full,List<V2DatabaseSafety.History> actual,Report report){
        report.requireCount("ACCEPTED_RELEASE_VERSIONS_6",6,full.size());
        report.requireCount("V5_HISTORY_COUNT",5,actual.size());
        for(int i=0;i<5;i++){
            var expected=full.get(i);var row=actual.get(i);String key="V5_HISTORY_"+(i+1)+"_";
            report.check(key+"RANK",row.rank()==i+1&&row.rank()==expected.rank());
            report.check(key+"VERSION",Integer.toString(i+1).equals(row.version())&&expected.version().equals(row.version()));
            report.check(key+"TYPE","SQL".equals(row.type())&&expected.type().equals(row.type()));
            report.check(key+"SCRIPT",expected.script().equals(row.script()));
            report.check(key+"CHECKSUM",row.checksum()!=null&&row.checksum().equals(expected.checksum()));
            report.check(key+"SUCCESS",row.success()&&expected.success());
        }
    }

    static void compareFingerprints(Map<String,String> expected,Map<String,String> actual,Report report){
        report.check("FINGERPRINT_TABLE_SET",expected.keySet().equals(actual.keySet()));
        for(String table:new TreeSet<>(expected.keySet())){
            String[] before=expected.get(table).split("\\|",-1),after=actual.get(table).split("\\|",-1);
            report.check("FINGERPRINT_FORMAT_"+table,before.length==3&&after.length==3);
            report.count("TABLE_"+table+"_RECORD_COUNT",recordCount(table,before[0]),recordCount(table,after[0]));
            if(!report.collectIndependent)report.rejectFailures();
            report.independent("TABLE_"+table+"_RECORD_COUNT_TEXT",before[0].equals(after[0]));
            for(int i=1;i<3;i++)report.independent("TABLE_"+table+"_"+List.of("RECORD_COUNT","UUID_ORDER_DIGEST","ROW_CONTENT_DIGEST").get(i),before[i].equals(after[i]));
            report.values.setProperty("record_count."+table,after[0]);
        }
    }
    private static long recordCount(String table,String value){
        try{return Long.parseLong(value);}catch(NumberFormatException invalid){throw new GuardFailure("FINGERPRINT_RECORD_COUNT_FORMAT_"+table);}
    }
    static void compareCatalog(Map<String,String> expected,Map<String,String> actual,Report report,String prefix){
        report.check(prefix+"_OBJECT_KEY_SET",expected.keySet().equals(actual.keySet()));
        for(var entry:new TreeMap<>(expected).entrySet()){
            if(!entry.getValue().equals(actual.get(entry.getKey()))){
                // Object keys originate from accepted TEST metadata, never from rows/driver messages.
                report.check(prefix+"_DEFINITION_"+entry.getKey().replaceAll("[^A-Za-z0-9_:.-]","_"),false);
            }
        }
        report.check(prefix+"_DEFINITIONS",true);
    }
    static String fingerprintSql(String table){
        if(!table.matches("[a-z_]+"))throw new IllegalArgumentException("Invalid approved table name");
        String row=table.equals("users")?"(to_jsonb(t)-'username_normalized'-'phone_normalized'-'updated_at')":"to_jsonb(t)";
        return "SELECT count(*)::text||'|'||md5(coalesce(string_agg(id::text,',' ORDER BY id),''))||'|'||md5(coalesce(string_agg(md5("+row+"::text),'' ORDER BY id),'')) FROM public."+table+" t";
    }

    private static void identity(Connection c,V2SchemaPreparation.Target target,Report report)throws Exception{
        report.read("IDENTITY_SCHEMA_QUERY",()->{
            try(var s=c.createStatement();var r=s.executeQuery("""
                SELECT current_setting('server_version_num')::int, inet_server_addr()::text, inet_server_port(),
                  current_database(), current_user, session_user, pg_get_userbyid(d.datdba), current_schema(),
                  (pg_get_userbyid(n.nspowner)=current_user OR pg_get_userbyid(n.nspowner)='pg_database_owner'),
                  has_schema_privilege(current_user,'public','USAGE'),has_schema_privilege(current_user,'public','CREATE'),
                  EXISTS(SELECT 1 FROM aclexplode(coalesce(n.nspacl,acldefault('n',n.nspowner))) a
                    WHERE a.privilege_type='CREATE' AND a.grantee NOT IN(d.datdba,(SELECT oid FROM pg_roles WHERE rolname='pg_database_owner')))
                FROM pg_database d JOIN pg_namespace n ON n.nspname='public' WHERE d.datname=current_database()
                """)){
                report.check("IDENTITY_ROW",r.next());
                report.check("POSTGRESQL_18",r.getInt(1)/10000==18);report.check("HOST_LOOPBACK",V2DatabaseSafety.localServerAddress(r.getString(2)));report.check("PORT_5432",r.getInt(3)==5432);
                report.check("DATABASE_IDENTITY",target.database().equals(r.getString(4)));report.check("CURRENT_ROLE",target.database().equals(r.getString(5)));report.check("SESSION_ROLE",target.database().equals(r.getString(6)));
                report.check("DATABASE_OWNER",target.database().equals(r.getString(7)));report.check("SCHEMA_PUBLIC","public".equals(r.getString(8)));report.check("SCHEMA_OWNER",r.getBoolean(9));report.check("SCHEMA_USAGE",r.getBoolean(10));report.check("SCHEMA_CREATE",r.getBoolean(11));report.check("NO_UNEXPECTED_SCHEMA_CREATE_GRANT",!r.getBoolean(12));report.check("IDENTITY_UNAMBIGUOUS",!r.next());
            }return true;
        });
        report.read("ROLE_ATTRIBUTES_QUERY",()->{
            try(var s=c.createStatement();var r=s.executeQuery("""
                SELECT rolsuper,rolcreatedb,rolcreaterole,rolreplication,rolbypassrls,rolcanlogin,
                  EXISTS(SELECT 1 FROM pg_auth_members m WHERE m.member=r.oid OR m.roleid=r.oid),
                  EXISTS(SELECT 1 FROM pg_database d,LATERAL aclexplode(coalesce(d.datacl,acldefault('d',d.datdba))) a
                    WHERE d.datname=current_database() AND a.privilege_type='CREATE' AND a.grantee<>d.datdba)
                FROM pg_roles r WHERE rolname=current_user
                """)){
                report.check("ROLE_EXISTS",r.next());
                for(int i=1;i<=5;i++)report.check(List.of("NO_SUPERUSER","NO_CREATEDB","NO_CREATEROLE","NO_REPLICATION","NO_BYPASSRLS").get(i-1),!r.getBoolean(i));
                report.check("ROLE_CAN_LOGIN",r.getBoolean(6));report.check("NO_INHERITED_ROLE",!r.getBoolean(7));report.check("NO_UNEXPECTED_DATABASE_CREATE_GRANT",!r.getBoolean(8));
            }return true;
        });
    }
}
