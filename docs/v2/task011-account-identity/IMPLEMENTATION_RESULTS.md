# TASK-011 implementation results

## Mixed catalog type-code hotfix — 2026-12-11

Confirmed the exact FK-count defect from owner's live catalog PASS plus signed source reproduction: expected42, old actual70=42 FK+28 functions. Fixed the global type filter in the operator preflight using namespace-aware V6CatalogCounts for both V5 and V6; all expected values derive from signed migration objects. Catalog key/definition PASS did not validate the later incorrect aggregate. No database constraint change was needed.

Audited every aggregate in the operator pipeline: p/f/u/c totals, tables, functions, triggers, indexes, Flyway version/pending/executed/validation counts, record counts and backfill. They now expose expected/actual/status. Read-only mode can collect safe independent failures and must reject before a PASS receipt; actual migration remains fail-closed. Exact fingerprint-string equality is retained; no algorithm/UTC/order/NULL/JSON change. Existing compatibility/security/rollback tests remain enabled.

Also found the broad filter in the frozen TEST report writer: existing metadata contains f70 while its definitions encode42 FK and28 functions. Those accepted files and the frozen writer are not edited. New validators derive both accepted TEST type maps from definitions and match them to signed V5/V6 SQL, producing correct typed counts without changing expected values or rewriting evidence. Detailed audit and boundary: V5_CONSTRAINT_COUNT_ROOT_CAUSE.md.

Backup receipt SHA still matches the owner run, archive bytes/SHA/TOC are valid,24 fingerprint entries intact. TEST/source hashes unchanged. No PostgreSQL TEST rerun, DEV query/migration, backup replacement, restore, HMAC change or commit/push. Verification logs: `build/task011-catalog-count-red.log`, `build/task011-catalog-count-verification.log`, `build/task011-catalog-count-operator-regression.log`. Live read-only preflight remains owner-run and pending.

Final verification: **26/26 DEV deployment/operator tests PASS;14/14 existing operator fixture tests PASS;67/67 schema tests PASS; backend assemble and actual accepted TEST artifact verification exit0**. The offline artifact verification now logs correct V5/V6 category totals derived from definitions and signed SQL. This is not a rerun of PostgreSQL TEST or proof of current DEV fingerprint equality. Historical three CRLF failures remain separate and unchanged.

## V5 history guard and read-only pipeline — 2026-12-11

Confirmed a deterministic adapter defect: five expected history rows passed to frozen V2DatabaseSafety.history, whose first assertion requires six. A regression reproduced this exact IllegalStateException. The fix introduces strict V5 prefix validation in the operator adapter and retains the unchanged six-only guard for V6 postflight. It does not weaken checksum/status/rank/script checks. The old owner log cannot establish whether an earlier identity guard failed first, and supplies no fingerprint mismatch evidence. See DEV_PREFLIGHT_ROOT_CAUSE.md for the complete audit.

Added one shared live Java pipeline for deployment and `-ReadOnlyPreflight`, with read-only REPEATABLE_READ/rollback, detailed named identity/role/schema/history/catalog guards and per-table count/UUID/content mismatch codes. Reports contain statuses/counts only. Additional tests exercise rejected read-only transactions with rollback, all history rejection cases, fingerprint component diagnostics, PowerShell-generated SQL for24 tables and actual PowerShell JSON deserialization in Java. No fingerprint algorithm or backup receipt was changed. Subsequent deployment stages also have named history/catalog/data/backfill/readiness diagnostics; apply requires a previous matching live read-only PASS.

The existing backup's recorded bytes/SHA/TOC and receipt formats/source hashes were verified without modification. No restore or new dump. TEST accepted source/release remain unchanged; real PostgreSQL TEST was not rerun. Live DEV preflight is pending the owner's hidden Terminal password. Logs: `build/task011-v5-preflight-red.log`, `build/task011-read-only-preflight-verification.log`, `build/task011-read-only-operator-regression.log`. No DEV migration or runtime PASS is claimed; historical CRLF failures remain unchanged.

