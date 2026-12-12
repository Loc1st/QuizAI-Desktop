# TASK-013 — private configuration and demo

All commands are Windows PowerShell5.1. Real acceptance is NOT_RUN by the agent: no Gemini key or V2 TEST credentials are configured in this process. Do not send any password/key into chat. No migration is needed or permitted. Use existing V6 databases and approved accounts/data; do not create DEV fixtures without owner permission.

## Backend Terminal

Review current Google model access/pricing and your AI Studio project quota/budget first. The allowlist explicitly authorizes the models the backend may call; it cannot turn a paid project into a free tier. Examples currently documented include3.1/3.5 Flash-Lite, but choose the exact approved accessible IDs yourself. Do not retain the retired2.5 Flash ID or copy a model name solely because it appears here.

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$task013Key = Read-Host 'Gemini API key, backend only (hidden)' -AsSecureString
$task013Pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($task013Key)
try {
    $env:QUIZAI_GEMINI_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($task013Pointer)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($task013Pointer)
    $task013Key.Dispose()
    Remove-Variable task013Key,task013Pointer
}
$env:QUIZAI_GEMINI_ALLOWED_MODELS = Read-Host 'Comma-separated approved stable Flash/Flash-Lite IDs (review access/cost first)'
$env:QUIZAI_GEMINI_MODEL = '' # Automatic selection within the approved list.

# Keep existing Teacher acceptance. Only the owner may enable this after acceptance:
# $env:QUIZAI_TEACHER_AI_ACCEPTED = 'true'

.\gradlew.bat :quizai-server:assemble --offline --console=plain --no-daemon --no-configuration-cache
if ($LASTEXITCODE -ne 0) { throw 'Backend assemble failed' }
try {
    & .\quizai-server\Invoke-V2MvpDemo.ps1 -KeepServer -Port 18080
} finally {
    # The started backend inherited its private key; do not pass it to later desktop processes.
    Remove-Item Env:QUIZAI_GEMINI_API_KEY -ErrorAction SilentlyContinue
}
```

The official runner prompts privately for the existing DEV database password and existing persistent HMAC key if not already configured. Reuse the old HMAC; do not regenerate/replace it. No `-E2E` or `-NewDemo` here. It starts only existing V6 with readiness/Flyway validation, and does not migrate. Normal overdue-exam finalization remains part of existing runtime. Logs remain in the runner's existing local runtime directory.

Do not run the TASK012 sample that deliberately emptied the Gemini key when trying TASK013 live AI. Backend configuration is now key + approved models + existing Teacher acceptance. Missing/bad AI configuration leaves other features available and status NOT_CONFIGURED. For a local model override set QUIZAI_GEMINI_MODEL before a backend restart; no runtime global management API is exposed to Teachers.

## Student and Teacher Terminals

Open separate fresh Terminals. Do not copy key, DB password or HMAC into desktop configuration. Use these blocks independently:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
.\gradlew.bat :quizai-client:run --offline --console=plain --no-daemon --no-configuration-cache
```

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:18080'
.\gradlew.bat :quizai-admin:run --offline --console=plain --no-daemon --no-configuration-cache
```

## Live demo checklist

1. On approved non-production data, Teacher creates5–10 AI questions with actual subject/chapter/difficulty, optionally a private owned document. Verify4 distinct choices, exactly one correct, preview does not write, edit and explicitly approve before saving/giving an assignment. Existing question bank/manual/PDF flows still work without AI.
2. Student imports an owned supported document (PDF/DOCX/TXT/paste), creates5–10 questions with chosen difficulty and title. Check exact count/one answer, private saved quiz, practice completion and reopen/replay from own library. No quiz is saved on generation failure.
3. Student opens an owned PDF Tutor, then explanations for a completed private practice question. Verify context/history/answer and no duplicate submit on pending. On ambiguous network outcome, reread quiz list/conversation before any explicit retry.
4. Authenticated GET `/api/v2/ai/status` (using the app's valid in-memory bearer session, never print/store it in shared evidence) shows actual current successful model/time/verified count. Before first call it says NOT_CHECKED; key absent says NOT_CONFIGURED. Status GET itself performs no probe.
5. Start an official assigned exam while a private AI call is in flight in a controlled TEST setup. Start/autosave/submit must ACK without waiting for Gemini. AI result must be discarded if any new attempt began, even if already finished. Verify revisions, server deadline, idempotent submit and TASK012 release rules. Never inject faults into a real DEV exam.
6. Simulate key failure/provider503 with local mock tests below. Real Google outage demonstration can also use a separately restarted local backend with no key: Teacher bank/manual import and Student saved practice stay usable; Tutor reports unavailable without fabricated output.

Inspect real output quality/access, quota, latency and billing yourself before calling live acceptance PASS. Real PostgreSQL lock timings and race tests have not been performed by this agent; the automated transaction proof uses a fake JDBC resource manager, not a database. No internet/Google fault is claimed when demonstrating a fixture.

## Controlled fault demonstration — no DB/provider

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat :quizai-server:test --tests '*GeminiReliabilityTest' --tests '*AiIsolationTest' --offline --console=plain --no-daemon --no-configuration-cache
if ($LASTEXITCODE -ne 0) { throw 'Mock reliability/isolation acceptance failed' }
```

This reproduces primary success,404/503 fallback,401, model/project429, Retry-After, schema downgrade, invalid JSON regeneration, all-model failure/cooldown/recovery, concurrency/cache, no network inside transactions, exam-start race, atomic rollback and Teacher/Student/Tutor paths. It uses localhost/fake JDBC only. Full native Student/Teacher/authoring fixtures are available through aiLearningStudioBehaviorTest, guiBehaviorTest and authoringWorkflowBehaviorTest. Use `-PstudioEvidenceRoot=docs/v2/task013-ai-reliability/native` for fresh Student captures instead of overwriting old evidence.
