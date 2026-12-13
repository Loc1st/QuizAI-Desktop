# QuizAI Desktop design system

## TASK-014 authoring extension (2026-12-14)

Normal teacher authoring hides physical banks and uses subject/chapter classification. Four method cards lead to Thiết lập → Kiểm tra & lưu; owner-bound catalog popups preserve drafts and partial server ACKs. Expandable question cards retain explicit review, option text and correct-answer labels. Content is capped at1120px with a fixed footer and nearby save-blocking reason. Existing V1 palette/type, native controls and assignment/publication flow are preserved. Native fixture evidence and pending owner approval: `docs/v2/task014-subject-bank-quiz-builder/`.

Nền tảng: thiết kế Ngân hàng câu hỏi đã duyệt trong TASK-009A. Triển khai native JavaFX, chế độ Operate: dễ quét, trạng thái rõ, thao tác quen thuộc. Chủ dự án đã duyệt bốn ảnh native hiện tại (List1280×800, Detail1280×800, List1024×720, Large-data1920×1080). Không dùng web detector làm bằng chứng JavaFX.

## Tokens
File: `quizai-admin/src/main/resources/css/quizai-design.css`. Opt-in bằng ancestor `.qa-design`; FXML Ngân hàng tự nạp stylesheet. Looked-up colors của JavaFX, không dùng CSS custom properties/var(), flexbox hoặc thuộc tính web.

| Vai trò | Token | Giá trị |
|---|---|---|
| Primary | -qa-primary | #7047EB |
| Selected background / text | -qa-selected / -qa-selected-text | #EDE7FF / #5930C9 |
| Application / surface | -qa-bg / -qa-surface | #F7F7FC / #FFFFFF |
| Primary / secondary text | -qa-text / -qa-secondary | #19162D / #6B7280 |
| Border / section / hover | -qa-border / -qa-section / -qa-hover | #E2E0EB / #F2EFFB / #F0EBFF |
| Easy | -qa-easy-bg / -qa-easy-text | #E6F5E8 / #237A35 |
| Medium | -qa-medium-bg / -qa-medium-text | #EDE7FF / #5930C9 |
| Hard | -qa-hard-bg / -qa-hard-text | #FCE5E7 / #B42332 |

## Type and geometry
Segoe UI (JavaFX system sans fallback; tiếng Việt UTF-8), title 26px bold, section/panel 17px bold, body 14px và secondary/control 13px. Body line spacing 3px. Spacing 4/8/12/16/24; radius 6px controls, 8px panels. Buttons tối thiểu 36px, input 38px; nội dung dài được phép tăng chiều cao thay vì giảm chữ. Không dùng bóng trang trí.

## Reusable vocabulary
`.qa-page-title`, `.qa-section-title`, `.qa-panel-title`, `.qa-body`, `.qa-secondary`; `.qa-button`, `.qa-primary`, `.qa-select`, `.qa-chip`; `.qa-panel`, `.qa-detail`, `.qa-dialog`; `.qa-badge` + `.qa-easy/.qa-medium/.qa-hard`; `.qa-option/.qa-correct`; `.qa-status/.qa-error/.qa-loading`. Native input, list cell, scroll pane và progress được scope dưới `.qa-design`.

Selected dùng nền tím nhạt và chữ tím đậm; hover #F0EBFF; focus viền tím rõ. Disabled opacity 0.5; loading ProgressIndicator và khóa các thao tác đang phụ thuộc dữ liệu. Lỗi có nội dung phục hồi bằng Làm mới, giữ snapshot; empty phân biệt chưa có dữ liệu với không khớp bộ lọc. Đáp án đúng có nền/chữ xanh cùng nhãn “Đáp án đúng”, không chỉ dựa vào màu.

