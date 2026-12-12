package com.quizai.server.db;

import org.springframework.boot.json.JsonParserFactory;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.*;

/** Existing official runner's TEST-only additive V6 upgrade; never connects to DEV. */
final class V6AccountUpgrade {
    static void run(Map<String,String> env) throws Exception {
        V2DatabaseSafety.require("AUTHORIZE_TASK011_TEST".equals(env.get("QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION")), "Explicit TEST account upgrade authorization required");
        var target = V2DatabaseRunner.credentials(env, "TEST");
        var release = V2ReleaseManifest.frozen();
        Properties prior = new Properties();
        byte[] archive = Files.readAllBytes(Path.of("src/v2Schema/resources/db/v2-release-v5.properties"));
        V2DatabaseSafety.require(V2ReleaseManifest.sha(archive).equals("ff46071dda7be0ec1a9e4cf77594351a41477e89ff12cfa7fad91ee2a6bf5543"), "Archived V5 release changed");
        prior.load(new java.io.ByteArrayInputStream(archive));
        Map<String,String> oldObjects = new TreeMap<>();
        prior.forEach((k,v) -> { if(k.toString().startsWith("object.")) oldObjects.put(k.toString().substring(7),v.toString()); });
        Path evidence = Path.of(Objects.requireNonNull(env.get("QUIZAI_V2_ACCOUNT_EVIDENCE_DIR"), "Evidence directory required"));
        Files.createDirectories(evidence);
        Map<String,String> before;
        V2DatabaseRunner.Catalog baseline;
        boolean pending;
        System.out.println("TASK011_V6_STAGE=VERIFY_LIVE_TEST_V5_OR_V6_AND_CONFIRMED_CATALOG");
        try (Connection c = target.open()) {
            var history = V2DatabaseRunner.history(c);
            pending = history.size() == 5;
            V2DatabaseSafety.require(pending || history.size() == 6, "Only exact V5 or V6 history accepted");
            V2DatabaseSafety.require(history.equals(release.history().subList(0, history.size())), "Applied migration history/checksum differs");
            baseline = V2DatabaseRunner.catalog(c);
            V2DatabaseSafety.catalog(pending ? oldObjects : release.objects(), baseline.names());
            if (pending) {
                Path report = Path.of(Objects.requireNonNull(env.get("QUIZAI_V2_ACCOUNT_PREFLIGHT_REPORT"), "Confirmed V5 diagnostic report required"));
                String json = Files.readString(report, StandardCharsets.UTF_8).replaceFirst("^\\uFEFF", "");
                var proof = JsonParserFactory.getJsonParser().parseMap(json);
                verifyReport(proof, history);
                @SuppressWarnings("unchecked") Map<String,Object> catalog = (Map<String,Object>) proof.get("Catalog");
                @SuppressWarnings("unchecked") List<Map<String,Object>> checks = (List<Map<String,Object>>) catalog.get("check_constraints");
                Map<String,String> declared = new TreeMap<>();
                checks.forEach(row -> declared.put(row.get("table_name") + ":" + row.get("constraint_name"), row.get("definition") + "|" + row.get("validated")));
                Map<String,String> live = new TreeMap<>();
                try (var s = c.createStatement(); var rows = s.executeQuery("SELECT t.relname,k.conname,pg_get_constraintdef(k.oid,true),k.convalidated FROM pg_constraint k JOIN pg_class t ON t.oid=k.conrelid JOIN pg_namespace n ON n.oid=t.relnamespace WHERE n.nspname='public' AND t.relname<>'flyway_schema_history' AND k.contype='c'")) {
                    while(rows.next()) live.put(rows.getString(1) + ":" + rows.getString(2), rows.getString(3) + "|" + rows.getBoolean(4));
                }
                V2DatabaseSafety.require(live.size() == 62 && declared.equals(live), "Live V5 CHECK definitions differ from owner-confirmed report");
            }
            before = fingerprints(c);
            save(evidence.resolve("before.properties"), before, release);
            saveCatalog(evidence.resolve("before-catalog.properties"), baseline);
        }
        var flyway = V2SchemaPreparation.flywayConfiguration()
                .locations("filesystem:" + release.migrationSnapshot().toString().replace('\\','/'))
                .target("6").dataSource(env.get("QUIZAI_V2_TEST_DB_URL"), env.get("QUIZAI_V2_TEST_DB_USERNAME"), env.get("QUIZAI_V2_TEST_DB_PASSWORD")).load();
        if (pending) {
            System.out.println("TASK011_V6_STAGE=FLYWAY_APPLY_EXACTLY_ONE_PENDING_V6");
            release.unchanged();
            V2DatabaseSafety.require(flyway.info().pending().length == 1, "Only V6 may be pending");
            var result = flyway.migrate();
            V2DatabaseSafety.require(result.migrationsExecuted == 1, "Exactly V6 must be applied");
        }
        var validation = flyway.validateWithResult();
        V2DatabaseSafety.require(validation.validationSuccessful && validation.validateCount == 6 && flyway.info().pending().length == 0, "Java Flyway validation failed");
        System.out.println("TASK011_V6_STAGE=VERIFY_SIX_MIGRATIONS_CATALOG_AND_EXISTING_DATA");
        try (Connection c = target.open()) {
            V2DatabaseSafety.history(release.history(), V2DatabaseRunner.history(c));
            var after = V2DatabaseRunner.catalog(c);
            V2DatabaseSafety.catalog(release.objects(), after.names());
            saveCatalog(evidence.resolve("after-catalog.properties"), after);
            for (var original : baseline.signatures().entrySet()) {
                V2DatabaseSafety.require(original.getValue().equals(after.signatures().get(original.getKey())), "Existing catalog/FK/index signature changed");
            }
            var actual = fingerprints(c);
            V2DatabaseSafety.require(before.equals(actual), "Existing record counts, UUIDs or data changed");
            save(evidence.resolve("after.properties"), actual, release);
            if (pending) try (var s = c.createStatement(); var rows = s.executeQuery("SELECT count(*) FROM users WHERE updated_at IS DISTINCT FROM created_at OR username_normalized IS NOT NULL OR phone_normalized IS NOT NULL")) {
                rows.next(); V2DatabaseSafety.require(rows.getLong(1) == 0, "Backfill differs from approved policy");
            }
        }
        System.out.println("TASK011_V6_STAGE=ROLLBACK_ONLY_CATALOG_AND_IDENTIFIER_ACCEPTANCE");
        V2DatabaseRunner.rollbackAcceptance(target, release, "v2_catalog_check.sql");
        V2DatabaseRunner.rollbackAcceptance(target, release, "v2_account_acceptance.sql");
        release.unchanged();
        Properties receipt = new Properties();
        receipt.setProperty("database", "quizai_v2_test");
        receipt.setProperty("migration", pending ? "V6_APPLIED" : "ALREADY_V6_NO_MIGRATION");
        receipt.setProperty("java_flyway_validation", "PASS");
        receipt.setProperty("existing_data_and_catalog", "PASS");
        receipt.setProperty("release_sha256", release.digest());
        try(var out = Files.newOutputStream(evidence.resolve("migration-pass.properties"), StandardOpenOption.CREATE_NEW)) { receipt.store(out, "TEST only; functional account integration is separate"); }
        System.out.println("V6 TEST migration/Java Flyway validation/catalog/record counts/UUID/FK preservation/rollback SQL PASS. Run real account integration next; DEV remains HOLD.");
    }

