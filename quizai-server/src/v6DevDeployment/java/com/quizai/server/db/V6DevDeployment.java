package com.quizai.server.db;

import com.quizai.server.v2.foundation.V6DevReadiness;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** DEV adapter for the official v2Database task. The accepted TEST release stays immutable. */
public final class V6DevDeployment {
    private static String stage = "OFFLINE_GUARDS";
    private static final String V6 = "V6__v2_user_profile_login_identifiers.sql";
    private static final String AUTHORIZATION = "AUTHORIZE_TASK011_DEV_V6";
    private V6DevDeployment() { }

    public static void main(String[] args) {
        try { run(args, System.getenv()); }
        catch (Exception failure) {
            // Report SQLSTATE categories without printing driver payloads, SQL or nested causes.
            System.err.println("STOP: TASK011 DEV gate=" + stage + "; " + failure.getClass().getSimpleName()
                    + (failure instanceof V6DevPreflight.GuardFailure guard ? "; CODE="+guard.code : "")
                    + sqlFailureSummary(failure)
                    + ". Inspect stage evidence; do not repair, reset or replay a write blindly.");
            System.exit(1);
        }
    }

    static String sqlFailureSummary(Throwable failure) {
        Set<Throwable> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        var pending=new ArrayDeque<Throwable>();pending.add(failure);
        while(!pending.isEmpty()) {
            var current=pending.removeFirst();if(!seen.add(current))continue;
            if(current instanceof SQLException sql) {
                String state=sql.getSQLState();
                if(state!=null&&state.matches("[0-9A-Z]{5}")) {
                    String reason=switch(state) {
                        case "42883" -> "undefined PostgreSQL operator/function; check operand types";
                        case "42804" -> "PostgreSQL datatype mismatch";
                        case "42501" -> "PostgreSQL permission denied";
                        case "42601" -> "SQL syntax error";
                        case "42P01" -> "required schema relation missing";
                        case "42703" -> "required schema column missing";
                        default -> "PostgreSQL operation rejected";
                    };
                    return "; SQLSTATE="+state+"; "+reason;
                }
                if(sql.getNextException()!=null)pending.add(sql.getNextException());
            }
            if(current.getCause()!=null)pending.add(current.getCause());
        }
        return "";
    }

