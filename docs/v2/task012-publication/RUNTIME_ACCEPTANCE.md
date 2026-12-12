# Start and accept TASK-012 on the existing V6 database

Use Windows PowerShell5.1 from the repository. DEV V6 completion is owner-reported, not independently queried during TASK-012. Do not run any migration runner. Current process has no DB/HMAC configuration. The official startup script prompts for the existing database password and existing persistent HMAC key privately if needed; reuse the old key, do not generate a replacement.

Backend Terminal:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat :quizai-server:assemble --offline --console=plain --no-daemon --no-configuration-cache
if ($LASTEXITCODE -ne 0) { throw 'Backend assemble failed' }
$env:QUIZAI_GEMINI_API_KEY = '' # Disable provider in this Terminal's backend process only.
& .\quizai-server\Invoke-V2MvpDemo.ps1 -KeepServer -Port 18080
```

Do not add `-E2E` or `-NewDemo`: those create data. Startup has no migration. It retains the fail-closed V6 readiness/Flyway guard; the empty provider key above prevents Gemini activation without reading or persisting a key. Backend may perform its existing overdue-attempt finalization during normal runtime; no test fixture writes are requested here.

Student Terminal:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
.\gradlew.bat :quizai-client:run --offline --console=plain --no-daemon --no-configuration-cache
```

Teacher Terminal:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
.\gradlew.bat :quizai-admin:run --offline --console=plain --no-daemon --no-configuration-cache
```

Read-only catalog verification, if desired, uses the existing official diagnostic (prompts hidden passwords; never paste them in chat):

```powershell
& .\quizai-server\Invoke-V2ReadinessDiagnostics.ps1
```

It checks DEV and TEST against the unchanged V6 contract. If it reports any version7 or unexpected schema, stop; no rollback or repair.

Manual GUI checklist (use approved test accounts/data; no new DEV fixture data without owner permission):

1. Teacher Tạo và giao bài: compact cards; Xem kết quả and Cài đặt công bố; no inline schedule form. Results page opens the same popup.
2. Open settings and Hủy/Escape: no request. Keep preserves exact existing dates/mode. Calendar plus hour/minute spinners schedules each independently; CLOSE uses actual closing timestamp.
3. Select immediate score/answers when permitted; cancel confirmation has no write; confirmation waits for server ACK. Backend denies early answers even via direct API; new early schedule returns400.
4.409 retains draft; pending prevents duplicate submission and close. Unknown/503 requires close and Làm mới;401 closes and expires session.
5. Student refresh before/at/after the real schedule; hidden score is absent, not0; review keys absent before safe close even under old submission mode. Another valid open attempt blocks answers. No logout required to see release.
6. Old assignments keep original schedules. Existing completed/submitted/idempotent submit/retake behavior and account login/profile/logout remain intact. Resize1024x720,1280x800,1920x1080; controls, footer and scroll remain reachable.

Native fixture runners are available without PostgreSQL: `:quizai-admin:publicationBehaviorTest`, `:quizai-admin:analyticsDashboardBehaviorTest`, `:quizai-admin:guiBehaviorTest`, `:quizai-admin:authoringWorkflowBehaviorTest`. Native fixtures are not live PostgreSQL acceptance.
