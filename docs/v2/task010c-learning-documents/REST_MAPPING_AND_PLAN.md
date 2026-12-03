# TASK-010C — Document Studio: REST mapping and implementation plan

Implementation started 2026-12-02; final verification/handoff 2026-12-03. Operate surface, inheriting Question Bank V1 and Student components. The existing local source, not remote repository state, is authoritative.

## Verified contract

Read-only verification used StudyApiClient/StudyModels and server DocumentController, DocumentService, DocumentExtractor, PrivateDocumentStore, GenerationService, AiController, GeminiClient and AssignedExamAiGuard. No server, common client, REST or schema change was made.

| UI | Existing REST / field | Rule |
|---|---|---|
| Library | GET /api/v2/documents | Owner-scoped, maximum 100 entries; id,inputType,fileName,mimeType,sizeBytes,extractionStatus,createdAt |
| Three KPIs | Returned list size; count READY; count inputType PDF | Loaded-list scope only; no lifetime totals or synthetic progress |
| Search/filter/sort | fileName or neutral pasted-text name; inputType; createdAt; sizeBytes | Local filtering; date sort uses Instant, size uses bytes. No write on selection/filter |
| File rows | inputType and extractionStatus | PDF/DOCX/TXT/PASTED_TEXT; READY translated “Sẵn sàng”; unsupported state is not fabricated processing |
| Upload | POST /api/v2/documents/upload, multipart part file | One file; nonempty, max 5MiB, extension PDF/DOCX/TXT. Backend owns MIME/content, PDF 200-page and extraction/OCR validation |
| Paste | POST /api/v2/documents/paste: title,text | Nonblank title≤200 and text≤100000 Java characters; no silent truncation |
| Import ACK | Document.id from successful response, then GET documents | Refresh and select the returned ID; never infer identity from name |
| AI form | Selected READY Document.id, title≤200,count 1–20,difficulty | Segments map Dễ/EASY, Trung bình/MEDIUM, Khó/HARD; default MEDIUM |
| Generate | POST /api/v2/ai/generate | Only documentId,title,count,difficulty; no student bankId, subject/topic form or teacher approval flow |
| Generate ACK | Generated.quizId,questionVersionIds | Display actual returned length; exact quiz route into private library; no automatic practice-start POST |
| PDF tutor CTA | StudyRoute(TUTOR,documentId,null) | READY PDF only; select source without creating a conversation or calling Gemini |
| Unknown write | GET documents or practice/quizzes | Read/reconciliation and explicit acknowledgement before another POST; names do not establish request identity |

## Execution plan and result

The implemented sequence is metadata library and compact factual KPI → explicit upload/paste modal → READY-source generator → ACK/unknown result → exact route to library or PDF tutor. Input forms moved out of the main document library. At wide widths library/generator use 60/40; below 900px body width they stack. The narrow header action reaches the generator; feedback scrolls into view after explicit generation.

One document GET per load/refresh. Import uses one POST plus one refresh GET. Generation is one explicit POST with a single-flight guard; it locks source changes while pending. Unknown results never cause automatic POST retry. Reconciliation reads the bounded private quiz list and keeps identity unresolved until actual ACK/manual inspection. A new request requires explicit confirmation and can create another resource.

The transport exposes neither job progress nor a student availability endpoint. UI shows indeterminate pending and a truthful unavailable/error state after rejection, not percentages or guaranteed provider readiness. Student requests use Gemini through the server; the UI does not claim document text stays entirely on the device.

## Boundary

No rename/delete/download/content-preview endpoint, OCR, background generation job, idempotency-key contract or full pagination is available here. Backend remains authoritative for ownership, document validation and the assigned-exam AI guard. Bounded reconciliation cannot prove that an unknown write never committed, particularly across clients. Modal exit preserves the workspace guard; logout clears session-local state rather than persisting private drafts.

[Implementation/test evidence](IMPLEMENTATION_RESULTS.md) · [native images and visual review](VISUAL_REVIEW.md).