## Question bank layout and behavior
Header: một title, search/xóa từ khóa/Làm mới ở phải; ở vùng nội dung dưới 900px search xuống hàng và giãn theo chiều ngang. Ba panel bằng nhau, cao 208px, nội dung bên trong cuộn; môn/chương dùng FlowPane tự wrap và native ToggleButton. Không chevron vì panel không có chức năng thu gọn.

Ngữ cảnh + chip xóa bên trái, CTA sang Tạo bộ đề bên phải. ListView ảo hóa, count là kết quả thực tế, preview tối đa 220 ký tự; toàn văn ở chi tiết. Search khớp tên môn/chương/nội dung, giao với subject/topic/difficulty đang hiện; không chọn môn/chương thì tìm toàn bộ câu hỏi owner-scoped đã tải. “Chưa phân loại” gồm câu thiếu môn hoặc thiếu chương; không phải bỏ lọc. Bỏ môn xóa chương.

Chi tiết dock bên phải khi vùng danh sách >=900px, rộng 420px; ở cửa sổ hẹp là overlay phải rộng tối đa 460px trên toàn trang Ngân hàng, còn nội dung phía sau được giữ. Có scroll cho toàn văn, 2–10 phương án và lịch sử; Đóng/Escape trả focus về list và không thay items/scroll/filter. Enter trên list mở chi tiết. Điều hướng edit nạp lại đúng questionId/versionId qua REST rồi mở editor hiện có, không POST khi điều hướng.

## Verification and adoption
Ảnh native và kết quả thực tế ở docs/v2/task009a-question-bank/IMPLEMENTATION_RESULTS.md. Chưa áp dụng tự động stylesheet này sang các màn khác. Ảnh fixture có nhãn phân biệt với DEV, không chứa dữ liệu thật/secrets. Không có asset raster trang trí được đưa vào UI.

## QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1

OWNER VISUAL APPROVAL: PASS (2026-12-02, xác nhận trực tiếp của chủ dự án). Ngân hàng câu hỏi là trang tham chiếu chính thức cho các màn hình QuizAI Desktop sau này. QuizAI Design System V1 giữ nguyên palette, bố cục và typography đã duyệt. Chưa áp dụng `.qa-design` toàn ứng dụng. Trang Tạo bộ đề là nhiệm vụ sau, chưa thực hiện trong phiên này.

## V1 reuse contracts

Button: `.qa-button` là secondary mặc định; thêm `.qa-primary` cho hành động chính hoặc `.qa-tertiary` cho hành động ít ưu tiên. `.qa-select` dùng ToggleButton và pseudo-class native `:selected`. `.qa-chip` kết hợp `.qa-button` và accessible label cho thao tác bỏ lọc. Input/search: TextField có `.qa-input`/`.qa-search`. ListView dùng skin/cell native; `.qa-list-row` cho row tương đương khi cần. `.qa-detail` kết hợp `.qa-panel`; `.qa-dialog` nằm dưới ancestor `.qa-design` hoặc DialogPane tự mang `.qa-design`.

Toast: container `.qa-toast`, thêm `.qa-error` hoặc `.qa-success`, nội dung Label wrap. Popup ở scene khác phải tự thêm root `.qa-design` và stylesheet; CSS không tự xuyên qua scene. Hợp đồng này để tái sử dụng sau; không thay Toast hiện tại hoặc thêm toast mới vào luồng Ngân hàng.

Spacing utilities `.qa-inset-4/8/12/16/24` đặt padding. HBox/VBox/FlowPane giữ spacing8/12/16/24 như hiện có. Không dùng biến CSS browser cho số đo. States dùng native hover/armed/selected/focused/disabled; `.qa-status` trung tính, `.qa-status:error` hoặc `.qa-error` cho lỗi. Scrollbar có thumb hover/pressed theo palette. Geometry ở trạng thái bình thường giữ nguyên reference đã duyệt.

## TASK009B builder extension (2026-12-02)

