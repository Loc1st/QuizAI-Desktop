# TASK-010C — AI Document Studio

Final handoff: 2026-12-03. Source JavaFX implemented. **OWNER VISUAL APPROVAL: PENDING.**

## Delivered

Tài liệu học tập now has a compact illustrated hero, upload/paste actions, three factual loaded-list KPIs, virtualized document library and a READY-source AI generator. Desktop library/generator proportions are 60/40; narrow workspaces stack them and expose “Thiết lập bộ đề” in the fixed page header. Search/type/date/name/size filtering and sorting use actual metadata. Selecting a row never writes data.

Upload and paste use styled Vietnamese dialogs. File selection supports the native chooser and a real single-file Dragboard handler. The UI checks extension, nonempty file and 5MiB; backend retains MIME/content/PDF 200-page/OCR authority. Paste preserves input, validates title200/text 100000 and never silently truncates. Pending blocks duplicate submission. ACK refreshes the library and selects the returned document ID. Unknown import can be closed with confirmation, retains a workspace reconciliation guard, and does not trap the user when offline. Auth expiry closes owned modals and clears private inputs.

The generator preserves the exact selected source and request fields, count 1–20 and EASY/MEDIUM/HARD mapping. It sends no teacher bankId or invented subject/chapter fields. Pending locks source changes, uses indeterminate feedback and never invents progress. Successful ACK shows the actual returned version count and routes by quizId to the personal library. No practice session starts automatically. Unknown generation reads the quiz library, does not identify a result by matching title, and requires explicit acknowledgement before another request. A READY PDF can hand its exact documentId to Tutor without creating a conversation.

## Final verification

The last pre-limit edit replaced text bytes masquerading as PDF/DOCX with a generated one-page PDF, minimal DOCX package and UTF‑8 TXT in the **test fixture only**. These stay under ignored build output. They are not DEV seed data and do not prove real server extraction.

On resume, source was inspected and `aiLearningStudioBehaviorTest` ran first: **PASS, exit0,51s**, log `build/task010cd-resume-native.log`. The requested six-task regression then passed on that source. Final verification also includes the focused generator capture correction and a native Enter-key composer assertion:

```powershell
./gradlew.bat :quizai-client:build :quizai-client:check :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest :quizai-client:aiLearningStudioBehaviorTest :quizai-client:privateStudyBehaviorTest -PstudioCapture=none --continue --console=plain
```

**PASS, exit0,1m7s;15 actionable tasks,5 executed/10 up-to-date.** Final ignored log: `build/task010cd-final-verification.log`. Existing model sources were unchanged, so Gradle reused the valid10-test JUnit result (6 practice +4 studio), zero failures/errors/skips. All three native behavior tasks executed;5/5 FXML smoke windows passed. No assertion/test was disabled.

| Coverage | Actual evidence |
|---|---|
| Document metadata | Native search, type filter, sort control, selection and empty/loading/error/retry |
| Imports | Native multipart PDF/DOCX/TXT, paste empty-submit validation, input correction, ACK refresh/selection |
| Limits |4 JUnit tests cover PDF-ready gate,200/100000/4000 character bounds, zero/5MiB/oversize/extension checks and generator1–20 boundaries |
| Generate | Native1/20 request, MEDIUM/HARD mapping, no bankId, pending duplicate guard, actual ACK version count and exact quiz route |
| Unknown write | Committed-then503 fixtures; GET reconciliation only, no automatic POST retry |
| Modal lifecycle | Offline unknown import can exit; workspace blocks unreviewed import; successful read/reconfirmation restores action;401 closes modal over login |
| Tutor | PDF-only catalog, explicit creation, send/GET ACK,4000 limit, pending guard, stale response isolation, practice question ID, HTTP 409 presentation, logout |
| Keyboard | Enter dispatched to the native composer and produced the expected send; existing history/focus regression retained. Physical OS input was not automated |
| Prior Student flows | `guiBehaviorTest` and `privateStudyBehaviorTest` retain assigned-exam ordering/ACK/deadline/AI-route guards and TASK-010A/B behavior |

The fixture is an isolated loopback HTTP server. It does not run Spring Boot extraction, PostgreSQL or Gemini. Dragboard handlers were reviewed; a physical OS file drag/drop gesture and screen-reader operation were not automated. No live provider/runtime acceptance is implied.

## Files in TASK-010C/D

Paths are relative to `quizai-client/`; TASK-010A/B files already present in the working tree are not attributed wholesale to this task.