Final verification: **19/19 v6DevDeployment tests PASS,14/14 existing operator/script fixture tests PASS,67/67 offline schema tests PASS**. Backend assemble and actual accepted TEST artifact/source verification exit0. PowerShell5.1 parsing and diff whitespace checks PASS. These are focused offline checks, not a repeat of PostgreSQL TEST or proof that live DEV preflight has passed.

## SQL hotfix verification — 2026-12-11

Fixed the exact owner-confirmed backup query failure42883 by casting Flyway version values and the comparison literal to text[]. Identity/owner/role/access, V5 history/count and original checksum conditions are byte-identical after removing only the two casts from the comparison. Audited PowerShell/Java deployment queries and acceptance SQL; no other same-kind direct array comparison needs correction. Typed text[] variables in the frozen catalog SQL already handle varchar/name results, and checksum arrays are integer[] on both sides. Migrations V1–V6 and frozen acceptance SQL remain untouched.

Added psql verbose SQLSTATE diagnostics, safe known array-type details, separate guard-rejection reporting and private raw error paths. DEV Java diagnostics include nested/chained SQLSTATE without exception payloads. Regression tests cover the typed SQL contract across operator scripts, actual PowerShell5.1 native stderr/exit handling with a fake psql executable, authentication/unknown-error redaction, and Java SQLSTATE extraction. RED:3 new tests failed on old source (`build/task011-sql-hotfix-red.log`). GREEN:**12/12 operator tests PASS;67/67 schema guards PASS; backend assemble PASS; accepted TEST/source verification PASS**, exit0, `build/task011-sql-hotfix-verification.log`.

