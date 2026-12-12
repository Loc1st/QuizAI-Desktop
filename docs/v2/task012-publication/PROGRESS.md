# TASK-012 — V6 publication simplification

2026-12-12: owner revoked V7 source approval. Database remains V6. No database commands or migrations were run in this task.

- Recovery: inspected working tree. Removed only the three new, unintegrated V7 PublicationController/Service/Rules Java files. No V2 V7 migration, readiness, schema or release configuration changes had been made. Legacy migration/V7 is an existing unrelated legacy migration and is preserved.
- Preserved TASK-011 work: source hash snapshot at build/task012/preexisting-source-hashes.json. V1–V6, frozen release and deployment code are unchanged by TASK-012.
- Completed: shared native V6 popup in cards, results and drafts; calendar/spinners, real close shortcut, immediate confirmation/server clock, ACK/pending/409/401/ambiguous-write lifecycle; independent backend states. Server safety clamp covers legacy answers, direct review, attempts and lists. No new policy fields, schema changes or engine.
- Verification: Common38/38, Admin14/14, Client22/22; V6 schema67/67, DEV deployment26/26; backend assemble PASS. Full final backend187/190 with only3 historical legacy CRLF failures. Native popup3 sizes, authoring/results HTTP, Student/Teacher smoke/business/account fixtures PASS. Logs01–06 in build/task012; report details in IMPLEMENTATION_RESULTS.md; actual PNGs in after/ opened/refined.
- Preservation:151 incoming files byte-identical;6 integration files changed deliberately;6 loading fixture PNGs re-rendered by old account runner (spinner phase). Full hashes/exceptions in PRESERVATION_AUDIT.md and build/task012/preservation-audit.json. No hidden source loss.
- Live PostgreSQL acceptance NOT_RUN: no database/HMAC configuration in current process. Owner reports DEV V6 deployed. No migration or DB connection made by this task; no evidence of V7 application in source/actions. Accepted TEST hashes still match.

Next: owner runs existing V6 backend and both desktops using RUNTIME_ACCEPTANCE.md; inspect publication popup and server authorization on approved data. No migration, commit or push. Stop at this checkpoint.
