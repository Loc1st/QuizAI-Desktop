# TASK-009B-FIX — Visual fidelity & JavaFX UI quality

Date:2026-12-02. Owner rejected initial TASK009B render. This report supersedes the initial visual handoff; QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains unchanged.

**FUNCTIONAL REGRESSION: PASS (final run). VISUAL FIDELITY REVIEW: rendered comparison performed, ready for owner inspection. OWNER VISUAL APPROVAL: PENDING.** No claim of owner acceptance or pixel-perfect reproduction.

## Reference and initial deviations

Compared against the three approved images attached in this conversation (Bộ đề của tôi, three-method choice, two-column manual editor). They remain the visual authority; initial JavaFX captures are failure evidence, not references. No mockup image is used as UI background.

Initial render: small left-aligned icons; unequal action baselines; method FlowPane wrapped AI prematurely; large wasted vertical area from repeated source switches; form controls still showed gray Modena radios/arrows/title chrome; catalog lacked a grouped lavender surface; verbose answer controls crowded text inputs. List metadata changed row geometry and search/sort lacked right alignment. Review lacked a clear badge/action hierarchy. Earlier native fixture success established behavior only.

## Technical root causes and fixes

| Cause observed in source/render | Correction |
|---|---|
| FlowPane children bound to workspace width; computed min/pref sizes, wrapping and layout pulses did not guarantee three equal columns | GridPane with three equal percent columns, minWidth0, fixed equal card height310px,80px icon tile and full-width aligned CTA |
| LineIcon fixed20px, no visual container | Local iconTile composes existing vector glyph with a lavender80px tile for methods and48px tile for list rows; delete uses authored SVGPath trash |
| Header/list HBox/FlowPane depended on content length | BorderPane header/right search toolbar, right-aligned sort, GridPane row columns48 / flexible text /130 status /270 actions, nonwrapping status |
| V1 stylesheet applied to parent controls but not their skins | Scoped builder rules for ComboBox display list-cell/arrow-button/arrow, RadioButton radio/dot, TextArea content, TitledPane title/content/arrow, Spinner buttons and scrollbar; flat backgrounds, consistent38px inputs/buttons |
| theme.css broad .button/.text-field/.card defaults and descendant .list-cell styling competed with incomplete builder CSS | Keep theme.css intact; use more specific .qa-design.quiz-builder descendants and explicit substructure selectors. FXML owns V1 stylesheet, shared Scene stylesheet still supplies shell style. Scoped specificity wins for builder nodes; no global load-order dependency introduced |
| Repeated source controls and separate header rows consumed form height | Source switches removed from form. Back opens method-choice screen with existing unsaved confirmation. Back and two-circle stepper share a row; title/count follow |
| Bank storage opened when initially unselected and stayed open after selection | Collapse secondary storage once a valid bank is selected; keep selected-name summary and validation |
| Answer rows repeated text and wide delete buttons | Native radio + lavender letter badge + expandable text input +34px tooltip/accessible delete button; renumber after removal; no preset correct answer |
| Footer HBox could overflow at narrow sizes; classification required body scrolling | Fixed footer FlowPane includes classification segmented control, question save and Continue; wraps at1024 without overlaying scroll content |
| TextInputDialog had default wording and no inline recovery | Styled DialogPane with title/icon/context/name/error/progress, Hủy/Tạo mới. Keep OK/CANCEL ButtonType identities for native behavior while translating displayed buttons. Disable submit/input during REST; close/select only on ACK or reuse |
| Review had undifferentiated actions/status | Step2 title, real approved/pending counts, compact rows with explicit badge, purple review/approve CTA, fixed Back/Save |

CSS verification uses actual computed JavaFX backgrounds: native regression asserts no LinearGradient in visible manual ComboBox backgrounds. Cards assert same Y at all requested sizes. The screenshot helper waits for a native layout pulse after resize before capture. Screenshots were opened and inspected, not assessed from source alone. No HTML/CSS web detector, doctor, hooks, init or subagent used.

## Changed files in this fix