Builder opts into `.qa-design.quiz-builder` through quiz-builder.fxml. Existing V1 tokens/palette/type are unchanged. `.qa-method-card` is the method-selection panel variant; native FlowPane reflows cards. Manual `.quiz-manual-grid` uses GridPane, two columns above860px workspace and stacked below; `.quiz-footer` stays outside the body ScrollPane. Difficulty uses `.qa-select` ToggleButtons. File/clipboard/spark icons reuse LineIcon; no mockup image is shipped. Existing catalog dialogs explicitly load V1 CSS in their own scene. Draft quiz and updated-time UI are omitted because contracts do not provide those semantics. Native fixture evidence and owner acceptance status: docs/v2/task009b-quiz-builder/IMPLEMENTATION_RESULTS.md.

## TASK009B-FIX visual correction — owner approval pending

Initial TASK009B visual handoff was rejected. Method choice now uses equal-column GridPane,80px local icon tiles and aligned CTA; list uses fixed status/action columns; manual retains46/54 columns, flat control skins and lavender catalog block. Source changes occur through Back. Footer FlowPane keeps classification and writes reachable at narrow widths. Styled catalog DialogPane has inline error/progress and Vietnamese actions. These are scoped `.qa-design.quiz-builder` and `.qa-design.quiz-catalog-dialog`; Question Bank V1 reference and palette are unchanged. See docs/v2/task009b-quiz-builder/VISUAL_FIX_RESULTS.md for BEFORE/AFTER, dimensional evidence, functional PASS and owner visual approval PENDING.

## TASK009C assignment workspace components — owner acceptance pending

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains binding. ASSIGN alone opts into `.qa-design.assignment-workspace`: base `quizai-design.css` first, surface `assignment.css` after it. Other TeacherWorkspace destinations keep the existing theme. Shared workspace FXML exposes an unmanaged footer, activated only by ASSIGN; it sits outside ScrollPane.

Page title26px, section17px, body13–14px, page padding24px, panel padding16px, gap12/16px, radius10px panels/8px controls and38px input/button height. `.assignment-icon` provides the lavender LineIcon tile; `.assignment-empty` adds centered guidance/CTA. Assignment rows use GridPane48px/flexible/210px; metadata wraps while status badges remain single line. Root/card minimum widths permit native shrink within the viewport.

`.assignment-step` and `.assignment-step-active` show three validated workflow steps. Source selection reuses native ListView and QuestionPicker. Setup uses65/35 columns above850px workspace width; below that the summary stacks. `.assignment-footer` stays accessible while body content scrolls. `.assignment-picker` wraps instructions without changing shared picker behavior. Native DatePicker + HH:mm editors retain local timezone conversion; score and answer dates remain independent. ComboBox, Spinner, DatePicker/calendar, CheckBox, RadioButton, TitledPane and DialogPane have scoped flat skin rules. Dialog scenes explicitly load both stylesheets and scope classes.

No new palette/token or global theme adoption. Derived deadline labels never create database states; summary values come from persistent form controls and actual members/version IDs. No navigation POST. Full question preview uses `.qa-option`/`.qa-correct` including a text label for the correct answer. Native fixture evidence, known contract limits and pending owner acceptance: [TASK009C results](docs/v2/task009c-assignment/IMPLEMENTATION_RESULTS.md).

## TASK009C-FIX — assignment selection components

V1 palette and `.qa-design` opt-in remain unchanged. ASSIGN source choice uses two equal-column cards, max1000px centered, icon tile80px/card272px/gap16px, with no simultaneous source forms or empty preview. Circle/connector stepper is compact in the desktop header and wraps below the title when narrow.

AssignmentQuestionPicker is the assignment-only selection mode; the legacy QuestionPicker and Quiz Builder retain their behavior. Three classification panels reuse V1 selected/metadata colors. Native virtual ListViews show results and ordered selections; desktop70/30 columns above900px workspace, summary below at narrower widths. Chapter statistics have a bounded ScrollPane; no large empty selected list before a subject is chosen. Checkbox/icon actions have accessible names. Full preview and subject-switch confirmation use styled DialogPane in their own scenes.

