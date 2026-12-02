# QuizAI Desktop V2 — current checkpoint

Updated: 2026-12-02. Development checkpoint, not a completed product.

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
