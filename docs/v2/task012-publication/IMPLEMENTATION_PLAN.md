# TASK-012 — V6-only execution

1. Audit all entry points; preserve TASK-011 tree. Remove only the unintegrated V7 experiment after revocation.
2. Harden answer visibility across list, attempt/history/submit and review. Preserve old schedules; validate new schedules; require safe close for every V6 mode.
3. Share one native timestamp editor between cards, drafts and results. Calendar/spinners, immediate confirmation, server ACK, cancel/error preservation and ambiguous-write GET reconciliation.
4. Show independent backend states. New wizard defaults are real close timestamps, not persisted policies. No migration.
5. Server/common/desktop regression, V6 schema/operator guards, native popup/HTTP fixtures and account checks; render/open screenshots at three required sizes. Report live PostgreSQL limits separately.

No V7, subagents, hooks, doctor/init, Gemini, database fixture writes, commits or pushes.
