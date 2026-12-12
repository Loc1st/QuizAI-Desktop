# Controlled deployment

## Catalog count hotfix — 2026-12-11

The latest owner preflight proved identity/history/catalog definitions PASS. The FK-count failure was a Java namespace error:42 constraints plus28 functions were counted as70 because both catalogs use f. Expected42 is proved from signed V5 migrations and remains unchanged. V5/V6 now share namespace-aware counters, source-derived expectations and expected/actual diagnostics; safe independent read-only checks collect before the final decision. Any failure still blocks migration. See [count audit](V5_CONSTRAINT_COUNT_ROOT_CAUSE.md).

The existing backup/receipt and TEST evidence remain valid for integrity/source checks and have not been edited. Do not create a new backup. Run only the READ-ONLY block immediately below; it reuses the full deployment pipeline and determines current data freshness. Stop before migration even if this local source verification passes.

## Current action: DEV preflight READ-ONLY — 2026-12-11

**Migration HOLD. Do not retry the old apply commands. Keep the existing backup and receipt.** The old adapter called a six-only migration-history guard with five expected versions, a deterministic V5 rejection. It is fixed in the adapter without modifying the frozen validator or release. Full evidence/assertion/compatibility audit: [DEV_PREFLIGHT_ROOT_CAUSE.md](DEV_PREFLIGHT_ROOT_CAUSE.md).

Existing backup bytes/SHA256/TOC and TEST/source hashes were verified read-only. No evidence or receipt was altered and no replacement backup was created. Current DEV data freshness must still pass the live pipeline. Stop other DEV writers, then run only:

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$receipt = Join-Path $env:LOCALAPPDATA 'QuizAI/private-backups/quizai_v2_dev-before-v6-20261211T124512642-6d4388eb6bde403a95250ddb889b848c.backup.json'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\quizai-server\Invoke-V6DevUpgrade.ps1' -ReadOnlyPreflight -BackupReceiptFile $receipt
if ($LASTEXITCODE -ne 0) { throw 'Read-only preflight failed. Keep the guard report; do not run migration.' }
```

The script finds Java21 and asks for the existing DEV password with hidden input. This mode sets no migration authorization and skips the migration confirmation phrase. The same Java preflight used by deployment opens a read-only REPEATABLE_READ transaction, checks transaction_read_only=on, runs all guard stages, and rolls back. It returns before any Flyway migrate call or business write. Guard codes identify individual role/owner/history/checksum/catalog failures; data mismatches identify only table and count/UUID/content component. An unsafe failed prerequisite leaves subsequent checks NOT_RUN.

Send only the new run's `summary.json` and `preflight-guards.properties` from `.gradle/task011-v6-dev/<run>/`. These contain statuses/aggregate counts, not passwords, tokens, personal rows or fingerprint values. Expected: ReadOnlyPreflight=PASS, MigrationAndReadiness=NOT_RUN, Runtime=NOT_RUN. Keep private backup/receipt/TOC files local. Do not recreate a backup unless new evidence establishes that the existing one is invalid/stale.

After that real PASS is reviewed, a separately confirmed migration command can be provided. The wrapper now rejects apply without matching live preflight evidence. No new migration command is supplied at this checkpoint.

## Historical runbooks — superseded while live read-only acceptance is pending

## SQL preflight hotfix — ready, 2026-12-11

The owner-confirmed PostgreSQL42883 is fixed in `Backup-V2DevForV6.ps1`: `array_agg(version::text ORDER BY installed_rank)=ARRAY['1','2','3','4','5']::text[]`. All other guard clauses/checksums remain unchanged; no migration, frozen release or accepted TEST source was modified. Other deployment scripts have no equivalent mismatched direct comparison. Existing typed PL/pgSQL text[] assignments and integer[] comparisons are valid and unchanged.

Both commands below remain the correct entry points after the hotfix. Query failures now display SQLSTATE plus safe reasons (including exact known array operand types), with the complete stderr retained only in the private local error file. A guard returning false is reported separately from a SQL execution error. Java DEV failures also include SQLSTATE categories. Do not publish raw private logs.

Hotfix verification:12/12 operator regression/guard tests PASS,67/67 schema guards PASS, backend assemble and accepted TEST evidence/source verification PASS; `build/task011-sql-hotfix-verification.log`. Native error fixtures are offline, not a claim that DEV backup or migration has run. TEST is not rerun. Continue at step1 below, then step2 only after backup PASS.

## Current DEV deployment runbook — 2026-12-10

**TEST PASS verified:** `.gradle/task011-v6-test/20261210T230340723/summary.json` and both receipts/logs. Exactly one migration V6 was applied; real PostgreSQL account/security integration and rollback passed. The current source matches:

- V6 SHA256: `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`.
- Accepted release SHA256: `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`.

Do not rerun TEST, freezeRelease or edit the accepted release. New DEV operator code lives in `src/v6DevDeployment` and extends the same official `v2Database` Gradle task, reusing its target/owner/history/catalog safety and Flyway configuration. No accepted application, migration, frozen TEST runner or startup-guard bytes were changed. The adapter has separate offline guards; its DEV runtime is pending owner execution. No DEV connection or backup has been performed by the agent.

### 1. Stop DEV writers and take a private backup

Keep all DEV backend/application writers stopped from before backup until the upgrade finishes. Existing applications must not change data between backup and migration. Run in Windows PowerShell5.1:

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$testEvidence = Join-Path (Get-Location) '.gradle/task011-v6-test/20261210T230340723'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\quizai-server\Backup-V2DevForV6.ps1' -TestEvidenceDirectory $testEvidence
if ($LASTEXITCODE -ne 0) { throw 'Backup gate failed. Do not run DEV migration.' }
```

