# TASK009F — REST mapping and execution plan

## Direction contract
Mode: Operate. Teacher checks what needs attention and moves into existing workflows.
THESIS: one compact lavender welcome region followed by truthful teaching signals and useful actions.
OWN-WORLD: Question Bank V1, Segoe UI, restrained native panels, nine approved chart accents.
STORY: prepare → assign → review results; private practice remains aggregate only.
FIRST VIEWPORT: hero with left greeting/three actions and right checklist illustration; four colored KPI; below, assignment-status/difficulty charts and action queue. Lower rows: deadline-ordered assignments, selected-result spotlight, selected-class practice and shortcuts.
FORM: seed: none (pinned). Owner supplied two approved references, especially the welcome hero in image2 and the compact composition of image1.
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.

## REST mapping
| Region | Source | Definition |
|---|---|---|
| Classes KPI | GET /api/classes | distinct ACTIVE classes managed, not member/student count |
| Quizzes KPI | GET /api/v2/teacher/quizzes | distinct quiz IDs returned; no historical delta |
| Open assignment KPI/status chart | GET /api/v2/teacher/assignments | DRAFT separate; PUBLISHED with opensAt≤server reference<closesAt open, before open upcoming, at/after close ended |
| Time reference | existing successful authenticated response HTTP Date | session-local, monotonic elapsed time, max5min age, reject slow/invalid dates; unavailable means unknown, never local-clock fallback; presentation only |
| Pending question KPI | GET /api/v2/teacher/questions | distinct questionId, latest versionNo only; DRAFT latest versions, not all historical versions |
| Difficulty chart | same latest-question response | EASY/MEDIUM/HARD/unknown, one latest version per question |
| Action queue | latest questions + assignments | pending, missing subject/topic, DRAFT assignments only; no invented urgency or publication eligibility |
| Assignment rows | assignments/classes | PUBLISHED sorted by closesAt, next5 upcoming/open, fall back5 latest deadlines; never created/updated labels |
| Results spotlight | GET /api/v2/teacher/assignments/{id}/results | only explicit selected assignment; TeacherAnalyticsModel bestScore/null/0/×10, no fanout |
| Practice summary | GET /api/classes/{id}/study-summary | only explicit selected class; weighted correct/questions, current members across qualifying episodes (009E semantics) |
| Navigation | existing Screen routes | hero/KPI/tasks/shortcuts; results/summary preserve selected ID via small navigation handoff |

No createdAt/updatedAt for quizzes/assignments/questions and no daily activity coverage: omit7-day trends/growth, type distribution and activity timeline. No fake draft quiz, publication backlog, completion rate, online students or preparation percent.

## Implementation plan (inline execution authorized by TASK009F)
1. Capture legacy overview BEFORE with actual shell at3 sizes; introduce native fixture harness without product changes.
2. RED→GREEN pure model tests for exclusive time boundaries, distinct latest question counts, no clock and deadline ordering; transport Date estimate test and session cleanup.
3. Dedicated TeacherOverviewWorkspace + DashboardComponents + scoped overview.css; TeacherWorkspace dispatch and lifecycle, minimal typed analytics navigation context.
4. Native behavior for independent reads/retry, selection stale response, KPI/quick navigation, logout, empty/loading/error and request budget. No write on dashboard.
5. Render/review/refine native3 sizes, whole requested regression + overview task; focused code review then evidence/docs.

Request budget: four fixed independent GETs on load/refresh (classes, quizzes, assignments, latest questions), plus at most one results GET and one study-summary GET for selected scopes. No automatic scope selection, no topics/history/per-class/per-assignment loops. Refresh blocks duplicate catalog requests and invalidates stale sections. Read errors isolate only the affected data. No cache shared across sessions.

Skills: Impeccable4.12.1 command table verified; critique/shape/layout/colorize/typeset/bolder/distill/clarify/delight/harden/optimize/adapt/polish/audit applied as one native workflow. Superpowers planning/TDD/debugging/verification used within owner-authorized inline implementation, no extra approval or commit flows. Installed connector metadata inspected; no external plugin installation needed.
