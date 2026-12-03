# TASK-010G — Kết quả / Thống kê — REST mapping

2026-12-03. Operate mode, existing V1 design system. No backend/contract changes. User task pins the architecture and scope; execution plan/checkpoints: [progress](../task010efg-progress.md).

| UI | REST / field | Meaning |
|---|---|---|
| Official results | GET /api/v2/student/assignments | Student-only recipient data, no teacher reports API |
| Released score | scoreAvailable AND valid bestScore in [0,1] | Multiply by 10 once for display; null remains unknown, zero stays zero |
| Mean/highest | One released bestScore per assignment ID | No averaging all attempts or hidden scores |
| Histogram | Released bestScore bins [0,.5),[.5,.7),[.7,.9),[.9,1] | Distinct bins, one assignment once; no pass/fail threshold claim |
| Availability donut | Valid published / remaining assignments | Not submission or pending-grading rate |
| Class filter | ClassView.id and StudentAssignment.classId | Typed UUID filter; same-name classes stay separate; historical fallback retained |
| Attempt detail | GET /student/assignments/{id}/attempts on demand | attemptNo/status/startedAt/deadlineAt/submittedAt, independently released scores |
| Attempt review | GET /student/attempts/{id} on explicit action | All snapshot options, own selection; correct key shown only when answerAvailable |
| Private study | GET /api/v2/practice; GET /api/v2/practice/quizzes | At most 50 history / 100 private quiz metadata entries |
| Weighted practice | COMPLETED with valid correctCount/totalQuestions | SUM(correctCount)/SUM(totalQuestions), no mean of percentages |
| Study day chart | finishedAt in system timezone, 7/30 days | Only loaded history coverage; zero bar does not prove no activity outside truncated history |
| Per-quiz efficiency | quizId group of loaded valid completed practice | Up to 10 groups, explicitly labelled; no subject/mastery inference |
| Practice result CTA | StudentRoute(PRACTICE,null,null,practiceSessionId) | Existing player/review reads exact session after catalog/history initialization; no POST start |

Official tab costs assignment + class reads. Private-study tab costs quiz metadata + history reads. No all-assignment attempt-history fanout. Epoch and active lifecycle checks discard old tab/refresh responses. Official results never offer AI. Shell active-exam guard remains in force across both results tabs and class navigation.
