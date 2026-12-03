# TASK-010E — Bài kiểm tra được giao — native visual review

V1 colors and Student components preserved. Code-led JavaFX desktop; no new approved Student comp supplied. BEFORE is the actual old UI, not the quality target. No web detector. OWNER VISUAL APPROVAL: PENDING.

## Evidence

Screenshots are native Scene snapshots including Student shell/sidebar. Isolated HTTP fixture identity is student@fixture.invalid. OS frame/title is excluded. Stage bounds are asserted before each capture.

| Stage | Scene | Workspace after sidebar/topbar |
|---|---|---|
|1024×720|1008×681|770×601|
|1280×800|1264×761|1026×681|
|1920×1080|1904×1041|1666×961|

Workspace content padding is 24px. Dialogs are captured separately. Production windows remain resizable; fixed min/max constraints are fixture-only.

## Review outcome

Self-review: 90/100. Strong question-first hierarchy, fixed timer/progress/footer, selected option cards and explicit save/uncertain feedback. The 1024 hero/KPI pass brings the first assignment action above the fold. Large data remains scrollable; the navigator and snapshot support arbitrary option counts. Short snapshots intentionally leave a calm reading field rather than adding unrelated information.

Material fixes: start/submit definitive rejection versus unknown-write lock; retained-ID recovery when eligibility changes; answer state retained across next/previous; metadata callback guarded after initial read failure; owned discard dialog closes on session expiry. The last cleanup registry change is covered by the final regression, but was outside the independent reviewer's already-completed visual verdict.

Remaining limits: local assignment-window labels/KPI are display estimates because StudentAssignment has no serverTime; only canStart grants eligibility. No pre-exam count or preview without an authorized snapshot. Physical screen-reader/high-DPI combinations and live server authorization are not certified by these fixture tests.

Independent finish reviewer: **ship**, **90/100** at the reviewed E/F/G source/capture scope (V1 19/20, hierarchy 18/20, responsive 18/20, state clarity 19/20, native readability/accessibility 16/20). No unresolved material finding in the reviewed captures/paths. This is not exhaustive accessibility certification, live runtime acceptance or owner approval. Reviewer did not evaluate the final cleanup-only discard-dialog registry edit; its subsequent regression is reported separately.

## Native image index

3 BEFORE / 28 AFTER PNGs. Captures were opened directly, including main pages at all three sizes, player, dialogs, states and corrected narrow table.

| Evidence | Link |
|---|---|
| BEFORE exams-1024x720 | [PNG](before/exams-1024x720.png) |
| BEFORE exams-1280x800 | [PNG](before/exams-1280x800.png) |
| BEFORE exams-1920x1080 | [PNG](before/exams-1920x1080.png) |
| AFTER answer-error-1024x720 | [PNG](after/answer-error-1024x720.png) |
| AFTER answer-error-1280x800 | [PNG](after/answer-error-1280x800.png) |
| AFTER answer-error-1920x1080 | [PNG](after/answer-error-1920x1080.png) |
| AFTER answer-pending-1024x720 | [PNG](after/answer-pending-1024x720.png) |
| AFTER answer-pending-1280x800 | [PNG](after/answer-pending-1280x800.png) |
| AFTER answer-pending-1920x1080 | [PNG](after/answer-pending-1920x1080.png) |
| AFTER empty-1024x720 | [PNG](after/empty-1024x720.png) |
| AFTER empty-1280x800 | [PNG](after/empty-1280x800.png) |
| AFTER empty-1920x1080 | [PNG](after/empty-1920x1080.png) |
| AFTER error-1024x720 | [PNG](after/error-1024x720.png) |
| AFTER error-1280x800 | [PNG](after/error-1280x800.png) |
| AFTER error-1920x1080 | [PNG](after/error-1920x1080.png) |
| AFTER exams-1024x720 | [PNG](after/exams-1024x720.png) |
| AFTER exams-1280x800 | [PNG](after/exams-1280x800.png) |
| AFTER exams-1920x1080 | [PNG](after/exams-1920x1080.png) |
| AFTER loading-1024x720 | [PNG](after/loading-1024x720.png) |
| AFTER loading-1280x800 | [PNG](after/loading-1280x800.png) |
| AFTER loading-1920x1080 | [PNG](after/loading-1920x1080.png) |
| AFTER near-deadline-1024x720 | [PNG](after/near-deadline-1024x720.png) |
| AFTER near-deadline-1280x800 | [PNG](after/near-deadline-1280x800.png) |
| AFTER near-deadline-1920x1080 | [PNG](after/near-deadline-1920x1080.png) |
| AFTER player-1024x720 | [PNG](after/player-1024x720.png) |
| AFTER player-1280x800 | [PNG](after/player-1280x800.png) |
| AFTER player-1920x1080 | [PNG](after/player-1920x1080.png) |
| AFTER submit-confirmation | [PNG](after/submit-confirmation.png) |
| AFTER submitted-hidden-1024x720 | [PNG](after/submitted-hidden-1024x720.png) |
| AFTER submitted-hidden-1280x800 | [PNG](after/submitted-hidden-1280x800.png) |
| AFTER submitted-hidden-1920x1080 | [PNG](after/submitted-hidden-1920x1080.png) |