- quizai-admin/src/main/java/com/quizai/admin/ui/controllers/QuizBuilderController.java
- quizai-admin/src/main/resources/fxml/quiz-builder.fxml
- quizai-admin/src/main/resources/css/quizai-design.css (builder/dialog-specific additions; V1 palette unchanged)
- quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/QuizBuilderBehavior.java (locators and navigation through actual method-choice Back; existing business assertions retained)
- quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/AuthoringWorkflowBehavior.java (shell captures, inline-validation/card-row/background assertions, updated icon locator and after directory)
- this report, visual-fix/before and visual-fix/after evidence, DESIGN.md and CURRENT_STATUS.md clarification.

No backend/REST/database/migration/authentication/HMAC/exam changes. No Gemini activation, reset/stash/revert/commit/push. All uncommitted TASK009A work retained. No secrets/runtime logs/build output are included as handoff artifacts.

## Functional regression

Final command (JDK21.0.13; Gradle Wrapper unchanged):

`gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest --continue --console=plain`

**Exit0, BUILD SUCCESSFUL in42s; all six tasks PASS.** Smoke7/7 FXML, unit2/2. Native fixture verifies catalog create/reuse, inline empty validation, dialog Enter/Escape, retained editor context, three questions/two chapters, options2–10, explicit approval/version/order, search, historical quiz editing, assignment preselection, ambiguous-write reconciliation, PDF and gated/positive AI fixtures, bank→exact editor version and shell/session guards. None of these results certifies real Gemini/PostgreSQL/DEV.

Intermediate failures were not hidden: source-switch locators failed after removing those controls from the form; tests now navigate Back to the real method screen or avoid an already-selected method. Icon removal locator uses stable id while retaining bounds assertions. One intermediate authoring run timed out awaiting assignment members; final same assignment assertions passed without changing assignment source or relaxing the timeout/assertion. This transient remains a limitation of fixture stability, not a claimed backend fix.

Three historical CRLF checksum failures (FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest) are recorded from previous full-suite execution. No checksum, migration or archive bytes changed to mask them; unrelated server/full build not rerun here.

## Visual fidelity review — separate from regression

| Dimension | Rendered finding |
|---|---|
| Hierarchy | Page26px, section17–20px, obvious primary CTA; real counts secondary. Step1/2 circles now show current step |
| Proportions | Method cards equal columns, gap16, icon tile80px. Manual46/54 split at desktop, stacked below820px workspace |
| Components | Flat ComboBox/TextArea/radio/TitledPane skins; catalog lavender block; single-line status badges; trash pictograms replace verbose delete text |
| Alignment | List search/sort right; stable action/status columns. Method buttons share a baseline. Four answer rows align radio/letter/input/delete |
| Typography/colors | V1 palette preserved,14px input/body,38px inputs/buttons. Text remains readable with Vietnamese diacritics; no smaller text used to force fitting |
| Density | Repeated source controls removed; storage collapsed after selection; at1280 four answer rows are visible in the main view. Classification/save stay accessible in fixed footer |
| Responsive | Native shell images at1024/1280/1920. Three methods stay in one row at these sizes. At1024 manual stacks and scrolls; footer wraps into two rows. At1920 manual has no need to scroll the standard filled form |
| Review | Pending/approved badges, clear step2 and explicit purple approve CTA; list scrolls separately from fixed Back/Save |

Owner approval remains PENDING. Remaining differences: vector illustrations are simpler than the reference raster artwork; typography follows V1 rather than oversized mockup lettering. At1280 the secondary bank settings/cancel may require a small body scroll; at1024 stacked form requires more scrolling by design. Footer retains secondary Từ ngân hàng/Hủy controls to preserve existing entry paths. Review keeps readable action labels instead of replacing all of them with icons. No unsupported draft-quiz button, updated timestamps or time sort are invented. Existing shell/sidebar is shown unchanged.

Physical Robot input, accessibility technology/Windows high contrast, real database runtime and provider runtime remain unverified. Source and images are available for direct owner acceptance; no automatic next task.

## Stage, Scene and content dimensions

All AFTER builder captures include the existing shell/sidebar. These are shown native Stage scenes using localhost synthetic fixture data, marked in the topbar. Scene PNG omits Windows window decorations; filenames describe outer Stage dimensions.

