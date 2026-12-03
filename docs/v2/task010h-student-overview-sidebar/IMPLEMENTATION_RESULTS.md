# TASK-010H — Student Overview, Sidebar and Shell

Final handoff: 2026-12-03. **OWNER VISUAL APPROVAL: PENDING.**

## Delivered

Global Student Sidebar now groups the existing eight destinations into overview, self-study, class/exam and progress sections. Expanded248px/collapsed72px states retain icons, selection, full tooltips and accessible names. Short-height navigation uses40px rows; ordinary rows42px. Footer shows the real account email/derived initial and one logout action. The64px topbar is a breadcrumb, replacing duplicated page headings and account/logout duplication. Login behavior and its form styling are preserved.

OVERVIEW now uses a dedicated real workspace instead of ExamController. The unused DemoData Overview implementation was replaced rather than activated. It has a native illustrated hero, four truthful loaded-data KPIs, priority exam actions, exact practice continuation, loaded-day activity, correct/remainder donut, released official results, recent document metadata and working shortcuts. Loading, partial error, new-account empty and active-exam presentation are distinct. No metric or history was invented to decorate the page.

## Source changes attributable to H

All source paths below are under quizai-client/. Java ui/... files are under src/main/java/com/quizai/client/; resources/... under src/main/. guiSmoke and test names refer to their matching com/quizai/client/ui packages. Prior uncommitted A–G work is preserved rather than attributed wholesale to H.

| File(s) | H change |
|---|---|
| ui/controllers/SidebarController.java; resources/fxml/sidebar.fxml | Four groups/eight identities, collapse, real account, single logout, short-height layout |
| ui/controllers/ShellController.java; resources/fxml/shell.fxml | Collapse without navigation, breadcrumb, separate Overview, routed contexts, selection/guard/auth cleanup |
| ui/controllers/OverviewController.java; resources/fxml/overview.fxml | Real lifecycle adapter; remove unused demo Overview |
| ui/controllers/StudentOverviewWorkspace.java | Five independent async metadata slots and bounded panels/actions |
| ui/controllers/StudentOverviewModel.java | Pure attention ordering, continuation/recent metadata and safe title fallbacks |
| ui/components/StudentOverviewComponents.java | Native Canvas artwork, integer-count activity chart, responsive existing-panel reparenting |
| resources/css/student-shell.css; student-overview.css | Scoped chrome / Overview V1; no global A–G content theme replacement |
| ui/components/LineIcon.java | Add collapse/expand/logout/refresh vectors |
| ui/navigation/StudentRoute.java | Compatible constructors plus exact attempt and results-tab context |
| ExamController.java | Exact GET attempt context; style context for inherited discard dialog, engine unchanged |
| DocumentWorkspace.java; StudyController.java | Select exact document ID after catalog load |
| StudentResultsController.java; StudentResultsWorkspace.java | Initial self-study tab context; existing UI/analytics logic preserved |
| build.gradle; guiSmoke StudentOverviewBehavior.java | New native behavior/capture task, isolated fixture only |
| guiSmoke JavaFxSmoke.java | Include the new Overview FXML,7 windows total |
| guiSmoke PrivateStudyBehavior.java; AiStudioBehavior.java | Explicit new initial GET joined-classes fixture metadata; two old landing locators updated, all business assertions retained |
| test StudentOverviewModelTest.java |6 pure model tests |

Reuse: StudentAreaWorkspace lifecycle, StudentStudyComponents type/KPI/panel/donut/icons, StudentExperienceComponents rows/badges, StudentStudyModel weighted/daily calculations, StudentExamModel release/score projection, existing API clients and all A–G target workflows. No dependency on Admin.

## Final functional verification

```powershell
./gradlew.bat :quizai-client:build :quizai-client:check :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest :quizai-client:privateStudyBehaviorTest :quizai-client:aiLearningStudioBehaviorTest :quizai-client:studentExperienceBehaviorTest :quizai-client:studentOverviewBehaviorTest -PstudioCapture=none --continue --console=plain
```

**PASS, exit0,2m4s;17 actionable tasks,7 executed/10 up-to-date.** Final ignored log: build/task010h-verified.log. All five native behavior runners executed. Smoke actually showed/rendered7/7 FXML windows. JUnit reports contain22 tests (6 Overview +16 prior), zero failures/errors/skips; unchanged unit inputs were reused UP-TO-DATE on the final run. No assertion disabled, test omitted or checksum changed.

