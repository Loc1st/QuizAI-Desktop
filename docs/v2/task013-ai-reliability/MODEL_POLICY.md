# Discovery, fallback and operating policy

Official Google documentation reviewed on2026-12-12:

- [Models API](https://ai.google.dev/api/models) and [current models](https://ai.google.dev/gemini-api/docs/models): use models.list, supportedGenerationMethods and actual probes. REST requests use the exact `/v1beta/models` collection path and `/{model}:generateContent` generation path; no key query parameter.
- [Deprecations](https://ai.google.dev/gemini-api/docs/deprecations): the old2.5 Flash ID is deprecated and automatically routes to a replacement at its pricing. It is excluded rather than silently permitting that reroute.2.5 Flash-Lite has restricted access for prior users. No positive model version is hardcoded as the only selection.
- [Structured output](https://ai.google.dev/gemini-api/docs/structured-output) and [generateContent reference](https://ai.google.dev/api/generate-content): send JSON schema when a generic small probe verifies it. Only an explicit unsupported-schema error permits a generic JSON-mode probe/downgrade. Local semantic validation is always required.
- [Rate limits](https://ai.google.dev/gemini-api/docs/rate-limits): limits are project-scoped, with model-specific dimensions. Conservatively treat every429 as a shared project pause, never model rotation to evade quota.
- [Pricing](https://ai.google.dev/gemini-api/docs/pricing):3.1/3.5 Flash-Lite currently have free-tier options and paid rates. models.list cannot establish a key's billing tier or a spend cap. Availability/access/pricing must be checked by the operator; there is no claim of guaranteed zero cost.

Configuration is server-only:

- `QUIZAI_GEMINI_API_KEY`: existing key, never logged, stored in DB or returned to desktop.
- `QUIZAI_GEMINI_ALLOWED_MODELS`: comma-separated exact operator-approved stable text Flash/Flash-Lite model IDs, maximum8 including override. No default unrestricted discovery pool. Choose according to your project's real access and cost policy. New versions require only local configuration, not source edits.
- `QUIZAI_GEMINI_MODEL`: optional preferred model, also explicit operator authorization. Clear it to select from the approved list. It is not the only candidate. Deprecated/unsafe/malformed configuration yields a disabled AI feature rather than failing backend construction. Do not keep the old2.5 Flash override.
- `QUIZAI_TEACHER_AI_ACCEPTED`: existing Teacher acceptance gate retained; a key/model list does not override it.

The registry intersects the operator list with models.list and generateContent support; excludes non-text/preview/image/audio/TTS/live/Pro names. Metadata alone does not prove access: probe the requested text or JSON capability with generic text before sending private context. Probes have a separate8-call auxiliary budget including discovery, at most3 pages of100 models, bounded body512KiB. A repeated token, oversized catalog or malformed response fails safely. Metadata is cached60min; refresh is single-flight and limited by60s cooldown. There is no startup scan or list call before every AI request.

Model health is in memory, per backend process. Model404/explicit model-access403/500/503/504 or network timeout can lead to another approved discovered/probed model. Unknown403 and401/key-invalid errors stop at project scope. Arbitrary400 never triggers blind retry.429 sets shared Retry-After pause (minimum60s, numeric or HTTP date), checked before every provider call, including concurrent operations. Successful in-flight calls cannot clear that quota gate. Models failing recover after60s and can be probed again without restart.404 can request a controlled catalog refresh; an immediately preceding refresh is not repeated.

Per content batch: at most3 attempts, including retries and invalid-output regeneration. Backoff1–1.5s with jitter, bounded by the same deadline. Per HTTP call at most25s; auxiliary calls at most5s. Total provider phase55s including preparation, discovery, probes and all Teacher batches; final DB phase uses a5s transaction timeout. Client waits75s for the ACK. Teacher retains up to200 questions/<=20 per batch: maximum3 attempts per batch and3×batch-count total, still under the shared55s deadline and8 auxiliary calls. Large requests can time out without saving; reduce the requested count rather than accepting partial output.

McqValidator checks exact count,2–6 distinct options (Teacher exactly4), one correct flag, nonempty text, duplicate stems/options after case/whitespace normalization, exact JSON fields and bounds. Teacher additionally rejects duplicates across batches. Non-STOP/truncated output is invalid. Safety/recitation/blocked ratings are terminal422 with no retry/fallback; no safety bypass. Nothing invalid is saved.

Authenticated passive `GET /api/v2/ai/status` returns only state, current successful model, last successful timestamp and number of verified models, with no-store. It sends no provider request and changes no model/configuration. No global operator endpoint is granted to self-registered Teachers. Manual config changes use local environment and restart; automatic health fallback needs no restart.
