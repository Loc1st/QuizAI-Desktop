# TASK-009B — Quiz builder implementation

Date:2026-12-02. Native JavaFX source implemented against the three owner-approved references and QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1. Stop for owner acceptance; no commit/push.

## Implemented

- Bộ đề của tôi: compact horizontal rows, local vector file icons, actual title/count/status, owned historical question-version metadata resolved via existing REST, search across title/subject/chapter, name A–Z/Z–A sorting, refresh, edit and assign unchanged.
- Separate three-method choice with native vector icons, descriptions and CTA; no editor is opened before choosing. FlowPane reflows at narrow widths. Existing bank selection is a separate secondary entry. Back to list uses existing unsaved confirmation.
- Manual editor: responsive GridPane information/catalog left, question/options right; narrow screens stack. Catalog Chọn sẵn/Tạo mới uses existing ACK/reuse dialogs. New subject→new chapter and existing subject→new chapter supported by contextual buttons; dialogs preserve question input. Question bank selection is in an expandable secondary section with selected-name summary; retained bank now follows valueProperty so programmatic selection is retained too.
- Four initial answer options without preselected correct answer, 2–10 bounds and native radios; difficulty segmented buttons default MEDIUM. Original validation/write/reconciliation handlers remain authoritative. Save-question CTA is in fixed footer; success toast only after server ACK; reset next editor while retaining title/catalog/bank. No auto approval or quiz save.
- Added-question panel is collapsed by default and supports opening exact question version for editing or removing it from the current quiz, without deleting DB questions. Review retains reorder/explicit-version approval/save guards. Bank→editor exact-version entry from TASK009A remains tested.
- PDF and AI source functionality preserved; provider availability gate remains in existing AI view. Only HTTP fixture AI-positive checks run; no real Gemini activation.

## Files for TASK009B (TASK009A modifications preserved)

- quizai-admin/src/main/java/com/quizai/admin/ui/controllers/QuizBuilderController.java
- quizai-admin/src/main/resources/fxml/quiz-builder.fxml
- quizai-admin/src/main/resources/css/quizai-design.css (scoped builder additions only)
- quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/QuizBuilderBehavior.java
- quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/AuthoringWorkflowBehavior.java
- DESIGN.md, docs/v2/CURRENT_STATUS.md and this directory (PLAN.md, SCREENSHOTS.md and native PNGs).

No backend, REST contract, schema24 tables, migrations, authentication/HMAC or exam behavior changes. Existing uncommitted TASK009A source/documents remain. No reset/stash/commit/push. No .agents/secrets/logs/build output staged.

## Actual verification

Final command, Java21.0.13 through JAVA_HOME, unchanged Gradle Wrapper:

`gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest --continue --console=plain`

Exit0, BUILD SUCCESSFUL,40s. All six requested tasks PASS. Unit tests2/2. Smoke7/7 native FXML Stage renders. No browser detector used.

Native fixture coverage: title/metadata search and clear, edit with historical IDs/order, assign preselection, method screen without input forms, catalog subject/chapter creation/reuse/no duplicate POST, two chapters/three manual questions with retained context, dialog cancel/input preservation and Enter/Escape dispatch, answer validation/2–10 bounds, exact-version approval and ordered quiz save, bank picker, bank→editor version route, PDF import/review and AI availability/positive fixtures, loading/error/uncertain-write reconciliation/double-click guards, native resize/scroll. Workflow capture helper now includes all three requested sizes.

Screenshots: [index and provenance](SCREENSHOTS.md). List, method choice, manual catalog, filled manual, subject dialog, chapter dialog and review are captured. Dialog sizes follow native content; parent surface resize captures are separate. Render inspected for method1280, manual1280 and list1024. Footer save/continue stays available while body scrolls. Physical Robot input, mouse hit-target automation, screen reader/high-contrast and GUI-to-PostgreSQL acceptance remain unverified.

Failures found and resolved during implementation: legacy behavior tests looked for title/Continue on the now separate method screen; updated tests explicitly choose a method first. Switching from manual to bank hid title; source now exposes the same title control in bank context. Programmatic bank selection did not retain next-question context through action events; now tracks value changes. Original assertions for approval/order/guards remain active, no tests disabled.

## Runtime distinction

| Evidence | Status |
|---|---|
| OWNER DESIGN DIRECTION | Three images approved by user; implemented for review, final rendered TASK009B acceptance pending |
| NATIVE HTTP FIXTURE | PASS — actual JavaFX, localhost synthetic transport only |
| REAL DEV GUI | NOT_ACCEPTED in this session; no configured DEV runtime used |
| REAL TEST DB | NOT_ACCEPTED in this session; no PostgreSQL integration run |
| REAL GEMINI | NOT_RUN, not activated |
| Historical checksum issue | Three old CRLF checksum failures retained; backend/full suite not rerun because UI-only scope |

## Differences from approved mockups / limits

- No “Lưu nháp bộ đề” button: current contract saves reviewed quizzes, with no supported draft-quiz semantics. Server-saved pending questions are explicitly distinguished from unsaved quiz composition.
- No fabricated updated timestamps or time sorting. Name sorting only. Metadata search resolves versions through existing owner-scoped endpoints, adding read requests for nonempty lists; list loading/error/retry covers failure. Large-scale network pagination/caching is not added.
- Icons use existing LineIcon SVGPath geometry rather than illustrated bitmap cards. Flat approved V1 primary instead of mockup gradients; typography stays26/17/14/13.
- Method cards reflow and manual columns stack on narrow surfaces; list row actions use FlowPane. Manual retains compact method-switch controls alongside Back for existing navigation. Form body scrolls; fixed footer carries question save and Continue. Chapter metadata remains per question.
- Existing catalog button labels “+ Môn học” / “+ Chương”, “Tạo bằng AI”, and “Chỉnh sửa bộ đề” retained where they preserve established actions. New subject while an existing subject is selected uses “+ Môn học”; Tạo mới chooses the chapter dialog when a subject is selected.
- PDF/AI internals and assignment views are not redesigned. Review gets V1 typography/panels but retains the proven layout/approval behavior.

## Remaining acceptance

Owner should inspect the native screenshots and authenticated runtime when credentials are configured. No claim of pixel-perfect reproduction or real database/provider acceptance. No automatic move to the next task.
