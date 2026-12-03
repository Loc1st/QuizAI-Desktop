# TASK-010D — AI Tutor

Final handoff: 2026-12-03. JavaFX source implemented. **OWNER VISUAL APPROVAL: PENDING.**

## Delivered

Gia sư AI now has a source/history panel, fixed chat header, independently scrolling conversation and fixed multiline composer. The source panel collapses at narrow widths and returns space to chat after selection. USER bubbles align right; ASSISTANT bubbles align left with QuizAI identity. Native literal text preserves long paragraphs, bullets and code without executing HTML/JS/links. Copy uses the actual message content and dates come from Message.createdAt.

Only READY PDF documents are offered for a new PDF_TUTOR context. Source selection and suggested prompts do not call Gemini or create conversations. Opening a new conversation is explicit and sends the exact source ID; opening history uses GET. History includes PDF and existing PRACTICE_SESSION contexts, labels dates as creation dates and preserves IDs when source metadata falls outside the 100-entry catalog.

Practice conversation sends require the exact owned COMPLETED session and a selected practiceQuestionId. PDF sends use null practiceQuestionId. Drafts, read epochs, pending/uncertain flags and messages are keyed by conversation ID within the workspace. Only one send may be pending; late responses do not append into the newly selected conversation. Successful send clears only the unchanged submitted draft, then rereads server messages. Unknown sends keep the draft and require GET reconciliation before another send. There is no fake streaming or synthetic AI response.

The composer validates nonblank input and 4000 characters. Enter sends; Shift+Enter retains native newline behavior. Empty/no-PDF guidance links to Documents. Loading/error/retry, source search, read-history recovery and sanitized server rejection feedback are present. Generic409 is not presented as conclusive proof of an assigned exam.

## Verification

The final command ran Client build/check/javafxSmokeTest/guiBehaviorTest/aiLearningStudioBehaviorTest/privateStudyBehaviorTest with `-PstudioCapture=none --continue --console=plain`: **PASS, exit0,1m7s**, ignored log `build/task010cd-final-verification.log`. All native tasks executed;10 valid JUnit results (4 studio +6 practice), zero failures/errors/skips;5/5 native FXML smoke windows. Full test inventory, development failure history and source file list are in the [shared Document Studio report](../task010c-learning-documents/IMPLEMENTATION_RESULTS.md).

Tutor-specific native fixture checks cover PDF-only source, explicit conversation creation, reopening history, source search, pending send and duplicate guard,4001-character rejection, native Enter dispatch, ACK followed by GET, committed-then503 reconciliation without resend, switching conversation before a delayed response, exact completed-practice question context, HTTP 409 policy feedback and logout. Existing TASK-010A/B behavior separately verifies the known-active assigned-exam route guard and selected-sidebar restoration. These are HTTP fixture tests, not real server authorization/concurrency or Gemini acceptance tests.

## Visual and acceptance status

| Layer | Result |
|---|---|
| FUNCTIONAL REGRESSION / NATIVE HTTP FIXTURE | PASS |
| VISUAL REVIEW | Native images opened; shared self-review 90/100 |
| OWNER VISUAL APPROVAL | PENDING |
| REAL DEV GUI / REAL TEST DB | NOT VERIFIED |
| GEMINI REAL RUNTIME | NOT RUN |

This directory contains 3 BEFORE and 27 AFTER PNGs, with full Student shell/sidebar at Stage 1024×720,1280×800,1920×1080. [Image index/review](VISUAL_REVIEW.md) · [REST mapping](REST_MAPPING_AND_PLAN.md).

The final independent reviewer could not issue its verdict because of the usage limit. Its prior findings were addressed; the final visual assessment is a disclosed self-review. No owner approval is inferred. Impeccable native polish/audit/adapt/harden and verification-before-completion were used for handoff; no repeated brainstorming, doctor/init, hooks, web detector or new plugin.

## Limits

Messages remain bounded to the 100 most recent entries; no complete-history claim, rename/delete/pin, ratings or regeneration was added. Rendering is literal native text, not a Markdown syntax-highlighting engine. Physical OS drag/drop/input, screen readers and alternate DPI configurations were not comprehensively automated. The harness asserts actual requested Stage dimensions before writing screenshots; those constraints apply to the test window only.

Gemini availability is learned through the existing sanitized response; no API key is inspected. The UI explicitly describes server/Gemini use rather than promising content never leaves the device. Asynchronous Shell exam-state discovery still depends on the server-side guard for authoritative enforcement. There is no assigned-exam AI extension, direct PostgreSQL access, offline chat storage or cross-account static cache. Backend/API/schema/migrations/authentication/HMAC/scoring/release were not modified. Historical CRLF checksum failures remain separate and unchanged. No commit/push/reset/stash or next-task work; stop for owner inspection.
