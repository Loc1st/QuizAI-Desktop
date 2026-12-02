# TASK009D/E — REST mapping and implementation plan

Operate surfaces. V1 identity + approved visualization palette; native JavaFX only.

| Surface / view | REST field(s) | Rule |
|---|---|---|
| Results class/assignment filters | GET /api/classes; GET /api/v2/teacher/assignments: classId, id, title, status | Owner-scoped endpoints; DRAFT remains in assignment workflow, no publish in results |
| Recipients | GET /api/v2/teacher/assignments/{id}/results list | Count response rows, one recipient/student |
| Graded / donut | StudentResult.bestScore | Non-null graded, null ungraded; never submitted percentage |
| Average / highest | bestScore | Average non-null, max non-null; display normalized ×10 exactly once; no scores stays null |
| Distribution | bestScore | [0,.5), [.5,.7), [.7,.9), [.9,1], one student once, exclude null |
| Grade table | email, attemptsUsed, bestScore; Assignment.maxAttempts | Null ≠ zero; search/sort table only, KPIs remain full assignment scope |
| Drawer / per-attempt chart | attempts: attemptNo,status,normalizedScore,submittedAt,startedAt,deadlineAt,earnedPoints,possiblePoints | Translate IN_PROGRESS/SUBMITTED/TIMED_OUT; plot only non-null terminal scores; no answer-level data |
| Publication dialog | Assignment.scoreReleaseAt, answerReleaseAt, answerReleaseMode; PUT /api/v2/teacher/assignments/{id}/releases | Independent nullable fields, backend non-retract guard retained, ACK only; no inferred firstAvailable timestamps |
| Learning response population | GET /api/classes/{id}/study-summary: studentId,email | Current members returned by backend, not all historical students |
| Participants | completedSessions >0 / response size | No online/diligence inference |
| Sessions/questions | SUM(completedSessions), SUM(totalQuestions) | Completed aggregate only |
| Weighted accuracy | SUM(correctAnswers)/SUM(totalQuestions) | Null at zero denominator, never average individual accuracy |
| Practice donut | correctAnswers, totalQuestions−correctAnswers | Label remainder, not necessarily wrong; zero total empty chart |
| Participation donut | count completedSessions>0 / response size | Zero members empty chart |
| Activity horizontal bars | completedSessions / totalQuestions / accuracy | Metric toggle; sortable, default first10, optional all; null accuracy not a zero result |
| Detail table / progress | email,completedSessions,totalQuestions,correctAnswers,accuracy | Individual response accuracy ×100; null text with no progress fill; search/sort do not change aggregate KPI |

Confirmed source: ApiModels/V2ApiClient; TeacherExamService.results + ExamPolicy.bestScore; V2StudySummaryService.summary.

Contract discrepancy: study-summary SQL returns current members but sums completed sessions across qualifying membership intervals (EXISTS episode), not exclusively the newest/current episode. Aggregate cannot be re-filtered by episode in JavaFX. Show accurate API scope, report limitation; do not change backend. No private endpoint reads.

Implementation: (1) capture incumbent native BEFORE; (2) pure metrics + tests; (3) shared KPI/chart/donut/table/detail components, separate results/learning surface dispatched by TeacherWorkspaceController; (4) latest-request epoch for class/assignment changes, clear stale content immediately; (5) native fixture scenarios/screenshots at three sizes; (6) six Admin regression tasks plus analytics behavior, review rendered images, docs/stop.