| Stage | Captured Scene | Builder workspace width (scrollbar / no scrollbar) |
|---|---|---|
|1024×720|1008×681|713 /722px|
|1280×800|1264×761|969 /978px|
|1920×1080|1904×1041|1609 /1618px|

Sidebar238px, shell topbar80px, content insets24px. Workspace height is scroll-content height, not viewport: filled manual approximately1189px stacked at1024 and683px at1280/1920 in this fixture. At1280 body scroll is available; footer is a sibling outside it. Dialog PNGs have their own native content dimensions, shown in index below.

## BEFORE / AFTER

Original `screenshots/` files remain. BEFORE copies were taken before edits into visual-fix/before; AFTER is separate. BEFORE isolated surfaces and AFTER shell captures have different content widths, so do not treat whole-frame pixel differences as a numeric fidelity score. Compare each surface’s structure against the original three attached references.


### BEFORE

| Image | Scene pixels | SHA256 |
|---|---|---|
| [authoring-ai-allocation-1024x720.png](visual-fix/before/authoring-ai-allocation-1024x720.png) | 1008×681 | `ec911e38636af093f8866ba4a7aa9fb10f5f80245d4f587a15aa08a405d39931` |
| [authoring-ai-allocation-1280x800.png](visual-fix/before/authoring-ai-allocation-1280x800.png) | 1264×761 | `1ab059cd09a5639308ada6fe9aeb6ff06c54a482e3e2e79bf09fb37e9ff5c9d2` |
| [authoring-ai-allocation-1920x1080.png](visual-fix/before/authoring-ai-allocation-1920x1080.png) | 1904×1041 | `e9587efe9d4064ba363ce163b9a028bc7425cffd2d79476dba4cde27bddbf5e7` |
| [authoring-ai-preview-1024x720.png](visual-fix/before/authoring-ai-preview-1024x720.png) | 1008×681 | `2e99647154794c7ad30b9d3ef124bee4913c666e048bc40e030ab73561924d9c` |
| [authoring-ai-preview-1280x800.png](visual-fix/before/authoring-ai-preview-1280x800.png) | 1264×761 | `0dec610c1f5e00451cfc83dc6f91cb7faf4d0c7fa6b67c9d3c21bc8d32e021a9` |
| [authoring-ai-preview-1920x1080.png](visual-fix/before/authoring-ai-preview-1920x1080.png) | 1904×1041 | `ee6e99253f3b14abfb77f4b228b28d6b268b66c697897183828c6d47e7c5a25f` |
| [authoring-ai-review-1024x720.png](visual-fix/before/authoring-ai-review-1024x720.png) | 1008×681 | `73926279505166f34adfdd5487b9114c58014af5ad8d7199f41ed7a5b46fab84` |
| [authoring-ai-review-1280x800.png](visual-fix/before/authoring-ai-review-1280x800.png) | 1264×761 | `db1efb4553715dac0246b77b095a447ca641972446a01116f81d4d5cc3b97f63` |
| [authoring-ai-review-1920x1080.png](visual-fix/before/authoring-ai-review-1920x1080.png) | 1904×1041 | `ab6d21ab4c54aca53a1d2866d3391b58cff3ee734ebc1b5a771890cc764c71e3` |
| [authoring-assignment-chosen-1024x720.png](visual-fix/before/authoring-assignment-chosen-1024x720.png) | 1008×681 | `82db11816a6eeea6f9173065c1cb6adfe31f1bd7397e1fab7125aa247ade144e` |
| [authoring-assignment-chosen-1280x800.png](visual-fix/before/authoring-assignment-chosen-1280x800.png) | 1264×761 | `a49be303a28b7c956a064b885f2947066368209e17232bf8eca8cfb8d41378b4` |
| [authoring-assignment-chosen-1920x1080.png](visual-fix/before/authoring-assignment-chosen-1920x1080.png) | 1904×1041 | `c006192f43f8948d5d544b230c2628f010e69d1964fdda95206a5846692a1b4a` |
| [authoring-assignment-published-1024x720.png](visual-fix/before/authoring-assignment-published-1024x720.png) | 1008×681 | `a8d3d7a1d1ec8d1abfe7899ea9609f98625f2de29ba7d99f59aa5e5654ca1c4f` |
| [authoring-assignment-published-1280x800.png](visual-fix/before/authoring-assignment-published-1280x800.png) | 1264×761 | `c8eaf551b09987b2c995dc66362ef038690fb214af7aa1d6a1e8cb01bd8c12f5` |
| [authoring-assignment-published-1920x1080.png](visual-fix/before/authoring-assignment-published-1920x1080.png) | 1904×1041 | `37618cc89f18c99677f3c58f48b71cb76db54ff4433af14883cb317d4d2d5ec6` |
| [authoring-manual-review-1024x720.png](visual-fix/before/authoring-manual-review-1024x720.png) | 1008×681 | `1cdf53592a9cc83a4d67cd3cad40e1fbf67e56edce41d2fd11c2883f8abf35b4` |
| [authoring-manual-review-1280x800.png](visual-fix/before/authoring-manual-review-1280x800.png) | 1264×761 | `fbb6cdf86f4fa62cd62951f4ef216ffbbd06bf3436db33b355cbf95f6b062aa7` |
| [authoring-manual-review-1920x1080.png](visual-fix/before/authoring-manual-review-1920x1080.png) | 1904×1041 | `4a2abfac5b8cb6e790a6aee440dc76b2637b15c8539f08decd94b342615b7a75` |
| [create-chapter.png](visual-fix/before/create-chapter.png) | 441×195 | `1fb112adcc9281c0391b0915124193a086c920359ead701c7c3e6228c571c89f` |
| [create-subject.png](visual-fix/before/create-subject.png) | 441×195 | `60b8b4c8906e933a1a8681e7006671275adab1d125383daa4ec9912391d94f0f` |
| [manual-catalog-1024x720.png](visual-fix/before/manual-catalog-1024x720.png) | 1008×681 | `675ec0e6de16592c4ffccee179e9bd07fc3745627ebf8b543b65127f66419ccf` |
| [manual-catalog-1280x800.png](visual-fix/before/manual-catalog-1280x800.png) | 1264×761 | `414b1a901fc3ba1edc964198054dfdb0908b8df2224d6205e85400880bbc0a87` |
| [manual-catalog-1920x1080.png](visual-fix/before/manual-catalog-1920x1080.png) | 1904×1041 | `96b1f5180f819f701d99710eaa8918e2e62ed432b0154fb444bb7f03a64c0089` |
| [manual-filled-1024x720.png](visual-fix/before/manual-filled-1024x720.png) | 1008×681 | `8b4d77f48390bd1ec685b37a2f2eee1dacb9573e7665b3aa7923d0c98fe2cb89` |
| [manual-filled-1280x800.png](visual-fix/before/manual-filled-1280x800.png) | 1264×761 | `59c4d2960b0eb0012cec050d8572bd4e575854045154ec6123b6fc0ee75aa112` |
| [manual-filled-1920x1080.png](visual-fix/before/manual-filled-1920x1080.png) | 1904×1041 | `5972f7c9075099a70f4baf18444c96a8155c2c55d51735f3a277a34b0f62669c` |
| [methods-1024x720.png](visual-fix/before/methods-1024x720.png) | 1008×681 | `abb5ec1dfdec989352b25e2459416b422b540eac2ad65d72f07ed75f3d09d674` |
| [methods-1280x800.png](visual-fix/before/methods-1280x800.png) | 1264×761 | `d6551c1b88c6a5162478ca4a424bd3f64496839f089a0c759f7c8647da87d0af` |
| [methods-1920x1080.png](visual-fix/before/methods-1920x1080.png) | 1904×1041 | `2225b1d99d963f4d2be2fbe8f3b56215849a9780993a2da6e7e380c405156c2c` |
| [quiz-list-1024x720.png](visual-fix/before/quiz-list-1024x720.png) | 1008×681 | `bedec88499a78a05aabcb31d5841afc75047531de9eac2c86b94fd779ce8aa74` |
| [quiz-list-1280x800.png](visual-fix/before/quiz-list-1280x800.png) | 1264×761 | `e08c67bcc6bbf4cb4caadca48491ca48b8f8acd54e453053840dfc14c40d48ef` |
| [quiz-list-1920x1080.png](visual-fix/before/quiz-list-1920x1080.png) | 1904×1041 | `44d3c69bf335f770453b146b692ead13b5137ce622851bcaa848462cce9b4d11` |

