# TASK-013 — local source audit and architecture

Scope is Gemini reliability for both desktop applications, with database V6 unchanged. AGENTS, decisions v7/Round7, baseline, active V2 scope and existing TASK011/012 work were inspected. Only Impeccable is installed locally; no Superpowers/debugging/TDD skill package was found. No subagents or plugin installation. Incoming working files were hashed before edits in build/task013/incoming-hashes.json.

| Surface | Source audited | Existing behavior retained / change |
|---|---|---|
| Provider | GeminiClient | Existing Java HttpClient, header key, bounded body/cancellation, strict STOP parsing retained. Added shared registry, capabilities, budgets, fallback and quota gates |
| Student AI quiz from document | GenerationService, DocumentService/Extractor/PrivateDocumentStore, StudyDtos, AiController | Private ownership,1–20 questions, difficulty, immutable generated versions, transactional quiz/options save. Now snapshot/provider/commit split and strict validated regeneration |
| Teacher AI chapter/document preview | TeacherAuthoringService/Controller/Dtos, QuizBuilderController, TeacherAuthoringApiClient | Accepted flag, real subject/chapter allocation, up to200 questions in batches<=20, four options, duplicate guard, preview/edit/approve/save retained. No transaction during network |
| Tutor and completed practice explanations | TutorService, PracticeService.completedContext, AiTutorWorkspace | Owned PDF or completed private practice only, bounded history, real persisted messages. Now rechecks session/source/conversation history/exam witness before atomic USER+ASSISTANT insert |
| Exam safety | AssignedExamAiGuard, StudentExamService, ExamPolicy/Store/Controller, ExamTimeoutFinalizer/Configuration, JavaFX ExamController | Source confirmed global advisory lock81722024001 across old AI network call. Removed network from that critical section. Start ID, answer revision/ACK, submit ID/idempotency, grade/deadline and TASK012 visibility unchanged |
| Student workflows | DocumentWorkspace, AiTutorWorkspace, StudentStudyWorkspace, QuizApiClient/StudyApiClient/DTOs | Upload/paste, generation, saved private quizzes, practice/history and explanations reused. No second implementation. Form/pending/uncertain-write reconciliation retained |
| Transport/security/startup | application.yml/v2 profiles, Invoke-V2MvpDemo, auth/session repository, SecurityConfiguration/RateLimitFilter | No startup provider call; AI optional. Existing role/ownership/auth/rate protections retained. AI concurrency adds2-slot admission. REST AI timeout75s; exam routes20s |
| Database/release | V2 migrations1–6, V2Readiness, schema/deployment tests, TASK012 sources | No V7 dependency, migration or schema change; frozen release and V1–V6 unchanged |

Before: GenerationService.generate and TutorService.message held one transaction/global mutation lock through a25s provider call. Teacher preview held a read transaction for up to45s of batches. One fixed default Gemini2.5 Flash, no discovery/fallback; key alone was treated as configuration.

After:

1. Acquire an AI operation slot without waiting (maximum2). Start one monotonic55s provider budget, reserving up to5s for final database work.
2. Short READ_COMMITTED transaction (5s): active session/role, existing advisory exam guard, owner/catalog/source snapshot and count of student's attempts. Commit/release connection and lock.
3. Provider discovery, capability probe, retry/backoff and validated generation run outside every DB transaction. GeminiClient refuses network if TransactionSynchronizationManager reports an active transaction.
4. Short transaction: revalidate session and all ownership/source/catalog/context conditions, run exam guard again and compare attempt-count witness. Any new attempt, even already finished, invalidates the AI result. Only then save quiz/options or both messages, or release Teacher preview. Failures roll back; no partial/empty quiz.

Three small production helpers: AiBudget, GeminiModelRegistry, AiTransactions. No new provider, scheduler, database cache, admin permission model or distributed coordination system. Existing advisory lock is retained only for short DB phases. Provider slowness occupies at most2 servlet operation threads and zero DB connections while waiting.

Actual changes are confined to the AI classes above, Common timeout/test expectations, minimal Student/Admin status copy, native evidence-root support and tests/docs. Existing account/profile/publication source remains intact. See MODEL_POLICY.md, SECURITY_AND_EXAM_ISOLATION.md, IMPLEMENTATION_RESULTS.md and DEMO_ACCEPTANCE.md.
