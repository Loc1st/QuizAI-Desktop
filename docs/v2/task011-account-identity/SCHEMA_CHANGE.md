# Schema V6 contract

`V6__v2_user_profile_login_identifiers.sql` is additive. It adds nullable text username_normalized/phone_normalized and timestamptz updated_at; existing rows receive created_at. New rows default to clock_timestamp().

Username canonical form: ASCII lowercase `[a-z][a-z0-9_.]{2,31}`. Phone canonical form: `+84[35789][0-9]{8}`. Partial unique indexes exclude NULL. Email constraint remains unchanged. Java accepts national 0-prefixed mobile numbers and canonical +84; only single ASCII space, dot or hyphen separators between digit groups are supported. Unsupported characters are rejected rather than silently deleted.

No applied V1–V5 or legacy V1–V8 SQL was edited. Startup requires six successful migrations, Flyway validation, 24 tables and all existing integrity objects plus the two new CHECKs. Release manifest contains V6; archived V5 manifest retains historical bytes. Historical V5 recovery explicitly rejects the current V6 release.

Catalog/transactional TEST scripts remain strict. Added rollback-only v2_account_acceptance.sql verifies legacy NULL compatibility, canonical constraints and all identifier uniqueness constraints. PostgreSQL execution is BLOCKED by missing process credentials; SQL compilation/source checks do not establish live acceptance.
