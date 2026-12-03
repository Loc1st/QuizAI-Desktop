# TASK-010D — AI Tutor: REST mapping and implementation plan

Implementation started 2026-12-02; final verification/handoff 2026-12-03. Native JavaFX chat workspace under Question Bank V1, with Student components and scoped CSS. Existing API client reused; no backend or contract extension.

| UI | Existing REST / field | Rule |
|---|---|---|
| Source catalog | GET /api/v2/documents | Only inputType PDF with extractionStatus READY can be selected for a new PDF tutor context |
| Conversation history | GET /api/v2/ai/conversations | Maximum100 owner-scoped entries: id,type,documentId,practiceSessionId,createdAt |
| History title/search | PDF filename; loaded practice startedAt; neutral ID fallback | No AI-generated title or inferred last-message date; missing document in bounded catalog does not discard conversation ID |
| New PDF conversation | POST /api/v2/ai/conversations | Explicit confirmation; type PDF_TUTOR, exact documentId, practiceSessionId null; single flight; no POST on source selection or existing-history open |
| Conversation open/refresh | GET /api/v2/ai/conversations/{id}/messages | Maximum100 most recent messages, returned chronologically; no claim of complete lifetime history |
| Message display/copy | Message.role,content,createdAt,practiceQuestionId | USER right, ASSISTANT left; native literal text preserves paragraphs/bullets/code. Clipboard copies actual content; no executed HTML/JS/URL or fabricated citation |
| PDF send | POST /api/v2/ai/conversations/{id}/messages | Explicit message≤4000; practiceQuestionId null |
| Practice context | GET /api/v2/practice/{practiceSessionId} | Exact owned COMPLETED session; choose an actual PracticeQuestion.id before sending |
| Practice send | Same messages endpoint | Exact conversation ID and selected practiceQuestionId; no assigned-exam explanation context |
| ACK | Successful send response, then GET messages | No synthetic assistant bubble or token streaming; server history supplies the visible messages |
| Unknown send | Explicit GET messages | Preserve draft; block another send until successful reconciliation. No automatic POST retry |
| Unknown conversation create | GET conversation list and explicit acknowledgement | Do not identify the prior request solely from matching PDF/name |

## Execution and request budget

Implemented source/history panel → chat header → independently scrolling messages → fixed composer. Wide source panel is 280px; below 1000px workspace width it collapses behind a source/history toggle and scrollable chooser. Suggested prompts only fill the composer. Enter sends and Shift+Enter inserts a newline; no send occurs from opening a page, selecting a PDF or choosing a suggestion.

Initial catalog uses two GETs. Messages are fetched only for the selected conversation, not for every history entry. Opening a practice conversation additionally reads its exact session context. Draft, message cache, pending/uncertain flags and read epochs are keyed by conversation ID in the workspace instance. A late response cannot append into another conversation. Only one send can be pending across the workspace; editing a draft while waiting does not let ACK erase newer text.

## Policy and limitations

TutorService.message and GenerationService use AssignedExamAiGuard before the provider call. PDF conversation creation is a metadata operation and does not itself invoke that guard/provider; the existing Shell known-active-attempt gate blocks the study destinations. Server authorization remains authoritative while asynchronous exam-state discovery is outstanding. UI does not interpret every 409 as proof of an active exam: it describes context/policy rejection and invites a state reread.

StudyApiClient intentionally exposes sanitized status messages, so the UI cannot distinguish every 503 configuration/provider/network cause or every 409 conflict without a separate contract change. No key is read or sent to JavaFX. Raw documents, prompts and chat contents are not logged. Chat/ownership/release/scoring semantics were not changed.

No streaming transport, rename/delete/pin/feedback/regenerate endpoint, Markdown execution or external URL fetch is introduced. Text is native and literal, not a browser renderer. No private data is persisted locally. Existing practice-result explanation remains intact and uses its existing practice-specific implementation.

[Implementation/test evidence](IMPLEMENTATION_RESULTS.md) · [native images and visual review](VISUAL_REVIEW.md).