Selection is keyed by questionId, preserves exact version IDs/order, and is independent of filtering. One-subject eligibility is rechecked at navigation and before the existing write handler; it does not restrict saved quizzes. Error/readiness, focus/hover/pressed and disabled states stay scoped to the new source UI. Footer and setup/write guards are retained. [Results and pending owner acceptance](docs/v2/task009c-assignment/QUESTION_SELECTION_FIX_RESULTS.md).


## TASK009D/E — teacher results and learning visualization components

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains binding. RESULTS and SUMMARY now opt into `.qa-design.analytics-workspace`; base `quizai-design.css` loads first, `analytics.css` after it. Dialog scenes explicitly load both files. Assignment, Builder, Bank and the application-wide theme remain outside this extension.

Visualization looked-up colors (JavaFX colors, never browser variables):

| Role / token | Color |
|---|---|
| Purple / `-data-purple` | #7047EB |
| Blue / `-data-blue` | #568FE9 |
| Green / `-data-green` | #36B78B |
| Amber / `-data-amber` | #E9AA49 |
| Rose / `-data-rose` | #E76B81 |
| Cyan / `-data-cyan` | #32B9C5 |
| Light purple / `-data-light-purple` | #9474ED |
| Neutral / `-data-neutral` | #D6DAE6 |
| Light rose / `-data-light-rose` | #F19AA9 |

These accents belong to charts/KPI icons, not a replacement product palette. Results bins use rose, amber, purple, green in ascending score order; valid scores use green and missing scores neutral. Learning correct/remainder use green/rose; completed participation uses purple/neutral. Student activity uses stable colors keyed by student ID, with email and numeric labels as the primary identification.

`AnalyticsComponents` supplies `.analytics-kpi`, `.analytics-panel`, `.analytics-icon-tile`, donut with text legend, native BarChart, responsive `Panels`, empty visualization and `.analytics-progress`. `.analytics-kpi-value` is27px bold (18px for long no-data messages), titles26px, section17px, body13–14px. Content padding24px, gap16px, panels radius10px, controls radius8px/height38px. KPI TilePane uses four columns from850px available width, otherwise two; pixel rounding leaves room for all four tiles. Chart pairs stack below850px. Donut geometry uses a single fixed178px coordinate plane; slices share the same center and legend values cannot shrink into ellipses. Legends stack below the ring when their available width is below430px.

Native charts have white backgrounds, light grid lines, labeled axes/values/tooltips and no animation. Each donut has a sample count/percentage and textual legend; zero denominators produce an explicit empty chart. Numeric TableView columns and the full data table provide an alternative to color. Activity is a virtualized native horizontal bar list: default10,20 or all; count metrics scale to the visible maximum, accuracy uses a fixed0–100% scale. No 3D, browser chart framework or added dependency.

Tables use lavender headers,48px rows, numeric sorting and null-last score/accuracy sorting in either direction; search only changes table/activity rows, never the cohort KPI. Hover/selection/focus and flat ComboBox, DatePicker, popup/calendar, progress and dialog rules remain scoped. Full email tooltips cover constrained columns. `.analytics-detail` uses a420px results drawer, docked at workspace1250px or overlay below it, with its own scroll; Enter opens and Escape closes without replacing the table/filter snapshot.

A class with no summary members uses one compact empty state under the KPI row; it does not render repeated empty charts/lists. Every class/assignment change clears old aggregates before loading; request epochs discard late responses and callbacks after navigation. Read errors offer retry; write uncertainty does not offer blind retry, including after closing/reopening: the affected assignment requires a fresh catalog GET first. Publication dates are independent, use local timezone and strict calendar validation; unchanged timestamps preserve original seconds. Server ACK is required before success. These presentation components do not define release eligibility, scoring or membership rules.

