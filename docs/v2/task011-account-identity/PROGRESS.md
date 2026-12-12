# TASK-011 current checkpoint

## Catalog-count hotfix — current, 2026-12-11

Owner's latest live evidence reaches exact V5 catalog keys/definitions PASS, then FK-count FAIL. Root cause proved: global kind f counted42 FK constraints plus28 functions, actual70 versus expected42. New V6CatalogCounts separates namespaces and derives V5/V6 expectations from signed migrations; expected42 is unchanged. V5 contract24 tables/24 PK/42 FK/28 UQ/62 CHECK and V6 CHECK64 are independently tested, including functions28/triggers73/indexes24→26. Full audit: V5_CONSTRAINT_COUNT_ROOT_CAUSE.md.

All live aggregate guards now include expected/actual/status. Read-only mode collects safe independent counters and fingerprint components, then rejects any failure; real deployment remains fail-closed before Flyway. Frozen historical TEST reports' f70 display counter is preserved; current validators recompute from definitions rather than trusting that aggregate. No evidence, backup receipt, frozen release, migration or database changed. Existing archive/receipt SHA/bytes/TOC revalidated; freshness still awaits live preflight.

Verification: initial RED reproduces42 vs70 (`build/task011-catalog-count-red.log`); final DEV/operator/schema/assemble and accepted-artifact checks are in `build/task011-catalog-count-verification.log` and `build/task011-catalog-count-operator-regression.log`. Next action remains only the current READ-ONLY command in MIGRATION_AND_DEPLOYMENT.md. No DEV migration or new backup.

Final source verification: **26/26 DEV/operator tests PASS,14/14 existing operator fixtures PASS,67/67 schema tests PASS; backend assemble and accepted TEST artifact verification exit0**. Both V5 and V6 accepted-artifact counts are printed with expected/actual, including FK42/functions28 separately. Receipt SHA and dump bytes/SHA/TOC remain valid. No full-server/GUI/live DEV PASS is claimed; three historical CRLF failures remain unchanged.

## Live V5 preflight recovery — current, 2026-12-11

Proven defect: DEV adapter passed `release.history().subList(0,5)` into frozen `V2DatabaseSafety.history`, which requires size6 and always rejects valid V5. Regression reproduced the exact failure before the fix (`build/task011-v5-preflight-red.log`). New adapter-only V5 validation retains exact signed rank/version/type/script/checksum/success checks. Frozen six-version validation remains unchanged. Old logs cannot exclude an earlier connection/identity failure; new live read-only guards determine that without migration. No fingerprint mismatch is inferred.

Existing private backup/receipt preserved and independently verified for bytes/SHA/TOC/24 fingerprint formats/source hashes. No new backup, restore or DEV migration. TEST evidence remains valid, with unchanged V6/release SHA. PowerShell–Java SQL/JSON compatibility test passes; current DEV data equality remains pending real read-only execution.

New `-ReadOnlyPreflight` on Invoke-V6DevUpgrade.ps1 uses the identical Java pipeline as actual deployment: verified read-only REPEATABLE_READ transaction, identity/role/owner/version/schema, five-version history/checksums, catalog, counts and per-table fingerprints, followed by rollback. Named PASS/FAIL/NOT_RUN guard reports omit all row values and digest values. Apply is held until a matching live read-only PASS exists. Full analysis: DEV_PREFLIGHT_ROOT_CAUSE.md. Current handoff supplies only the read-only command in MIGRATION_AND_DEPLOYMENT.md; older migration commands below are historical.

Verification logs: `build/task011-read-only-preflight-verification.log` (operator/schema tests, assemble, actual TEST artifact verification), `build/task011-read-only-operator-regression.log` (existing PowerShell/operator fixtures). Live read-only execution remains pending hidden password entry at the owner's Terminal. No screenshots, UI changes, secrets search or commit/push.

Final source results: **19/19 DEV operator/preflight tests PASS,14/14 existing operator/PowerShell tests PASS,67/67 offline schema tests PASS; backend assemble and accepted TEST artifact verification exit0**. Both PowerShell scripts parse under5.1; diff checks and V1–V6 preservation pass. The three historical CRLF failures are outside these focused suites, unchanged and not rerun. No whole-system or live preflight PASS is claimed.

## SQL preflight hotfix — complete, 2026-12-11

