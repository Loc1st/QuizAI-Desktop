# Teacher quiz two-step implementation plan

Goal: implement the approved docs/v2/teacher-quiz-2step specification locally.
Architecture: separate QuizBuilderController and FXML; keep existing REST and bank/version management. Retain editor nodes across step/filter changes. Shell guards departure and passes saved quiz ID to assignment.
Constraints: Java 21; no dependencies, migrations, database operations, Gemini calls or Git publishing. Existing dirty checkout is preserved per CODEX_TASK.

- [x] Add native HTTP fixture coverage first for list/start, disabled AI, validation, historical version selection, drafts/approval, reorder, errors and completion.
- [x] Implement the two-step builder, dynamic MCQ editor, async guarded requests and ambiguous-create reconciliation.
- [x] Integrate sidebar, overview, leave/logout/window-close guard and assignment preselection; preserve bank regression functionality.
- [x] Run build/check, both native suites; document actual acceptance evidence and limitations.

Review focus: exact version IDs; failed requests preserve state; late callbacks after close; unsaved manual input; ambiguous create never blindly retries.
Execution: inline, as already authorized by CODEX_TASK. No new approval of the already approved UX is needed. No automatic commits.