| File | Responsibility |
|---|---|
| src/main/java/com/quizai/client/ui/controllers/DocumentWorkspace.java | Document library/import/generator/reconciliation UI |
| src/main/java/com/quizai/client/ui/controllers/AiTutorWorkspace.java | Tutor source/history/chat/composer and conversation-local state |
| src/main/java/com/quizai/client/ui/controllers/LearningStudioModel.java | Pure validation, metadata and safe error presentation |
| src/main/java/com/quizai/client/ui/controllers/LearningWorkspace.java | Async lifecycle, auth expiry, owned-dialog cleanup |
| src/main/java/com/quizai/client/ui/controllers/StudyController.java | Workspace dispatch; replaces obsolete document/tutor renderer |
| src/main/java/com/quizai/client/ui/controllers/ShellController.java | Typed route handoff through existing navigation/leave/exam guards |
| src/main/java/com/quizai/client/ui/controllers/StudentStudyWorkspace.java | Minimal exact-quiz-ID filter/handoff; no practice/library redesign |
| src/main/java/com/quizai/client/ui/navigation/StudyRoute.java | Session-local screen/document/quiz context |
| src/main/resources/css/learning-studio.css | Scoped V1 extension for list, file marks, editor, spinner, dialog and chat |
| src/guiSmoke/java/com/quizai/client/ui/AiStudioBehavior.java | Native HTTP fixture, modal/stale-write/route regressions and screenshots |
| src/test/java/com/quizai/client/ui/LearningStudioModelTest.java |4 validation/domain tests |
| build.gradle | aiLearningStudioBehaviorTest and selective screenshot option |

Also completed both task report directories and appended DESIGN.md/CURRENT_STATUS.md. The existing Study FXML hosts these native workspaces; no WebView or new dependency was added. Backend/common API/schema/migrations/Teacher source were not changed. Existing TASK-009/010A/B work was retained; no reset/stash/revert/commit/push.

## Defects corrected before handoff

- 401 could leave a pending modal over login: owned-dialog registry now removes close guards, closes dialogs and clears inputs on teardown.
- Unknown import originally trapped Cancel/Escape while offline: confirmed exit now preserves the workspace-level unknown-write guard, with read/reconfirmation before another POST.
- Import reconciliation could leave old KPI counts: all three totals now update with the returned catalog.
- Spinner value was squeezed out; compact presets and a stable 90px input restore it.
- Row sizing could produce horizontal scrolling; row width now follows the actual cell width.
- Old paste validation remained after edits; local feedback clears when inputs change.
- DOCX text contrast at 13px was insufficient. The pinned colors remain;20px bold file lettermarks meet the large-text 3:1 threshold. “Văn bản” remains 13px with sufficient contrast.
- Windows/DPI could settle on a different Stage size after a resize. The test harness now constrains each requested size and asserts actual Stage bounds before writing an image; production windows remain resizable.
- The `documents-generator` filename did not match the original scroll condition. Only its three affected images were recaptured, using `-PstudioCapture=documents-generator` (PASS 37s). The final full run uses `-PstudioCapture=none`; every behavior/resize assertion still executes.

Earlier failing DPI assertions and modal test timeouts are failures, not acceptance evidence. The modal test helper needed asynchronous dispatch because an intentionally open `showAndWait` otherwise blocked its FutureTask. Final fresh runs above passed with the same business assertions.

## Acceptance and remaining boundaries

| Layer | Result |
|---|---|
| FUNCTIONAL REGRESSION | PASS — final six-task command |
| NATIVE HTTP FIXTURE | PASS — no real backend/provider claim |
| VISUAL REVIEW | Performed on opened native images; self-review 90/100 |
| OWNER VISUAL APPROVAL | PENDING |
| REAL DEV GUI | NOT VERIFIED against a live DEV backend |
| REAL TEST DB | NOT VERIFIED |
| GEMINI REAL RUNTIME | NOT RUN |

This directory contains 3 BEFORE and 28 AFTER PNGs. [Visual review/image index](VISUAL_REVIEW.md) · [REST mapping](REST_MAPPING_AND_PLAN.md) · [Tutor report](../task010d-ai-tutor/IMPLEMENTATION_RESULTS.md).

No content preview/rename/delete/download, streaming, exact unknown-request identity, idempotency key or full-history pagination was invented. Direct “Luyện tập ngay” after generation is omitted: the exact library route provides the existing explicit start confirmation. Counts and reconciliation remain bounded by current REST limits. The three historical server checksum CRLF failures are unchanged and were not rerun: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest.

Skills used across the task: Impeccable 4.12.1 layout/type/color/clarify/adapt/harden/polish and native screenshot audit; Superpowers planning/TDD, systematic debugging and verification-before-completion. A focused read-only review found the modal, capture, validation and contrast defects above. That agent hit its usage limit before a final verdict; it was not blindly resumed. Final review is explicitly self-review after reopening the corrected images, not an independent or owner approval. No doctor/init/hooks/web detector or plugin installation. Stop for owner inspection; no TASK-010E.