The existing backup script checks TEST receipts/source SHA before prompting for the existing DEV password, then verifies PostgreSQL18/127.0.0.1:5432, dedicated DEV database/login/owner/schema/permissions, V5 history and CHECK62. It runs read-only count/UUID/content aggregate fingerprints for all24 business tables before and after `pg_dump --format=custom`; they must match. UTC session settings keep fingerprints consistent between psql and JDBC. No personal rows or password hashes are exported as evidence.

The unique timestamp+GUID archive, private TOC and `*.backup.json` receipt are under `%LOCALAPPDATA%\QuizAI\private-backups`, outside Git. Existing backups are not overwritten. PostgreSQL18 `pg_restore --list`, archive size and SHA256 must pass. Use `-PostgresBin '<PostgreSQL18 bin>'` if the tools are not installed under `C:\Program Files\PostgreSQL\18\bin`.

Keep the printed receipt path locally. **Recovery verification is TOC-only, not a tested restore.** No restore is performed; do not upload the dump/TOC or share the receipt's data fingerprints in chat.

### 2. Explicitly authorize DEV V5 → V6 at Terminal

Only run after step1 succeeds. Paste the printed private `*.backup.json` path when prompted. This command is the owner's execution point; the agent does not run it.

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$testEvidence = Join-Path (Get-Location) '.gradle/task011-v6-test/20261210T230340723'
$backupReceipt = Read-Host 'Full path of the private *.backup.json just created'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\quizai-server\Invoke-V6DevUpgrade.ps1' -ApplyV6ToDev -TestEvidenceDirectory $testEvidence -BackupReceiptFile $backupReceipt
if ($LASTEXITCODE -ne 0) { throw 'DEV gate failed. Keep evidence; do not retry a migration blindly.' }
```

`Invoke-V6DevUpgrade.ps1` discovers Java21. First it invokes `:quizai-server:v2Database -Pv2DatabaseAction=verifyDevUpgradeEvidence` and builds bootJar. This checks frozen source against TEST, all PASS/rollback receipts, backup metadata/size/streamed SHA256 and a fresh PostgreSQL18 `pg_restore --list`. It opens no database. No release refreeze, TEST connection or integration rerun occurs.

The script then requires the exact phrase **`MIGRATE quizai_v2_dev V5 TO V6`**, followed by the existing DEV password with hidden input. It calls the same official task with `-Pv2DatabaseAction=devAccountUpgrade`. Before Flyway it rechecks all evidence, exact local DEV identity, limited role, owner/schema/access, exact V1–V5 history, complete catalog signatures against the real TEST V5 catalog, and current DEV counts/UUID/content fingerprints against the private backup receipt. Any mismatch stops before migration. Archive/receipt paths are resolved outside the repository.

Flyway reads the accepted immutable migration snapshot, requires only V6 pending and applies exactly one migration. No manual history writes, V1–V5 rerun, baseline, clean, repair, provision or database recreation. After commit it requires:

- All24 business tables, exact six successful SQL versions/scripts/checksums and CHECK64.
- All three new users columns with the same definitions as accepted TEST; canonical unique indexes and constraints.
- Original data/counts/UUIDs, FKs, old columns/indexes/functions/triggers unchanged; users updated_at backfilled from created_at and old username/phone NULL.
- Java Flyway validateCount6, no pending migrations and the **unchanged production V2Readiness guard PASS**. This is invoked directly with a read-only connection, without starting Gemini or the application.

No fixture users or business data are created on DEV by acceptance. Evidence goes to `.gradle/task011-v6-dev/<timestamp-guid>/`: stage logs, before/after catalog/fingerprints, `dev-migration-pass.properties`, `summary.json`. A successful summary has OfflineAndBackup=PASS, OwnerConfirmation=GIVEN_AT_TERMINAL and MigrationAndReadiness=PASS. Runtime remains NOT_RUN until step3. If a failure occurs after Flyway commit, DEV may already be V6: retain evidence, use read-only diagnostics and investigate; never repair/reset/restore/replay automatically. A fresh apply refuses an already-V6 history.

### 3. Start runtime only after DEV PASS

Backend Terminal (the script prompts privately for the existing DEV password and, if absent from the process, the **same existing HMAC key**; never enter a new/generated key):

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = Join-Path $env:USERPROFILE '.jdks/temurin-21.0.13'
$env:QUIZAI_GEMINI_API_KEY = $null
powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\quizai-server\Invoke-V2MvpDemo.ps1' -KeepServer -Port 18080
if ($LASTEXITCODE -ne 0) { throw 'Backend startup failed; inspect its runtime evidence.' }
```

