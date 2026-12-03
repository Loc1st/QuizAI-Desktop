# TASK-010G — Kết quả / Thống kê

2026-12-03. OWNER VISUAL APPROVAL: PENDING.

## Source and behavior

StudentResultsController.java/results.fxml and StudentResultsWorkspace.java split RESULTS from ExamController. Official results use four factual KPIs, multicolor integer-axis histogram, center-value donut and native virtualized score table with toolbar search/class/score order. Numeric score order keeps null last; use the toolbar rather than string score-header sort. On-demand history/review is read-only and respects independent score/answer flags.

Private-study tab reuses StudentStudyModel and native chart/donut/progress components. It has weighted data, explicit 50/100 scope, 7/30 loaded-day chart, up to ten quiz groups and virtual history. Route changes in StudyRoute/StudyController/StudentStudyWorkspace only add exact-session review handoff and wait for catalog initialization. Existing A–D UI is preserved.

No optional point-by-exam trend was added: official timestamps do not imply the date a score was earned. No XP, streak, ranking, time-spent, mastery or AI-use metrics were invented.

## Verification status

## Final regression — 2026-12-03

```powershell
./gradlew.bat :quizai-client:build :quizai-client:check :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest :quizai-client:privateStudyBehaviorTest :quizai-client:aiLearningStudioBehaviorTest :quizai-client:studentExperienceBehaviorTest -PstudioCapture=none --continue --console=plain
```

**PASS, exit 0, 1m44s; 16 actionable tasks, 11 executed / 5 up-to-date.** Log: `build/task010efg-verified.log` (ignored build output). Earlier full final runs also passed: `task010efg-final-regression.log` 1m45s and `task010efg-handoff.log` 1m44s; they precede the final discard-dialog cleanup edit and are not substituted for the last run. All four native behavior tasks executed. Smoke rendered 6/6 FXML windows including the new results page. JUnit reports contain 16 tests (6 exam aggregate, 6 existing private study, 4 existing studio), zero failures/errors/skips; unchanged unit inputs were reused UP-TO-DATE in the last run.

| Evidence | Tested scope |
|---|---|
| Existing guiBehaviorTest | Initial read retry, practice save/reconciliation/completion, assigned save failure/retry, ACK ordering/mismatch, deadline read failure/retry and stale IN_PROGRESS handling, terminal history preserving another exam's AI block |
| Existing privateStudyBehaviorTest | A/B distinct screens, 100/50 scope, exact-session GET/resume, serialized ACK/unknown, immutable results, option count, weighted data, explicit AI context, navigation/empty/loading/error/logout |
| Existing aiLearningStudioBehaviorTest | C/D imports/generation/tutor, ACK/unknown-write guards, owned modal/session cleanup and keyboard send; no real provider |
| New E native | Search/no result; one rendered question with real option keys; next/previous retains ACK selection; pending/rejected answer/retry; null clear; blank-answer submit confirmation/cancel; stable unknown-start retry; definitive start rejection permits leaving; unknown submit locks answers and GET confirms terminal; near-deadline/empty/loading/error; all three Stage bounds |
| New F native | Six classes, search, invalid code prevented POST, join ACK, matching class detail, cancel leave no write, committed-then503 join/leave followed by GET+explicit review with no automatic repeat; empty/loading/error; dialogs |
| New G native | Separate official/private tabs, released best-score average, hidden-score exclusion and zero handling, weighted 1/10 rather than 50% mean, on-demand attempt history, table and chart states |
| New unit model | Hidden/null/zero/invalid scores, disjoint 5/7/9/10 boundaries, assignment-ID deduplication, average and server canStart authority over local display time |

These are tested fixture paths plus source review, not an exhaustive proof of every HTTP status/timing interleaving or backend policy. Real authorization, PostgreSQL transactions, exhaustive physical keyboard/screen-reader operation, alternate Windows DPI setups and large-data performance still require runtime acceptance. Existing backend/REST contracts remain unchanged.

## Failures and corrections during this task

- Initial fixture lacked required DTO IDs / correct joined-class route; corrected fixture before using valid-data evidence. A test-only JSON library import was unavailable; removed it without adding dependencies.
- Initial new-screen test was red before EXAMS had its own search/player. No old assertion was weakened.
- Expanded modal run failed: actual Windows nested details/leave dialog stack. Deferred the leave modal until detail closes; fresh extended runs passed.
- Six-class fixture made the first generic “Xem lớp” locator choose another class. Changed the locator to the intended class card, retaining the assertion that its assignment is present. This was an incorrect locator, not a reason to remove class-ID assertions.
- Visual review found narrow density, chart contrast/count ticks, history-dialog height and publication/action clipping. Source fixes and corrected captures were verified before final handoff.
- Old fixture JVMs from failed modal runs were stopped explicitly; the harness now exits nonzero on failure instead of leaving a modal process behind.

Historical server-only CRLF failures remain separate and unchanged: `FullSchemaSourceContractTest`, `P2ASourceContractTest`, `LocalDatabaseDeploymentTest`. They were not rerun; no checksum/migration was edited and Student PASS is not whole-repository PASS.

## Acceptance layers

| Layer | Actual result |
|---|---|
| FUNCTIONAL REGRESSION | PASS — seven-task final command above |
| NATIVE HTTP FIXTURE | PASS — isolated loopback, native JavaFX |
| VISUAL SELF-REVIEW | 90/100, native images opened |
| INDEPENDENT VISUAL REVIEW | ship, 90/100 at reviewed E/F/G source/capture scope; cleanup-only final edit outside its visual verdict |
| OWNER VISUAL APPROVAL | PENDING |
| REAL DEV GUI (live backend) | NOT VERIFIED |
| REAL TEST DB | NOT VERIFIED |
| GEMINI REAL RUNTIME | NOT RUN |

Native HTTP fixtures are isolated loopback servers, never DEV seed data.

REAL DEV GUI against live backend: NOT VERIFIED. REAL TEST DB: NOT VERIFIED. GEMINI REAL RUNTIME: NOT RUN. Historical three server CRLF checksum failures are unchanged and not rerun by this UI task. No Teacher Admin redesign, backend/API/schema/migration/authentication/HMAC/scoring/release/membership policy change, backup/secret access, DB reset, commit/push/reset/stash. Student OVERVIEW redesign is out of scope.

Skills actually used: Impeccable 4.12.1 context/new-work in pinned V1, craft-floor, native audit and polish for layout/type/color/copy/adapt/harden; Superpowers planning, TDD guidance, systematic debugging and verification-before-completion. A fresh read-only finish reviewer inspected source and native screenshots; final disposition is recorded in VISUAL_REVIEW.md. No doctor/init/hooks/plugin install/web detector.

See [REST mapping](REST_MAPPING_AND_PLAN.md) and [native images/review](VISUAL_REVIEW.md).

Image delivery: 3 BEFORE and 19 AFTER PNGs; all links and bounds are listed in VISUAL_REVIEW.md. Stop here for owner inspection. No Student Overview work.