Native evidence and pending owner visual acceptance: [Results](docs/v2/task009d-results/IMPLEMENTATION_RESULTS.md), [Learning analytics](docs/v2/task009e-learning-analytics/IMPLEMENTATION_RESULTS.md). Actual membership-episode scope differs from the requested latest-episode restriction; see the learning report. Neither dashboard is marked OWNER VISUAL APPROVAL PASS.


## TASK009F — Premium Education Analytics Workspace / Overview

Question Bank V1 remains the approved foundation. Overview opts into `.qa-design.analytics-workspace.overview-workspace`, loading base `quizai-design.css`, then `analytics.css`, then `overview.css`. No global theme or sidebar redesign. It is an Operate surface with an expressive welcome region and factual, restrained data panels.

`DashboardComponents` supplies a204px desktop welcome region (154px narrow, decorative artwork hidden), native Canvas artwork, section headers, task/assignment rows, native shortcut buttons and a4/2-column KPI grid. Artwork is locally authored flat geometry: QuizAI laptop/checklist, books and plant; no raster dependency or external licensing. Hero gradient is limited to #F0E9FF→#E6DCFF; all chart/UI colors retain V1 and009D/E visualization tokens. Hero title30px, KPI32px, section17px, body13–14px, secondary12–13px; content padding24px, gap16px, panels12px, controls8px/38px. Primary icons use white stroke; native hover/armed/focus are explicit.

The composition is welcome→four KPI→assignment-status/difficulty charts with action queue→deadline-ordered assignments and selected-results spotlight→selected-class practice and shortcuts. Charts/action queue share a three-region row from1300px content width; chart pairs stay side by side from850px and otherwise stack. KPI grid uses4 columns from850px and2 below. Deferred parent/ScrollPane relayout after content-width change prevents retained row heights; native geometry assertions protect hero/KPI/chart gaps.

Counters only use actual owner-scoped responses. Question scope is one latest version per questionId, not historical version count. Assignment groups are exclusive UI-derived draft/upcoming/open/ended, with a session-local HTTP Date reference plus monotonic elapsed time; a one-second lightweight check rerenders time views only when states change. At reference expiry or missing header, timed counts become unknown and the chart shows stored states. This is presentation, never a deadline/security authority.

Four independent catalog reads per load/refresh; no all-class/all-assignment result fanout. Results/study summary load only selected scopes, reuse TeacherAnalyticsModel and respect null/0 and weighted accuracy. Closing stops the timer, invalidates async callbacks and releases session-local aggregates. Native typed analytics handoff retains selected IDs even through a failed catalog load/retry. Missing historical trends, unsupported question types, preparation percentages and publication eligibility are omitted.

[Mapping](docs/v2/task009f-overview-dashboard/REST_MAPPING_AND_PLAN.md), [native screenshots](docs/v2/task009f-overview-dashboard/SCREENSHOTS.md), [visual self-review89/100 and pending owner approval](docs/v2/task009f-overview-dashboard/VISUAL_REVIEW.md). This score is an implementation self-review, below the internal90 target, not an acceptance verdict.

## TASK-010A/B — Student private study components

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains the foundation. Student practice/library/player/results opt into `.qa-study` and `student-study.css`, loaded after the existing Client theme. This is a local implementation of the same V1 palette/type/spacing, with no Client→Admin dependency or global/sidebar theme replacement. Teacher source and palette remain unchanged. Student owner approval is pending.

`StudentStudyComponents` provides native text/button/panel/empty/loading primitives, responsive KPI grids, chart pairs, Arc donuts, compact result rings and authored Canvas checklist/books artwork. Hero alone uses a restrained lavender→cyan gradient. Title27px, hero/KPI30px, section18px, body13–14px, supporting text12–13px; page padding24px, panels16px, gaps12/16px, radius12/14px, button/input height38px and radius8px. Native button/toggle/input/combo popup/radio/TableView/ScrollPane/TitledPane/progress/dialog subnodes have scoped flat states. Dialogs explicitly load the stylesheet and theme token context rather than depending on the owner Scene.

