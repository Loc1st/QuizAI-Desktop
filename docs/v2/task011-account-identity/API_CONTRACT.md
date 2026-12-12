# Account REST contract

All responses use no-store. Registration does not authenticate. Contact details are returned only in own account/auth responses.

| Route | Request | Response |
|---|---|---|
| POST /api/v2/auth/register | displayName, username, email, phone, password, role | 201 User |
| POST /api/v2/auth/login | identifier, password, deviceSessionId | token, expiresAt, user |
| GET /api/v2/auth/session | bearer | expiresAt, user |
| POST /api/v2/auth/logout | bearer | 204 |
| GET /api/v2/account/profile | bearer | User |
| PATCH /api/v2/account/profile | changed fields only + expectedUpdatedAt; currentPassword when identifiers change | committed User |
| POST /api/v2/account/password | currentPassword,newPassword | 204; all sessions revoked |

User = id,email,role,displayName,username,phone,createdAt,updatedAt. No password/token hashes or storage keys. No target userId parameter. PATCH rejects extra fields and explicit null identities; omitted fields retain stored values. Legacy incomplete users can change only displayName without completing identifiers.

Errors: 400 validation; 401 unauthenticated/generic login failure; 403 role authorization; 409 duplicate/stale profile or active exam password restriction; 422 incorrect current password; 429 rate limit. Existing JSON envelope is {message}.

Common keeps explicit legacy methods for legacy callers and adds loginV2/complete register/profile/updateProfile/changePassword. Updated user is applied after ACK only in the same Session object, retaining join-code cache. Old-account callbacks cannot replace a new session; older updatedAt cannot overwrite a newer profile. Unknown writes are not retried automatically.
