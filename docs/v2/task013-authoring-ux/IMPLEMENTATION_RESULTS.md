# Teacher authoring UX — follow-up TASK013

User approved a two-step AI composition flow. Database V6, APIs, server per-version approval, Gemini discovery/probes/fallback, launcher and private configuration are unchanged by this follow-up.

## Root cause

Preview items and persisted Question versions were separate states. The old Continue advanced to review, but saving still required opening each preview editor, creating every draft and approving every server version individually. Validation was remote from the clicked footer. The new flow moves directly to review on preview ACK, keeps local confirmation separate from server approval, and creates/approves versions sequentially only after the teacher explicitly confirms review and selects Save.

## Implementation

- QuizBuilderController: automatic step2, preserved setup controls on Back, return-to-existing-review action, inline generation/save errors, fixed footer, local bank selection/create, sequential existing createQuestion/approve/createQuiz APIs, and four real success actions. Existing manually selected versions remain in the quiz and keep their approval requirement.
- AiReviewWorkspace: compact native list, all four options, text plus purple correct-answer indicator, per-row select/confirm/edit/remove, valid-only bulk approval, clear-all confirmations, multiselect delete, expand/collapse, totals and invalid counts. Native owner-bound edit dialog validates options/answer and resets local confirmation after edits.
- Drafts with acknowledged server identities are retained on partial failure. Known failures may resume from those identities; unknown writes stay blocked and require reconciliation. No automatic write retry. Clearing a local approval is not a server-side revocation. Removing a saved question from this draft does not delete its bank/history.
- No explanation field exists in the current MCQ contract; the UI does not fabricate explanations.
- Question validation: nonempty text, limits, four distinct options/one correct, no duplicate stems, real subject/topic and selected owned bank; backend validation/ownership remains authoritative. Total quiz max200/title max200 retained.
- Legacy PDF/manual controls retain behavior, with approved Vietnamese copy changes in their native fixture assertions.

## Evidence

Native AuthoringWorkflowBehavior covers 5,10,50 question fixtures, invalid duplicate output, automatic transition, explicit bulk and individual approval, unapprove-all, edit invalidates confirmation, per-row/multi-delete, Back preserves setup, provider503 keeps prompt, double-click one request, exactly5 create ACKs + one quiz ACK, and existing assignment/catalog/manual flows. Final screenshots/log: build/task013/authoring-ux-verified*; sizes1024x720,1280x800,1920x1080. Earlier refinement captures are separate. Opened native captures directly; reduced review metadata height after critique, removed contradictory legacy zero counts, kept sticky save reason, readable answer colors and wrapped toolbar.

Teacher/Student guiBehavior regression, Admin build/installDist, Common/Client checks and V6 schema verification are part of the final command. Results are recorded in PROGRESS.md after completion. This follow-up uses isolated HTTP fixtures: no new Gemini calls, DEV writes, migrations or owner visual approval claimed. Previous real Google/TEST evidence remains separate under .gradle/task013-live.

## Manual review

Save any work and close only Teacher, then open Start-Teacher.bat (or QuizAI Teacher Run config) to load the new distribution. Keep Backend/Student running. Create AI questions, inspect visible answers, approve-all or individual rows, edit a row and confirm it needs approval again, then Save. Use Giao cho lớp to enter the existing assignment flow. Check both 5 and10 real questions; use fixture50 for layout/performance without quota cost.

Pending unknown-write reconciliation may require selecting the acknowledged quiz or reviewing bank drafts; the UI intentionally does not replay ambiguous writes. No avatar/secret/config/schema changes, no automatic application restart, commit or push.