Practice is a progress/continuation/history dashboard. Personal quizzes is a library, never a second copy of that dashboard or the Documents form. Library cards use stable decorative color by ID, without fabricated subject/date/source metadata. Grid has4 columns above1400px body width,3 above900px, otherwise2; list mode uses horizontal rows. Empty library omits filters/view controls with no data and keeps creation visible on a1024×720 Stage.

KPI grids use4 columns from850px and2 below. Dashboard chart panels share a row from850px and stack below. Library creation remains in the header; its secondary introduction is hidden below800px body width so the first row's practice actions remain visible at1024 Stage. Layout reacts to the actual workspace width after sidebar; deferred parent relayout prevents stale heights after resize. Charts have integer counts, tooltip/value labels, numeric legends and explicit history/timezone scope. Empty history omits empty charts. Native charts have no animation. No streak, XP, mastery or unsupported trend is implied.

The player has one question, a stable wide navigator from1000px workspace width and a collapsible narrow navigator. Separate node containers avoid skin/reparenting loss. Navigator and question areas scroll independently; the footer sits outside both. Options use radio/card selection, focus and completed-only correctness labels. Green navigator means server-confirmed answered state, not correctness. Results use a compact112px ring beside canonical aggregate text, followed by read-only question review and explicit AI explanation/recovery.

Interaction truth is part of the design: only server ACK permits “Đã lưu”; pending/unknown answers keep the last confirmed option and block completion. Unknown start/complete/AI requests expose a read/reconciliation path rather than a decorative retry. Search/filter/view/outer-scroll context survives within the mounted workspace. Successful answer ACK restores focus when the learner has not moved questions; primary controls have distinct hover/armed and outer focus-ring states. History ordering uses the toolbar's actual timestamps, not lexical sorting of formatted dates. Coalesced width callbacks rebuild library cards only when the column count changes, retaining controls during ordinary resize. No new data persistence, API client or dependency was added.

[Practice implementation](docs/v2/task010a-student-practice/IMPLEMENTATION_RESULTS.md), [library implementation](docs/v2/task010b-personal-quizzes/IMPLEMENTATION_RESULTS.md), [native images and visual self-review90/100](docs/v2/task010a-student-practice/VISUAL_REVIEW.md). Self-review and fixture regression do not imply owner approval or live DEV/TEST/Gemini verification.

## TASK-010C/D — AI Learning Studio and Tutor

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains binding. Documents and Tutor extend `.qa-study` with opt-in `.learning-studio`, loading `student-study.css` then `learning-studio.css`. There is no global theme/sidebar change or Client→Admin dependency. Student owner visual approval remains pending.

Document Studio uses a compact V1 hero with native Canvas artwork and two import actions, three factual metadata totals, virtualized library and60/40 generator pair. The pair stacks below900px body width; a narrow header action reaches the generator without squeezing fields. Feedback scrolls into view only after explicit generation. Count uses a90px native Spinner and compact5/10/15/20 presets; segmented difficulty reuses Student selection states. Upload/paste inputs belong in owned DialogPanes, not a large permanent text form on the page.

File accents are PDF#B42332/#FCE5E7, DOCX#3974D6/#E4EEFF, TXT#237A35/#E6F5E8 and pasted text#7047EB/#EDE7FF. Abbreviated file marks are20px bold so the pinned DOCX color meets large-text contrast requirements; the full-word pasted-text label is13px. Document and conversation rows size against actual cells, avoiding horizontal overflow. Metadata timestamps and byte sizes come from REST; no invented progress, topic or activity date.

