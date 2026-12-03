# TASK-010G — Kết quả / Thống kê — native visual review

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

Self-review: 90/100. Two separate analytical sources, clear published-score summary, four-color integer-axis histogram and availability donut. The official table preserves both publication labels and its “Xem” action at 1024. Private history has weighted correctness, loaded-day coverage and equivalent table data; no mastery or growth claim is made.

Material fixes: UUID rather than name-only filters; integer axes for both official and private count charts; contrast-safe bar count labels (white on purple, dark text on other colors); useful initial height for async attempt history; table capture scrolling after each resize; minimum action/publication column widths and separate labels. Synthetic history was corrected to agree with the chosen assignment's best score and timestamps.

Remaining limits: long table titles may ellipsize at 1024; “Xem” opens full detail. No unsupported earned-date trend, lifetime/private metrics, export or AI explanation for assigned exams. The per-quiz activity section explicitly shows at most ten loaded groups. Native table columns and toolbars support sorting; numeric score sorting uses the toolbar so null scores remain last.

Independent finish reviewer: **ship**, **90/100** at the reviewed E/F/G source/capture scope (V1 19/20, hierarchy 18/20, responsive 18/20, state clarity 19/20, native readability/accessibility 16/20). No unresolved material finding in the reviewed captures/paths. This is not exhaustive accessibility certification, live runtime acceptance or owner approval. Reviewer did not evaluate the final cleanup-only discard-dialog registry edit; its subsequent regression is reported separately.

## Native image index

3 BEFORE / 19 AFTER PNGs. Captures were opened directly, including main pages at all three sizes, player, dialogs, states and corrected narrow table.

| Evidence | Link |
|---|---|
| BEFORE results-1024x720 | [PNG](before/results-1024x720.png) |
| BEFORE results-1280x800 | [PNG](before/results-1280x800.png) |
| BEFORE results-1920x1080 | [PNG](before/results-1920x1080.png) |
| AFTER attempt-history | [PNG](after/attempt-history.png) |
| AFTER empty-1024x720 | [PNG](after/empty-1024x720.png) |
| AFTER empty-1280x800 | [PNG](after/empty-1280x800.png) |
| AFTER empty-1920x1080 | [PNG](after/empty-1920x1080.png) |
| AFTER error-1024x720 | [PNG](after/error-1024x720.png) |
| AFTER error-1280x800 | [PNG](after/error-1280x800.png) |
| AFTER error-1920x1080 | [PNG](after/error-1920x1080.png) |
| AFTER loading-1024x720 | [PNG](after/loading-1024x720.png) |
| AFTER loading-1280x800 | [PNG](after/loading-1280x800.png) |
| AFTER loading-1920x1080 | [PNG](after/loading-1920x1080.png) |
| AFTER results-1024x720 | [PNG](after/results-1024x720.png) |
| AFTER results-1280x800 | [PNG](after/results-1280x800.png) |
| AFTER results-1920x1080 | [PNG](after/results-1920x1080.png) |
| AFTER results-table-1024x720 | [PNG](after/results-table-1024x720.png) |
| AFTER results-table-1280x800 | [PNG](after/results-table-1280x800.png) |
| AFTER results-table-1920x1080 | [PNG](after/results-table-1920x1080.png) |
| AFTER self-study-1024x720 | [PNG](after/self-study-1024x720.png) |
| AFTER self-study-1280x800 | [PNG](after/self-study-1280x800.png) |
| AFTER self-study-1920x1080 | [PNG](after/self-study-1920x1080.png) |