    static void run(String[] args, Map<String,String> env) throws Exception {
        String action = args.length == 1 ? args[0] : "";
        require(Set.of("verifyAcceptedTestEvidence", "verifyDevUpgradeEvidence", "devReadOnlyPreflight", "devAccountUpgrade").contains(action));
        boolean apply = action.equals("devAccountUpgrade");
        if (apply) require(AUTHORIZATION.equals(env.get("QUIZAI_V2_ACCOUNT_DEV_AUTHORIZATION")));
        var release = V2ReleaseManifest.frozen();
        Path test = Path.of(required(env, "QUIZAI_V6_TEST_EVIDENCE")).toRealPath();
        verifyTest(test, release);
        if (action.equals("verifyAcceptedTestEvidence")) {
            System.out.println("TASK011 ACCEPTED TEST EVIDENCE/SOURCE PASS; no database connection, TEST rerun or release refreeze.");
            return;
        }
        Path output = Path.of(required(env, "QUIZAI_V6_DEV_EVIDENCE")).toRealPath();
        Path receiptFile = Path.of(required(env, "QUIZAI_V6_DEV_BACKUP_RECEIPT")).toRealPath();
        Path repository = Path.of("..").toRealPath();
        outsideRepository(receiptFile, repository);
        var diagnostics=new V6DevPreflight.Report(action.equals("devReadOnlyPreflight"));
        V6DevPreflight.Snapshot snapshot;
        try {
            diagnostics.status("TEST_EVIDENCE","PASS");
            var backup=diagnostics.read("BACKUP_RECEIPT_JSON",()->json(receiptFile));
            diagnostics.read("BACKUP_METADATA_HASH_SIZE_SOURCE",()->{verifyBackupMetadata(backup,test,release,repository);return true;});
            diagnostics.read("BACKUP_ARCHIVE_PG18_TOC",()->{verifyArchive(backup,Path.of(required(env,"QUIZAI_V6_PG_RESTORE")));return true;});
            release.unchanged();
            if(action.equals("verifyDevUpgradeEvidence")) {
                System.out.println("TASK011 DEV evidence PASS: accepted TEST/source hashes; backup size/SHA256/PostgreSQL18 TOC. No database connection or migration.");return;
            }
            checkpoint("DEV_IDENTITY_V5_CATALOG_AND_BACKUP_DATA");
            snapshot=V6DevPreflight.verify(env,release,test,backup,diagnostics);
            diagnostics.check("LIVE_PREFLIGHT_COMPLETE",true);
        } finally {diagnostics.save(output.resolve(action.equals("verifyDevUpgradeEvidence")?"offline-evidence-guards.properties":"preflight-guards.properties"));}
        if(action.equals("devReadOnlyPreflight")) {
            save(output.resolve("read-only-preflight-pass.properties"),Map.of("database","quizai_v2_dev","preflight","PASS","transaction_read_only","true","migration_attempted","false","source_release_sha256",release.digest()),"Same guard pipeline as deployment; transaction rolled back");
            System.out.println("TASK011 DEV READ-ONLY PREFLIGHT PASS; no Flyway migrate or business writes. Stop for owner review.");return;
        }
        var before=snapshot.data();var baseline=snapshot.catalog();
        save(output.resolve("before.properties"),before,"Counts and opaque fingerprints only");
        save(output.resolve("before-catalog.properties"),baseline.signatures(),"Schema definitions only");
        var target=V2DatabaseRunner.credentials(env,"DEV");

        var post=new V6DevPreflight.Report();
        try {
        checkpoint("APPLY_ONLY_PENDING_V6");
        release.unchanged();
        var flyway = V2SchemaPreparation.flywayConfiguration()
                .locations("filesystem:" + release.migrationSnapshot().toString().replace('\\','/'))
                .target("6").dataSource(required(env,"QUIZAI_V2_DEV_DB_URL"), required(env,"QUIZAI_V2_DEV_DB_USERNAME"), required(env,"QUIZAI_V2_DEV_DB_PASSWORD")).load();
        var pending = flyway.info().pending();
        post.requireCount("PENDING_MIGRATION_COUNT",1,pending.length);
        post.check("ONLY_PENDING_V6",V6.equals(pending[0].getScript()));
        post.requireCount("EXACTLY_ONE_V6_APPLIED",1,flyway.migrate().migrationsExecuted);

        checkpoint("JAVA_FLYWAY_AND_DATA_PRESERVATION");
        var validation = flyway.validateWithResult();
        post.check("JAVA_FLYWAY_VALIDATION_SUCCESS",validation.validationSuccessful);
        post.requireCount("JAVA_FLYWAY_VALIDATION_COUNT",6,validation.validateCount);
        post.requireCount("PENDING_AFTER_MIGRATION",0,flyway.info().pending().length);
        try (Connection c = post.read("POST_DEV_IDENTITY",target::open)) {
            post.read("V6_HISTORY_EXACT",()->{V2DatabaseSafety.history(release.history(),V2DatabaseRunner.history(c));return true;});
            var actual = post.read("V6_CATALOG_READ",()->V2DatabaseRunner.catalog(c));
            post.read("V6_CATALOG_INVENTORY",()->{V2DatabaseSafety.catalog(release.objects(),actual.names());return true;});
            V6CatalogCounts.validate(V6CatalogCounts.sourceObjects(release,6),actual.names(),post,"V6");
            V6DevPreflight.compareCatalog(catalogDefinitions(test.resolve("after-catalog.properties")),actual.signatures(),post,"V6_CATALOG");
            for (var old : baseline.signatures().entrySet()) post.check("OLD_DEFINITION_"+old.getKey().replaceAll("[^A-Za-z0-9_:.-]","_"),old.getValue().equals(actual.signatures().get(old.getKey())));
            var after = fingerprints(c);
            V6DevPreflight.compareFingerprints(before,after,post);
            save(output.resolve("after.properties"), after, "Existing data/UUIDs preserved; new users columns excluded");
            save(output.resolve("after-catalog.properties"), actual.signatures(), "Schema definitions only");
            try (var s=c.createStatement(); var r=s.executeQuery("SELECT count(*) FROM public.users WHERE updated_at IS DISTINCT FROM created_at OR username_normalized IS NOT NULL OR phone_normalized IS NOT NULL")) {
                post.check("USERS_V6_BACKFILL_RESULT",r.next());
                post.requireCount("USERS_V6_BACKFILL",0,r.getLong(1));
            }
        }
        checkpoint("PRODUCTION_READINESS_GUARD");
        post.read("PRODUCTION_READINESS",()->{V6DevReadiness.verify(new DriverManagerDataSource(required(env,"QUIZAI_V2_DEV_DB_URL"), required(env,"QUIZAI_V2_DEV_DB_USERNAME"), required(env,"QUIZAI_V2_DEV_DB_PASSWORD")));return true;});
        release.unchanged();
        save(output.resolve("dev-migration-pass.properties"), Map.of(
                "database","quizai_v2_dev", "migration","V6_APPLIED", "java_flyway_validation","PASS",
                "production_readiness_guard","PASS", "business_tables","24", "successful_sql_migrations","6",
                "check_constraints","64", "existing_data_uuid_fk_preservation","PASS",
                "source_release_sha256",release.digest(), "source_v6_sha256",V2ReleaseManifest.sha(release.bytes(V2ReleaseManifest.MIGRATIONS.resolve(V6)))), "Owner-executed DEV migration; no fixtures or application traffic");
        checkpoint("PASS");
        System.out.println("TASK011 DEV PASS: V6 only; tables24/history6/CHECK64; users columns; Java Flyway and production readiness; existing data/UUID/FKs preserved. Runtime/GUI acceptance is separate.");
        } finally {post.save(output.resolve("post-migration-guards.properties"));}
    }

