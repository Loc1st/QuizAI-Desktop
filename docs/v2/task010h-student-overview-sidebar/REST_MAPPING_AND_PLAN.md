# TASK-010H — REST mapping and execution plan

2026-12-03. Native JavaFX, Operate mode, QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1. The approved task pins the scope and direction; staged plan/checkpoints: [PROGRESS](PROGRESS.md). No backend or REST extension.

## Five independent metadata sources

| Surface / KPI | Existing request and field | Definition / limit |
|---|---|---|
| Classes KPI / assignment class label | GET /api/classes/joined; ClassView.id/name | Count current memberships returned, including archived classes still joined; no fabricated teacher/member information |
| Startable KPI / exam attention | GET /api/v2/student/assignments; id,canStart,activeAttemptId,opensAt,closesAt,classId,title | canStart is authoritative. Up to5 distinct assignments: active first, permitted by close time, then upcoming by open time. Local time only classifies display; never grants start |
| Private quiz KPI / continuation title | GET /api/v2/practice/quizzes; id,title,questionCount,status | At most100 loaded quiz metadata records. QuestionCount is never used as a practice snapshot denominator |
| Practice effectiveness / activity / continuation | GET /api/v2/practice; id,quizId,status,startedAt,finishedAt,correctCount,totalQuestions | At most50 recent sessions. Weighted ratio uses valid completed aggregates only. Up to3 exact IN_PROGRESS session IDs, no detail fanout |
| Documents | GET /api/v2/documents; id,inputType,fileName,extractionStatus,createdAt | Up to3 newest by actual createdAt within at most100 loaded metadata records; no document text request |
| Official score summary | Same StudentAssignment response: scoreAvailable,bestScore | One released valid bestScore per assignment; null excluded,0 preserved. Display multiplies normalized score by10 once; no answer data |

Private chart uses finishedAt and the same system timezone as other Student screens. It shows7 loaded-history days; no claim of complete coverage, streak, time spent or growth. Correct/remainder donut never labels all remainder as wrong. Official results and private percentages remain separate.

## Request budget and lifecycle

Initial Overview and explicit full refresh: exactly **5 GETs**, one per source. A panel retry reads only its source. No conversation/messages API, AI provider, question-detail, teacher endpoint or all-assignment attempt fanout. Resize/collapse/focus/KPI layout perform **zero REST requests**. Each slot has a serial and active lifecycle check before applying response or auth expiry. A failed slot is unknown, never a manufactured0. Partial failures preserve healthy regions. All-five-confirmed-empty collapses the data panels into onboarding; no empty chart is fabricated.

No account data is held in global static fields or persisted to local storage. On close/logout, slot data and region children clear and late callbacks are ignored. Shell retains known-active assignment guard across Overview/Classes/Results and failed reads; only a successful authoritative assignment list updates it. Server AI authorization remains definitive; native fixtures do not establish real server authorization.

## Typed, read-only navigation

| Intent | Context / existing workflow |
|---|---|
| Resume official exam | StudentRoute(EXAMS,assignmentId,classId,null,activeAttemptId,OFFICIAL) → assignment read and GET exact attempt; never POST start |
| Begin an exam | Same assignment route without attempt ID → existing TASK-010E detail/confirmation; only explicit confirmation sends POST with existing request-ID guards |
| Resume practice | Existing practiceSessionId route → catalog/history load, GET exact practice session; no POST start |
| Open document | StudyRoute(DOCUMENTS,documentId,null) → existing library, select matching ID after catalog ACK; no generation/upload/conversation |
| Self-study statistics | StudentRoute RESULTS/SELF_STUDY → existing private analytics tab directly, avoiding an initial official-results fetch |
| AI / study shortcuts | Same Shell.navigate overloads as Sidebar; known-active assigned attempt blocks TUTOR/PRACTICE/QUIZZES/DOCUMENTS. Overview AI button also waits for assignment data |
| Sidebar collapse | Existing Sidebar node changes248↔72px; no workspace/controller replacement, no answer revision or timer initialization |

Screen enum identities and all8 destinations are retained. Sidebar selection commits after navigation success; pending/dirty/cancelled or AI-denied navigation restores the visible destination. Footer derives avatar/email from currentUser, has one actual logout action, and clears on auth/logout.
