# TASK-011 — Account identity change record

Authority: explicit owner TASK-011 request and confirmed purple native design direction. Historical signed baselines are preserved.

Before: users(id,email_normalized,password_hash,display_name,role,status,created_at), email-only authentication.
After: additive nullable username_normalized/phone_normalized and non-null updated_at. Still 24 business tables. V6 only; no user_profiles table, UUID/FK/role/status/hash rewrite.

Existing accounts retain email login and optional profile completion. New V2 registrations require name, username, email, phone and password. Teacher registration keeps immediate TEACHER policy; no ADMIN role or verification claims.

Contract: versioned /api/v2/auth and authenticated /api/v2/account routes. Legacy /api/auth controller remains legacy-profile-only, preventing V2 registration bypass.

Security: server validation, normalized unique indexes, BCrypt byte limit, deterministic lookup, dummy hash, reauthentication for identifiers, optimistic updated_at, transactional password/session revocation and active exam protection. No OTP/recovery/social login/persistence.

Acceptance: offline builds/tests, native screenshots and regression evidence; PostgreSQL fresh/upgrade, concurrency and real GUI-to-backend acceptance remain required. DEV requires TEST PASS plus a new explicit owner confirmation. No commit/push authorized.