    static void verifyTest(Path test, V2ReleaseManifest release) throws Exception {
        var summary = json(test.resolve("summary.json"));
        require("quizai_v2_test".equals(summary.get("Database")));
        for (String gate : List.of("Offline","Migration","AccountIntegration")) require("PASS".equals(summary.get(gate)));
        require(release.digest().equals(summary.get("SourceReleaseSha256")));
        require(release.digest().equals(fileSha(V2ReleaseManifest.FILE)));
        require(V2ReleaseManifest.sha(release.bytes(V2ReleaseManifest.MIGRATIONS.resolve(V6))).equals(summary.get("SourceV6Sha256")));
        var migration=properties(test.resolve("migration-pass.properties"));
        var account=properties(test.resolve("account-integration-pass.properties"));
        require("quizai_v2_test".equals(migration.getProperty("database")) && "quizai_v2_test".equals(account.getProperty("database")));
        for(String key:List.of("java_flyway_validation","existing_data_and_catalog")) require("PASS".equals(migration.getProperty(key)));
        require(release.digest().equals(migration.getProperty("release_sha256")));
        for(String key:List.of("java_readiness","postgres_account_mvc_security","transaction_rollback_and_existing_ids")) require("PASS".equals(account.getProperty(key)));
        var data=properties(test.resolve("before.properties"));
        require(data.equals(properties(test.resolve("after.properties"))) && release.digest().equals(data.getProperty("release_sha256")));
        require(data.stringPropertyNames().stream().filter(k->k.startsWith("table.")).count()==24);
        for(String table:V2SchemaPreparation.inventory().tables()) require(validFingerprint(data.getProperty("table."+table)));
        var before=properties(test.resolve("before-catalog.properties"));
        var after=properties(test.resolve("after-catalog.properties"));
        require("24".equals(before.getProperty("business_tables")) && "24".equals(after.getProperty("business_tables")));
        require("62".equals(before.getProperty("constraint_count.c")) && "64".equals(after.getProperty("constraint_count.c")));
        // Historical TEST summaries counted the letter f across multiple namespaces.
        // Preserve that evidence; derive authoritative kinds/counts from its definitions and signed SQL.
        for(int version:List.of(5,6)){
            var expected=V6CatalogCounts.sourceObjects(release,version);
            var actual=V6CatalogCounts.fromDefinitions(catalogDefinitions(test.resolve(version==5?"before-catalog.properties":"after-catalog.properties")));
            require(expected.equals(actual));
            V6CatalogCounts.validate(expected,actual,new V6DevPreflight.Report(),"ACCEPTED_TEST_V"+version);
        }
    }

    static void verifyBackupMetadata(Map<String,Object> backup, Path test, V2ReleaseManifest release, Path repository) throws Exception {
        require("quizai_v2_dev".equals(backup.get("Database")) && "5".equals(backup.get("BeforeVersion")) && "PASS".equals(backup.get("PgRestoreList")));
        require(Path.of((String)backup.get("TestEvidence")).toRealPath().equals(test));
        require(release.digest().equals(backup.get("SourceReleaseSha256")));
        require(V2ReleaseManifest.sha(release.bytes(V2ReleaseManifest.MIGRATIONS.resolve(V6))).equals(backup.get("SourceV6Sha256")));
        Path archive=Path.of((String)backup.get("Backup")).toRealPath();
        outsideRepository(archive,repository);
        verifyFile(archive,((Number)backup.get("Bytes")).longValue(),(String)backup.get("Sha256"));
        var data=stringMap(backup.get("DataFingerprints"));
        require(data.keySet().equals(V2SchemaPreparation.inventory().tables()));
        data.values().forEach(value->require(validFingerprint(value)));
    }

