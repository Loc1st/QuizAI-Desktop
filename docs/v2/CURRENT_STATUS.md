## TASK-015 — assignment scheduling/publication/results (2026-12-14)

Source implemented: native scheduling presets/clock, three-step assignment with real quiz handoff, recipient states/validation, independent V6 publication draft choices, responsive summary/fixed footer, Admin overlay toast and Student terminal result/refresh. Server finalizes immediate opening with database clock into existing timestamp columns; no schema/migration change.

Real PostgreSQL TEST readiness/Flyway6 and authenticated assignment/score-safety/deadline/rollback test PASS. Common42/Admin14/Client23, schema67/deployment26 PASS; server231/234 with the same3 historical checksum failures. Native Teacher/Student/publication/clock and FXML smoke PASS; backend assemble and desktop packaging PASS. [Results](task015-assignment-publication-ux/IMPLEMENTATION_RESULTS.md) · [Visual review](task015-assignment-publication-ux/VISUAL_REVIEW.md). DEV GUI E2E and owner approval pending; restart all three applications after saving drafts/ending exams. No Google, DEV fixtures, migration, HMAC/config change or commit/push.

## TASK-014 — subject bank and quiz builder (2026-12-14)

Source implemented: automatic teacher/subject storage with transaction serialization and collision rejection; bank-free normal authoring; in-place subject/chapter dialogs; two-step card review, explicit bulk approval, partial ACK retention and acknowledged quiz handoff to assignment. Incoming TASK-013 UX work retained.

V6 unchanged. Real DEV/TEST read-only catalogs match24 tables /6 migrations /64 CHECK. Real TEST resolver/account fixtures pass with rollback and existing-data fingerprints. Common42/admin14/client23 tests pass; server227/230 pass with the same3 historical legacy checksum failures. V6 schema67 and deployment26 tests pass. Native authoring/Teacher/Student checks and final evidence are detailed in `task014-subject-bank-quiz-builder/IMPLEMENTATION_RESULTS.md`. No extra real Gemini calls or DEV fixture writes; owner GUI acceptance and real parallel PostgreSQL request acceptance remain separate.

# Teacher authoring UX follow-up — 2026-12-13

Two-step AI flow implemented: preview ACK automatically opens compact answer-visible review, explicit per-row/bulk confirmation, edit resets confirmation, select/delete, fixed save reason and sequential existing-API persistence with partial ACK retention. Unknown writes are not replayed. Final native5/10/50 + invalid output, Teacher/Student behavior and build/schema checks PASS. This UI iteration used fixtures only; earlier real Gemini evidence remains separate. V6/frozen release, local config/launchers and credentials unchanged. [Results](task013-authoring-ux/IMPLEMENTATION_RESULTS.md) · [Checkpoint](task013-authoring-ux/PROGRESS.md).

Earlier checkpoints follow.
# TASK-013 local launch checkpoint —2026-12-13

Private JSON configuration, existing DPAPI HMAC auto-load, six BAT launchers and four IntelliJ Run configurations implemented. Desktop receives only the public API origin; Backend retains all V6 guards and old private-document storage path. Gemini error codes and Teacher Continue feedback fixed; discovery/fallback retained. HMAC file read locally PASS and unchanged. See [local launch](task013-ai-reliability/LOCAL_LAUNCH.md) and [verification](task013-ai-reliability/LOCAL_LAUNCH_RESULTS.md).

Final full backend218/221 (same3 historical CRLF failures), Common40/40, Admin14/14, Client23/23; schema67/67/deployment26/26 and assembly PASS. Launcher14 offline guards and actual packaged Teacher/Student auth-window fixture PASS; native Teacher/Student/publication/FXML regressions PASS. REAL Gemini/PostgreSQL business acceptance remains BLOCKED: the private key/DEV/TEST password fields are still empty. No schema/migration, HMAC replacement, data change, commit or push.

Earlier checkpoints and evidence follow.

# TASK-013 current checkpoint —2026-12-12

Gemini reliability source implemented for Teacher and Student: approved-model discovery/probes/cache/fallback, bounded retry/quota/safety/MCQ validation,2 AI operations and network outside all database transactions. Short preparation/commit phases revalidate session/source/ownership and any new exam; V6 schema/readiness/migrations/frozen release and TASK011/012 work preserved. No provider key, database or live Google call accessed; no migration, HMAC change or commit/push.