This uses the newly built bootJar, keeps automatic Flyway disabled and checks readiness during v2-dev startup. Clearing only the process Gemini API key keeps Gemini unconfigured; HMAC is untouched. Startup evidence is `.gradle/task004/runtime-<timestamp>/evidence.json` plus backend logs. `/api/health` is authenticated: an anonymous401 is expected and does not establish health200; authenticated health/desktop workflows are subsequent runtime acceptance.

Student Client, in another Terminal:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = Join-Path $env:USERPROFILE '.jdks/temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
& .\gradlew.bat :quizai-client:run --offline --console=plain
```

Teacher Admin, in another Terminal:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = Join-Path $env:USERPROFILE '.jdks/temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
& .\gradlew.bat :quizai-admin:run --offline --console=plain
```

Use fixture accounts to review login identifiers, profile ACK/reauth/password revocation and role boundaries. Legacy email accounts remain usable with a nonblocking completion CTA. No GUI, network health200 or DEV runtime PASS is claimed until actually observed. Share only the nonsecret DEV summary and backend startup result; keep passwords, tokens, HMAC and backups local.

### Historical TEST recovery runbook — superseded by the verified TEST PASS above

## Current V6 recovery procedure — 2026-12-10

Confirmed root cause: both dedicated databases are V5, with valid history and ownership. V6 is missing; therefore the V6 source startup guard correctly rejects CHECK62/history5/versions1–5. Owner diagnostic evidence: `.gradle/task011-readiness-diagnostics/20261210T221143071/`. Neither database has been migrated by the agent. No current-process credentials are available. **TEST runtime BLOCKED pending local Terminal execution; DEV HOLD.**

### 1. Authorized TEST upgrade and real acceptance