Owner confirmed PostgreSQL42883 for `varchar[] = text[]`. Fixed the backup preflight to compare `array_agg(version::text ORDER BY installed_rank)` against the unchanged V1–V5 values explicitly cast as `text[]`. Extracted SQL before/after comparison proves all remaining identity/owner/role/schema/checksum/history clauses unchanged. Reviewed all operator PowerShell scripts and deployment Java/acceptance SQL: no other direct mismatched-array comparison found; PL/pgSQL assignments into typed text[] variables and integer[] checksum comparisons are already compatible. No migration or frozen acceptance SQL was edited.

Backup diagnostics now request psql verbose SQLSTATE, separate query errors from a successful query returning a rejected guard, and show safe operator/type details for42883. Raw stderr stays in the private backup directory. DEV Java errors surface nested/chained SQLSTATE categories without driver payloads. Regression tests first failed on old source (`build/task011-sql-hotfix-red.log`), then **12/12 operator tests PASS**,67/67 existing offline schema guards PASS, backend assemble PASS and actual accepted-TEST artifact/source verification PASS (`build/task011-sql-hotfix-verification.log`, exit0). Native psql error handling is tested with a fake executable; this is not a new PostgreSQL runtime run.

TEST evidence and hashes remain the accepted values below; no TEST rerun/refreeze. Both scripts parse as PowerShell5.1. No DEV connection, backup, migration, HMAC change or commit/push by the agent. Next: owner reruns the backup command, then the guarded DEV command in MIGRATION_AND_DEPLOYMENT.md. Private backup/DEV runtime remain pending actual execution.

## DEV preparation — current state, 2026-12-10

**Real TEST acceptance PASS, verified from owner-run evidence** `.gradle/task011-v6-test/20261210T230340723/`: Offline/Migration/AccountIntegration PASS; Java Flyway applied exactly one V6 and validated six; production readiness/account MVC/security/rollback passed. Current V6 SHA `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a` and release SHA `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9` match. TEST is not rerun.

DEV adapter preparation READY: extends the official `v2Database` Gradle task using a separate operator source set; accepted TEST release, SQL, application and frozen runner source remain unchanged. Backup script binds all24 opaque data/UUID/count fingerprints before/after pg_dump to its private receipt. New DEV runner validates those against live DEV before allowing V6. No backup, DEV connection or migration has been executed by the agent. Owner must run backup then the explicit DEV confirmation command at Terminal.

| Current gate | Result | Evidence / next action |
|---|---|---|
| Accepted TEST/source receipts | PASS, offline verification of actual evidence | `build/task011-dev-accepted-test-verification.log`, exit0; no TEST connection/rerun |
| DEV adapter offline tests | 8/8 PASS | `build/task011-dev-offline-verification.log`; final-source follow-up in accepted-test log |
| Existing offline schema guards | 67/67 PASS | Same Gradle logs; frozen release verification PASS |
| Backend assemble/bootJar | PASS, exit0 | `build/task011-dev-offline-verification.log` |
| PowerShell5.1 scripts | Parse/preview PASS | New DEV wrapper and enhanced existing backup script; no passwords entered |
| DEV private backup | NOT_RUN | Owner runs step1 in MIGRATION_AND_DEPLOYMENT.md; verify size/SHA/TOC; isolated restore NOT_RUN |
| DEV migration/readiness/data preservation | NOT_RUN, owner Terminal execution required | Step2 requires backup receipt + exact confirmation phrase + hidden existing password |
| Backend/health/live desktop acceptance | NOT_RUN | Run step3 only after DEV PASS |

Files added/changed in this phase: `quizai-server/build.gradle`, `Backup-V2DevForV6.ps1`, `Invoke-V6DevUpgrade.ps1`, `src/v6DevDeployment` (DEV adapter and production-readiness bridge), `src/v6DevDeploymentTest` (evidence/backup/authorization/PowerShell tests), and the four requested status/deployment/results documents. No screenshots or UI changes. Three historical CRLF unit failures remain unchanged and were not rerun; no whole-system PASS. Next: owner executes the published backup block, then the guarded DEV block, and returns only the nonsecret DEV summary. Keep all credentials/HMAC/backup files local; no automatic commit or push.

Earlier records below are historical; TEST BLOCKED statements are superseded by this actual PASS.

## V6 recovery — current state, 2026-12-10

