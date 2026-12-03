# TASK-010A — Student practice implementation

2026-12-02. Source JavaFX implemented; ready for owner inspection. **OWNER VISUAL APPROVAL: PENDING.** This is separate from the teacher Question Bank V1 approval.

## Delivered behavior

PRACTICE is now a progress/continuation/history dashboard. QUIZZES is a separate private library. The dashboard has an authored native checklist/books hero, four factual KPIs, up to three ongoing sessions, a seven-day completion chart, correct/remainder donut and virtualized history. Search, state filter, date/name ordering and Enter on the selected history row work. Charts explicitly describe the loaded history scope and system timezone. Empty history omits empty charts; a new account can reach document-based creation directly from the hero.

Statistics use at most the 50 history entries supplied by REST. Completed counts include COMPLETED entries; aggregate questions/correct use only valid completed aggregates. Weighted accuracy is SUM(correctCount)/SUM(totalQuestions), not an average of percentages. Null differs from zero. Titles absent from the 100-quiz library use a neutral fallback while keeping the session ID. No detail fanout is used to manufacture progress.

The player opens the exact session with GET and renders one snapshot question at a time, including all supplied options. Previous/Next and numbered navigation retain the confirmed answer. The footer remains outside the question ScrollPane. The wide navigator has its own scrolling; the narrow navigator is collapsible. Green navigator state means answered, not correct. Correctness is only shown after COMPLETED.

Answer writes are serialized. Pending/uncertain writes display the last server-confirmed choice, lock completion and offer an exact-session GET. ACKs must match the immutable snapshot and selected question/option. Completion requires a Vietnamese count/skip confirmation and a COMPLETED server response; a committed-then-503 fixture does not show results until GET reconciliation. Results use server totals, a compact donut and read-only review. Wrong/skipped breakdown appears only with complete correctness projection. Retry creates a new session only after explicit confirmation.

AI explanation is explicit, completed-only, uses PRACTICE_SESSION plus the exact practiceQuestionId, and has loading/unavailable/read-history recovery. No automatic explanation calls occur. An error from a previous question remains reconcilable after navigation. No real Gemini was called.

## Navigation and lifecycle

The eight sidebar destinations remain. PRACTICE/QUIZZES no longer enter the legacy combined renderer; that obsolete private renderer was removed. DOCUMENTS/TUTOR retain their existing UI and API flows. New create CTAs use real Shell navigation to DOCUMENTS. Filters, view mode, selected history and outer scroll are retained within the mounted workspace when returning from a player. Result “Về Dashboard” routes to PRACTICE explicitly.

Shell now applies the existing known-active-assignment guard to QUIZZES and DOCUMENTS as well as TUTOR/PRACTICE. Denied navigation restores sidebar selection. Existing ExamController/autosave/release logic is unchanged. Close/logout invalidate callbacks and release user-scoped models. No static user-data cache or answer persistence was introduced.

## Functional regression

Final command, Java 21.0.13 / JavaFX 21.0.9:

```powershell
./gradlew.bat :quizai-client:build :quizai-client:check :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest :quizai-client:privateStudyBehaviorTest --continue --console=plain
```

**PASS, exit 0, 32s; 14 actionable tasks, 10 executed / 4 up-to-date.** Final local log: ignored `build/task010-handoff.log`. Six JUnit tests, zero failures/errors/skips. Five native FXML smoke windows passed. Existing native behavior passed nine scenarios, including assigned exam answer ordering, mismatched ACK, deadline/timeout reads and preservation of the AI block for another active assignment.

New `privateStudyBehaviorTest` passed:

- Distinct destinations; actual library search/grid/list; timestamp-based history ordering; 100 quizzes / 50 virtualized history rows; empty/loading/error/retry. Same-column resize retains card node identity instead of rebuilding100 cards per pixel.
- Weighted 34/61 = 55.7%; six-option snapshot; no correctness before completion.
- Multiple ongoing sessions of one quiz require choosing the exact time/session; continuation uses GET and never start POST.
- Held start disables another start; only one POST. Unknown start reads history and requires reconciliation/explicit acknowledgement before another attempt.
- Answer ACK, held/committed-then-503 answer, last confirmed selection, navigation, mismatched-session ACK and exact GET reconciliation.
- Pending/uncertain completion lock; committed-then-503 complete; results only after COMPLETED GET; immutable completed options.
- Explicit AI context, unavailable provider fixture, stale-question error recovery and read-history reconciliation; zero automatic AI requests.
- Enter opens the selected history session without POST; answer ACK restores focus to the confirmed option; create CTA navigation; known-active-exam blocks all four study/AI entry points and restores selected sidebar; logout and stale response after leaving the workspace.