Final backend212/215 with only3 historical legacy CRLF failures. Common38/38, Admin14/14, Client23/23; V6 schema67/67 and DEV deployment guards26/26; builds/assemble PASS. Native Teacher authoring/business, Student AI documents/Tutor, exam ACK/revision/submit, TASK012 popup and both smoke suites passed with localhost fixtures. Real Gemini/PostgreSQL acceptance NOT_RUN pending privately configured key/approved models/TEST setup. [Results](task013-ai-reliability/IMPLEMENTATION_RESULTS.md) · [Private configuration/startup/demo](task013-ai-reliability/DEMO_ACCEPTANCE.md) · [Model policy](task013-ai-reliability/MODEL_POLICY.md).

Earlier checkpoints below retain their historical evidence and scope.

# TASK-012 current checkpoint — 2026-12-12

Owner revoked V7. TASK-012 retains V6: shared native publication popup in assignment cards/new drafts/results, calendar + hour/minute spinners, real close-time shortcut, server-ACK immediate confirmation and backend safety for legacy submission-mode answer release. No migration or schema/guard/frozen-release modification. Owner reports DEV V6 deployment complete; old TASK011 HOLD entries below are historical, not the current owner-reported deployment state.

Offline V6 schema/operator regression, desktop build/check, common tests and native popup/results/assignment/account fixtures verified; full backend retains three historical legacy CRLF failures. Live PostgreSQL/runtime acceptance is not independently verified in TASK-012 because this process has no database/HMAC configuration. [Results](task012-publication/IMPLEMENTATION_RESULTS.md) · [Start/manual acceptance](task012-publication/RUNTIME_ACCEPTANCE.md) · [Progress](task012-publication/PROGRESS.md).

# TASK-011 current account checkpoint —2026-12-11

**Latest DEV preflight hotfix:** FK guard counted70 objects (42 FK+28 functions) against correct expected42. Namespace-aware V5/V6 contract validation and expected/actual diagnostics implemented; safe read-only collection retains final rejection. Signed source/TEST evidence and existing backup/receipt remain intact. No DEV migration. [Audit](task011-account-identity/V5_CONSTRAINT_COUNT_ROOT_CAUSE.md) · [Read-only command](task011-account-identity/MIGRATION_AND_DEPLOYMENT.md).

**DEV deployment HOLD pending live read-only preflight.** Fixed a proven five-row history call into the frozen six-only validator. Backup/receipt preserved; bytes/SHA/TOC valid, current data freshness pending. New `-ReadOnlyPreflight` uses the deployment's exact Java guard pipeline with read-only transaction/rollback and named diagnostics. No new migration command until real PASS. [Current command and root cause](task011-account-identity/MIGRATION_AND_DEPLOYMENT.md), [audit](task011-account-identity/DEV_PREFLIGHT_ROOT_CAUSE.md). Earlier DEV-apply instructions are historical.

V6/account backend, Common and native Student/Teacher authentication/profile source implemented. Previous desktop build/check, native smoke/account fixtures and TASK009/010 behavior evidence retained;66 AFTER captures inspected/refined, owner visual approval pending. DEV backup SQL42883 hotfix complete: explicit text[] comparison, safe SQLSTATE diagnostics,12/12 offline operator tests and67/67 schema guards PASS; backend assemble PASS. Last full backend tests retained three historical CRLF failures; no whole-system PASS or live DEV GUI claim.

Real PostgreSQL TEST V6 migration/account integration/readiness/rollback **PASS**, owner-run evidence `.gradle/task011-v6-test/20261210T230340723/` verified. Current V6 and accepted release SHA match; TEST is not rerun or refrozen. Signed V1–V5 source/checksums remain unchanged. Official Flyway DEV adapter/private backup/Terminal-confirmed upgrade prepared; **DEV backup, migration and runtime NOT_RUN pending owner execution**. No legacy DB access, HMAC change, Gemini, commit or push. [Deployment commands](task011-account-identity/MIGRATION_AND_DEPLOYMENT.md), [results](task011-account-identity/IMPLEMENTATION_RESULTS.md), [progress](task011-account-identity/PROGRESS.md), [visual review](task011-account-identity/VISUAL_REVIEW.md).

Earlier TASK009/010 evidence and source are preserved. Historical checkpoints below retain their original states.

# QuizAI Desktop V2 — current checkpoint

Updated: 2026-12-03. Development checkpoint, not a completed product.

## TASK-010H — Student Shell / Overview handoff (2026-12-03)