Tutor uses a280px source/history region above1000px workspace width. Below that it becomes a collapsible, scrollable source/history chooser. Chat header and composer stay outside the independently scrolling messages. USER bubbles align right on selected lavender; ASSISTANT bubbles align left on a white surface with QuizAI icon. Native text wraps paragraphs, lists and literal code, with actual message time and copy action. No HTML/JS/URL execution or simulated streaming. Suggested prompts fill the composer; Enter sends and Shift+Enter inserts a newline.

Both workspaces preserve the existing27–28px page title,17–18px section,13–14px body,24px content padding,12/16px gaps,10–14px panel radius and38px control vocabulary. Scoped skins cover list cells, text-area content, spinner arrows, native popups, dialogs and scrollbars. Owned dialogs close and clear private inputs on auth/session teardown. Unknown writes preserve a read/reconciliation guard, while permitting confirmed exit; they are never presented as acknowledged success or automatically retried.

`StudyRoute` carries session-local document/quiz IDs. Document→Tutor preselects a READY PDF without creating a conversation; generate→library filters by exact returned quizId without starting practice. Tutor state is keyed by conversation ID; server history and exact completed-practice question context remain authoritative.

[Document results](docs/v2/task010c-learning-documents/IMPLEMENTATION_RESULTS.md), [Tutor results](docs/v2/task010d-ai-tutor/IMPLEMENTATION_RESULTS.md), [native visual review and self-score90/100](docs/v2/task010c-learning-documents/VISUAL_REVIEW.md). The prior independent reviewer stopped at its usage limit before final verdict; final review is disclosed self-review. No owner/live-runtime approval is implied.


## Student Exams, Classes and Results — TASK-010E/F/G

V1 remains the palette authority. Scope is `.qa-study.student-experience`; no Admin or global Student theme replacement.

- `StudentExperienceComponents`: flat semantic status badge, owned Vietnamese dialog, responsive 3/2/1 content grid, compact narrow hero and factual KPI strip. `StudentStudyComponents` typography, icons, panels, charts and surfaces are reused. Narrow E/F hides duplicate hero actions while the toolbar/header retains the actual action. No decorative gradients on data controls.
- Assigned exam: one question from the immutable snapshot at a time; keys remain server option keys. Answer navigation displays current/pending/confirmed/uncertain state without correctness. Header has monotonic server-based timer/progress; submit/reload/list actions stay in a separate footer. No achievement decoration or AI in the player. Start and submit need explicit confirmation.
- Class library: stable class-ID tint, actual membership timestamp and loaded assignment count; contextual join/leave, no teacher controls. Join code format derives from existing codec; unknown writes require readback and explicit review.
- Official results: published best-score KPI, four disjoint score bins, green/neutral availability donut, virtual table and on-demand attempt dialog. Result dialog reserves usable height before async rows arrive. Numeric toolbar sorting keeps unknown scores last. Counts use integer axes; labels use contrast-safe foregrounds on colored bars and have textual equivalents.
- Private statistics: weighted completed-practice aggregate, correct/remainder donut, 7/30-day chart expressly limited to loaded history, up to ten per-quiz progress groups and virtual history. No mixed official/private score, fabricated time trends or inferred ability.
- `StudentRoute` identifies assignment/class/practice-session handoffs. Direct practice review waits for existing catalog/history initialization, then reads the exact session; it never creates a session. Close/expiry ignores callbacks and clears dialogs. Existing Shell AI restrictions remain active across class/result screens.

Native Stage 1024×720 / 1280×800 / 1920×1080 is checked in `studentExperienceBehaviorTest`. BEFORE/AFTER and acceptance layers live in the task010e/f/g reports; owner approval remains pending.


## Student Shell and Overview — TASK-010H

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 remains the foundation; no palette change. Chrome is scoped `.student-shell`; Overview `.qa-study.student-overview`. A–G content styling remains in its existing workspaces, and Teacher Admin is unchanged.

