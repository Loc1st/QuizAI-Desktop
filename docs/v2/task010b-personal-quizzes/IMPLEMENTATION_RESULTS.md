# TASK-010B — Personal quiz library implementation

2026-12-02. Native source implemented. **OWNER VISUAL APPROVAL: PENDING.**

QUIZZES is a private library, distinct from the PRACTICE progress dashboard. It has a compact lavender/cyan introduction, a real document-creation CTA, two factual totals, title search, history-based filters, name/question-count ordering and separate grid/list presentation. Grid columns adapt to actual workspace width: two at 1024 Stage, three at 1280, four at 1920. List rows keep title/metadata and actions together. Empty library removes irrelevant filters so “Tạo bộ đề đầu tiên” is visible at 1024×720.

Cards show only id/title/status/questionCount from REST, translated status, completed sessions and best valid ratio in the loaded 50-entry history. No-result differs from empty/error/loading. No completed score is fabricated as zero. Color is stable decoration from quizId, not subject classification. Missing history data is explicitly described as unknown within the loaded scope. The library contains at most100 returned quizzes; totals are not lifetime claims. Width callbacks are coalesced and rebuild the grid only across column thresholds; the native fixture confirms card identity remains stable while resizing within the same column count.

For a quiz with an ongoing session, the primary action continues it with GET. Multiple ongoing sessions open a time-labelled chooser. “Bắt đầu lượt mới” is explicit and confirmed. A held start disables another start, and unknown writes require reading history before another attempt. No rename/delete/edit/clone/archive endpoint or unsupported metadata was invented. Creation remains in DOCUMENTS; no document form was duplicated into this library.

The shared single-question player/results/AI, lifecycle, write guards and exact file inventory are documented in [TASK-010A implementation results](../task010a-student-practice/IMPLEMENTATION_RESULTS.md). Client has no dependency on Admin.

## Verification

Final full run: `:quizai-client:build :quizai-client:check :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest :quizai-client:privateStudyBehaviorTest --continue --console=plain` — **PASS, exit 0, 32s** on Java21/JavaFX21. Six JUnit tests, five native FXML smoke windows, retained assigned-exam regression and the new full-shell study fixture passed. New fixture checks actual search, grid/list, multiple same-quiz sessions, single-flight start, unknown-start read guard, exact continuation, 100/50 scope, empty/error/loading/retry, real create navigation, selected-state restoration under the exam guard, stale response and logout cleanup. See the shared report for failed development runs and their fixes; no tests/assertions were disabled.

Three historical server CRLF checksum failures remain unchanged and were not rerun. No backend/full-repository PASS claim. Native fixture is not a live PostgreSQL test.

| Acceptance layer | Actual result |
|---|---|
| Functional regression / native HTTP fixture | PASS |
| Visual self-review | 90/100 shared rubric, owner pending |
| Real DEV GUI / live backend | NOT VERIFIED |
| Real TEST PostgreSQL | NOT VERIFIED |
| Real Gemini | NOT RUN |
| Owner visual approval | PENDING |

[Visual review and screenshot index](VISUAL_REVIEW.md), [REST mapping](REST_MAPPING_AND_PLAN.md). Three BEFORE and 18 AFTER images are stored separately. Complete shell/sidebar is retained at Stage1024×720,1280×800,1920×1080; these native images were opened for inspection.

Unsupported subject/chapter/source/time metadata and unsupported CRUD remain backlog items requiring a separate contract change. The grid is bounded to 100 actual cards; history is virtualized. No lifetime stats, streak/XP/mastery/ranking, fake data, teacher UI change, REST/backend/schema/migration change, Gemini activation, reset/stash/commit/push. Shared CSS is opt-in `.qa-study`; global theme/sidebar were not redesigned. DESIGN.md and CURRENT_STATUS.md were updated. Stop for owner inspection.
