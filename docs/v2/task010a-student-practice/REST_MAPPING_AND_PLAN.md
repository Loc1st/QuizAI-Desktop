# TASK010A/B — REST mapping and execution plan

Mode Operate, Premium AI Education Workspace, Question Bank V1. Two independent destinations; no admin dependency. Direction: compact lavender/cyan study hero with native artwork;4 bounded-history KPI; continue list;7-day completed chart and correct/remainder ring; virtualized history. Library: warm clear heading/2 KPI, stable colorful book-cover tiles in responsive grid or native list, no unsupported CRUD. Player: single question, confirmed answers, fixed footer and bounded question navigator. Results: server aggregate and read-only answer review with explicit AI drawer.

| UI | REST / field | Rule |
|---|---|---|
| Library | GET /api/v2/practice/quizzes: id,title,status,questionCount | Max100; no subject/chapter/difficulty/timestamp/source inference |
| Dashboard/history | GET /api/v2/practice: id,quizId,status,startedAt,finishedAt,correctCount,totalQuestions | Max50 recent; questions empty in summaries |
| KPI | COMPLETED valid aggregates only; IN_PROGRESS status | Weighted sum(correct)/sum(total);0 denominator null; no lifetime claim |
|7-day chart | COMPLETED.finishedAt in system timezone | Only loaded history, coverage explicitly incomplete/truncated; no streak/time/mastery |
| Continue | GET /api/v2/practice/{sessionId} | Explicit exact ID, no start POST, no history detail fanout |
| New attempt | POST /api/v2/practice/{quizId}/start | Confirmation, single flight, no blind retry after unknown; backend no start idempotency contract |
| Player | Practice.questions snapshot/options/selectedOptionId | Actual snapshot denominator; no correctness before COMPLETED |
| Autosave | PUT /practice/{session}/answers/{questionId} | Serialize writes because contract lacks revision. Show only ACK selection, block complete pending/unknown; GET reconcile |
| Complete | POST /practice/{session}/complete | Confirm counts from ACK snapshot; unknown locks until GET; results only after COMPLETED ACK |
| Results | correctCount,totalQuestions + question options.correct when completed | Canonical aggregate unchanged; wrong/skipped only when full detail supports exact classification |
| AI | POST /ai/conversations PRACTICE_SESSION; POST messages with practiceQuestionId | Explicit after COMPLETED only; no automatic provider calls; unknown writes reconcile GET messages/conversations |

AI authorization: TutorService calls AssignedExamAiGuard for conversation/send; practice completed context ownership/status checked. UI currently guards TUTOR/PRACTICE but QUIZZES bypasses same old StudyController; expand only this navigation boundary, preserve ExamController. OVERVIEW/EXAMS/RESULTS share ExamController, deferred.

Plan: capture BEFORE full native shell; RED→GREEN pure aggregate/snapshot tests; dedicated StudentStudyWorkspace and PracticePlayerWorkspace, local V1 components/CSS; preserve document/tutor legacy in StudyController. Add native fixture behavior with unknown write, ACK, concurrency, exact sessions, immutable complete and guards; regression client tasks; screenshot/refine at3 sizes, review and reports.2 fixed reads per workspace load (quizzes+history), only one session GET on open; no fanout. No backend/REST/database/Teacher changes, Gemini or new dependencies.

## Contract verification / final implementation

Verified local StudyApiClient/StudyModels and read-only server v2/ai/PracticeController, PracticeService, TutorService and AssignedExamAiGuard. No API client duplication or server change. Completed practice projects option correctness; history summaries do not contain full question detail. Completion is immutable; practice-start has no idempotency-key contract. The server remains the authority for ownership, active-assignment AI authorization and completed practice context.

Plan above has been executed. Load/refresh uses two catalog/history GETs. Open uses one exact-session GET; returning to the mounted list refreshes history once. Start is one confirmed POST; serialized answer is one PUT; complete is one confirmed POST. Unknown writes perform GET reconciliation only. Explicit AI can create/reuse the practice conversation and send the question message; recovery reads conversations/messages. Filters/view changes/player question navigation perform no POST. No50-session detail fanout or provider call occurs on dashboard/result open.

Null totals/correct counts are excluded from weighted aggregates, not converted into zero. Completed counts remain status counts. Wrong/skipped classification requires full detail; remaining donut area is labelled “Còn lại”. Seven-day activity is explicitly “trong lịch sử đã tải”, with system timezone, so50-entry truncation is not misrepresented as complete coverage. Unsupported learning time/streak/mastery/XP/ranking and full-history pagination remain out of scope.

Implementation and actual evidence: [results](IMPLEMENTATION_RESULTS.md), [native visual review](VISUAL_REVIEW.md).
