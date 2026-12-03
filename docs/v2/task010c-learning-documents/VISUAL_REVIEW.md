# TASK-010C — Native visual review

2026-12-03. **VISUAL SELF-REVIEW: 90/100. OWNER VISUAL APPROVAL: PENDING.** No Student design comp was supplied for this task; the reference is the requested Document Studio composition and Question Bank V1/Student design system, not pixel fidelity to an invented mockup.

## Evidence and dimensions

3 BEFORE / 28 AFTER PNGs. Main captures are actual JavaFX Scene snapshots with full Student shell/sidebar; upload/paste have separate native dialog images. Fixture identity is `student@fixture.invalid`; AI responses explicitly identify HTTP fixture data. Nothing was seeded into DEV. OS window decorations are outside the Scene snapshot.

| Requested and asserted Stage | Scene in final capture | Workspace after 238px sidebar /80px top bar |
|---|---|---|
|1024×720|1008×681|770×601|
|1280×800|1264×761|1026×681|
|1920×1080|1904×1041|1666×961|

The test harness constrains its window at capture time and checks actual Stage bounds. The production Stage remains resizable. Earlier failed/mismatched DPI captures were superseded. Final capture evidence: `build/task010cd-resume-native.log`; only the three generator images were subsequently corrected in `build/task010cd-resume-generator.log`. That focused run passed37s; the final six-task run passed1m7s and preserved C/D images via `-PstudioCapture=none`, while retaining all resize/behavior assertions.

| State |1024×720|1280×800|1920×1080|
|---|---|---|---|
| BEFORE |[image](before/documents-1024x720.png)|[image](before/documents-1280x800.png)|[image](before/documents-1920x1080.png)|
| Library overview |[image](after/documents-1024x720.png)|[image](after/documents-1280x800.png)|[image](after/documents-1920x1080.png)|
| Selected source / generator |[image](after/documents-generator-1024x720.png)|[image](after/documents-generator-1280x800.png)|[image](after/documents-generator-1920x1080.png)|
| Generate pending |[image](after/documents-generate-pending-1024x720.png)|[image](after/documents-generate-pending-1280x800.png)|[image](after/documents-generate-pending-1920x1080.png)|
| Generate ACK |[image](after/documents-generate-success-1024x720.png)|[image](after/documents-generate-success-1280x800.png)|[image](after/documents-generate-success-1920x1080.png)|
| Generate unknown/error |[image](after/documents-generate-unknown-1024x720.png)|[image](after/documents-generate-unknown-1280x800.png)|[image](after/documents-generate-unknown-1920x1080.png)|
| Empty |[image](after/documents-empty-1024x720.png)|[image](after/documents-empty-1280x800.png)|[image](after/documents-empty-1920x1080.png)|
| Loading |[image](after/documents-loading-1024x720.png)|[image](after/documents-loading-1280x800.png)|[image](after/documents-loading-1920x1080.png)|
| Read error |[image](after/documents-error-1024x720.png)|[image](after/documents-error-1280x800.png)|[image](after/documents-error-1920x1080.png)|

Dialogs: [paste](after/paste-dialog.png), [PDF upload](after/upload-dialog-pdf.png), [DOCX upload](after/upload-dialog-docx.png), [TXT upload](after/upload-dialog-txt.png). Generator/state images intentionally scroll to the relevant fields/feedback; overview images retain the page top. Part of an offscreen section at a scroll boundary is not a hidden or inaccessible control.

## Final review of the existing implementation

The independent review agent stopped at its usage limit before issuing a final verdict. Its prior findings were retained and corrected. This final pass reopened the corrected native images and checked the listed fixes; it is a disclosed self-review, not an independent approval.

| Review area | Finding |
|---|---|
| Persistence | V1 palette/type and Student components preserved; scoped extension only. No Teacher/sidebar redesign or browser surface. |
| Fidelity to brief | Hero/two import actions, three factual KPIs,60/40 desktop library/generator, selected source and segmented difficulty match. Narrow layout stacks and the header reaches the generator. |
| Material fixes | Resolved: squeezed spinner value, overflowing list row width, stale paste validation, modal teardown/unknown-exit guards, unreadable small DOCX accent text, inaccurate Stage labels and narrow state captures. |
| Ceiling / limits | Flat native artwork is simpler than bespoke illustration. Narrow layouts and secondary empty guidance need vertical scrolling; hero import actions remain visible. Physical drag/drop, alternate DPI configurations and screen readers were not comprehensively verified. |
| Keep | The factual source/ACK/unknown-state distinction, readable font sizes, exact ID handoff and V1 restraint. |

File badges retain the pinned colors. DOCX foreground#3974D6 on#E4EEFF is about3.87:1;20px bold lettermarks meet the large-text 3:1 criterion. PDF/TXT lettermarks follow the same size; the full-word “Văn bản” remains 13px with sufficient contrast. Buttons have distinct primary/secondary, hover/armed/focus/disabled states; dialog primary focus is visible. No web detector was used.

## Shared self-review rubric —90/100

| Criterion | Score | Evidence / deduction |
|---|---|---|
| Hierarchy and interaction |16/18|Library vs generator roles and chat vs composer are distinct; narrow document flow needs scrolling |
| Brand and typography |17/18|Pinned V1 colors, Segoe UI, consistent title/body scale; artwork remains simple |
| Composition and adaptation |16/18|60/40 desktop, stacked narrow generator, collapsible Tutor source panel; wide chat has a deliberately open reading field |
| Controls and alignment |14/15|Flat native skins, visible spinner value, consistent fields/CTA and cell sizing |
| AI state clarity |14/15|Explicit request, indeterminate pending, ACK, unknown/reconciliation and refusal; no fake progress/streaming |
| Polish and accessibility |13/16|Textual state, contrast correction, focus and native keyboard behavior; no OS screen-reader or full physical-input audit |
| Total |**90/100**|Self-assessment only; owner decides acceptance |

[Functional results and limits](IMPLEMENTATION_RESULTS.md) · [REST mapping](REST_MAPPING_AND_PLAN.md) · [Tutor visual evidence](../task010d-ai-tutor/VISUAL_REVIEW.md).
