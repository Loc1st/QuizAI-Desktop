# DEV preflight root cause — 2026-12-11

The failed owner run is `.gradle/task011-v6-dev/20261211T124611091-e9ef6cc9ce0a4f8da05792e22b1c59a9/`. Offline backup evidence passed; the live stage failed with IllegalStateException before `APPLY_ONLY_PENDING_V6`. That run did not reach Flyway migrate. Its old log does not identify the first assertion and cannot establish fingerprint mismatch.

## Proven code defect

The original DEV adapter called:

```java
V2DatabaseSafety.history(release.history().subList(0, 5), V2DatabaseRunner.history(c));
```

`V2DatabaseSafety.java:37` requires `expected.size() == 6 && expected.equals(actual)`. The expected prefix has size5, so this predicate is false for **every** actual history, including an exact valid V5 database. It throws before catalog comparison and fingerprint collection. An offline regression reproduced this exact call with identical V5 lists and failed with the same IllegalStateException (`build/task011-v5-preflight-red.log`). This is a definite blocker in the old path. Because connection/identity checks preceded it and the old log lacked guard detail, the log alone cannot exclude an earlier identity assertion in that particular run; the new live read-only preflight establishes all real conditions explicitly.

The frozen six-only guard is unchanged. The DEV adapter now uses `V6DevPreflight.verifyV5History`: require a six-version accepted source release, exactly five installed rows, then independently match every rank/version/type/script/checksum/success against the signed V1–V5 prefix. Postmigration still calls the strict six-version guard. No checksum, migration or startup guard changes.

## Old live-stage assertion audit

| Call | Possible rejection before migration |
|---|---|
| target configuration | Missing variables or nonexact dedicated localhost DEV URL/login; IllegalArgumentException |
| target.open / identity | Missing/ambiguous public-schema identity; wrong PostgreSQL18/host/port, database/current/session role/owner, schema owner/USAGE/CREATE, unexpected CREATE grant |
| role | Missing login role, elevated attributes, NOLOGIN, role memberships, unexpected database CREATE grants |
| history | **Definite bug:** five expected rows passed to a six-only validator; malformed/history/checksum mismatch otherwise |
| catalog | Duplicate/overloaded objects, unexpected categories, foreign owners; signature key/value mismatch against the accepted TEST V5 catalog |
| fingerprint | Missing aggregate row or mismatched table/count/UUID/content digest; not established by the old log |
| evidence save | I/O or existing-file error, not the reported IllegalStateException; old run has no before-snapshot files |

SQL exceptions are reported separately by SQLSTATE, without driver payloads. The new report identifies each guarded condition as PASS/FAIL/NOT_RUN. An unsafe prerequisite failure stops further checks; NOT_RUN is never treated as PASS.

## Fingerprint compatibility review

- Same approved24 tables, row count, UUID text ordered by UUID `id`, and server-side MD5 of ordered row digests. No personal rows/password hashes are fetched by Java or PowerShell.
- Both sessions use UTC. `to_jsonb(t)::text` is rendered inside PostgreSQL; client encoding does not change the digest input. Empty tables coalesce to the same empty string. SQL NULL values use PostgreSQL JSONB null in both paths.
- Java excludes exactly the three new users columns for before/after V6 comparison. On V5 those keys do not exist, so subtraction leaves the same JSONB row as the PowerShell query.
- JDBC reads the aggregate text with getString. The PowerShell-generated receipt serializes each fingerprint as a JSON string; the Java parser preserves that string. Migration checksum remains Integer from the integer history column; nullable checksums fail explicitly.
- A new test executes the actual PowerShell Get-DevFingerprints function with a mocked query boundary, compares all24 generated SELECT expressions against the Java SQL builder, checks UTC/read-only/ROLLBACK and parses the actual PowerShell JSON with the Java parser. It passes. This proves the client contract, not live data equality. Actual current DEV/backup equality awaits the read-only run.

No fingerprint algorithm was changed or validation removed. A mismatch reports only the approved table name and RECORD_COUNT, UUID_ORDER_DIGEST or ROW_CONTENT_DIGEST; digest values and row data are omitted.

## Existing evidence and backup

The existing receipt is `quizai_v2_dev-before-v6-20261211T124512642-6d4388eb6bde403a95250ddb889b848c.backup.json` under the private local backup directory. Read-only checks confirmed archive existence/recorded bytes/SHA256, PostgreSQL18 pg_restore --list success, users/history TOC entries,24 valid fingerprint strings and matching accepted V6/release SHA. No archive, receipt or old evidence file was modified; no new dump was made. Recovery verification is TOC-level only, not a restore test. Backup freshness relative to current DEV is still a live preflight condition, not assumed.

TEST artifacts remain valid, with V6 SHA `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a` and frozen release SHA `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`. The fixed files belong to the operator adapter outside the accepted frozen source set. No PostgreSQL TEST rerun/refreeze is needed or performed.

## Live read-only execution

Use the block at the top of MIGRATION_AND_DEPLOYMENT.md. Both deployment and `-ReadOnlyPreflight` call the identical `V6DevPreflight.verify` pipeline. It sets JDBC readOnly, REPEATABLE_READ, autoCommit=false, verifies transaction_read_only=on, and always rolls back. The read-only action returns before Flyway construction/migrate and never creates business fixtures. File output consists of new guard reports/TOC metadata; existing artifacts remain intact.

Evidence: new `.gradle/task011-v6-dev/<run>/summary.json`, `02-dev-read-only-preflight.log`, `preflight-guards.properties` and, on complete success, `read-only-preflight-pass.properties`. MigrationAndReadiness stays NOT_RUN. Any future apply also requires an existing matching live read-only PASS and reruns the same pipeline before migration. No next migration command is supplied until that real PASS is reviewed.

Final offline source verification:19/19 DEV operator tests,14/14 existing operator fixtures and67/67 schema tests PASS; backend assemble and accepted TEST artifact verification exit0. Logs: `build/task011-read-only-preflight-verification.log`, `build/task011-read-only-operator-regression.log`. These results do not establish current live DEV/backup equality; only the owner's read-only execution can do that with the existing password.
