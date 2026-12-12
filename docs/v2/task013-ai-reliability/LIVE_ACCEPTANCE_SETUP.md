# TASK013 live acceptance setup —2026-12-13

Daily startup now supports the owner's approved private JSON + existing DPAPI HMAC workflow: see [LOCAL_LAUNCH.md](LOCAL_LAUNCH.md). The manual environment workflow below remains an advanced alternative. The old HMAC file has since been located at `%LOCALAPPDATA%\QuizAI\join-code-hmac.secure.xml` and successfully read without changing it. No password/key values are included here.

If the existing PostgreSQL passwords or persistent HMAC are unknown, start with [LOCAL_SECRET_RECOVERY.md](LOCAL_SECRET_RECOVERY.md). Local inspection found a DBeaver V2 DEV connection with password saving enabled, but no verified password/username or V2 TEST connection there. Do not run the setup prompts until the old secrets are recovered privately; do not generate replacements.

Current agent-side inspection: PostgreSQL18 Windows service is running; Java21 and PostgreSQL18 psql executables exist. Agent process has no Gemini key/model allowlist, DEV/TEST URL/user/password or persistent HMAC environment configured. This says nothing about another already-open Terminal's environment. V6 SQL and frozen release hashes still match accepted evidence. No live DB authentication or Google request has been performed by the agent in this setup phase.

TCP5432 and18080 are reachable. Port18080 already has a listener, whose application/configuration has not been authenticated. Do not stop or reuse it blindly. The commands below use the separately checked free port18081 for the new guarded backend. If18081 becomes occupied, the official runner will refuse it; do not kill an unidentified process.

Run Windows PowerShell5.1 in a **backend-only Terminal**, for example the IntelliJ Terminal tab at the project root. No key/password is typed in a command literal, written to source, .env, IDE shared configuration or Git. Do not use setx for these secrets. Normal process environment expires with that Terminal; children started there inherit it. It does not propagate back into the already-running Codex/IDE process. We will inspect runtime/API/evidence after you start it, without receiving the secrets in chat.

The current source accepts only these local PostgreSQL targets:

| Setting | DEV | TEST |
|---|---|---|
| Host/port |127.0.0.1:5432 |127.0.0.1:5432 |
| Database |quizai_v2_dev |quizai_v2_test |
| Dedicated login/owner role |quizai_v2_dev |quizai_v2_test |
| URL variable |QUIZAI_V2_DEV_DB_URL |QUIZAI_V2_TEST_DB_URL |
| Username variable |QUIZAI_V2_DEV_DB_USERNAME |QUIZAI_V2_TEST_DB_USERNAME |
| Secret password variable |QUIZAI_V2_DEV_DB_PASSWORD |QUIZAI_V2_TEST_DB_PASSWORD |

Use each dedicated role's existing password, not the postgres administrator password. If the targets differ or credentials are unknown, stop and report only the non-secret host/port/database/role or error code. Do not change a password, recreate a database or alter the readiness contract. Both databases must already be V6. HMAC input is **the old persistent QUIZAI_CLASS_JOIN_CODE_KEY**, never a new key; losing it is a blocker, not a reason to regenerate.

1. Set workspace/JDK and build unchanged source before entering the key:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat :quizai-server:assemble :quizai-client:classes :quizai-admin:classes --offline --console=plain --no-daemon --no-configuration-cache
if ($LASTEXITCODE -ne 0) { throw 'Build failed; do not start live acceptance' }
```

2. In that same Terminal, run the new interactive setup:

```powershell
& .\quizai-server\Initialize-Task013LiveEnvironment.ps1
```

It prompts privately for missing DEV password, TEST password, the existing HMAC key and Gemini API key. Existing process values are reused with no display. It sets URL/user to the dedicated targets and rejects an incompatible target. It then calls only the official models.list endpoint, with header authentication, bounded pagination, TLS and sanitized errors. No content generation/probe, DB connection, migration or app launch.

It prints actual listed stable text Flash/Flash-Lite candidates. Enter comma-separated IDs only after reviewing your project access/billing policy; use two or more if available to exercise live fallback. No fixed model is assumed to exist. The script sets QUIZAI_GEMINI_ALLOWED_MODELS and clears the preferred override so the backend selects automatically. Listing is not proof of generateContent/JSON/text access; the backend's small probes and real tasks must still pass. The Teacher flag is preserved, or enabled only if you explicitly type ENABLE_TEACHER_AI. This authorizes calls, not an assertion that acceptance has passed.

Only non-secret status, approved model IDs and NOT_RUN markers are saved under .gradle/task013-live/setup-*/summary.json. The script contains no secret literals. On a sanitized models.list failure, stop and report that status; do not paste the raw exception/headers.

3. Validate both existing databases with the project's official read-only diagnostic:

```powershell
& .\quizai-server\Invoke-V2ReadinessDiagnostics.ps1 -PsqlPath 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
```

This existing diagnostic independently prompts for both passwords again and deliberately does not consume the environment secrets. It uses only read-only metadata/history queries and writes sanitized reports under .gradle/task011-readiness-diagnostics. Require source/artifact readiness PASS,24 business tables,6 SQL migrations,64 CHECK constraints. Stop if V7/unexpected history or a mismatch is found. Do not run migration/repair/clean. This check does not itself run Java Flyway validation; guarded backend startup does.

4. After the diagnostic passes, start DEV for normal GUI acceptance in the same backend Terminal:

```powershell
& .\quizai-server\Invoke-V2MvpDemo.ps1 -KeepServer -Port 18081
```

No -E2E or -NewDemo. This starts the existing V6 backend with fail-closed identity/schema/checksum verification; no migration or fixture creation. Normal existing exam timeout finalization remains active. Keep all fault injection and synthetic writes out of active DEV exams; controlled TEST acceptance is a separate stage.

5. Open two **fresh separate Terminals** without Gemini/database/HMAC variables. Start each app independently:

```powershell
# Student Terminal
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18081'
.\gradlew.bat :quizai-client:run --offline --console=plain --no-daemon --no-configuration-cache
```

```powershell
# Teacher Terminal
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18081'
.\gradlew.bat :quizai-admin:run --offline --console=plain --no-daemon --no-configuration-cache
```

No credentials should be supplied to the desktop commands. Send only the setup summary path, diagnostic summary/statuses and backend startup result. Never send the key, HMAC, database passwords, login passwords or bearer tokens. Live TASK013 remains NOT_RUN until real business/API/database evidence is recorded. Missing-model/429/503/timeout/outage tests must be labeled as controlled injection when simulated; do not deliberately consume Google quota or interrupt a real DEV exam to manufacture faults.