Student now has a grouped eight-destination248/72px Sidebar with real account/single logout, compact breadcrumb Shell and a dedicated real Overview (no ExamController/DemoData landing). Hero/KPI/action/chart/result/document regions use five independent owner-scoped GETs. Typed routes resume exact practice/attempt IDs and select document/private-results context through existing guards. Collapse retains current workspace, input, timer, pending answer and revision state. A–G content/Teacher Admin remain preserved.

Final eight-task Student command **PASS, exit0,2m4s**, log `build/task010h-verified.log`: build/check/smoke/guiBehavior/privateStudyBehavior/aiLearningStudioBehavior/studentExperienceBehavior/studentOverviewBehavior. All5 native behavior runners executed;7/7 FXML windows rendered;22 valid JUnit results with zero failures/errors/skips (unchanged unit inputs reused). Old strict fixtures now include the exact new Overview GET joined-classes read; two landing locators updated, all AI/no-start/cleanup business assertions retained. Development failures and exact corrections are recorded in the report.

**VISUAL SELF-REVIEW:90/100. INDEPENDENT REVIEW:recommend acceptance,91/100 at reviewed H scope. OWNER VISUAL APPROVAL:PENDING.** Three BEFORE/38 AFTER native PNGs include expanded/collapsed Overview and states at actual1024×720,1280×800,1920×1080 plus all8 destinations in both modes at1280. Captures were opened directly; KPI clipping/cached height, technical copy and short Sidebar spacing were corrected. Native tests pin KPI containment/16px gap and exact no-REST collapse behavior.

**NATIVE HTTP FIXTURE:PASS. REAL DEV GUI/REAL TEST DB:NOT VERIFIED. GEMINI REAL RUNTIME:NOT RUN.** No backend/API/DB/schema/migration/scoring/release/membership/HMAC changes, secret/backup access, DB reset, commit/push/reset/stash or TASK-011 work. Historical server-only three CRLF checksum failures unchanged/not rerun. Stop for owner acceptance; prior entries below are historical checkpoints.

[Implementation](task010h-student-overview-sidebar/IMPLEMENTATION_RESULTS.md) · [Mapping](task010h-student-overview-sidebar/REST_MAPPING_AND_PLAN.md) · [Screenshots](task010h-student-overview-sidebar/SCREENSHOTS.md) · [Review](task010h-student-overview-sidebar/VISUAL_REVIEW.md) · [Resume progress](task010h-student-overview-sidebar/PROGRESS.md).

## TASK-010E/F/G — Student exam, class and results handoff (2026-12-03)

EXAMS now has its own assignment dashboard, explicit pre-start confirmation, one-question player, server-based countdown, answer navigator/ACK states and fixed submit footer. The existing engine/request IDs/revisions are retained. CLASSES now has a real membership library, contextual join/leave and unknown-write readback. RESULTS is a separate workspace with independent official released-score and private weighted-study tabs; typed routes preserve assignment/class/session identity. OVERVIEW is not redesigned; TASK-009/010A–D work remains preserved.

Final seven-task Student regression **PASS, exit0,1m44s**, log `build/task010efg-verified.log`: build/check/smoke/guiBehavior/privateStudyBehavior/aiLearningStudioBehavior/studentExperienceBehavior. 6/6 FXML rendered,16 valid JUnit results with zero failures/errors/skips; all four native behavior runners executed. Final source cleanup also included owned discard-dialog teardown on auth expiry. Existing server-only three CRLF checksum failures unchanged/not rerun; no whole-repository PASS claim.

**VISUAL SELF-REVIEW:90/100. INDEPENDENT REVIEW:ship,90/100 at reviewed source/capture scope. OWNER VISUAL APPROVAL:PENDING.** 9 BEFORE /62 AFTER PNGs include full shell at asserted1024×720,1280×800,1920×1080. Corrected narrow actions/table labels, integer chart axes/contrast and async history dialog were opened and reviewed. The cleanup-only last edit is outside the independent visual verdict, but included in the final regression.

**NATIVE HTTP FIXTURE:PASS. REAL DEV GUI / REAL TEST DB:NOT VERIFIED. GEMINI REAL RUNTIME:NOT RUN.** No DB/API/backend/Teacher redesign, secrets/backup access, migration/checksum change, DB reset or Git commit/push/reset/stash. Stop for owner acceptance; do not begin Student Overview.

