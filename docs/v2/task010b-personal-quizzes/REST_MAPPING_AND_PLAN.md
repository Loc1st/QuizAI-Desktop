# TASK-010B — Personal library REST mapping and plan

Mode Operate, Premium AI Education Workspace, Question Bank V1. QUIZZES is the student's private library; PRACTICE is a separate progress/history destination. Documents remains the place for document import and AI creation. No Client→Admin dependency.

## Verified mapping

Verified local StudyApiClient/StudyModels and read-only server PracticeController/PracticeService. The existing authenticated client is reused without contract/backend changes.

| UI | REST / actual field | Meaning / boundary |
|---|---|---|
| Library cards | GET /api/v2/practice/quizzes: id,title,status,questionCount | Maximum100 returned entries; owner-scoped by backend |
| Two totals | Count returned quizzes; SUM(questionCount) | Loaded library only; not lifetime or practice snapshot denominator |
| Search/order | title; questionCount | Client-side title search, A–Z/Z–A and question-count order |
| Translated state | status | READY → Sẵn sàng luyện tập; DRAFT → Bản nháp; unknown remains unsupported, not fabricated metadata |
| Completed history / best | GET /api/v2/practice: quizId,status,correctCount,totalQuestions | Maximum50 history entries; count COMPLETED, best ratio only from valid nonnull completed aggregates |
| History filters | Matching quizId and IN_PROGRESS/COMPLETED/no returned history | “No history” is limited to loaded history, never an all-time claim |
| Stable cover color | quizId hash | Decoration only, no subject/source inference |
| Continue | GET /api/v2/practice/{sessionId} | Exact chosen session; multiple same-quiz sessions selected by timestamp; no new start POST |
| New attempt | POST /api/v2/practice/{quizId}/start | Explicit confirmation, single-flight guard; unknown result reads history before another attempt |
| Create | Shell route Screen.DOCUMENTS | Existing document/generation workflow; no duplicated form or automatic Gemini call |

No subject, chapter, difficulty, createdAt, source document, rename/delete/clone/archive API is available in PrivateQuiz. None is inferred from title or added to the backend. No progress denominator uses current questionCount: only opened snapshot detail can support player progress.

## Execution and request budget

Executed: capture legacy BEFORE; separate routes/model/components; implement compact intro/two totals, responsive grid/list and empty/error/loading; wire exact continuation/new-start guard and real creation navigation; run unit/native regression; capture and inspect three Stage sizes; refine empty CTA and layout; document actual results.

Two GETs per workspace load/refresh (quizzes/history); filters/view/order require no request. No practice detail fanout across cards. Opening a player uses one exact-session GET; returning refreshes history once. Starting a new session requires explicit confirmation and performs one POST. A bounded history read cannot prove no start occurred across clients; the UI does not blindly retry the POST or claim cross-client exactly-once semantics.

Closing/logout invalidates callbacks and releases account data. Known-active assignment blocks QUIZZES/DOCUMENTS in Shell alongside the existing PRACTICE/TUTOR guard; backend AI authorization remains authoritative. Overview/Exams/Results redesign is deferred.

[Shared player/results/AI mapping](../task010a-student-practice/REST_MAPPING_AND_PLAN.md), [implementation evidence](IMPLEMENTATION_RESULTS.md), [native images/review](VISUAL_REVIEW.md). No real DEV/TEST DB/Gemini verification is implied by fixture success.
