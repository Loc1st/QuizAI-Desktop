# QuizAI Desktop V2 — current checkpoint

Updated: 2026-11-30. Development checkpoint, not a completed product.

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
