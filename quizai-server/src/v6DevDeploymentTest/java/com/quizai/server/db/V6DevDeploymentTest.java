package com.quizai.server.db;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class V6DevDeploymentTest {
    @TempDir Path temporary;
    private V2ReleaseManifest release;
    private static final String EMPTY="0|d41d8cd98f00b204e9800998ecf8427e|d41d8cd98f00b204e9800998ecf8427e";
    private final JsonMapper json=JsonMapper.builder().build();
    @BeforeEach void acceptedSource() throws Exception {release=V2ReleaseManifest.frozen();}

    @Test void devCannotRunWithoutFreshExplicitAuthorization() {
        assertThrows(IllegalStateException.class,()->V6DevDeployment.run(new String[]{"devAccountUpgrade"},Map.of()));
        assertThrows(IllegalStateException.class,()->V6DevDeployment.run(new String[]{"deploy"},Map.of()));
    }
    @Test void sqlStateIsReportedWithoutExposingDriverPayloads() {
        var sql=new java.sql.SQLException("fixture-private-value","42883");
        String summary=V6DevDeployment.sqlFailureSummary(new IllegalStateException(sql));
        assertTrue(summary.contains("SQLSTATE=42883"));assertTrue(summary.contains("operator/function"));assertFalse(summary.contains("fixture-private-value"));
        var chained=new java.sql.SQLException("private outer");chained.setNextException(new java.sql.SQLException("private inner","42501"));
        assertTrue(V6DevDeployment.sqlFailureSummary(chained).contains("SQLSTATE=42501"));
        assertEquals("",V6DevDeployment.sqlFailureSummary(new IllegalStateException("fixture-private-value")));
    }
    @Test void testReceiptsMustAllPassAndReferenceIdenticalRelease() throws Exception {
        Path test=testFixture();
        assertDoesNotThrow(()->V6DevDeployment.verifyTest(test,release));
        var summary=V6DevDeployment.json(test.resolve("summary.json"));
        summary.put("AccountIntegration","NOT_RUN");writeJson(test.resolve("summary.json"),summary);
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyTest(test,release));
        summary.put("AccountIntegration","PASS");summary.put("SourceReleaseSha256","0".repeat(64));writeJson(test.resolve("summary.json"),summary);
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyTest(test,release));
    }
    @Test void v6DriftAndMissingRollbackEvidenceCannotReuseTestPass() throws Exception {
        Path test=testFixture();
        var summary=V6DevDeployment.json(test.resolve("summary.json"));
        summary.put("SourceV6Sha256","0".repeat(64));writeJson(test.resolve("summary.json"),summary);
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyTest(test,release));
        Path second=testFixture();Files.writeString(second.resolve("after.properties"),"changed=true\n");
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyTest(second,release));
    }
    @Test void backupIsBoundToTestSourceSizeHashAndAllExistingTables() throws Exception {
        Path test=testFixture(), archive=temporary.resolve("private-fixture.bin");
        Files.write(archive,new byte[2048]);
        var backup=backup(test,archive);
        assertDoesNotThrow(()->V6DevDeployment.verifyBackupMetadata(backup,test,release,Path.of("..")));
        backup.put("Database","quizai_v2_test");
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyBackupMetadata(backup,test,release,Path.of("..")));
        backup.put("Database","quizai_v2_dev");backup.put("DataFingerprints",Map.of());
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyBackupMetadata(backup,test,release,Path.of("..")));
    }
    @Test void archiveTamperingAndTruncationFailBeforeMigration() throws Exception {
        Path file=temporary.resolve("archive-fixture.bin");byte[] bytes=new byte[2048];Files.write(file,bytes);
        String sha=V6DevDeployment.fileSha(file);
        assertDoesNotThrow(()->V6DevDeployment.verifyFile(file,2048,sha));
        bytes[2047]=1;Files.write(file,bytes);
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyFile(file,2048,sha));
        Files.write(file,new byte[100]);
        assertThrows(IllegalStateException.class,()->V6DevDeployment.verifyFile(file,2048,sha));
    }
    @Test void privateArchiveMustResolveOutsideRepository() {
        assertThrows(IllegalStateException.class,()->V6DevDeployment.outsideRepository(Path.of("build"),Path.of("..")));
        assertDoesNotThrow(()->V6DevDeployment.outsideRepository(temporary,Path.of("..")));
    }

    private Path testFixture() throws Exception {
        Path test=Files.createDirectory(temporary.resolve(UUID.randomUUID().toString()));
        writeJson(test.resolve("summary.json"),new HashMap<>(Map.of("Database","quizai_v2_test","Offline","PASS","Migration","PASS","AccountIntegration","PASS","SourceReleaseSha256",release.digest(),"SourceV6Sha256",v6())));
        writeProps(test.resolve("migration-pass.properties"),Map.of("database","quizai_v2_test","java_flyway_validation","PASS","existing_data_and_catalog","PASS","release_sha256",release.digest()));
        writeProps(test.resolve("account-integration-pass.properties"),Map.of("database","quizai_v2_test","java_readiness","PASS","postgres_account_mvc_security","PASS","transaction_rollback_and_existing_ids","PASS"));
        Map<String,String> data=new TreeMap<>();data.put("release_sha256",release.digest());fingerprints().forEach((k,v)->data.put("table."+k,v));
        writeProps(test.resolve("before.properties"),data);writeProps(test.resolve("after.properties"),data);
        for(int version:List.of(5,6)){
            Map<String,String> catalog=new TreeMap<>();catalog.put("business_tables","24");catalog.put("constraint_count.c",version==5?"62":"64");
            V6CatalogCounts.sourceObjects(release,version).forEach((key,type)->{
                String definition=key.startsWith("constraint:")?switch(type){case "p"->"PRIMARY KEY (id)";case "f"->"FOREIGN KEY (id) REFERENCES fixture(id)";case "u"->"UNIQUE (id)";default->"CHECK (true)";}:key.startsWith("table:")?"r|p|false|false":key.startsWith("function:")?"CREATE OR REPLACE FUNCTION fixture()":key.startsWith("trigger:")?"CREATE TRIGGER fixture":"CREATE INDEX fixture";
                catalog.put("definition."+key,definition);
            });
            writeProps(test.resolve(version==5?"before-catalog.properties":"after-catalog.properties"),catalog);
        }
        return test;
    }
    private Map<String,Object> backup(Path test,Path archive)throws Exception {
        Map<String,Object> backup=new HashMap<>();backup.put("Database","quizai_v2_dev");backup.put("BeforeVersion","5");backup.put("PgRestoreList","PASS");backup.put("TestEvidence",test.toString());backup.put("Backup",archive.toString());backup.put("Bytes",Files.size(archive));backup.put("Sha256",V6DevDeployment.fileSha(archive));backup.put("SourceReleaseSha256",release.digest());backup.put("SourceV6Sha256",v6());backup.put("DataFingerprints",fingerprints());return backup;
    }
    private Map<String,String> fingerprints()throws Exception {Map<String,String> m=new TreeMap<>();V2SchemaPreparation.inventory().tables().forEach(t->m.put(t,EMPTY));return m;}
    private String v6(){return V2ReleaseManifest.sha(release.bytes(V2ReleaseManifest.MIGRATIONS.resolve("V6__v2_user_profile_login_identifiers.sql")));}
    private void writeJson(Path path,Object value)throws Exception {Files.writeString(path,json.writeValueAsString(value));}
    private void writeProps(Path path,Map<String,String> values)throws Exception {var p=new Properties();values.forEach(p::setProperty);try(var out=Files.newOutputStream(path)){p.store(out,"Synthetic offline fixture; never runtime acceptance");}}
}
