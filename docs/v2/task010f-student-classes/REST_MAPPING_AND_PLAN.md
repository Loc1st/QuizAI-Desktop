# TASK-010F — Lớp học — REST mapping

2026-12-03. Operate mode, existing V1 design system. No backend/contract changes. User task pins the architecture and scope; execution plan/checkpoints: [progress](../task010efg-progress.md).

| UI | REST / field | Meaning |
|---|---|---|
| Class library | GET /api/classes/joined | Only current student memberships; id/name/status/membershipId/joinedAt |
| KPI current / active | list count; status ACTIVE | No invented member count or teacher name |
| Related assignments | GET /api/v2/student/assignments; classId | Count only loaded assignments matching current class IDs; optional read failure is explicit |
| Join | POST /api/classes/join; code | Trim only; local format matches JoinCodeCodec: 32 hex characters, case-insensitive. Server remains authoritative |
| Leave | POST /api/classes/{classId}/leave | Explicit secondary confirmation; existing history/active attempts retained by server policy |
| Unknown writes | GET /api/classes/joined | No automatic repeat POST; display current membership and require user review before another write |
| Class detail CTA | StudentRoute(EXAMS,assignmentId,classId,null) | Read-only navigation to exact assignment; never starts an attempt |

Two reads on refresh; no per-class members or teacher-only request. Reconciliation has its own epoch to ignore stale membership responses. Join code is not logged or cached. Dialog ownership/teardown closes modals on expiry/logout. Class detail closes before a deferred leave confirmation, avoiding Windows nested-modal blockage.
