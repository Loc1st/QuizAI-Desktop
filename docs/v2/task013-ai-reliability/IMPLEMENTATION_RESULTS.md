# TASK-013 handoff —2026-12-12

Implemented Gemini reliability for Teacher question/chapter/document preview, Student private quiz generation from owned documents, PDF Tutor and completed private practice explanations. Reused the existing Java HTTP adapter, services, review/approval/library/practice flows and validators. No second provider, schema migration, AI dashboard or new permission system.

Main production changes:

- GeminiClient: bounded discovery/probes, per-format verified capabilities, schema/JSON mode,3 attempts per content batch, semantic regeneration, safe error classification, Retry-After/project pause, per-model cooldown, operation deadline/concurrency and passive sanitized status. HTTP calls refuse an active database transaction. Exact models.list collection URI has a regression assertion (no trailing slash/redirect assumption).
- New GeminiModelRegistry: approved stable Flash allowlist intersected with supportedGenerationMethods;3-page limit,60min cache,60s refresh cooldown/single-flight, failed model recovery. No unrestricted paid/new-model selection. No positive hardcoded default model ID. Local override and Teacher acceptance remain operator-controlled.
- New AiBudget/AiTransactions:2 whole-operation slots;55s provider phase and5s short final transaction,3 content attempts per batch,8 total auxiliary calls,25s content/5s auxiliary call caps. Network/backoff never holds DB connections/locks.
- GenerationService/TutorService/TeacherAuthoringService: snapshot in short transaction, provider outside transaction, new short validation/commit transaction. Recheck active session, UUID ownership, source/catalog/context, completed practice, conversation history and immutable attempt-count witness. Any new exam during generation discards output, including one started and finished before AI returned. Only valid full results are committed.
- McqValidator: JSON schema plus existing strict semantic count/options/correct answer/field/text/duplicate rules, strengthened whitespace-equivalent duplicate detection. Teacher remains exactly4 options and explicit approval before assigned use.
- Common QuizApiClient: AI POST response timeout75s; ordinary reads and all exam start/save/submit routes retain20s. Existing unknown-write reconciliation stays intact; no automatic REST write retry.
- GUI: only truthful availability/progress/config/quota/safety wording in Teacher builder, Student DocumentWorkspace/AiTutorWorkspace/LearningStudioModel. Existing asynchronous forms, drafts, pending controls and saved practice fallback retained. No layout redesign. Passive authenticated no-store `/api/v2/ai/status` exposes no key or private context and performs no provider request.

Actual automated verification:

| Suite/task | Result | Evidence |
|---|---|---|
| Full backend final source |212PASS /215;3 historical failures | build/task013/08-verified-source.log; quizai-server/build/reports/tests/test/index.html |
| Targeted AI/Common | PASS |04-isolation-tests.log;06-final-ai-native.log |
| V2 schema guards | PASS67/67 |05-regression.log; reused unchanged inputs07 |
| DEV deployment offline guards | PASS26/26 |05-regression.log; reused07 |
| Common | PASS38/38 |04/07/08 |
| Admin unit/build/check | PASS14/14 |05/07/08 |
| Student unit/build/check | PASS23/23 after final feedback test |09-client-feedback.log |
| Backend assemble | PASS |07/08 |
| Native Teacher business/AI authoring | PASS |06-final-ai-native.log: guiBehaviorTest, authoringWorkflowBehaviorTest |
| Native Student AI documents/Tutor | PASS |06/07/09: aiLearningStudioBehaviorTest |
| Native exam/practice ACK/revision/timeout/retry | PASS |05 Student guiBehaviorTest |
| Native TASK012 publication | PASS |05 publicationBehaviorTest |
| Student/Admin native FXML smoke | PASS7/7 each |06 |
| Live Google API / real PostgreSQL lock and persistence acceptance | NOT_RUN | no configured private key or TEST credentials; no claim from fixtures |

`06-final-ai-native.log` exited0. `08-verified-source.log` exited1 solely because the unchanged legacy tests FullSchemaSourceContractTest, P2ASourceContractTest and LocalDatabaseDeploymentTest still reject historical CRLF checksum drift. Expected values were not edited. The final unit reports are summarized in build/task013/final-audit.json. No whole-system PASS is claimed.

New regression coverage includes primary success;404/503 fallback;401 and explicit/unknown403; both model/project429 with shared Retry-After; bounded timeout/cancellation; discovery pagination/cache/single-flight; malformed/empty MCQ regeneration; safety no-fallback; schema-to-JSON downgrade; unknown/unapproved model filtering; all-model failure/cooldown/recovery; concurrency2; no network inside any transaction; active session/source revalidation; slow provider concurrent short transaction; start-then-finish exam witness; atomic insert rollback; Teacher and Student quiz ownership; PDF Tutor/completed practice; passive authenticated/no-key status. Existing strict Teacher chapter allocation/4-option/no-duplicate/no-partial tests were adapted to the typed validated provider boundary, without removing assertions.

Development corrections retained in logs:01 schema builder parentheses;02/03 old timeout/mocked generation expectations;05 GUI fixture's unavailable-prefix expectation. Those were corrected at the actual new boundary and06 passed. Code review also corrected the models.list URI and kept project quota state separate from concurrent success, with per-call quota gating. Final assembled backend includes these changes.

Preservation/database impact:

- Database impact NONE. No DB connection, migration, V7 file, table/column/index/constraint/checksum/frozen release change, HMAC replacement, legacy DB access, backup access, Gemini real API call, commit or push.
- V6 SQL SHA256 `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; frozen release SHA256 `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`, unchanged from incoming accepted TASK011 evidence. V2 migrations remain exactly1–6 and startup guard remains V6.
- Incoming files compared against pre-task hashes; only Common timeout, Client build/evidence fixture and active status documentation integrate into previously dirty files. All account/profile, TASK012 source and incoming native captures remain unchanged; final audit reports zero unexpected changes.51 originally-clean historical TASK010 captures were copied to TASK013 evidence then restored selectively byte-for-byte from HEAD; later runs use a separate evidence root. No incoming dirty file was restored from HEAD.

Limitations and next action: live access/output quality/billing and actual PostgreSQL lock timing/restart/HTTP races need controlled owner acceptance. The automated transaction proof uses real TransactionTemplate lifecycle with fake JDBC; it is not a live lock benchmark. Provider auto fallback uses only approved models and actual generic probes; it cannot discover billing tier or guarantee free usage. Every retry is bounded; large Teacher previews may time out without partial data. Final commit is the authorization serialization boundary, not a promise to retract already delivered private study content from a student's screen.

Read [audit/architecture](AUDIT_AND_ARCHITECTURE.md), [model policy and official sources](MODEL_POLICY.md), [security/exam review](SECURITY_AND_EXAM_ISOLATION.md), [native review](VISUAL_REVIEW.md), [private configuration/startup/demo instructions](DEMO_ACCEPTANCE.md). Stop for owner runtime acceptance; do not migrate or commit.
