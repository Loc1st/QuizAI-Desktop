# Incoming work preservation

Compared final files against `build/task012/preexisting-source-hashes.json`, captured before V6 changes. 151 incoming dirty/untracked files remain byte-identical; 6 intentional integration files are listed in `build/task012/preservation-audit.json`; zero unexpected source changes or missing files.

Unchanged: TASK011 account backend/policy/security/client/session/profile controllers, auth/profile FXML/CSS, deployment runners, migration preparation/safety/readiness contracts, manifests and TEST evidence. ApiModels and Admin build/native fixtures retain account additions and receive only publication integration changes; CURRENT_STATUS gets a new active heading without removing old history.

Evidence exception: the existing accountFlowTest runner wrote its six loading PNGs in the incoming untracked TASK011 after directory. Their spinner frame changed; other incoming account screenshots are identical. Exact before/after hashes and six paths are recorded in preservation-audit.json. These re-rendered fixture artifacts are not represented as untouched historical evidence. No backup, account source, personal data or passwords were read/removed. The analytics runner's45 originally-clean tracked goldens were recovered byte-for-byte from HEAD, selectively; new captures moved under TASK012/build paths.

V6 SQL SHA256: `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`.

Frozen release SHA256: `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`.

Both match the owner's accepted TEST evidence. No refreeze, checksum edits, migration, database connection, commit/push/reset/clean/stash or backup modification.
