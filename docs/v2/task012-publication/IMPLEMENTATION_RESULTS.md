# TASK-012 — V6-only handoff, 2026-12-12

Owner revoked V7. Removed only the three new unintegrated V7 files (PublicationController, PublicationService, PublicationRules). No V2 V7 migration existed; no V7 migration was run. Legacy V7 remains untouched. V6 readiness, schema contracts, SQL V1–V6, frozen release and TASK011 deployment code are preserved. [Preservation audit](PRESERVATION_AUDIT.md), [schema decision](SCHEMA_PROPOSAL.md).

Implemented:

- Removed inline publication editors from assignment cards; kept results and a compact publication settings action. Cards/results use backend release states when supplied, with truthful schedule-only fallback for older responses.
- Shared native PublicationDialog in cards, results and new-assignment drafts: independent score/answer choices, Keep, Hidden, real closing-time shortcut, schedule calendar plus hour/minute spinners. Date/time entry by keyboard is unnecessary. Only eligible real assignments offer Publish now; confirmation supports score, answers or both through the two independent selections. Exact server time is persisted through the existing releases API.
- New wizard defaults to actual closing timestamps for both schedules. This is a V6 timestamp shortcut, not a new persisted policy. Existing rows are never converted. Draft popup save changes the draft only; cancellation makes no request.
- Asynchronous save, loading/double-submit protection, owner/modality, focus, native cancel/Escape support, error draft retention, ACK-only updates,401 cleanup and ambiguous-write hold until fresh GET. No background write retries.
- Hardened AFTER_VALID_SUBMISSION and every answer read path: global safe close and no valid open attempt before keys can be fetched. New early answer schedules rejected server-side; unchanged legacy schedules/modes retained on unrelated edits. Hidden grades remain null and must have valid grading before exposure. Teacher ownership and student attempt/recipient checks retained.
- Current status and publication/API/security/manual acceptance documentation updated. No migration, new schema, HMAC change, credentials/backup access, Gemini activation, commit or push.

Final verification evidence:

| Check | Actual result | Evidence |
|---|---|---|
| Common unit tests | PASS38/38 | build/task012/03-native-and-full-server.log; final reused unchanged tests in06 |
| Server all tests, final source |187PASS /190;3 historical failures | build/task012/06-final-source.log; quizai-server/build/reports/tests/test/index.html |
| V6 publication tests | PASS8/8 plus existing policy/projection tests | quizai-server/build/test-results/test/TEST-com.quizai.server.v2.exams.V6PublicationTest.xml |
| V2 schema guards | PASS67/67 | build/task012/02-regression.log; quizai-server/build/reports/tests/v2SchemaTest/index.html |
| DEV deployment offline guards | PASS26/26 | same02 log; quizai-server/build/reports/tests/v6DevDeploymentTest/index.html |
| Admin build/check/unit | PASS14/14 |05 final verification, repeated06 after final popup edit |
| Client build/check/unit | PASS22/22 |02/05; reused unchanged inputs06 |
| Backend assemble | PASS |02/05/06 |
| Native publication popup,3 sizes | PASS |06 TASK012_NATIVE_PUBLICATION_PASS; after/*.png |
| Teacher native assignment/results/authoring | PASS |04 TeacherBehavior;05 authoringWorkflowBehaviorTest and analyticsDashboardBehaviorTest |
| Student native business behavior | PASS |03 guiBehaviorTest |
| Student/Teacher native FXML smoke | PASS7/7 each |03 javafxSmokeTest |
| TASK011 native account flows | PASS both |04 accountFlowTest |
| Live PostgreSQL/startup/API acceptance | NOT_RUN, local config absent | owner reports DEV V6; no DB/HMAC env configured here |

`05-final-verification.log` exited0. `06-final-source.log` exited1 solely because the three unchanged legacy CRLF checks fail. Those are FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1, P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables, LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift. Expected checksums were not changed. No whole-system PASS claim.

Development failures retained in logs:03 old Teacher inline locators failed after UI replacement;04 old authoring expectation of private default dates failed. Locators now drive actual popup and preserve exact UTC/recipient/duration/retake assertions; new default assertion verifies both persisted timestamps equal the real close.05 confirmed both workflows. No assertions were removed to mask publication behavior.

V6 SHA `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; release SHA `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9` still match accepted TASK011 TEST summary. No TEST migration or acceptance rerun. Existing account runner re-rendered six loading PNG spinner frames; all source/manifest preservation exceptions are disclosed in the audit.

Main files: server ExamPolicy/ExamStore/ExamDtos/StudentExamService/TeacherExamService; Common ApiModels/V2ApiClient; Admin PublicationDialog/publication.css/TeacherWorkspaceController/TeacherAnalyticsWorkspace and native fixtures; Client StudentResultsWorkspace adds a held-answer explanation. New server V6PublicationTest, Common publication ACK test, Admin PublicationBehavior and Gradle native task. [Before inventory](PUBLICATION_INVENTORY.md), [API](API_CONTRACT.md), [security](SECURITY_REVIEW.md), [visual review](VISUAL_REVIEW.md).

Limitations: V6 retains nullable timestamp scheduling and its two answer modes; expanded automatic policy modes/optimistic policy versioning are excluded. Teacher aggregate state does not imply every learner has a grade. Normal read-time visibility survives backend restart by using persisted timestamps/server time; no scheduler or running Admin is required. Live PostgreSQL, real restart/concurrency and physical keyboard/screen-reader acceptance have not been independently executed in TASK012.

Stop here for owner GUI acceptance. [Complete PowerShell startup and manual checklist](RUNTIME_ACCEPTANCE.md). Do not run a migration.