Owner-confirmed PostgreSQL diagnosis is complete. Both `quizai_v2_test` and `quizai_v2_dev` have the correct identity/owner/permissions, 24 business tables, valid V1–V5 history, 62 CHECK constraints and no V6 account columns. The three failed source predicates are `INTEGRITY_OBJECTS`, `HISTORY_COUNT`, `MIGRATION_VERSIONS`. Evidence: `.gradle/task011-readiness-diagnostics/20261210T221143071/`. Missing V6 is the startup blocker; do not repeat the full investigation.

| Recovery gate | State | Evidence / next action |
|---|---|---|
| Root cause | PASS, real owner-run diagnostic | Both databases are V5; source requires V6 |
| Official TEST upgrade preparation | Source ready | Existing `v2Database/testAccountUpgrade` runner; `Invoke-V6AccountUpgrade.ps1` |
| Applied migration preservation | Offline verified | V1–V5 SQL files unchanged; signed SHA/CRC retained; only a release copy may use the exact archived LF bytes |
| TEST migration / Java validation / readiness | BLOCKED awaiting local hidden-password execution | Run the TEST block in MIGRATION_AND_DEPLOYMENT.md; no live migration executed by agent |
| Real account PostgreSQL acceptance | Compiled, NOT_RUN | Production MVC/security/services + real TEST DB; fixtures and sessions roll back |
| DEV backup | Script prepared, NOT_RUN | `Backup-V2DevForV6.ps1` refuses incomplete TEST acceptance; backup stays outside Git |
| DEV migration / runtime / live GUI | HOLD | Requires actual TEST PASS, verified backup and explicit owner confirmation |

Changed recovery files: `V6AccountUpgrade`, `V2ReleaseManifest`, `V2DatabaseRunner`, V6 release manifest, rollback-only account acceptance SQL; TEST/backup PowerShell wrappers; `V2AccountIntegrationTest`, release/report/operator guard tests; demo V2 registration cache and its replay-protection test. No interface redesign, HMAC change, secrets search, applied SQL edit, legacy DB access, restore, commit or push.

Latest checks: backend build exit1, **175/178 server tests PASS**, only the same three historical CRLF failures (`build/task011-v6-final-build.log`). PowerShell5.1 guard tests3/3, demo helpers5/5, read-only diagnostics fixtures6/6 PASS. **67/67 offline schema tests PASS; offline freeze/verify and integration compilation exit0**, `build/task011-v6-freeze.log` and `build/task011-v6-verify-compile.log`. These checks are not PostgreSQL acceptance. No recovery screenshots required or produced.

Next action: owner runs the complete TEST command below, entering the existing TEST password only into Terminal. Review `.gradle/task011-v6-test/<run>/summary.json` and real test reports before any DEV action. If a gate fails, retain evidence and investigate; do not repair/reset/replay a write blindly. The wrapper recognizes an already-valid V6 and validates it without rerunning migration.

All earlier checkpoints below are historical; their unverified V5/V6 status and LF/CRLF release HOLD are superseded by this recovery record.

## 2026-12-10 — Backend readiness investigation

- Read all136 startup-log lines and inspected current guards/deployment/demo source. Hikari connects; V2Configuration hides the underlying readiness exception. Exact live predicate is not yet established.
- Current source requiresV6/CHECK64; previous checkpoint had no real V6 TEST acceptance. DEV/TEST versions remain unverified, not assumedV5.
- IDE has no datasource. One no-prompt read-only psql attempt stopped before queries (`no password supplied`, exit2). No secret-file search or database mutation.
- Owner chose local read-only script with hidden password prompts. Prepared `quizai-server/Invoke-V2ReadinessDiagnostics.ps1` and catalog-only `v2_readiness_diagnostics.sql`. Script compares identity/owners/privileges, all schema counts/CHECK definitions, users columns, Flyway history and local/packaged CRC against the current source.
- Six PowerShell5.1/JUnit fixture tests PASS; full backend build/check exit1,171/174 server tests PASS with the same3 historical CRLF failures,64/64 offline schema tests PASS (`build/task011-readonly-diagnostics-server-build.log`). Full script tested with fake psql only, not live credentials. Packaged SQL CRC reader also verifiedV1–V6 against the existing bootJar offline.
- Found a demo-resume compatibility gap: registration creation-cache regex still uses the legacy auth route. Documented for repair before E2E; no demo run or HMAC change.
- Next: owner runs the command in [READINESS_DIAGNOSIS.md](READINESS_DIAGNOSIS.md) and sends the nonsecret output. Only then confirm root cause and prepare TEST acceptance/DEV backup/upgrade for approval. DEV migration, GUI redesign and commit/push remain unauthorized.

