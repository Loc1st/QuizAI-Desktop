# TASK-011 — Read-only readiness diagnosis (2026-12-10)

## Evidence currently available

The entire 136-line `.gradle/task004/runtime-20261210T214424960/backend.stdout.log` was inspected. `backend.stderr.log` is empty. Java21.0.13 launched the bootJar with `v2-dev`; Hikari started at21:44:35.908 and was closed at21:44:36.046. The datasource factory then rejected startup. `V2Configuration.java:50` deliberately replaces the original readiness exception, so this log alone cannot identify which individual predicate failed. This is not evidence of an AccountController implementation failure.

Current source requires24 business tables; PK24/FK42/UQ28/CHECK64;73 enabled user triggers;28 owned functions; six successful SQL migrations with versions1–6; dedicated database/role/owner and public schema identity; no foreign relation owners or unexpected schemas; then Flyway validation of six migrations.

The preceding TASK-011 checkpoint records no real V6 TEST acceptance. That historical status does not establish today's TEST/DEV version. A V5 database would fail INTEGRITY_OBJECTS (CHECK62), HISTORY_COUNT (5), and MIGRATION_VERSIONS (missing6), assuming its identity/owners and other catalog objects are otherwise correct. **This remains a hypothesis until the live read-only report is supplied.**

IDE discovery returned no configured datasource. A single no-prompt psql read-only connection attempt to the dedicated DEV role returned `fe_sendauth: no password supplied`, exit2. No database queries ran through that attempt. No credentials were searched for or printed, and no version/owner conclusion is claimed.

## User-selected next action

The owner chose to run the diagnostic locally and enter the dedicated passwords at the Terminal. Run this complete command block from PowerShell; it uses the script already present in the shared repository:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\quizai-server\Invoke-V2ReadinessDiagnostics.ps1'
```

The execution-policy override applies only to the child process. No permanent policy or IDE setting is changed. It prompts separately for `quizai_v2_dev` and `quizai_v2_test`; do not enter an administrative role's password or send any password/HMAC key into chat.

The script finds psql, ignores psqlrc and password-file fallback, sets libpq's default transaction to read-only, and runs an explicit repeatable-read/read-only transaction on each exact loopback target. It queries only catalogs and Flyway history. It does not select users rows, hashes, tokens, HMAC keys, or learning data. All CHECK definitions and users column/index metadata are collected. The source contract is parsed from V2Readiness.java; unknown source shapes stop the diagnostic instead of guessing. Applied scripts/CRC32 are compared with local migrations and bootJar migrations, when exactly one bootJar is available. CRC calculation matches Flyway's UTF-8/BOM/newline rules; SHA/checksum expectations and database history are never edited.

Reports go to `.gradle/task011-readiness-diagnostics/<timestamp>/`. Console output contains the exact failing source predicates, applied-migration mismatch labels, three users columns, users CHECK definitions and report paths. JSON also contains all catalog CHECK definitions and complete Flyway history. On authentication/catalog failure, the target is reported as uninspected and no V5/V6 conclusion is made. The script restores the caller's PG environment and clears temporary password material in finally blocks.

These are metadata/CRC comparisons, **not an invocation of Java Flyway validate or a successful backend startup**. A match on all script checks still requires checking the actual running artifact and startup. Source, packaged resources and database disagreement are reported separately.

After the user supplies the report: confirm the actual failing predicates; if DEV is V5, prepare TEST V6 acceptance, DEV backup/restore-verification planning and the controlled DEV upgrade for a separate owner confirmation. Do not execute DEV migration, provision databases or run the combined historical deployment launcher during this stage.

## Demo launcher review

`Invoke-V2MvpDemo.ps1` has the TASK-011 registration fields and `/api/v2/auth/login` identifier contract, and it reuses the supplied HMAC key. It is **not yet fully compatible for reliable E2E resume**: its `Invoke-DemoApi` creation-cache regular expression still matches `/api/auth/register` rather than `/api/v2/auth/register`. New registrations therefore bypass the encrypted creation checkpoint, and a rerun can hit409 or blindly replay an ambiguous creation. Legacy demo checkpoints also lack an explicit V6 contract/phone-input version. These must be addressed before real TASK-011 E2E acceptance; the demo was not run or modified during this diagnostic stage.

## Verification

Six PowerShell5.1/JUnit fixture tests pass: source parsing and fail-closed behavior; V5's three exact mismatches; V6 success vs missing history/wrong owner/changed CRC; signed Flyway CRC/BOM/newline compatibility; read-only SQL scope; and a complete invocation with fake psql, hidden prompt, both targets, sanitized reports and environment/HMAC preservation. The full-invocation fixture creates reports only in JUnit's temporary directory and never opens PostgreSQL.

Focused evidence: `build/task011-readonly-diagnostics-tests.log`, exit0. Broader backend build/check: `build/task011-readonly-diagnostics-server-build.log`, exit1/43s;174 server tests,171 PASS and the same3 historical CRLF failures (FullSchemaSourceContractTest, LocalDatabaseDeploymentTest, P2ASourceContractTest);64/64 offline V2 schema tests PASS. `bootJar` remained UP-TO-DATE. The packaged migration reader was additionally run offline against that bootJar and found exactlyV1–V6 with the same six Flyway CRC values as local SQL. No GUI work, real database migration, HMAC modification, Gemini activation, commit or push.
