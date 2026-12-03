# TASK-010F — Lớp học — native visual review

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

Self-review: 90/100. V1 illustrated banner and compact true KPI, stable-tint 3/2-column grid, clear membership status and contextual detail/join/leave dialogs. At 1024 the first class action is reachable in the initial viewport. All six fixture classes remain examples only inside the native test server, including two same-name classes for ID-safety inspection.

Material fixes: stale membership reconciliation token, scoped deferred layout after KPI column changes, proper dialog theme root, and the Windows details → leave nested-modal transition. The latter was diagnosed from the JavaFX JVM stack and changed to close detail before deferring the confirmation to the next UI turn. Native cancel, unknown join and unknown leave checks now pass without automatic repeat POST.

Remaining limits: no teacher name/member list/schedule is exposed because the Student contract does not provide/authorize it. Physical keyboard/screen-reader and very large class catalogs have not been independently certified. BEFORE class evidence shows the old empty inline-join layout; AFTER includes six isolated fixture classes.

Independent finish reviewer: **ship**, **90/100** at the reviewed E/F/G source/capture scope (V1 19/20, hierarchy 18/20, responsive 18/20, state clarity 19/20, native readability/accessibility 16/20). No unresolved material finding in the reviewed captures/paths. This is not exhaustive accessibility certification, live runtime acceptance or owner approval. Reviewer did not evaluate the final cleanup-only discard-dialog registry edit; its subsequent regression is reported separately.

## Native image index

3 BEFORE / 15 AFTER PNGs. Captures were opened directly, including main pages at all three sizes, player, dialogs, states and corrected narrow table.

| Evidence | Link |
|---|---|
| BEFORE classes-1024x720 | [PNG](before/classes-1024x720.png) |
| BEFORE classes-1280x800 | [PNG](before/classes-1280x800.png) |
| BEFORE classes-1920x1080 | [PNG](before/classes-1920x1080.png) |
| AFTER class-detail | [PNG](after/class-detail.png) |
| AFTER classes-1024x720 | [PNG](after/classes-1024x720.png) |
| AFTER classes-1280x800 | [PNG](after/classes-1280x800.png) |
| AFTER classes-1920x1080 | [PNG](after/classes-1920x1080.png) |
| AFTER empty-1024x720 | [PNG](after/empty-1024x720.png) |
| AFTER empty-1280x800 | [PNG](after/empty-1280x800.png) |
| AFTER empty-1920x1080 | [PNG](after/empty-1920x1080.png) |
| AFTER error-1024x720 | [PNG](after/error-1024x720.png) |
| AFTER error-1280x800 | [PNG](after/error-1280x800.png) |
| AFTER error-1920x1080 | [PNG](after/error-1920x1080.png) |
| AFTER join-dialog | [PNG](after/join-dialog.png) |
| AFTER leave-confirmation | [PNG](after/leave-confirmation.png) |
| AFTER loading-1024x720 | [PNG](after/loading-1024x720.png) |
| AFTER loading-1280x800 | [PNG](after/loading-1280x800.png) |
| AFTER loading-1920x1080 | [PNG](after/loading-1920x1080.png) |