- Sidebar:248px expanded/72px collapsed, eight unchanged Screen identities grouped by purpose. White surface; selected lavender #EDE7FF/text #5930C9; hover #F0EBFF; full focused border rather than a decorative accent stripe. Nav labels13px, group labels11px, rows42px or40px at short heights. Keyboard focus, full accessible names and tooltips survive collapse. Avatar is derived from real email; account/footer clears on auth/logout. One actual logout action lives in the footer.
- Shell:64px breadcrumb topbar, actual destination title14px, no duplicate large global title/account/logout row. Collapse changes existing node widths/text only; it never replaces content, creates a session or resets timers/revisions.
- Overview: padding24/gap16, hero30px, four KPI at ≥850px available width or two below. Focusable native KPI regions implement Enter/Space/mouse and accessible FIRE, avoiding Button-graphic sizing artifacts. Values30px, unknown/empty messages18px; no fake zero while loading/error. Deferred layout plus native containment/gap assertions protects row reflow.
- Overview panels:61/39 at ≥900px available width; narrow stacking keeps exam/continuation before charts. Five independent metadata reads provide bounded actionable exam rows, exact practice continuation,7-day loaded-history chart, correct/remainder donut, released official results and recent document metadata. Empty accounts get onboarding instead of empty charts. Native Canvas laptop/books artwork and LineIcon vectors add no bitmap dependency.
- Chart/source semantics: integer count axis, animation off, text/tooltip/accessibility equivalents, explicit50-history/100-catalog scopes, private weighted accuracy separate from official best scores. File accent colors remain the existing PDF/DOCX/TXT/text tokens.
- Typed StudentRoute optionally carries exact attemptId and initial results tab while preserving previous constructors. Document handoff selects an existing catalog ID. All shortcuts use existing guarded workflows and perform no writes merely by navigation.

Source: `css/student-shell.css`, `css/student-overview.css`, `StudentOverviewComponents`, `StudentOverviewWorkspace`, `StudentOverviewModel`, Sidebar/Shell controllers. H reports: [implementation](docs/v2/task010h-student-overview-sidebar/IMPLEMENTATION_RESULTS.md), [native screenshots](docs/v2/task010h-student-overview-sidebar/SCREENSHOTS.md), [review](docs/v2/task010h-student-overview-sidebar/VISUAL_REVIEW.md). Self-review90/100; independent recommendation91/100; owner visual approval pending.


## TASK-011 account surfaces

Authentication now uses full-window native two-column purple branding and a light labeled form. Sidebar/topbar are hidden and unmanaged until authentication succeeds. Student and Teacher keep module-local FXML/controllers/CSS and role-specific native Canvas artwork. `account.css` scopes Segoe UI14, hero36/form28,46px fields,44px actions, V1 purple/white/lavender states. Profile uses an initial avatar, confirmed user data, bounded1180px two-column content and owned shield/password dialogs. No contact verification badges, disk secrets or avatar uploads. Native fixtures and screenshots live in docs/v2/task011-account-identity; owner visual approval pending.

Teacher AI authoring (2026-12-13 follow-up): two native steps, setup then automatic review on preview ACK. Show answers in compact white rows with purple correct-answer tint and explicit text. Keep review statistics, bulk confirmation and a sticky Save reason visible; edits reset confirmation. Local confirmation never substitutes for backend per-version approval ACK. No explanation UI without a supported field.

TASK-015 assignment (2026-12-14): three native steps, bounded1240 setup at65/35 or stacked on narrow windows, fixed footer. Distinguish opening, global close and per-attempt duration. Lavender selected presets, collapsed custom controls and one owned24-hour clock dialog with exact minute Spinner. Publication uses the existing dialog, actual V6 timestamps and retained historical schedules. Admin toast is a top-right Popup overlay with close/fade and resize anchoring; persistent helpers remain. Terminal Student results use an860px bounded panel, confirmed aggregate score or waiting state, refresh and backend-authorized review. Native evidence and owner acceptance are separate in docs/v2/task015-assignment-publication-ux.
