# TASK-014 API compatibility

Routes and response DTOs remain unchanged. No teacher ID is accepted as the ownership authority; authenticated principal UUID remains authoritative.

`POST /api/v2/teacher/questions` keeps its existing MCQ fields: `stem`, `subjectId`, `topicId`, `difficulty`, `options`, optional `origin` and `sourceDocumentId`.

- A valid explicit `bankId` retains the legacy owned, nonarchived-bank path.
- Omitted/null `bankId` requires an active subject and resolves teacher-local internal storage inside the same transaction as question/version/options insertion.
- Invalid topic/subject combinations, unowned documents/banks, invalid MCQs and wrong roles retain server-side rejection.
- No preview, list/catalog read or canceled popup creates banks.

`POST /api/v2/teacher/questions/{id}/versions` keeps immutable bank and provenance rules. New versions use the original bank, including historical banks; APPROVED versions and assigned snapshots remain immutable.

The older teacher document-generation endpoint also accepts omitted bank with a valid subject, resolving only after Gemini has returned and session/exam/source/catalog checks have been repeated. The Student practice path never uses a teacher bank.

Safe public error codes:

| Code | Status | Meaning |
|---|---:|---|
| SUBJECT_REQUIRED | 400 | Missing subject for automatic storage |
| SUBJECT_INACTIVE | 400 | Resolver subject missing/inactive |
| SUBJECT_BANK_MAPPING_CONFLICT | 409 | Archived, duplicate, noncanonical or unmarked historical reserved-name collision; no repair |
| BANK_NAME_RESERVED | 400 | Manual bank creation attempted to use the internal namespace |

Common client maps these known codes to fixed Vietnamese copy. Raw SQL/provider bodies are never shown. Existing catalog validation can also return its original 404 before resolver execution.

Shared catalog routes remain `POST /api/catalog/subjects` and `POST /api/catalog/subjects/{id}/topics`. The UI generates stable codes with existing `CatalogSelection.code`, reuses matching names, and reports code conflicts. Optional first chapter is a separate acknowledged write. If it fails, the subject is retained and retry targets only the chapter. Opening/canceling without submitting writes nothing. No claim of private teacher taxonomy is made.

Save preserves ordered real version IDs and known question/approval ACKs. A definite failure permits an explicit continuation using those ACKs. An ambiguous write blocks automatic replay and offers reconciliation. Removing review items does not delete database questions. Assignment receives only the acknowledged quiz UUID and still requires its existing confirmation/publication flow.
