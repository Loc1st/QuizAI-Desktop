# QuizAI Desktop design system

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
