package com.quizai.server.db;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class V6AccountUpgradeTest {
 @Test void confirmedV5ReportCannotAuthorizeDevOrChangedHistory()throws Exception{
  var history=V2ReleaseManifest.snapshot().history().subList(0,5);
  var rows=history.stream().map(h->new java.util.HashMap<String,Object>(Map.of("version",h.version(),"script",h.script(),"type",h.type(),"checksum",h.checksum(),"success",h.success(),"installed_rank",h.rank()))).toList();
  Map<String,Object> report=new java.util.HashMap<>(Map.of("Database","quizai_v2_test","SourceComparison",Map.of("FailedSourceGuards",java.util.List.of("INTEGRITY_OBJECTS","HISTORY_COUNT","MIGRATION_VERSIONS"),"AppliedMigrationProblems",java.util.List.of()),"FlywayHistory",rows));
  assertDoesNotThrow(()->V6AccountUpgrade.verifyReport(report,history));
  report.put("Database","quizai_v2_dev");assertThrows(IllegalStateException.class,()->V6AccountUpgrade.verifyReport(report,history));
  report.put("Database","quizai_v2_test");rows.getFirst().put("checksum",123);assertThrows(IllegalStateException.class,()->V6AccountUpgrade.verifyReport(report,history));
 }
 @Test void accountUpgradeCannotConnectWithoutExplicitTestAuthorization(){assertThrows(IllegalStateException.class,()->V6AccountUpgrade.run(Map.of()));assertThrows(IllegalArgumentException.class,()->V6AccountUpgrade.run(Map.of("QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION","AUTHORIZE_TASK011_TEST")));}
 @Test void currentReleaseAddsOneMigrationAndFourIntegrityObjects()throws Exception{var release=V2ReleaseManifest.snapshot();assertEquals(6,release.history().size());assertEquals("V6__v2_user_profile_login_identifiers.sql",release.history().getLast().script());assertEquals("c",release.objects().get("constraint:users:users_username_normalized_ck"));assertEquals("c",release.objects().get("constraint:users:users_phone_normalized_ck"));assertEquals("i",release.objects().get("index:users_username_uq"));assertEquals("i",release.objects().get("index:users_phone_uq"));assertEquals(24,release.objects().keySet().stream().filter(k->k.startsWith("table:")).count());}
 @Test void additiveMigrationDoesNotInventIdentityDataOrAlterAppliedSql()throws Exception{String sql=Files.readString(Path.of("src/main/resources/db/migration-v2/V6__v2_user_profile_login_identifiers.sql"));assertTrue(sql.contains("UPDATE users SET updated_at = created_at"));assertTrue(sql.contains("WHERE username_normalized IS NOT NULL"));assertTrue(sql.contains("WHERE phone_normalized IS NOT NULL"));assertFalse(sql.matches("(?is).*\\b(DROP|TRUNCATE|DELETE|REPAIR)\\b.*"));assertFalse(sql.contains("SET password_hash"));assertFalse(sql.contains("SET username_normalized"));}
}