    @SuppressWarnings("unchecked")
    static void verifyReport(Map<String,Object> report, List<V2DatabaseSafety.History> history) {
        V2DatabaseSafety.require("quizai_v2_test".equals(report.get("Database")), "Confirmed report must target TEST only");
        Map<String,Object> comparison = (Map<String,Object>) report.get("SourceComparison");
        V2DatabaseSafety.require(comparison != null && Set.copyOf((List<String>)comparison.get("FailedSourceGuards")).equals(Set.of("INTEGRITY_OBJECTS","HISTORY_COUNT","MIGRATION_VERSIONS"))
                && ((List<?>)comparison.get("AppliedMigrationProblems")).isEmpty(), "Report must establish exact V5-only mismatch");
        List<Map<String,Object>> rows = (List<Map<String,Object>>) report.get("FlywayHistory");
        V2DatabaseSafety.require(rows != null && rows.size() == 5 && history.size() == 5, "Exact V5 history required");
        for(int i=0;i<5;i++) {
            var row=rows.get(i); var h=history.get(i);
            V2DatabaseSafety.require(Objects.equals(row.get("version"),h.version()) && Objects.equals(row.get("script"),h.script())
                    && "SQL".equals(row.get("type")) && Boolean.TRUE.equals(row.get("success"))
                    && ((Number)row.get("checksum")).intValue()==h.checksum() && ((Number)row.get("installed_rank")).intValue()==h.rank(), "Report/live history differs");
        }
    }

    /** Only counts and opaque database-side fingerprints leave PostgreSQL, never row contents. */
    private static Map<String,String> fingerprints(Connection c) throws Exception {
        Map<String,String> result = new TreeMap<>();
        for(String table : new TreeSet<>(V2SchemaPreparation.inventory().tables())) {
            String row = table.equals("users") ? "(to_jsonb(t)-'username_normalized'-'phone_normalized'-'updated_at')" : "to_jsonb(t)";
            String sql = "SELECT count(*),md5(coalesce(string_agg(id::text,',' ORDER BY id),'')),md5(coalesce(string_agg(md5("+row+"::text),'' ORDER BY id),'')) FROM public."+table+" t";
            try(var s=c.createStatement();var rows=s.executeQuery(sql)) {rows.next();result.put(table,rows.getLong(1)+"|"+rows.getString(2)+"|"+rows.getString(3));}
        }
        return result;
    }

    private static void save(Path file, Map<String,String> values, V2ReleaseManifest release) throws Exception {
        Properties p = new Properties(); values.forEach((k,v)->p.setProperty("table."+k,v)); p.setProperty("release_sha256",release.digest());
        try(var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)){p.store(out,"Counts and opaque fingerprints only; no personal data");}
    }

    private static void saveCatalog(Path file, V2DatabaseRunner.Catalog catalog) throws Exception {
        Properties p=new Properties();
        catalog.signatures().forEach((k,v)->p.setProperty("definition."+k,v));
        for(String type:List.of("p","f","u","c")) p.setProperty("constraint_count."+type,Long.toString(catalog.names().values().stream().filter(type::equals).count()));
        p.setProperty("business_tables",Long.toString(catalog.names().keySet().stream().filter(k->k.startsWith("table:")).count()));
        p.setProperty("catalog_sha256",catalog.digest());
        try(var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)){p.store(out,"Schema definitions only; no row contents");}
    }
}
