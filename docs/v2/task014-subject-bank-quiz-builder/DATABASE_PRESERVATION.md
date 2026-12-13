# Physical V6, subject-based business view

Schema impact: **NONE**. The 24 business tables remain:

`users`, `auth_sessions`, `classes`, `class_members`, `subjects`, `topics`, `documents`, `question_banks`, `questions`, `question_versions`, `question_options`, `quizzes`, `quiz_questions`, `practice_sessions`, `practice_session_questions`, `practice_answers`, `ai_conversations`, `ai_messages`, `assignments`, `assignment_recipients`, `assignment_questions`, `attempts`, `attempt_answers`, `audit_events`.

```mermaid
erDiagram
    USERS ||--o{ QUESTION_BANKS : owns
    QUESTION_BANKS ||--o{ QUESTIONS : stores
    QUESTIONS ||--o{ QUESTION_VERSIONS : versions
    SUBJECTS ||--o{ TOPICS : contains
    SUBJECTS ||--o{ QUESTION_VERSIONS : classifies
    TOPICS ||--o{ QUESTION_VERSIONS : classifies
    QUESTION_VERSIONS ||--o{ QUESTION_OPTIONS : options
    QUESTION_VERSIONS ||--o{ QUIZ_QUESTIONS : reused
    QUIZZES ||--o{ QUIZ_QUESTIONS : ordered
    QUIZZES ||--o{ ASSIGNMENTS : assigned
```

This is the relevant physical subset, not a replacement ERD. `question_banks` and `questions.bank_id` still exist. Subjects/topics classify versions, not banks.

New automatic storage uses `(authenticated teacher UUID, "QUIZAI_SUBJECT_BANK:" + canonical subject UUID)`. A bank is created only in a question-saving transaction, after validation. The existing V5 advisory transaction lock serializes lookup/create. No lock is held during Gemini calls. An append-only `SUBJECT_BANK_CREATED` audit event identifies automatic creation; a pre-existing reserved name without this marker is a conflict, not an invitation to adopt legacy data. Archived, duplicate and noncanonical collisions fail closed.

Normal catalog creation, question/version/approval and quiz writes use existing APIs. No DDL, migration, bulk backfill, rename, archive or historical bank reassignment is performed. Version edits retain the original question bank and provenance even when classification changes. A quiz made only from existing versions creates no bank.

The business view is owner questions → subject → chapter → difficulty. Historical banks named `java`, `bài đầu tiên` or anything else remain unchanged. Their questions appear according to the displayed version's catalog; missing classification is explicitly “Chưa phân loại”. Historical questions are not claimed to have been physically repartitioned.

Frozen SHA256:

- V6 SQL: `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`.
- V2 release properties: `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`.

`build/task014/preservation.json` records all six migration hashes. V1–V5 retain their existing working-tree CRLF bytes; canonical LF hashes match the frozen release. V6 and the release-properties byte hashes match exactly. No file was normalized or checksum adjusted. The protected schema paths have no Git diff. Java V6 readiness/Flyway validation is executed by the real TEST datasource guard; DEV verification here is the separate read-only catalog diagnostic.

Dedicated PostgreSQL TEST integration runs real services, constraints and triggers inside rollback transactions, comparing counts/UUID/content fingerprints for every business table before/after. No private row contents are logged. DEV receives no fixture writes. A parallel resolver unit test models the transaction serialization primitive; it is not presented as a real concurrent PostgreSQL request test.