Base f6e575c; main agent only; no new subagents or commits.

| Stage | State |
|---|---|
| A Schema | V6/contracts/strict TEST-only upgrade prepared; live migration BLOCKED; release SHA verification HOLD due signed LF vs current CRLF |
| B Authentication | Source implemented; focused tests pass; real PostgreSQL/REST acceptance pending |
| C Profile API | Source implemented; focused tests pass; concurrent PostgreSQL acceptance pending |
| D Common | DTO/client implemented;37 tests PASS |
| E Authentication UI | Separate native workspaces implemented both roles; build/smoke/fixture PASS |
| F Profile UI | Own profile, draft/ACK/reauth/password/session/footer integration implemented; native fixtures PASS |
| G Visual |66 AFTER artifacts, inspected/refined; owner review and premium quality target pending |
| H Regression |302/305 JUnit PASS;3 historical CRLF failures; all native regression tasks PASS; real DB/Gemini not run |

Final source logs: build/task011-verified.log and build/task011-final-check.log. Startup: build/task011-startup.log. Release HOLD: build/task011-release-verification.log. Reports: IMPLEMENTATION_RESULTS.md, SECURITY_REVIEW.md, VISUAL_REVIEW.md. Screenshots: before/ and after/.

Files changed: server auth AccountService/Controller/Policy, new V6 and account acceptance SQL; schema runner/preparation/safety/manifest/readiness; Common ApiModels/QuizApiClient/tests; each desktop module AuthController, AccountWorkspace, Shell/Sidebar, auth/shell/sidebar FXML, account.css and native fixture tasks. Existing business source remains preserved except the Student greeting reading confirmed displayName.

Next authorized work: owner visual inspection/refinement and private TEST configuration; verify signed source bytes, then real V6 TEST acceptance. Never migrate DEV until TEST PASS plus explicit new owner confirmation. Do not restart brainstorming or reproduce completed stages. No database data, secrets, legacy migrations or accepted business rules were changed.

Historical recovery notes follow; their pending states were superseded by the checkpoint above.

# TASK-011 recovery checkpoint

Recovered from checkpoint f6e575c. Main agent only; no new agents, commits or database access.
Existing implementation: AccountPolicy/AccountDtos/AccountStore, policy tests, common API contract tests and twelve native BEFORE images. Common implementation and backend endpoints were not yet present. No V6 existed. Working tree was clean at recovery.

Approved design: purple two-column native authentication, role-specific vector artwork, light forms; V1 profile.

Stages: A schema/contracts IN PROGRESS; B/C backend IN PROGRESS; D common pending; E/F desktop pending; G visual refinement pending; H regression pending.

PostgreSQL acceptance BLOCKED: process credentials unavailable. DEV HOLD until TEST acceptance and explicit owner approval. No secret lookup, legacy changes, reset, repair or restore.

Next: additive V6 and guarded schema contracts, then complete existing backend skeleton.


## Recovery implementation checkpoint
- A: V6 added, inventory/history/catalog/startup counts upgraded to six; release manifest regenerated offline. Applied V1–V5 and legacy migration bytes untouched. Historical V5 recovery path remains fail-closed and currently has two incompatible positive fixture failures; needs a separate V6 upgrade procedure.
- B/C: AccountService/Controller implemented with deterministic identifiers, complete registration, own profile, PATCH whitelist/reauth/expectedUpdatedAt, password revoke and active-exam lock policy. Focused Account tests PASS (see build/task011-account-tests.log).
- D: DTO/client implemented, 37 Common tests PASS. Existing legacy transport retained for legacy callers; redesigned UI calls V2 explicitly.
- E/F: native auth and AccountWorkspace integrated both modules. Both builds PASS. Auth capture task rendered all three sizes; root opened 1024/1280/1920 images. Profile fixture verification remains pending.
- H: Client/Admin FXML smoke and Student behavior PASS; Admin behavior found old prompt locator incompatibility, corrected in source, rerun pending. Three old CRLF server failures and two recovery fixture failures remain disclosed.
- Logs: build/task011-initial.log, task011-render.log, task011-regression.log, task011-account-tests.log, task011-freeze.log.
- Screenshots: before/ and after/ (auth native). No real DB/backend GUI or Gemini acceptance claimed.
- Next: profile fixture evidence, remaining full regression, V6 deployment safety and final documentation.
