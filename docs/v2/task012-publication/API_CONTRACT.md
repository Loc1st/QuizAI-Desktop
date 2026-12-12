# V6 publication contract

Routes are unchanged: teacher assignment list/create/publish/results and `PUT /api/v2/teacher/assignments/{id}/releases`; student list/attempt/history/submit/review. No V7 endpoint or mapping remains.

Existing releases fields remain `scoreReleaseAt`, `answerReleaseAt` (nullable UTC Instants), `answerReleaseMode` (the existing two V6 values). Additive optional booleans `publishScoreNow`, `publishAnswersNow` default false. These request the real server time, never a client clock or sentinel. The popup sends the original unedited schedule/mode for the other field. If either immediate request is ineligible, the whole request fails before its single UPDATE.

New answer schedules must be at/after closesAt, on create and update. An unchanged old unsafe schedule may be retained during an unrelated score edit; its visibility is clamped by the security hotfix. No old assignment is rewritten automatically. V5 database guards still prevent changing released schedules, witnesses, exam windows and snapshots.

Teacher Assignment responses add optional `release`: `serverTime`, `scoreState`, `answerState`, `scoreLocked`, `answerLocked`, `canPublishScore`, `canPublishAnswers`. This is a read projection of existing data, not persistence or a new policy store. States: DRAFT, HIDDEN, WAITING_SCHEDULE, WAITING_GRADING (score), WAITING_CLOSE, WAITING_SUBMISSION (legacy answers), PUBLISHED. Teacher published score state means there is at least one eligible graded terminal attempt; each student's visibility is still checked independently. Older response fixtures without this object display a schedule, never infer publication from the desktop clock.

Authorization stays teacher role plus authenticated teacher UUID ownership. No client-supplied teacher/user ID selects ownership. Student recipient/attempt ownership is unchanged. Wrong role403, missing/cross-owner404, unsafe date400, immediate ineligibility409. A successful response is serialized after transactional commit; UI changes after ACK only. Unknown write outcome disables re-submit until fresh GET reconciliation. Repeated immediate publication of already available content returns409; no automatic write retries.

Students receive no correct key before both the release date and global safe close, including AFTER_VALID_SUBMISSION. A valid in-progress attempt also blocks keys. No per-question correctness or explanation fields are added; aggregate marks remain independent of answer release. Submitted/timed-out score payload needs a non-null valid grade. Hidden scores remain null, not zero. Refresh uses current server evaluation with no re-login and no running Teacher app required.

V6 has no publication version column. Existing serialization and irreversible DB guards remain; future schedule edits use the existing complete schedule request contract. No new optimistic-version policy is claimed.