New native H evidence includes login to actual Overview; exact5-read initial budget; all8 destinations expanded/collapsed; workspace identity/no extra REST on collapse; document draft retention; real dirty-exam navigation cancel/selection restore; full tooltip names; KPI Enter navigation; published0/hidden-score exclusion; weighted1/10 rather than mean50%; exact practice/document/private-tab/attempt routes; no automatic start/generate/conversation; partial failure/retry; stale refresh; confirmed empty/loading; active-exam AI denial; timer/pending-choice/ACK retention across collapse; logout ignoring late responses. Native geometry checks keep KPI values inside surfaces and the KPI-to-panel gap16px after reflow.

Existing A–G runners retain practice ACK/unknown/immutable results, document/generation/tutor guards, assigned ACK ordering/mismatch/deadline/idempotent recovery, class membership and released-result assertions. Fixture success is not real Spring/PostgreSQL/Gemini acceptance.

## Development failures and corrections

- BEFORE capture PASS; native distinct-Overview test and model compilation were deliberately red before implementation.
- First expanded harness compile had ambiguous JavaFX/navigation Screen imports; corrected explicit import.
- Initial KPI Button graphic sizing clipped narrow values and retained excess desktop height. Replaced the wrapper with a native focusable VBox supporting accessible FIRE/Enter/Space/mouse, and deferred parent layout after column reflow. No fixed tiny font workaround.
- Title-only document form navigation was incorrectly expected to show discard confirmation by the new harness; existing policy protects pending/unknown writes. The cancellation assertion now exercises the real dirty exam guard. The draft-collapse assertion remains.
- Empty fixture initially still returned a quiz; corrected all-five-empty metadata rather than changing empty-state conditions.
- PUT answer accounting overwrote a test GET-attempt tracker; restricted tracker to exact GET paths. Timer/reload/write assertions retained.
- First full regression failed because strict A–D fixtures rejected the new authorized GET /api/classes/joined. Added that exact read with empty metadata; unexpected endpoints still fail. A subsequent old landing-text locator timed out; it now identifies the actual Overview/exact active assignment row. AI/no-start/cleanup assertions remain unchanged.
- Exercising the inherited dirty-answer confirmation exposed missing style lookup context; scoped theme context removes the CSS warning without changing discard behavior.

Logs before acceptance are build/task010h-{before,red,model-red,first,behavior*,final-regression,fixture-regression}.log. They are development evidence, not silently relabelled PASS. Final log above supersedes them. Native tests may refresh their existing A–G AFTER captures with current global chrome; historical BEFORE directories are preserved.

## Acceptance and boundaries

| Layer | Result |
|---|---|
| FUNCTIONAL REGRESSION | PASS — final eight-task command |
| NATIVE HTTP FIXTURE | PASS — loopback, real JavaFX windows |
| VISUAL SELF-REVIEW |90/100 — actual opened images |
| INDEPENDENT REVIEW |Recommend acceptance,91/100 at H source/native-capture scope; see VISUAL_REVIEW.md |
| OWNER VISUAL APPROVAL |PENDING |
| REAL DEV GUI / REAL TEST DB |NOT VERIFIED against live backend/database |
| GEMINI REAL RUNTIME |NOT RUN |

Three BEFORE and38 AFTER native PNGs, including all8 destination modes; [index](SCREENSHOTS.md), [review](VISUAL_REVIEW.md), [REST mapping](REST_MAPPING_AND_PLAN.md), [checkpoint](PROGRESS.md). Physical NVDA/screen-reader behavior, alternate Windows DPI/display setups and production network/load behavior are not certified by these fixtures. Current API caps limit totals/history; no unsupported lifetime/trend metrics were added. Server authorization remains definitive.

Historical server-only CRLF failures are unchanged/not rerun: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Student PASS is not a whole-repository PASS claim. No Teacher Admin/backend/REST/schema/migration/scoring/release/membership/HMAC change, secret/backup access, Gemini call, DB reset, commit/push/reset/stash or TASK-011 work.

Skills actually used: Impeccable4.12.1 pinned-world new-work, craft-floor, critique/native audit and polish to guide layout/color/type/copy/adapt/harden/optimization; Superpowers planning/TDD, systematic debugging and verification-before-completion. Independent read-only reviewer checked navigation/security, native screenshots and final logs. No doctor/init/hooks/web detector or plugin installation. Stop for owner inspection.
