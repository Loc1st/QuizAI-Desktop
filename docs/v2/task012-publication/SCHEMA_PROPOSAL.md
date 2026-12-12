# Schema decision — V6 retained

2026-12-12: owner revoked the earlier V7 source approval. The proposal is withdrawn. No V7 migration was created or executed. Removed only three new unintegrated experimental files: PublicationController, PublicationService, PublicationRules. No V7 DTO, column mapping or test remains in executable source.

TASK-012 uses existing assignments timestamps, answer_release_mode and irreversible first-available witnesses. No tables, columns, constraints, indexes, triggers, schema versions, Flyway locations or release manifests change. V1–V6 and frozen V6 remain byte-identical to the incoming workspace. The pre-existing V7 in the legacy migration directory is unrelated and preserved.

V6 supports NULL = no publication scheduled; a real timestamp = schedule; the actual close timestamp = a date shortcut. It does not store an automatic policy identity. The UI does not simulate AFTER_SUBMISSION or other new modes. New wizard drafts prefill the real closing time until the teacher customizes the schedule. Existing assignments never inherit this default.

Owner reports DEV V6 deployment complete. No database connection or migration was made in TASK-012. Live history verification is unavailable because the current process has no configured database connection. No evidence of V7 deployment was found in this task's source/actions. Do not claim a live PostgreSQL check based on this source audit.
