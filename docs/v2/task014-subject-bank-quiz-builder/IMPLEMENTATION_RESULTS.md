# TASK-014 implementation and evidence

Implemented on the local source, preserving the incoming TASK-013 authoring changes. No commit/push, schema migration, HMAC/configuration/credential change or DEV fixture write.

## Delivered behavior

- `SubjectQuestionBankResolver`: authenticated teacher + active subject UUID, V5 transaction serialization, canonical reserved namespace, one mapping per teacher/subject under the existing locking protocol. Archived, duplicate, noncanonical and pre-existing unmarked reserved-name collisions fail closed. An ordinary append-only audit event records internal creation; no new table is needed.
- `TeacherExamService`: omitted bank ID resolves automatically within question persistence. Explicit owned active bank remains compatible. Immutable bank/provenance, ownership, catalog, approval, quiz and assignment guards are retained.
- `GenerationService`: alternate Teacher document generation resolves storage only in its final short transaction; provider calls remain outside locks/transactions. Student generation stays private and bank-free.
- `QuizApiClient`: existing map DTOs/routes reused; fixed safe Vietnamese mapping errors added. No server entities or secrets added to common.
- `CatalogDialogs`: native owner-bound subject/chapter popups, stable generated codes, existing-name reuse, optional first/general chapter, retained subject ACK after chapter failure, bounded pending state, no writes on opening/cancel, keyboard and inline recovery.
- Builder: four supported method cards outside the wizard; Thiết lập → Kiểm tra & lưu. Whole-subject AI default uses real active chapters; count presets 5/10/20/30/50 retain the existing custom maximum 200. Catalog refresh preserves title/prompts/configuration. No physical bank selector or bank creation control in normal authoring.
- Review: expanded/collapsed question cards, real catalog labels, all answer options, explicit correct-answer text/highlight, counts/progress, individual and bulk approval, selection and confirmed bulk removal. Editing resets local confirmation. Persisted APPROVED state is never reverted by a local clear action. Existing versions use their original IDs/banks.
- PDF preview now enters local card review automatically, supports bulk classification, missing-answer correction and explicit approval before save. Manual authoring retains its existing acknowledged draft-question endpoint, followed by the same two-step review/approval workflow; drafts already saved are reused, not copied.
- Save: serial create/version → exact-version approval ACK → quiz ACK, retained partial ACKs, explicit retry after definite failure and blocked blind replay after an ambiguous result. Completion/assignment navigation use the real acknowledged quiz UUID.
- Bank browse: owner questions across all banks, real version taxonomy/difficulty/status/origin, historical/unclassified questions retained, add-question entry routed to manual authoring. Existing Question/Assignment pickers already use catalog filtering across banks.

The legacy `QuestionBankController`/`question-bank.fxml` compatibility surface is retained unchanged and still regression-tested. Normal Shell BANK navigation uses `BankBrowseController`, not that older physical-bank management surface. No endpoint/controller was removed merely because it is not in the normal navigation.

## Files

Backend: `SubjectQuestionBankResolver.java`, `TeacherExamService.java`, `GenerationService.java`, resolver unit/integration tests.

Common: `QuizApiClient.java`, `SubjectBankErrorContractTest.java`.

Admin: `CatalogDialogs.java`, `AiReviewWorkspace.java`, `QuizBuilderController.java`, `BankBrowseController.java`, `ShellController.java`, `quiz-builder.fxml`, scoped `quizai-design.css`, authoring/builder/browse native fixtures. Student implementation source is unchanged.

## Verification

| Check | Actual result / evidence |
|---|---|
| Resolver red/green and exam subset | PASS, `build/task014-resolver-red.log` then `build/task014-resolver-green.log`; final full suite also executes resolver tests |
| Common tests | PASS 42/42 |
| Admin tests | PASS 14/14 |
| Student tests | PASS 23/23 |
| Full server tests | 230 executed, 227 PASS, 3 historical legacy checksum failures; `build/task014-full-regression.log` |
| V6 schema / DEV deployment offline guards | PASS 67/67 and 26/26 |
| Four-module assemble / desktop packaging | PASS; full `server:build` remains FAIL because of the historical tests above |
| Native Teacher/Student behavior and bank browse | PASS, `build/task014-gui-regression.log` |
| Native FXML smoke and account/profile flows, both apps | PASS, `build/task014-full-regression.log` |
| Authoring fixture | PASS 5/10/50, invalid output, partial save ACK, catalog partial ACK/retry, existing/historical/multisubject selection and assignment; `build/task014-final-targeted.log` |
| Final UI refinement run | PASS, `build/task014-native-verified.log` (Teacher/PDF + authoring + packaging); final dialog polish PASS, `build/task014-native-polish.log`, no JavaFX CSS warnings in that authoring run |
| Real PostgreSQL TEST | PASS **4/4**, `build/task014-postgres-final.log`: three resolver/service/authenticated MVC tests and one account regression; real V6 constraints/triggers and Java readiness/Flyway validation; rollback-only fixtures, existing counts/UUID/content fingerprints preserved |
| Real DEV and TEST read-only catalog | PASS, `.gradle/task011-readiness-diagnostics/20261213T235807004/`: 24 tables, versions1–6, PK24/FK42/UQ28/CHECK64, triggers73/functions28, owner/catalog/checksums match |
| Gemini real calls for this task | NOT_RUN; no extra provider quota consumed |
| Real concurrent PostgreSQL resolver requests | NOT_RUN; deterministic parallel unit test verifies find/create ordering under modeled transaction serialization |
| Updated production Backend + owner GUI business acceptance | NOT_RUN; running user processes were not forcibly restarted |

Historical failures retained, with no checksum adjustment:

1. `FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1`.
2. `LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift`.
3. `P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables`.

See ACCEPTANCE.md for the existing launchers and owner checks. No all-system PASS or owner visual approval is claimed.

Final preservation check: protected database/config/launcher/frozen-release paths have no diff; no V2 V7 file exists; `git diff --check` passes. A local scan of14 TASK-014 logs/metadata and integration reports found0 occurrences of the configured Gemini/DEV/TEST secret values; values were never printed.
