# TASK-010E — Bài kiểm tra được giao — REST mapping

2026-12-03. Operate mode, existing V1 design system. No backend/contract changes. User task pins the architecture and scope; execution plan/checkpoints: [progress](../task010efg-progress.md).

| UI | REST / field | Meaning |
|---|---|---|
| Assignment catalog | GET /api/v2/student/assignments | Current recipient and historical membership assignments; no membership-based client exclusion |
| Classes/filter | GET /api/classes/joined; ClassView.id/name | Filter by UUID; missing membership uses neutral class reference, not a guessed teacher name |
| KPI total | StudentAssignment.id | Number of returned assignments |
| Can start / active | canStart / activeAttemptId | Server eligibility; active ID always resumes with GET |
| Closed-window KPI | closesAt compared with local display time | Display estimate of closed opening window, never permission or completion |
| Detail | opensAt/closesAt/durationMinutes/maxAttempts/attemptsUsed | No question-count or exam preview before start |
| Start | POST /student/assignments/{id}/attempts; startRequestId | Explicit confirmation, stable ID on unknown outcomes, definitive rejection releases navigation lock |
| Resume | GET /student/attempts/{attemptId} | Immutable snapshot and serverTime/deadlineAt |
| Answer | PUT /student/attempts/{attemptId}/answers/{questionId} | Real selectedOptionKey or null, answerRevision; ACK checked by API and controller identity |
| Submit | POST /student/attempts/{attemptId}/submit; submitRequestId | Confirmation and dirty-answer guard; unknown locks changes, GET reconciles, explicit retry keeps ID |
| Terminal | Attempt.status, scoreAvailable, normalizedScore, answerAvailable | SUBMITTED/TIMED_OUT are separate; hidden score never becomes zero; answer release independent |

Browse uses two bounded catalog requests. No attempt-detail fanout. Question navigation/resizing does not PUT or increment revision. Timer uses the existing server anchor plus monotonic elapsed time; timeout locks edits and GETs the actual attempt, with explicit retry after errors. No local answer storage, AI, proctoring or offline queue.