[Exam report](task010e-assigned-exams/IMPLEMENTATION_RESULTS.md) · [Class report](task010f-student-classes/IMPLEMENTATION_RESULTS.md) · [Results report](task010g-student-analytics/IMPLEMENTATION_RESULTS.md) · [Resume checkpoint](task010efg-progress.md).

## TASK-010C/D — Document Studio and AI Tutor handoff (2026-12-03)

Native Documents now has a metadata library, compact truthful KPI, import/paste dialogs and READY-source AI generator. Tutor has PDF-ready source/history, separate USER/ASSISTANT bubbles, independent message scroll and fixed composer, plus explicit completed-practice question context. Typed routes preserve documentId/quizId without automatic conversation or practice creation. Scoped V1 styling, server ACK/unknown-write reconciliation, stale-response isolation and owned-dialog cleanup are implemented. TASK-009/010A/B source and existing exam policies are preserved.

Resume verified the last fixture-file helper change first: aiLearningStudioBehaviorTest PASS51s/exit0. Final six-task Client regression (build,check,javafxSmokeTest,guiBehaviorTest,aiLearningStudioBehaviorTest,privateStudyBehaviorTest) **PASS1m7s/exit0**. Ten valid JUnit results have zero failures/errors/skips;5/5 native FXML windows and all native behavior tasks pass. Added native Enter dispatch retains the send/ACK assertions. Logs and precise commands are in the reports. No tests/assertions disabled.

**VISUAL REVIEW: performed; self-review90/100. OWNER VISUAL APPROVAL:PENDING.** Documents has3 BEFORE/28 AFTER images; Tutor3 BEFORE/27 AFTER. Actual Stage1024×720,1280×800,1920×1080 is asserted. Existing full-shell images were opened; only three generator captures needed a focused scroll correction during handoff. The prior independent review agent hit its usage limit before final verdict; self-review is explicitly distinguished from independent/owner approval.

**NATIVE HTTP FIXTURE:PASS. REAL DEV GUI/REAL TEST DB:NOT VERIFIED. GEMINI REAL RUNTIME:NOT RUN.** Frontend fixture upload is not server extraction acceptance. Existing bounded catalogs/history, lack of idempotency/streaming/structured availability and generic409/503 responses remain limits. Historical three server CRLF checksum failures are unchanged and not rerun. No backend/API/schema/migration/Teacher redesign, secrets or backup access, DB reset, commit/push/reset/stash or TASK-010E work.

[Documents implementation](task010c-learning-documents/IMPLEMENTATION_RESULTS.md) · [Documents mapping](task010c-learning-documents/REST_MAPPING_AND_PLAN.md) · [Documents images/review](task010c-learning-documents/VISUAL_REVIEW.md) · [Tutor implementation](task010d-ai-tutor/IMPLEMENTATION_RESULTS.md) · [Tutor mapping](task010d-ai-tutor/REST_MAPPING_AND_PLAN.md) · [Tutor images/review](task010d-ai-tutor/VISUAL_REVIEW.md). Stop for owner inspection; prior entries below retain their historical status.

## TASK-010A/B — Student practice and private library checkpoint (2026-12-02)

PRACTICE now has a dedicated progress/continuation/history dashboard; QUIZZES is a separate searchable/filterable/sortable grid/list library. Scoped V1 Student components provide a native artwork hero, truthful50-entry-history KPI,7-day completion chart, correct/remainder donut, bounded100-quiz library and virtualized history. The one-question player preserves server-confirmed answers, supports arbitrary snapshot options, stable responsive navigation and a fixed action footer. Results are completed-only/read-only with canonical aggregates, exact wrong/skipped projection and explicit PRACTICE_SESSION AI explanation/recovery. DOCUMENTS/TUTOR creation flows and ExamController remain intact.

**FUNCTIONAL REGRESSION: PASS** — final Java21 command ran Client build/check/javafxSmokeTest/guiBehaviorTest/privateStudyBehaviorTest, exit0/32s;6 JUnit tests,5/5 native FXML windows, retained assigned-exam scenarios and new full-shell HTTP fixture behavior. Coverage includes exact GET continuation, multiple sessions, double-start guard, ACK/unknown/mismatched answer responses, completion reconciliation, immutable review, AI stale-question recovery/context,100/50 limits, Enter navigation, known-active exam study-route blocking/selected state, stale reads and logout. No assertions disabled. Development failures and fixes are recorded in the reports.