Tests were not disabled. Existing behavior assertions were kept while routes/locators and explicit confirmation handling were updated. ProgressBar is excluded from the loading-spinner detector because it subclasses ProgressIndicator. Earlier development failures included missing-model RED, duplicated node traversal in the fixture helper, a fixture start response with the wrong quiz ID, readiness races, a UTF-8 PowerShell test-literal error and one missing test import. Those runs were failures; final evidence above is from the corrected full run. Native compilation reports unchecked test-control casts, not a product failure. No final JavaFX CSS lookup/ClassCast warnings were found.

The three historical server CRLF checksum failures remain separate and unchanged: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. The server suite was not rerun, and Client PASS is not a repository/backend PASS claim.

## Source files

Paths below are relative to `quizai-client/`; shared files also implement TASK-010B.

| File | Change |
|---|---|
| src/main/java/com/quizai/client/ui/controllers/StudentStudyWorkspace.java | Separate dashboard/library, bounded reads, filters, exact continuation and start guards |
| src/main/java/com/quizai/client/ui/controllers/PracticePlayerWorkspace.java | Single-question player, ACK/reconciliation, immutable review, explicit AI |
| src/main/java/com/quizai/client/ui/controllers/StudentStudyModel.java | Weighted aggregates, finished-day counts, null handling, review and snapshot validation |
| src/main/java/com/quizai/client/ui/components/StudentStudyComponents.java | Scoped primitives, KPI/pair/donut/hero artwork |
| src/main/java/com/quizai/client/ui/controllers/StudyController.java | Route dispatch; retain documents/tutor; remove obsolete combined practice renderer |
| src/main/java/com/quizai/client/ui/controllers/ShellController.java | Navigation callbacks, leave guard, known-active exam guard, selected-state restoration |
| src/main/resources/fxml/study.fxml | Host new workspaces while retaining legacy document/tutor content |
| src/main/resources/css/student-study.css | Opt-in V1 native control/panel/chart/player/dialog states |
| src/test/java/com/quizai/client/ui/StudentStudyModelTest.java | Six aggregate/null/review/snapshot tests |
| src/guiSmoke/java/com/quizai/client/ui/PrivateStudyBehavior.java | New full-shell HTTP fixture behavior and native screenshots |
| src/guiSmoke/java/com/quizai/client/ui/StudentBehavior.java | Existing business regression with current routes/confirmations |
| build.gradle | privateStudyBehaviorTest task; no new dependency |

Also updated DESIGN.md, CURRENT_STATUS.md and both task report directories. Teacher Admin/common/backend source, REST/schema/migrations, authentication/HMAC/scoring/membership/release policies were not changed. No reset/stash/commit/push; no secrets, `.agents` or runtime/build logs staged.

## Visual evidence and acceptance boundaries

[Visual review and screenshot links](VISUAL_REVIEW.md); [REST mapping](REST_MAPPING_AND_PLAN.md). Six BEFORE and 22 AFTER PNGs in this directory; the accompanying library directory has three BEFORE / 18 AFTER. All main captures include the complete Student shell/sidebar. These are Scene snapshots of actual native windows, not mockups or screenshots of HTML. The modal has a separate native dialog capture.

| Acceptance layer | Actual result |
|---|---|
| Functional regression | PASS, final command above |
| Native HTTP fixture | PASS; isolated loopback data, no DEV seed writes |
| Visual self-review | 90/100, implementation assessment; remaining limits documented |
| Real DEV GUI / live backend | NOT VERIFIED |
| Real TEST PostgreSQL | NOT VERIFIED |
| Real Gemini | NOT RUN |
| Owner visual approval | PENDING |

No Student reference comps were supplied for this task; the comparison uses the requested composition and Question Bank V1 / Teacher Overview precedent, not a pixel-fidelity claim. Native artwork is intentionally flat and less detailed than rendered commercial illustration. At small sizes, charts/history and long options require vertical scrolling; the action footer stays reachable. Screen-reader operation, OS physical keyboard/mouse automation and other DPI settings were not verified.

REST does not supply idempotent practice-start keys or complete history/pagination. The UI never blindly retries an unknown POST; a bounded history read cannot prove the absence of a server-created session across tabs/clients. Existing Shell exam-state knowledge arrives asynchronously; backend AI authorization remains the authority during the pre-response window. No backend policy change was attempted. OVERVIEW/EXAMS/RESULTS still share ExamController and are deferred as requested.

Skills actually used: Impeccable 4.12.1 craft/critique/layout/type/color/distill/clarify/adapt/harden/polish principles applied as one native workflow, with screenshot inspection instead of web detectors; Superpowers planning/TDD/systematic-debugging/verification and a focused read-only code review. The review identified stale AI recovery and unknown-start guard issues, now fixed and covered. No plugin installation, doctor/init/hooks or real provider call. Stop here for owner inspection.