    static void verifyFile(Path archive, long bytes, String sha) throws Exception {
        require(Files.isRegularFile(archive) && bytes >= 1024 && Files.size(archive) == bytes && fileSha(archive).equals(sha));
    }

    private static void verifyArchive(Map<String,Object> backup, Path tool) throws Exception {
        checkpoint("BACKUP_POSTGRESQL18_TOC");
        require(Files.isRegularFile(tool) && tool.getFileName().toString().equalsIgnoreCase("pg_restore.exe"));
        Path archive=Path.of((String)backup.get("Backup")).toRealPath();
        Path version=Files.createTempFile(archive.getParent(),"v6-pg-restore-version-",".local.txt");
        var p=new ProcessBuilder(tool.toString(),"--version").redirectErrorStream(true).redirectOutput(version.toFile()).start();
        if (!p.waitFor(30,TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IllegalStateException(); }
        require(p.exitValue()==0 && Files.readString(version).matches("(?s).*\\b18\\..*"));
        Path toc=Files.createTempFile(archive.getParent(),"v6-revalidated-toc-",".local.txt");
        Path errors=Files.createTempFile(archive.getParent(),"v6-pg-restore-error-",".local.txt");
        p=new ProcessBuilder(tool.toString(),"--list","--file="+toc,archive.toString()).redirectError(errors.toFile()).start();
        if (!p.waitFor(30,TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IllegalStateException(); }
        require(p.exitValue()==0);
        String entries=Files.readString(toc);
        require(entries.contains("TABLE public users ") && entries.contains("TABLE public flyway_schema_history "));
        verifyFile(archive,((Number)backup.get("Bytes")).longValue(),(String)backup.get("Sha256"));
    }

    private static Map<String,String> fingerprints(Connection c) throws Exception {
        // Match psql backup fingerprints regardless of the JVM/server default timezone.
        try(var s=c.createStatement()){s.execute("SET TIME ZONE 'UTC'");s.execute("SET statement_timeout='60s'");}
        Map<String,String> result=new TreeMap<>();
        for(String table:new TreeSet<>(V2SchemaPreparation.inventory().tables())) {
            try(var s=c.createStatement();var r=s.executeQuery(V6DevPreflight.fingerprintSql(table))) {
                require(r.next()); result.put(table,r.getString(1));
            }
        }
        return result;
    }

    static void outsideRepository(Path file,Path repository) throws Exception { require(!file.toRealPath().startsWith(repository.toRealPath())); }
    static Map<String,String> catalogDefinitions(Path path) throws Exception {
        Map<String,String> result=new TreeMap<>();
        properties(path).forEach((k,v)->{if(k.toString().startsWith("definition."))result.put(k.toString().substring(11),v.toString());});
        require(!result.isEmpty()); return result;
    }
    @SuppressWarnings("unchecked") static Map<String,String> stringMap(Object value) {require(value instanceof Map<?,?>);return (Map<String,String>)value;}
    static Map<String,Object> json(Path path) throws Exception {return JsonParserFactory.getJsonParser().parseMap(Files.readString(path,StandardCharsets.UTF_8).replaceFirst("^\\uFEFF",""));}
    private static Properties properties(Path path) throws Exception {var p=new Properties();try(var in=Files.newInputStream(path)){p.load(in);}return p;}
    private static String required(Map<String,String> env,String key) {String value=env.get(key);require(value!=null&&!value.isBlank());return value;}
    static String fileSha(Path path) throws Exception {
        var digest=MessageDigest.getInstance("SHA-256");
        try(InputStream in=Files.newInputStream(path)){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)digest.update(buffer,0,n);}
        return HexFormat.of().formatHex(digest.digest());
    }
    private static void save(Path path,Map<String,String> values,String note) throws Exception {
        var p=new Properties();values.forEach(p::setProperty);
        try(var out=Files.newOutputStream(path,StandardOpenOption.CREATE_NEW)){p.store(out,note);}
    }
    private static void require(boolean condition) {V2DatabaseSafety.require(condition,"DEV upgrade gate rejected");}
    private static boolean validFingerprint(String value) {return value!=null&&value.matches("[0-9]+\\|[a-f0-9]{32}\\|[a-f0-9]{32}");}
    private static void checkpoint(String value) {stage=value;System.out.println("TASK011_DEV_STAGE="+value);}
}