**VISUAL SELF-REVIEW:90/100; OWNER VISUAL APPROVAL:PENDING.** Native BEFORE/AFTER at Stage1024×720,1280×800,1920×1080 include the complete shell/sidebar and were opened for inspection. Empty CTA, oversized result summary and navigator reparenting defects were corrected before handoff. Native fixture PASS is separate from real runtime acceptance: **REAL DEV GUI/REAL TEST DB NOT VERIFIED; REAL GEMINI NOT RUN.** The historical3 server CRLF checksum failures remain unchanged and were not rerun; no backend/full-suite PASS claim.

REST still limits history50/quizzes100 and has no practice-start idempotency key. Unknown POSTs are never blindly retried; bounded history cannot prove absence across clients. Existing Shell learns assigned-exam state asynchronously, so backend AI authorization remains authoritative before that response. No backend/common/Teacher/schema/migration/policy changes or credentials access, database reset, reset/stash, commit/push. OVERVIEW/EXAMS/RESULTS sharing ExamController is deferred as requested. Stop here for owner inspection.

[Practice results and limits](task010a-student-practice/IMPLEMENTATION_RESULTS.md), [practice visual review/images](task010a-student-practice/VISUAL_REVIEW.md), [library results](task010b-personal-quizzes/IMPLEMENTATION_RESULTS.md), [library visual review/images](task010b-personal-quizzes/VISUAL_REVIEW.md). Earlier checkpoints below retain their recorded acceptance status.

## TASK-009F — overview dashboard checkpoint (2026-12-02)

Native teacher Overview now follows the owner-supplied hero/KPI/chart/task composition under Question Bank V1. Dedicated workspace/model/components, scoped overview.css and authored Canvas artwork provide four truthful KPI, assignment-status/difficulty charts, actionable queue, deadline-ordered assignments, selected results/practice and six navigation shortcuts. Four independent catalog GETs; selected aggregate GETs only. Time-derived status uses session-local HTTP Date with monotonic elapsed time and stale/expiry fallback, not device wall-clock or exam authority. No unsupported history/trends/growth or fake quiz drafts.

**FUNCTIONAL REGRESSION: PASS** —8 Admin tasks plus common check, full run exit0/2m10s;14 Admin+33 Common JUnit,7/7 FXML smoke. New native behavior verifies4+2 read budget, scope/refresh/stale response, exact analytics context/retry, idle closing boundary/no GET, no-data/no-quizzes, partial errors and logout cleanup. Initial old landing locator failure and one Windows native teardown crash are recorded; final full rerun PASS, no disabled assertions.

**VISUAL SELF-REVIEW:89/100**, after opening BEFORE/AFTER native shell images at1024×720,1280×800,1920×1080 and fixing critical layout drift. Below internal90 target: flat illustration and desktop density remain less refined than comp. **OWNER VISUAL APPROVAL: PENDING**. REAL DEV GUI/REAL TEST DB NOT VERIFIED; Gemini NOT RUN. Historical three CRLF checksum failures unchanged, no backend/full-suite PASS claim.

[Implementation and limitations](task009f-overview-dashboard/IMPLEMENTATION_RESULTS.md), [visual comparison](task009f-overview-dashboard/VISUAL_REVIEW.md), [screenshots](task009f-overview-dashboard/SCREENSHOTS.md), [REST mapping/plan](task009f-overview-dashboard/REST_MAPPING_AND_PLAN.md). No backend/schema/contract/migrations changes, no reset/stash/commit/push; stop for owner review.

## TASK-009D/E — teacher results and learning analytics checkpoint (2026-12-02)

Two real JavaFX dashboards now replace the legacy RESULTS/SUMMARY views, using opt-in Question Bank V1 styling and the requested visualization palette. Results has owner-scoped class/assignment filters, four KPIs, exclusive best-score histogram, graded/ungraded donut, virtualized searchable/sortable grade table, full attempt-history drawer and independent score/answer publication dialog. Learning has actual completed-practice aggregates, weighted accuracy, correct/remainder and participation donuts, switchable horizontal activity bars and sortable detail table. No private student data is requested.

**FUNCTIONAL REGRESSION: PASS — six required Admin tasks plus the new analyticsDashboardBehaviorTest**, full run exit0/1m29s,10 JUnit and7/7 native FXML smoke. Final dashboard-only build/check/analytics rerun PASS20s after polish and release reconciliation guard (details in both reports). Native HTTP fixture screenshots with shell/sidebar at Stage1024×720,1280×800,1920×1080 are stored as BEFORE/AFTER and have been opened for visual review. Functional PASS and visual review remain separate; **OWNER VISUAL APPROVAL: PENDING**. REAL DEV GUI / REAL TEST DB NOT VERIFIED; Gemini NOT RUN. Three historical server checksum CRLF failures remain separate and unchanged.

