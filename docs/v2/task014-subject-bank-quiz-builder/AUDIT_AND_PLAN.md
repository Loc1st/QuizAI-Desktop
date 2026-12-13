# TASK-014 — audit and implementation plan

Approved scope: teacher subject-based internal banks, catalog popups and the existing two-step native authoring workflow. Database V6 is unchanged. Incoming TASK-013 authoring changes are preserved.

| Entry point / source | Current behavior | Change |
|---|---|---|
| `TeacherExamService.createQuestion` / `POST /api/v2/teacher/questions` | Requires an explicit owned active bank; versions carry subject/topic | Accept omitted bank with active subject; resolve inside the question transaction |
| `TeacherExamService.newVersion` | Immutable question bank and provenance | Preserve unchanged |
| `GenerationService.generate` | Teacher document generation requires bank; provider call outside transactions | Resolve missing teacher bank only in the final short transaction; student path unchanged |
| `ExamStore.lock`, V5 guards | Shared transaction advisory lock | Reuse the same lock; never hold across network calls |
| `TeacherAuthoringService`, Gemini / PDF previews | Catalog-backed preview, no question persistence | Preserve; opening/canceling a preview creates no bank |
| `QuizBuilderController`, `AiReviewWorkspace` | Two steps, explicit review, question/approval/quiz ACKs; physical bank selectors | Hide storage; catalog creation in place; keep ACKs and uncertain-write protection |
| `BankBrowseController/Model` | `questions(null)`, owner snapshot; real version catalog filters and history | Keep historical questions; clearer add action and metadata |
| `QuestionPicker`, `AssignmentQuestionPicker` | Owner questions across banks; subject/topic/difficulty selection | Preserve; no physical-bank selection |
| `QuestionBankController` | Older question editor with explicit bank controls | Check callers; retain compatibility without exposing storage in ordinary workflow |
| `V2ApiClient`, `TeacherAuthoringApiClient`, `ApiModels` | Nullable bank UUID in request maps; real version IDs | Keep routes/DTOs compatible |
| V1–V6 SQL | Bank owner/name; questions reference bank; versions classify by catalog | Read-only audit; no schema modification |

Execution: resolver tests → backend and alternate generation path → native catalog controls → bank-free review/manual/PDF/existing flows → behavior/security/schema regressions → native screenshots and polish → evidence handoff.

No new real Gemini calls or DEV fixture writes are needed for this redesign. Runtime and fixture results will be reported separately.