Stop other TEST application writers. Run this complete Windows PowerShell5.1 block from Terminal. It discovers an installed Java21 JDK and requests the existing TEST password with hidden input after offline gates. Never send a password or HMAC key to chat.

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
& '.\quizai-server\Invoke-V6AccountUpgrade.ps1' -ApplyV6ToTest
```

The wrapper uses the **existing official** Gradle `:quizai-server:v2Database -Pv2DatabaseAction=testAccountUpgrade` action, not SQL pasted into a database console. It never invokes the combined provision/empty-database TEST+DEV deployment launcher. The default preflight report is the confirmed TEST JSON above; use `-PreflightReport '<path>'` if that catalog-only report was moved.

Gates, in order:

1. Offline schema tests and integration compilation; freeze/verify the reviewed V6 release. Historical V1–V5 script names, SHA256 and Flyway CRC remain exact. When the checkout differs only by CRLF, an immutable release copy reconstructs the original signed LF bytes and must match their original SHA; working SQL and expected hashes are unchanged. Other drift stops.
2. Validate exact PostgreSQL18 localhost5432 TEST endpoint, dedicated role/owner/permissions and public schema. Match all five applied history entries and all62 live CHECK definitions against the owner-confirmed V5 report; compare the complete approved catalog inventory. The old absent local catalog attestation is not fabricated: this explicit owner-confirmed report and current live signature snapshot form the V5 upgrade baseline.
3. Save per-table counts, opaque database-side UUID/content fingerprints and catalog signatures. No personal rows or password hashes leave PostgreSQL. All24 tables and existing foreign-key/column/index/trigger/function definitions are covered.
4. Java Flyway applies **exactly one pending V6** from the immutable release. No baseline, repair, clean, direct history writes or rerun of V1–V5. A valid already-V6 TEST target takes validation only, useful after an interrupted acceptance stage.
5. Java Flyway validation requires six valid migrations and no pending migration. Verify catalog24, CHECK64, unique indexes, nullable old username/phone, updated_at backfill, original UUIDs/counts/content/FKs and rollback-only constraint acceptance.
6. `:quizai-server:v2IntegrationTest --rerun-tasks` uses actual PostgreSQL, production MVC/security/auth/account services and transaction rollback. The account test covers synthetic legacy-shape email login/name-only edit, full registration, all login identifiers/normalization, three unique conflicts, own profile/IDOR/mass assignment rejection, both role boundaries, password reauthentication, stale profile version rejection, password change and revocation of multiple sessions. The existing study-summary integration also runs. This is in-process REST with real PostgreSQL, not a network/JavaFX acceptance claim. Existing real account passwords are never read or used; the legacy fixture has the old row shape.

Evidence: `.gradle/task011-v6-test/<timestamp>/01-offline.log` through `05-real-postgres-integration.log`, `before.properties`, `after.properties`, `before-catalog.properties`, `after-catalog.properties`, `migration-pass.properties`, `account-integration-pass.properties`, `summary.json`; JUnit report `quizai-server/build/reports/tests/integrationTest/index.html`. Catalog files retain CHECK/unique/index/FK/column definitions and counts without row contents. TEST PASS requires all wrapper stages PASS and both receipts. A migration may commit successfully even if a later integration gate fails; the summary distinguishes these outcomes. Do not undo/repair it automatically.

### 2. DEV backup — only after actual TEST PASS

Replace the evidence path with the **actual successful** TEST run. This block only backs up; it never migrates or restores. PostgreSQL18 tools default to `C:\Program Files\PostgreSQL\18\bin`; provide `-PostgresBin '<actual bin>'` if needed.

```powershell
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$testEvidence = Read-Host 'Full path of the successful TEST evidence directory'
& '.\quizai-server\Backup-V2DevForV6.ps1' -TestEvidenceDirectory $testEvidence
```

The script checks actual TEST receipts and matching V6/release hashes before prompting for the existing DEV password. A read-only query rechecks DEV identity/owner/role/public schema/V5 checksums/catalog counts. `pg_dump --format=custom` writes a unique timestamp+GUID filename under `%LOCALAPPDATA%\QuizAI\private-backups`, outside Git; existing files are not overwritten. `pg_restore --list` must read the archive, including users. The local receipt records bytes and SHA256. Do not upload the dump or local TOC.

Recovery verification is **existence + size + SHA256 + readable archive TOC only**. No isolated restore has been run and no claim of full restore testing is made. An actual restore would require a separately approved isolated target; never restore over current databases.

### 3. DEV upgrade and runtime — owner approval remains required

TEST PASS and a backup receipt do not authorize DEV migration. Stop here and present the nonsecret TEST summary and backup verification status to the owner. Prepare the separate DEV-targeted command through the same official Flyway runner after reviewing that evidence; **do not use the combined `-DeployV2` launcher or the TEST-only action against DEV**. No executable DEV migration command is authorized at this checkpoint.

After an explicitly approved DEV V6 upgrade: repeat read-only diagnostics, require source guards and Java Flyway validation PASS, rebuild bootJar and start `Invoke-V2MvpDemo.ps1 -KeepServer` using the **same existing HMAC key**. The demo's V2 registration cache now retains DONE responses and holds unknown outcomes; it does not blindly replay registration. No Gemini activation. E2E requires dedicated fixture phones and retains fixture resources; it is separate from startup-only execution.

With the verified backend listening at18080, launch each desktop in its own PowerShell Terminal (Java21 already selected):

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
& .\gradlew.bat :quizai-client:run --offline --console=plain
```

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
& .\gradlew.bat :quizai-admin:run --offline --console=plain
```

Actual backend/health/network E2E/desktop-to-PostgreSQL acceptance remains **NOT_RUN** until DEV is approved and upgraded. Fresh V1–V6 deployment, concurrent duplicate registration and active assigned-exam password protection also need additional real acceptance; the prepared suite does not claim them covered.

### Archived notes — superseded by the current procedure above

## 2026-12-10: read-only diagnosis before any upgrade

The owner selected local execution of `quizai-server/Invoke-V2ReadinessDiagnostics.ps1` with hidden Terminal password prompts. See [readiness diagnosis](READINESS_DIAGNOSIS.md). Actual TEST/DEV versions and the failing predicate are pending that read-only report; earlier deployment statuses below are historical. Do not run migrations or the combined deployment launcher to diagnose this error. After the report, prepare TEST V6 acceptance and a backed-up DEV upgrade for separate approval if DEV is confirmed V5. No DEV migration is currently authorized.

Status: **PostgreSQL runtime BLOCKED — no V2 TEST/DEV process credentials. DEV HOLD.** No credentials were searched for, printed, or read from backups. No migration has been executed in this session.

1. Review V6, schema/API/security reports and offline results. Preserve existing database and release evidence; do not reset/drop/truncate/repair/restore.
2. Configure exact dedicated TEST endpoint/login/password privately. The runner requires PostgreSQL18 at127.0.0.1:5432/quizai_v2_test and owner identity. Stop application writes during the controlled upgrade.
3. Offline freeze/verify uses `:quizai-server:v2Database -Pv2DatabaseAction=freezeRelease` / verifyRelease. Review source diff first; freezing is not runtime acceptance. V1–V5 checksums must remain unchanged. Historical LF/CRLF source hash drift must be resolved with an authentic checkout, never by editing signed expected hashes.
4. Existing V5 TEST upgrade: set QUIZAI_V2_ACCOUNT_TEST_AUTHORIZATION=AUTHORIZE_TASK011_TEST in the process, then run `:quizai-server:v2Database -Pv2DatabaseAction=testAccountUpgrade`. It verifies archived release SHA, exact applied V1–V5/source hashes, catalog and previous TEST evidence; applies exactly V6, checks six-version history/catalog/backfill and business data fingerprint, then runs rollback-only account acceptance. Missing historical evidence stops before migration. Never invent evidence to bypass this check.
5. Fresh TEST V1–V6 and concurrent duplicate-registration acceptance still require an explicitly validated disposable TEST target and full existing acceptance gates; these have NOT_RUN status. Existing combined deployment is not an account-upgrade substitute and is gated against implicit DEV work.
6. Run real authenticated REST and native GUI workflows with fixture accounts, expired sessions, password revocation, concurrent updates and active exam. Keep Gemini disabled.
7. Present TEST evidence to owner. Only after explicit owner approval prepare the DEV procedure against quizai_v2_dev. This session neither configures nor executes DEV migration. The testAccountUpgrade path has no DEV connection.

Legacy quizai_dev/quizai_test/quizai_practice are NO TOUCH. Updated demo script requires privately supplied dedicated fixture phone inputs and uses the complete V2 auth contract; existing checkpoints are not silently adopted.