**Contract limitation:** actual study-summary includes completed sessions in qualifying membership intervals for current members, rather than exclusively the newest membership episode. JavaFX accurately states that scope; no backend or membership change was made. Latest-episode-only acceptance remains unsupported by the present aggregate contract. No fabricated metrics/trends, backend/database/API/migration changes, reset/stash, commit/push or next task.

Evidence: [Results report and images](task009d-results/IMPLEMENTATION_RESULTS.md), [Learning analytics report and images](task009e-learning-analytics/IMPLEMENTATION_RESULTS.md). Owner provisionally accepted009C before this task; historical entries below retain the status recorded at their original handoff.

## TASK-009C-FIX — question selection checkpoint (2026-12-02)

Owner provisionally accepted009C and requested selection UX fixes. Two source cards now precede separate quiz/bank browsers, with V1 circle stepper. Assignment-only bank selection enforces one subject, retains chapters/search/difficulty/order across steps, has virtualized results and selected summary, bulk/remove/reorder/full preview and confirmed subject change. Existing quizzes and Quiz Builder retain multiple-subject support, verified by native fixture creation and PUBLISHED ACK.

**FUNCTIONAL REGRESSION: PASS —6/6 Admin tasks on final source,1m13s,5 JUnit/7 FXML smoke and native behavior.** Native shell images at1024×720/1280×800/1920×1080 have been opened and reviewed; visual review remains separate. Final command/evidence in [selection FIX report](task009c-assignment/QUESTION_SELECTION_FIX_RESULTS.md). OWNER VISUAL APPROVAL: PENDING. DEV/TEST PostgreSQL runtime not verified; Gemini not run. Prior009A/B/C source/evidence retained; no backend/migrations/checksum changes, reset/stash, commit/push or next task.

## TASK-009C — assignment workspace checkpoint (2026-12-02)

Native JavaFX assignment management and three-step choice/setup/full-review workflow implemented with opt-in Design System V1. Search/status/class filters, honest deadline-derived counts, empty/loading/error/no-result, DatePicker/hour inputs, live summary, full MCQ preview and fixed footer are in place. Existing create/publish ACK, exact version/order, recipient and ambiguous-write/reconciliation guards remain. TASK-009B is provisionally accepted at medium visual quality by the owner; its source UI was not redesigned in TASK-009C.

**FUNCTIONAL REGRESSION: PASS**, six requested Admin tasks on final application source (exit0,54s;2 JUnit,7/7 FXML smoke plus native behavior). Native fixture AFTER images include shell/sidebar at1024×720,1280×800,1920×1080; BEFORE retained separately. **VISUAL REVIEW: performed; OWNER VISUAL APPROVAL: PENDING**. REAL DEV GUI / REAL TEST DB not verified; REAL GEMINI not run. Three historical checksum CRLF failures remain recorded separately; no backend/full-suite PASS claim. No reset/stash/revert, migrations/checksum changes, commit/push or next task. [Implementation, limits and screenshot index](task009c-assignment/IMPLEMENTATION_RESULTS.md).

Historical checkpoints below retain their original acceptance status; this section is current for assignment workspace.

## TASK-009B-FIX — current visual checkpoint

Owner rejected the initial TASK009B render. Actual JavaFX source has now been corrected for card geometry, header/list columns, control skins, manual hierarchy, contextual dialogs and fixed classification/footer. Six Admin tasks PASS in final run; native AFTER images include shell/sidebar at1024×720,1280×800,1920×1080. Functional regression PASS is separate from visual review; **OWNER VISUAL APPROVAL: PENDING**. Real DEV/TEST/Gemini remain unaccepted. Historical checksum issues unchanged. [Visual fix report, BEFORE and AFTER](task009b-quiz-builder/VISUAL_FIX_RESULTS.md). Stop for owner inspection; no commit/push or next task.

## TASK-009B implementation — 2026-12-02