Accepted TEST hashes still match exactly: V6 `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; frozen release `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`. No PostgreSQL TEST rerun, DEV query/migration or release refreeze by the agent. The owner's DBeaver result establishes the SQL root cause; offline fixtures establish script behavior. DEV backup/migration still await owner Terminal execution. Historical three CRLF failures are unchanged, not repaired or rerun.

## DEV deployment preparation — 2026-12-10

Verified real TEST evidence `.gradle/task011-v6-test/20261210T230340723/`: all three stages PASS; Java Flyway applied exactly one V6 and validated six migrations; real PostgreSQL account MVC/security/readiness and rollback passed. Before/after table fingerprints match. Current V6 SHA `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`, release SHA `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9` match that acceptance. TEST was not rerun and the accepted release was not refrozen.

Added DEV actions to the existing official `v2Database` Gradle operator task through an isolated deployment source set, leaving all TEST-frozen runner/application/migration/startup-guard bytes unchanged. The new adapter reuses target/owner/history/catalog/Flyway safety. It checks actual TEST receipts, source hashes, outside-repository private backup metadata/size/streamed SHA and a fresh PostgreSQL18 TOC before connecting. The backup script additionally records stable UTC database-side count/UUID/content fingerprints across pg_dump. DEV preflight must match those fingerprints and the real TEST V5 catalog before applying only V6. Postflight compares all old data/FKs/catalog, accepted V6 definitions, Java Flyway validation and the exact production readiness guard. No DEV fixtures, role/password/HMAC change, Gemini, restore or history repair.

Entry point: `Invoke-V6DevUpgrade.ps1` defaults to preview. Actual operation requires `-ApplyV6ToDev`, a valid private backup receipt, the exact confirmation phrase at Terminal and the existing password via hidden input. TEST credentials are cleared from child processes; process variables are restored afterward. Migration never runs from build/check/startup. Terminal blocks and stage evidence are in MIGRATION_AND_DEPLOYMENT.md.

Offline guard tests **8/8 PASS** cover missing DEV authorization, TEST receipt/source mismatch, missing rollback evidence, archive tampering/truncation/size, missing table fingerprints, wrong target, outside-repository paths, preview and missing backup before prompts. Existing schema guards **67/67 PASS**; frozen-release verification and backend assemble/bootJar **exit0**. The new action `verifyAcceptedTestEvidence` was run against the actual owner TEST artifacts and returned PASS without a database connection; log `build/task011-dev-accepted-test-verification.log`, exit0. First development compilation found an extra parenthesis, corrected before final verification. Evidence: `build/task011-dev-compile.log` (initial failure), `build/task011-dev-offline-verification.log` (final results). PowerShell5.1 parser/preview passed. Historical three CRLF failures are separate, unchanged and not rerun in this phase.

**Pending owner execution:** private DEV backup/TOC/SHA and live DEV migration/readiness NOT_RUN; backend/health/GUI runtime NOT_RUN. Backup recoverability is checked to TOC level only, with no isolated restore. Owner approval covers preparing commands; the final migration decision is made at Terminal. No DEV connection, backup file read, data write, commit/push or UI redesign was performed by the agent. Earlier TEST BLOCKED statements below are historical and superseded.

## Database recovery checkpoint — 2026-12-10

**Confirmed:** both real dedicated databases are V5, not V6. Identity/owner/access and the applied checksums pass. Missing V6 yields CHECK62 instead of64, history5 instead of6 and three absent account columns. These are the exact three failed readiness predicates. Owner-run diagnostic artifacts: `.gradle/task011-readiness-diagnostics/20261210T221143071/`. Historical CRLF unit failures below are separate from this startup blocker.

Prepared the existing official TEST upgrade runner for this actual V5 state. It verifies the confirmed report and exact live history/CHECK definitions, preserves all24 tables through database-side opaque fingerprints and catalog signatures, migrates only pending V6, validates Java Flyway and runs rollback-only constraints. Added a real PostgreSQL production MVC/security/account integration test and guarded PowerShell5.1 entry point with hidden password input. DEV credentials are removed from the TEST child process; HMAC is untouched.

Signed applied SQL preservation: no V1–V5 file or expected checksum/SHA was edited. Release staging may convert checkout CRLF to the exact archived signed LF bytes only when the original SHA matches; substantive drift fails. This resolves the V6 release staging HOLD without hiding the three historical legacy unit failures. Archived V5 manifest SHA remains `ff46071dda7be0ec1a9e4cf77594351a41477e89ff12cfa7fad91ee2a6bf5543`.

Latest backend build: **exit1;175/178 tests PASS,3 historical failures,0 skips**, `build/task011-v6-final-build.log`. New operator guards3/3, demo replay/cache tests5/5, diagnostics fixtures6/6 PASS under Windows PowerShell5.1. The demo cache now includes `/api/v2/auth/register`, preserving the existing unknown-write HOLD behavior. The backup script parses in PS5.1 and rejects missing real TEST acceptance before any prompt/connection; actual backup/archive verification has not run.

Offline schema **67/67 PASS**; release freeze/verify and integration compilation **exit0**, evidence: `build/task011-v6-freeze.log`, `build/task011-v6-verify-compile.log`. None is PostgreSQL acceptance.

**Runtime status:** TEST migration/readiness/account tests BLOCKED waiting for owner to execute the provided Terminal block and enter the existing TEST password privately. DEV backup NOT_RUN. DEV migration HOLD pending actual TEST PASS, verified private backup and explicit owner approval. No current database writes, GUI changes, HMAC changes, secret-file searches, commits or pushes were made by this recovery turn. Existing source/UI work is preserved.

The following record describes earlier implementation verification; old pending-version and release-HOLD statements are superseded by this checkpoint. Fresh-database, concurrency, active-exam and live desktop acceptance remain pending; no whole-system PASS is claimed.

Recovery base: f6e575c. Main agent executed recovery without creating subagents. No commit/push/stash/reset or database mutation.

Implemented source: additive V6; six-migration schema/startup contracts; V2 auth/account service and controller; canonical username/mobile/email policy; complete registration; deterministic three-identifier login; own profile PATCH with whitelist, current-password verification and expectedUpdatedAt; transactional password change/revocation with active-exam protection. Common DTO/transport and in-memory confirmed profile updates retain session/cache identity. Both JavaFX modules have full-window authentication, separate registration, reveal/pending/error states, account entry, real REST profile editor and owned password dialogs.

Applied V1–V5, legacy V1–V8, UUIDs, hashes and business relationships remain unchanged. Earlier TASK009/010 source is preserved; fixture route/locator/chrome setup was updated for the new auth workspace, with all prior business assertions retained. Generated historical screenshots were restored to recovery-checkpoint bytes after regression.

## Actual verification

Java21.0.10, Gradle Wrapper unchanged.

| Suite | Tests | Result |
|---|---:|---|
| Server |168|165 PASS,3 historical CRLF failures|
| V2 schema offline |64|PASS|
| Common |37|PASS|
| Student unit |22|PASS|
| Admin unit |14|PASS|
| Total JUnit |305|302 PASS,3 FAIL,0 skip|

Full regression command: build/task011-verified.log, exit1,4m17s. All requested JavaFX smoke/behavior tasks and TASK009/010 native tasks PASS; the only failed Gradle task was server:test. Final source follow-up: build/task011-final-check.log, exit1,1m10s; server/schema/Common, both build/check, both smoke, both basic behavior, accountFlow and accountVisual ran against final Java/FXML/CSS. Again only server:test failed.

Historical failures retained: FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1; LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift; P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables. No expected checksum was changed to suppress them.

Default backend startup on127.0.0.1:18081 PASS (build/task011-startup.log), then its verified process was stopped. This is no-database startup, not V2 database runtime acceptance. All14 FXML smoke windows rendered. Native AccountFlow/AccountVisual PASS with fixture data and66 AFTER artifacts across three sizes. Images were opened directly and refined; no owner approval or90/100 quality claim.

Release verification: build/task011-release-verification.log, exit1 (expected HOLD). Signed V1–V5 SHA/checksum entries are preserved. Current CRLF checkout differs from the signed LF source bytes; freeze now explicitly refuses replacing those expected values. The prepared V6 manifest must be verified in an authentic matching checkout before live deployment. No Flyway migrate/repair/clean was executed.

## Development failures resolved

- Common whitelist contract initially failed, then transport whitelist was implemented.
- V5 recovery positive fixtures initially used a six-migration snapshot. Fixtures now use the signed historical five-migration bytes; all assertions retained and an additional V6-rejection test passes. Product recovery verification was not weakened.
- Admin old login locator was restored through stable field identity. Question Bank/authoring/analytics fixture shells now explicitly show authenticated chrome; keeping auth chrome hidden produced a false width failure. No business workspace layout change remains.
- An overlapping Gradle compile caused a transient ClassNotFoundException. Final verification ran sequentially without shared-output races.
- First native profile render stretched wide fields and scrolled its title out of view. Content is bounded, initial focus is stable, avatar/dialog/vector/button styling was refined and native captures repeated.

## Acceptance still pending

PostgreSQL TEST credentials absent: existing V5→V6 upgrade, fresh V1–V6, concurrent registration/profile/password transactions, real REST authorization and GUI-to-backend verification are NOT_RUN/BLOCKED. The rollback-only SQL and strict TEST-only upgrade runner are source preparations, not runtime evidence. Existing old accounts were not read from backup or changed.

Visual refinement/owner review remains pending. No self-awarded premium90 score. Screen-reader and physical keyboard delivery require additional acceptance beyond synthetic native events. The complete REST/security matrix is not fully established by the focused unit fixtures.

DEV remains HOLD until real TEST acceptance and explicit owner approval. Gemini remains disabled. No commit/push.
