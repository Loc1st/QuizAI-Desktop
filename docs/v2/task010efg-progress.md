# TASK-010E/F/G checkpoint

## Direction and implementation plan

User specification is the approved execution scope; inherit V1 and current Student components. Operate mode. No new visual world, approval round or dependencies. Sequential implementation in the existing working tree; no commits.

- [x] E: Preserve ExamController answer/start/submit/deadline engine; replace assignment list and add single-question player. Keep legacy OVERVIEW rendering untouched via an explicit mode. Add native fixtures, BEFORE/AFTER and targeted regression before F.
- [x] F: Class library with contextual join/leave dialogs, bounded assignment metadata and type-safe navigation. Reconcile unknown membership writes through GET; never auto-retry POST. Verify before G.
- [x] G: Separate results workspace, released-score aggregates and independent practice analytics; on-demand attempt detail, existing practice results handoff. Verify final Student regression and native screenshots.

## Review focus

ACK callbacks must retain the correct answer/attempt across question navigation. Unknown start/submit keeps its request ID. Hidden score/answer data must not enter UI or charts. Historical assignments survive missing current membership. Leaving results/classes must not clear the shell's active-exam AI guard. All private data remains session-local.

## Current checkpoint

Latest state: FINAL HANDOFF, all E/F/G stages verified. See FINAL HANDOFF at the end for exact command/log and image counts. Earlier checkpoint entries below are historical; do not restart E. Next action is owner acceptance, no automatic implementation. C/D regression is included in the final run.

## Direction contract

THESIS: Three distinct jobs: receive/take an official exam, manage own memberships, understand released results. The exam player is focused and single-question.

OWN-WORLD: Existing V1 purple/light surfaces, Segoe UI and native line icons; semantic green ACK, amber uncertainty, rose error. No correctness colors during an exam.

STORY: Browse real assignments, explicitly confirm a start, answer with server acknowledgement, explicitly submit, then view only released results. Class membership and private practice remain separate.

FIRST VIEWPORT: Assignment/class hero above compact KPIs and searchable grid. Exam header/timer above 70/30 question/navigator, fixed submit footer. Results KPI row above compact paired charts and a virtual table.

FORM: seed: none (pinned), user: “Kế thừa QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1”; “Hiển thị một câu tại một thời điểm.”

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.

## Checkpoint E — 2026-12-03
Source: ExamController.java (new rendering, existing engine), exams.fxml, StudentExamModel.java, StudentExperienceComponents.java, scoped student-experience.css, ShellController legacy OVERVIEW mode. New native ExamExperienceBehavior. Old raw-enum locator changed to Vietnamese submitted label; business assertions retained.
Tests: guiBehaviorTest + studentExperienceBehaviorTest PASS, exit 0, 17s, build/task010e-checkpoint.log. Earlier missing fixture DTO fields and test-only JSON dependency failed; corrected fixture, no dependency added. Native BEFORE/AFTER at 3 sizes and player opened at 1280. Remaining final evidence: additional pending/dialog/terminal states and full final regression.
Next: F Class workspace; preserve E engine. No backend/DB changes.

## Checkpoint F — 2026-12-03
Source: StudentClassesWorkspace, StudentAreaWorkspace, ClassesController/classes.fxml adapter, StudentRoute and scoped components. Membership remains server-owned. Source normalizes no input beyond trim; codec-derived validation accepts lower/uppercase hex. Unknown join/leave requires membership GET and explicit review, never automatic POST.
Test: studentExperienceBehaviorTest PASS exit 0, 11s, build/task010f-checkpoint.log. Native class search, invalid code prevented POST, join ACK and class-specific assignment detail pass alongside E scenarios. Opened 1280 screenshot; deferred relayout removed cached two-row KPI whitespace. Dialog theme lookup warning found; targeted theme-root correction queued. Next: G results/analytics, then complete all-state evidence/final regression.

## G and final hardening checkpoint
G source implemented; test + native aggregate checkpoint PASS 19s (build/task010g-checkpoint.log). New StudentExamModelTest has six cases. Independent source review found start/submit definitive-rejection navigation traps, name-based class filter collisions, missing reconcile epoch and direct-session initial catalog skip. These are corrected. Narrow E/F now compact hero/KPI so first action appears; chart labels have contrast and integer count ticks.
Expanded native run exposed an actual Windows modal transition failure. build/task010efg-refine.log and refine2 failed; JVM stack showed nested details/leave showAndWait. Source now defers leave modal until detail closes. build/task010efg-refine3.log PASS exit0 32s. Current expanded run: build/task010efg-expanded.log; next inspect result, open final images, run all seven Student tasks and finalize reports. No new redesign planned.

## Final verification gate
Expanded2 PASS 48s/exit0, build/task010efg-expanded2.log: includes unknown join/leave readback/no repeat, stable start ID, submit unknown GET recovery, definitive start rejection, and all-state captures. Expanded first run failed because the many-class fixture locator chose another class; locator now selects named class card and the assignment assertion is unchanged. Reviewer identified results-detail window sizing on async load and table capture scroll. Dialog now has bounded prefHeight; table capture resets scroll after each resize. Next exact action: full seven-task final regression, inspect its exit/log and corrected detail/table images; only documentation remains if successful.

## FINAL HANDOFF — no further implementation queued

All three stages complete within JavaFX UI scope. Last source change registers the discard confirmation as an owned dialog so expiry teardown closes it. No further source edits after verification.

Final command: build/check/javafxSmokeTest/guiBehaviorTest/privateStudyBehaviorTest/aiLearningStudioBehaviorTest/studentExperienceBehaviorTest with -PstudioCapture=none --continue --console=plain. PASS exit0, 1m44s, 16 actionable / 11 executed / 5 up-to-date. Log: build/task010efg-verified.log. Six FXML native smoke renders; 16 valid JUnit results, zero failure/error/skip. All four behavior runners executed. No disabled assertions.

Evidence: E 3 BEFORE / 28 AFTER; F 3 / 15; G 3 / 19. Stage1024×720,1280×800,1920×1080 and actual Scene/workspace dimensions asserted. Corrected table/history/native images opened directly. Independent finish reviewer: ship,90/100 at reviewed scope; final cleanup-only registry edit is outside its visual verdict and covered by final regression. Owner approval PENDING. Live DEV/TEST DB unverified, Gemini not run.

Remaining work: owner visual/runtime acceptance only; no automatic next task. For resume, read each task's IMPLEMENTATION_RESULTS.md/VISUAL_REVIEW.md; no code rebuild or redesign is needed absent a new defect. No commit/push/reset/stash, no DB/backend/API/Teacher changes. Student OVERVIEW remains out of scope.