Native list/search/name-sort, separate three-method choice and responsive manual editor now use Design System V1. Catalog/answer/bank/review/version/order/write guards preserved; exact bank→editor route regression PASS. All six requested Admin build/check/smoke/behavior tasks PASS on Java21; native screenshots at1024×720/1280×800/1920×1080. HTTP fixture evidence only; REAL_DEV_GUI/REAL_TEST_DB/REAL_GEMINI not accepted in this session. Three historical CRLF checksum failures not changed or rerun. No draft-quiz button or fabricated timestamps. No commit/push; stop for owner acceptance. [Results and screenshot index](task009b-quiz-builder/IMPLEMENTATION_RESULTS.md).

## TASK-009A final polish — 2026-12-02

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1.

| Hạng mục | Trạng thái |
|---|---|
| OWNER VISUAL APPROVAL | PASS — chủ dự án duyệt List1280×800, Detail1280×800, List1024×720, Large-data1920×1080 |
| FINAL POLISH | PASS — giữ nguyên bố cục/palette; bổ sung pressed states, CSS component contracts, scrollbar states; loading trung tính và error riêng |
| NATIVE FIXTURE TEST | PASS — cả năm task Admin yêu cầu, Java21; native Stage ở1024×720,1280×800,1920×1080 |
| REAL DEV GUI | Chưa nghiệm thu; chưa có cấu hình DEV runtime trong phiên này |
| REAL TEST DB | Chưa nghiệm thu; chưa có cấu hình TEST runtime trong phiên này |

Lệnh chạy: `gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:bankBrowseBehaviorTest :quizai-admin:guiBehaviorTest --console=plain`, JDK21.0.13. Exit0, BUILD SUCCESSFUL. Hai unit tests PASS; smoke7/7 FXML; bank native fixture gồm62 môn/1004 câu, filters/search/chips/history/exact-version navigation/loading/empty/503/retry/Tab/Enter/Escape; hồi quy TASK008 gồm PDF và guards PASS. Không chạy backend hoặc các test không liên quan trong phiên polish.

Ba lỗi checksum CRLF cũ vẫn được ghi nhận riêng theo lần chạy trước: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Không chạy lại toàn build/server suite, không đổi expected checksum, archive hoặc migrations. Không suy diễn full build PASS từ Admin PASS.

Design System V1 tiếp tục opt-in `.qa-design`; button hierarchy, input/search, selectable button, chip, badge, panel/list/detail/dialog/toast, typography/spacing/states được ghi trong DESIGN.md. Popup toast là hợp đồng CSS tái sử dụng, chưa thay Toast ở màn khác. Không đổi backend/API/DB/nghiệp vụ, không Gemini/reset/commit/push. Không triển khai trang Tạo bộ đề ở phiên này.

Các checkpoint dưới đây là lịch sử; phần TASK-009A ở trên là trạng thái hiện hành cho Ngân hàng câu hỏi.

## TASK-008 implementation checkpoint

- New Admin shell destinations separate classroom dialogs, read-only subject/chapter/question browsing, three quiz creation sources and assignment list/form. Manual/review/version/approval and assignment preview/confirm/PUBLISHED ACK are implemented with REST; question-write ambiguity requires reconciliation.
- Deterministic teacher PDF preview and chapter/full-subject Gemini preview endpoints were added using existing V2 tables and owner/role checks. PDF tests generate real PDFs; native import tests use localhost HTTP fixtures. AI remains disabled until private server key/model configuration and operator acceptance flag; REAL_GEMINI is NOT_RUN.
- Latest full Java21 verification: **248 JUnit PASS, 3 FAIL, 0 SKIP**, plus **5/5 native JavaFX smoke/behavior tasks PASS** across Admin and Client. Full build exit1: three historical archive-checksum tests see CRLF workspace bytes instead of the signed LF Git blob. Confirmed by byte/hash comparison; no archive/migration/checksum assertion was modified to mask it.
- An isolated copy of current source using Git's LF newline convention subsequently completed the full build: **251 JUnit PASS, 0 FAIL, 0 SKIP**, exit0. Original checkout bytes remain untouched; this isolates the checksum failures to checkout newline handling. Evidence and the distinction between these two builds are recorded in TASK-008 results.
- Default no-database backend startup verified on localhost and stopped. V2 DB startup, REAL_TEST_DB, REAL_DEV_GUI and REAL_GEMINI NOT_RUN: no process credentials/key. Migrations in both histories remain unchanged; no DB/SQL/seed/reset/commit/push occurred.
- Additional native workflow acceptance now passes catalog create/reuse, three manual questions across two chapters, reopening an existing draft, AI-positive fixture review/provenance/approval/save and picker-to-assignment with quiz reuse/draft reconciliation. Final native suite **6/6 tasks PASS**. These remain localhost fixtures; physical keyboard delivery and real DB/Gemini acceptance are unverified. See [TASK-008 implementation results, acceptance matrix and screenshots](task008-teacher-redesign/IMPLEMENTATION_RESULTS.md).