### AFTER

| Image | Scene pixels | SHA256 |
|---|---|---|
| [authoring-ai-allocation-1024x720.png](visual-fix/after/authoring-ai-allocation-1024x720.png) | 1008×681 | `4fba01b57b21b5facf7d5df88415fa5699f37acc2ead2f87c8feab5d9cf1930e` |
| [authoring-ai-allocation-1280x800.png](visual-fix/after/authoring-ai-allocation-1280x800.png) | 1264×761 | `341fb047da893e967a9d03b718216d86a3eccd6450cd9ea28edd37b9a9f5d93d` |
| [authoring-ai-allocation-1920x1080.png](visual-fix/after/authoring-ai-allocation-1920x1080.png) | 1904×1041 | `8e6c3e81d1faa82730145117b24889b166bd23c0bc561a73701c21906fb2dfdf` |
| [authoring-ai-preview-1024x720.png](visual-fix/after/authoring-ai-preview-1024x720.png) | 1008×681 | `c231f301490f7c1dac72bffff25dbc01a55074fee32b31c50f129fab828e6270` |
| [authoring-ai-preview-1280x800.png](visual-fix/after/authoring-ai-preview-1280x800.png) | 1264×761 | `5eb18d88ff7b4778f51ed9e8677ca3eaa0f6322482134c99cd264a294ca02bba` |
| [authoring-ai-preview-1920x1080.png](visual-fix/after/authoring-ai-preview-1920x1080.png) | 1904×1041 | `5423cd54ba7c52889c2afbdb1ab22d51fed4fd5ffaff3b3372e401a7600579d6` |
| [authoring-ai-review-1024x720.png](visual-fix/after/authoring-ai-review-1024x720.png) | 1008×681 | `08b7482d1d157ca64a4cca26faa3be63bad84905bded181fca6c85376bf2d1e7` |
| [authoring-ai-review-1280x800.png](visual-fix/after/authoring-ai-review-1280x800.png) | 1264×761 | `3b0c59b0f57eac099d8d8af83a25af0c10ef733dd0de698d7cce4dbb3536905c` |
| [authoring-ai-review-1920x1080.png](visual-fix/after/authoring-ai-review-1920x1080.png) | 1904×1041 | `70ef0c7e0bfb81771a48e4df93536c9486274a0c588f76dec05834e6a6058379` |
| [authoring-assignment-chosen-1024x720.png](visual-fix/after/authoring-assignment-chosen-1024x720.png) | 1008×681 | `82db11816a6eeea6f9173065c1cb6adfe31f1bd7397e1fab7125aa247ade144e` |
| [authoring-assignment-chosen-1280x800.png](visual-fix/after/authoring-assignment-chosen-1280x800.png) | 1264×761 | `a49be303a28b7c956a064b885f2947066368209e17232bf8eca8cfb8d41378b4` |
| [authoring-assignment-chosen-1920x1080.png](visual-fix/after/authoring-assignment-chosen-1920x1080.png) | 1904×1041 | `c006192f43f8948d5d544b230c2628f010e69d1964fdda95206a5846692a1b4a` |
| [authoring-assignment-published-1024x720.png](visual-fix/after/authoring-assignment-published-1024x720.png) | 1008×681 | `664c47ea891562eca522ea53525239dedba9d8bd7dc0922dae9986fd101276f4` |
| [authoring-assignment-published-1280x800.png](visual-fix/after/authoring-assignment-published-1280x800.png) | 1264×761 | `78b7c8c153b096b4605fb9f1d8ede7e9bc70931ea8dd4e11157c4c87e25db296` |
| [authoring-assignment-published-1920x1080.png](visual-fix/after/authoring-assignment-published-1920x1080.png) | 1904×1041 | `7b27a72b841e3e5d055c446bba366acfe22aa54b477b0e200e1280b4c85b1121` |
| [authoring-manual-review-1024x720.png](visual-fix/after/authoring-manual-review-1024x720.png) | 1008×681 | `ed1e1444db13ae0bfca5ed0f16b50fe4f6d50898ead457ecc9d1a44fb972449e` |
| [authoring-manual-review-1280x800.png](visual-fix/after/authoring-manual-review-1280x800.png) | 1264×761 | `4248a2a55efc0af74f920b72acea8dd7d5eb0fb11bcc959a3a869f13886f2bb8` |
| [authoring-manual-review-1920x1080.png](visual-fix/after/authoring-manual-review-1920x1080.png) | 1904×1041 | `f25b5b76fb2736409e94b697ef6c2925f20afbf2c2067d6ae663b5997819974a` |
| [create-chapter.png](visual-fix/after/create-chapter.png) | 440×256 | `4fceb63a2fb37b533e1afcb1517c0f5099d827cf2f923a5c81aa10c441f4a803` |
| [create-subject.png](visual-fix/after/create-subject.png) | 440×256 | `8245fe38293e82747fb6ec73549fb28d7bc603c9d3c819b409c629529e92709e` |
| [manual-catalog-1024x720.png](visual-fix/after/manual-catalog-1024x720.png) | 1008×681 | `3d626e9d4f1fb9f8cc9190950ee0c17d2a7c2e46ff90d2e1f0d4f73e510c7285` |
| [manual-catalog-1280x800.png](visual-fix/after/manual-catalog-1280x800.png) | 1264×761 | `8f96d1388dc595d6b67a4fe89e531a20109e70ca7ca82c264349e5cf6f175967` |
| [manual-catalog-1920x1080.png](visual-fix/after/manual-catalog-1920x1080.png) | 1904×1041 | `d7e0c6f64181504a2a581e055202a044e9e8ae46838fd6cd3ae7a43639bd0a31` |
| [manual-filled-1024x720.png](visual-fix/after/manual-filled-1024x720.png) | 1008×681 | `79dc341d714bac6c36a7fc98ba496564c30a70fc290b119cedac159aefbfe77e` |
| [manual-filled-1280x800.png](visual-fix/after/manual-filled-1280x800.png) | 1264×761 | `7db2994052ea14cfa1a63dd66070eebd6fd7d6009454e4b5f73ce29dccf13e47` |
| [manual-filled-1920x1080.png](visual-fix/after/manual-filled-1920x1080.png) | 1904×1041 | `15b5c1f12bb4897b20bd8ec8fcadc8b236302c2be4266486819296c45d4b147b` |
| [methods-1024x720.png](visual-fix/after/methods-1024x720.png) | 1008×681 | `94a060650e70fd41d359b94a68208c55acd1541ff0541822992efd8c9f76f3df` |
| [methods-1280x800.png](visual-fix/after/methods-1280x800.png) | 1264×761 | `cfa6fa8c2ffcef1a8977ba147cf5e3402d89b0f4b40ef1cfdc5409ea74571ef3` |
| [methods-1920x1080.png](visual-fix/after/methods-1920x1080.png) | 1904×1041 | `7df32588182278785bb5d71d0c652bfd713006e816067a057adbd0ab9dc26456` |
| [quiz-list-1024x720.png](visual-fix/after/quiz-list-1024x720.png) | 1008×681 | `2be3cb5a60cb70c4aa04240abaf0e6c46a4ddcf837f09d970c195ee0f4a9fb8a` |
| [quiz-list-1280x800.png](visual-fix/after/quiz-list-1280x800.png) | 1264×761 | `7d96a73968703409e420c0b2ac64af784c77ea44d45a4a920914c8bf9912b96d` |
| [quiz-list-1920x1080.png](visual-fix/after/quiz-list-1920x1080.png) | 1904×1041 | `da8208f7eadaf8f574128db2dd51cea590c66fbb556e55d513c2810ac795b5f2` |
