# TASK-014 acceptance

Use fixture evidence for deterministic GUI behavior, real dedicated PostgreSQL TEST evidence for persistence, and owner GUI acceptance separately. No additional live Gemini call is necessary for the redesign.

After saving work and finishing any active exam, close the running Teacher, Student and Backend through the existing launcher lifecycle, then run **`Restart-All.bat`** from the repository root. It detects changed source, builds only what is needed, loads the existing private local configuration and HMAC, and checks readiness. Do not start a second Backend against the same configured port. IntelliJ `QuizAI Full System` uses the same local launcher. Individual launchers remain `Start-Backend.bat`, `Start-Teacher.bat`, `Start-Student.bat`; start Backend first.

Modules affected: `quizai-server`, `quizai-common`, `quizai-admin`. Student source is unchanged but its distribution consumes the updated common library. All launchers, credentials, HMAC and IntelliJ configurations are unchanged.

Owner GUI checklist:

- Open Ngân hàng câu hỏi: old questions visible; filter real subject/chapter/difficulty; inspect correct options and historical versions.
- “+ Thêm câu hỏi” opens manual authoring directly. No physical bank selector appears in the normal Shell flow.
- Start a quiz using each of the four real methods. Method selection is outside the two-step wizard.
- AI: create/select subject and a real general chapter in place. Verify draft title/prompt remain. Select whole subject or chapters, 5/10/50 questions, then preview. For real Gemini, keep existing opt-in and quota policy.
- Verify the preview advances to Kiểm tra & lưu, answers are readable, approval is explicit, edits clear local confirmation, collapse and multi-remove work, and empty/invalid/unreviewed saves explain why they are blocked.
- PDF: classify imported questions, repair missing answers, explicitly approve and save. Back preserves the preview. No import parser feature is added.
- Manual: save valid draft questions through the existing API, continue to card review and approve individually or in bulk. Persisted approval cannot be revoked locally.
- Save and verify completion appears only after quiz ACK. “Giao cho lớp” selects the real saved quiz in the existing assignment workflow without publishing automatically.
- Reopen old quiz/assignment, check immutable versions and existing V6 publication behavior.
- Student: private practice, Gemini practice and assigned exam/autosave/submit retain existing permissions and guards.

Concurrency demo must use TEST/fixture only, never fault injection into DEV with an active exam. A real parallel PostgreSQL request acceptance and owner visual approval are separate from the automated serialization model and native fixture runs.