Historical checkpoints below describe earlier verification; the TASK-008 section above is current where UI/status differs.

## Verified backend and schema

- Approved scope: CR-001 and ERD v2.0, 24 business tables, Java 21 and five Gradle modules.
- Local PostgreSQL V2 TEST and DEV have been deployed with Flyway V1–V5. Applied migrations remain unchanged.
- Real PostgreSQL DEV API E2E passed: teacher/student accounts, class join, reviewed quiz, assignment publication, immutable snapshot, autosave revisions, duplicate/concurrent submit, grading and teacher results (2026-11-13 evidence).
- Real PostgreSQL TEST study-summary integration passed on 2026-11-18: Java 21, PostgreSQL 18.6, five migration checksums validated, membership-scoped completed-practice aggregates, fixture ROLLBACK and absence confirmed.
- Latest offline verification: 208 tests passed, none failed or skipped. Native JavaFX checks also cover controller interactions with explicitly local HTTP fixtures; these are not complete GUI-to-PostgreSQL acceptance.

## Work in progress

- Admin now has a dedicated **Bộ đề** destination and the approved two-step builder: **Tạo bộ đề → Kiểm tra & lưu**. Manual questions are server drafts, explicitly reviewed/approved before quiz creation; historical approved version IDs and ordering are retained. Assignment remains a separate action after save, with quiz preselection and no automatic publication.
- Verification for this UI change uses native JavaFX plus isolated localhost HTTP fixtures. It covers creation, review/version editing, failed-save reconciliation, selection/editor retention, shell navigation/logout/session-expiry guards and assignment preselection. This is **not** real GUI-to-PostgreSQL DEV acceptance. See [implementation evidence](teacher-quiz-2step/05_IMPLEMENTATION_RESULTS.md).
- The builder's AI source remains **Sắp có**, disabled. Real Gemini runtime remains pending.
- TASK-007 replaces the old combined bank page with dedicated question management: search, one bank selector, explicit add/detail/version approval, opt-in advanced filters, and separate bank/catalog pages. Quiz editing is now available from **Bộ đề**, retaining exact historical version IDs through the existing PUT contract. Native shell screenshots of both destinations at 1024×720 and 1280×800 and HTTP fixture results are recorded in [TASK-007 results](TASK-007_ADMIN_UI_RESULTS.md). PostgreSQL DEV GUI acceptance remains NOT_RUN; no DEV credentials were supplied in this session.

- Client and Admin JavaFX applications start and render, but the UI remains rudimentary.
- Menus/navigation are confusing and difficult to use; some destinations reuse the same view. Improve usability without replacing the JavaFX architecture.
- Many functions still need full authenticated GUI acceptance against the real V2 backend, particularly the complete classroom-to-results workflow, release boundaries, timeout/resume and practice/tutor workflows.
- Gemini server integration and document extraction exist, but real Gemini runtime has not been accepted. No simulated AI output counts as runtime success.
- WSS notifications and the TCP demo implementation remain incomplete. Internet deployment/TLS and packaging are not accepted as complete.
- Historical UI mock resources remain in source but are not destinations in the current shell navigation.

## Next priorities

1. Simplify menus and make classroom → bank → reviewed questions → quiz → assignment → attempt → results discoverable.
2. Run and record the complete teacher/student GUI workflow with real PostgreSQL V2, then cover selected recipients, multiple-attempt maximum score and independent result releases.
3. Verify timeout, retry, resume, reordered ACKs and membership episode boundaries against the real backend.
4. Configure Gemini through private server environment and accept document generation/review, private practice explanations and PDF Tutor; maintain assigned-exam AI blocking.
5. Finish the remaining accepted networking/demo work and packaging after the core GUI workflow is usable.

## Safety and checkpoint boundaries

Keep V2 migrations V1–V5 and the approved ERD immutable. Preserve all V1 databases and history. No DROP/TRUNCATE/reset/Flyway repair or automatic data transfer. Offline, late-review and device-transfer remain deferred under CR-001.

Passwords, API keys, session tokens, HMAC keys, encrypted local checkpoints, runtime evidence, logs, caches and build output are not part of the GitHub checkpoint. Configure credentials locally; never commit them.
