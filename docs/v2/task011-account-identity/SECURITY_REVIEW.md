# Security self-review

No delegated reviewers were used during recovery. Review is a source review plus focused unit/fixture tests, not a penetration test.

- V2-specific storage and routes avoid legacy V6 column access. Old V2 registration bypass is removed by profile selection.
- Canonical namespaces are disjoint. User lookup selects exactly one indexed column; unique indexes protect concurrent inserts.
- Password encoding stays BCrypt12 in runtime. No secrets in source, logs or screenshots. Maximum72 UTF-8 bytes is enforced.
- Own profile is selected from SessionPrincipal UUID. PATCH whitelist rejects privilege/userId injection, explicit null identities and stale expectedUpdatedAt.
- Identifier changes require server-side current-password verification.422 preserves valid client sessions. Password changes revoke all user sessions in one transaction and use the same advisory serialization lock as exam changes; active IN_PROGRESS exams block them.
- Login also takes that lock, avoiding an old-password login racing password revocation. Invalid/unknown identifiers retain dummy-hash verification and generic errors. New auth/re-auth routes are rate limited.
- Common replaces only the confirmed user in the same session; join-code cache survives. Role mismatch revokes the returned token using its correct route. Stale-account and older-version profile responses cannot update current memory.
- Desktop closes secret dialogs and clears password inputs on teardown. Drafts do not change session state. Active exam/dirty-answer guards remain before profile navigation.

Open acceptance: real PostgreSQL concurrent writes/revocation/start-exam races, complete REST authorization matrix, physical keyboard/screen-reader verification and GUI-to-backend integration. No OTP/contact verification, recovery, token persistence or Gemini activation.

Automatic approval rejected an early recovery-verification relaxation. It was not executed. Product recovery checks stayed unchanged; historical tests now construct the exact signed V5 LF fixture and additionally assert V6 rejection. A separate strict TEST-only V6 upgrade path was added.
