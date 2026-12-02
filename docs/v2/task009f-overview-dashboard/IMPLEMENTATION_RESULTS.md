# TASK-009F — Teacher Overview Dashboard

Ngày:2026-12-02. QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1.

## Kết quả bàn giao

Đã triển khai source JavaFX thật cho Tổng quan sau đăng nhập, kế thừa hai ảnh owner cung cấp và V1. Hero có3 điều hướng thật và native artwork;4 KPI; status/difficulty charts; việc cần xử lý; tối đa5 bài theo hạn; selected-assignment results; selected-class self-study;6 shortcut.

| Cổng kiểm tra | Kết quả |
|---|---|
| Functional regression | PASS —8 Admin tasks yêu cầu/có liên quan + common check |
| Visual self-review |89/100; đã mở ảnh native3 sizes và sửa lỗi trọng yếu; chưa xác nhận đạt mục tiêu nội bộ90 |
| HTTP fixture | PASS — native JavaFX + loopback REST, không phải backend E2E |
| Real DEV GUI | NOT VERIFIED — không chạy với backend/tài khoản DEV thật |
| Real TEST DB | NOT VERIFIED — không chạy PostgreSQL TEST thật |
| Gemini | NOT RUN — không bật hoặc gọi provider |
| Owner visual approval | PENDING — chủ dự án trực tiếp nghiệm thu |

[REST mapping và kế hoạch trước code](REST_MAPPING_AND_PLAN.md) · [Visual review đối chiếu comp](VISUAL_REVIEW.md) · [BEFORE/AFTER và kích thước](SCREENSHOTS.md).

## Dữ liệu và request budget

Bốn GET độc lập mỗi load/refresh: classes, saved quizzes, assignments, latest teacher questions. Sau đó chỉ một results GET cho bài đang chọn và một study-summary GET cho lớp đang chọn; không tự chọn scope, không fanout theo từng class/assignment/question. Các hàng bài giao chỉ dựng5 node; không có kết quả toàn bộ assignments hoặc GET question history/catalog topics trên Overview. Những request của trang đích sau điều hướng vẫn thuộc luồng của trang đó.

Mỗi API loading/error/retry riêng; số chưa tải là… hoặc—, không dựng0 giả. Epoch chặn response scope cũ, view active guard chặn response sau rời màn; logout đóng view, dừng timer và bỏ aggregate khỏi UI. Refresh giữ scope còn hợp lệ, khóa double click catalog. Không có POST/PUT khi xem dashboard. Lệnh ghi duy nhất trong fixture overview là login/logout phục vụ lifecycle, không tạo quiz/assignment/questions.

KPI classes đếm distinct ACTIVE class IDs; quizzes đếm distinct quiz IDs đã lưu. Câu chờ duyệt, thiếu phân loại và difficulty đều một latest version cho mỗi questionId, không lặp history. DRAFT questions không đồng nghĩa quiz draft. Assignment DRAFT/Sắp mở/Đang mở/Đã kết thúc là nhóm độc lập theo stored status và opensAt≤reference<closesAt, không tạo database enum hoặc kết luận sinh viên đang thi/đã chấm.

HTTP Date của response authenticated thành công được giữ riêng trong Session và suy ra giờ bằng System.nanoTime; response chậm≥10s/Date lỗi không dùng, reference hết hạn sau5 phút. Không đổi request payload, endpoint, header xác thực, auth decisions hoặc REST contract. Metadata accessor chỉ phục vụ hiển thị. Callback so identity session để response cũ không cập nhật reference mới. HTTP Date có độ phân giải giây và độ trễ mạng; không dùng nó thay server deadline authority. UI kiểm tra thời gian mỗi giây, chỉ dựng lại time views khi nhóm trạng thái thay đổi, không gọi API. Thiếu/hết hạn reference: timed KPI— và chart chỉ thể hiện DRAFT/đã giao, hướng dẫn làm mới.

Results dùng TeacherAnalyticsModel: bestScore không null,0 là điểm thật, ×10 một lần, average chỉ trên người có điểm; không gọi là tỷ lệ nộp. Practice dùng weighted SUM(correct)/SUM(total), zero total→Chưa có dữ liệu. Giữ đúng contract009E: thành viên hiện tại, completed sessions trong các episode hợp lệ, không đổi thành latest-episode-only. Không đọc tài liệu/đề/câu trả lời/chat riêng của sinh viên.

## Khác biệt với ảnh thiết kế

Không có timestamp tạo/cập nhật đầy đủ hoặc lịch sử sự kiện, nên bỏ growth chips,7-day trend và activity timeline. Không dùng question-type pie ngoài MCQ scope, thay bằng difficulty. Không có chuẩn “tiến độ chuẩn bị75%”, quiz draft semantics hoặc publication backlog eligibility nên không dựng các metric đó. Bài theo hạn closesAt được đặt tên đúng, không gọi recent theo createdAt.

Hero dùng native flat vector tự tạo thay minh họa3D; ở1024 ẩn artwork trang trí để bảo toàn chữ/nút, KPI2 cột và chart xếp dọc. Ở1280 giữ4 KPI,2 chart ngang và action queue phía dưới; ở1920 chart/chart/action queue ngang, lower rows cân đối. Một số thông tin cần scroll, không ép font nhỏ hoặc giấu CTA. Shell/sidebar giữ nguyên; chỉ shell title tránh lặp page title.

Visual self-review89/100 chưa đạt mốc90 nội bộ: artwork đơn giản hơn comp, hero rộng còn khoảng thoáng, mật độ1280 chưa cô đọng bằng reference. Đã thực hiện các vòng refinement có căn cứ thay vì nâng điểm hoặc lặp vô hạn. Không tuyên bố fidelity pixel-perfect hay owner approval.

## Kiểm thử thực tế

Java21 Temurin21.0.13, JavaFX21.0.9, Gradle Wrapper giữ nguyên. Lệnh full regression cuối **exit0 / BUILD SUCCESSFUL2m10s**,19 actionable tasks:

```powershell
./gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-common:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest :quizai-admin:analyticsDashboardBehaviorTest :quizai-admin:overviewDashboardBehaviorTest --continue --console=plain
```

| Task / scenario | Kết quả |
|---|---|
| Admin build/check | PASS;14 JUnit,0 failure/error/skip |
| Common check | PASS;33 JUnit,0 failure/error/skip; thêm session-scoped Date/logout test |
| Overview model tests |4 PASS: exclusive time boundary/open inclusive-close exclusive; no clock; latest-version dedup/pending/classification; bounded deadline ordering |
| javafxSmokeTest | PASS,7/7 native FXML/startup/render |
| guiBehaviorTest | PASS, TASK007/008/PDF/builder/version/order/guards/assignment/summary |
| authoringWorkflowBehaviorTest | PASS, catalog/MCQ/version/approval, multi-subject Builder và one-subject Assignment, cancel/unknown-write/PUBLISHED ACK, keyboard dialogs |
| bankBrowseBehaviorTest | PASS,009A scope/search/metadata/history/refresh/navigation |
| analyticsDashboardBehaviorTest | PASS,009D/E score bins/null/0/weighted accuracy/stale/error/release ACK/unknown guards |
| overviewDashboardBehaviorTest | PASS,4+2 request budget, KPI, pending/unclassified, scopes/refresh/stale/error/retry, no-data/no-quiz, exact results/summary handoff, failed initial context retry, idle close boundary/no extra GET, shortcuts/KPI, logout/relogin and3 sizes |

47 JUnit PASS tổng cộng Admin+Common. Unit math được viết trước implementation, lượt RED do model/accessor chưa tồn tại, sau implementation GREEN. Typo tên phương thức test lúc đầu đã sửa về listClasses thật, không thay business assertion. Native first fixture thiếu /versions của trang Builder đích và chưa đợi destination busy trước Back; cập nhật fixture/await để kiểm tra đúng navigation, không thay source Builder hoặc bỏ assertion.

Lịch sử full-suite: lượt đầu2m24s FAILED do guiBehavior locator cũ chờ “Không gian giảng dạy” và authoring process exit-1073740791/NTSTATUS0xC0000409 sau khi đã in scenario PASS. Không coi lượt đó PASS. Locator sang #overview-dashboard vẫn xác minh login→Overview; toàn bộ business guards phía sau giữ nguyên. Native exit crash chưa xác định nguyên nhân; rerun đầy đủ sau đó PASS2m10s, không vô hiệu hóa test hay thêm JVM workaround. Sau full run chỉ bổ sung native KeyEvent SPACE trên KPI đã focus, giữ assertion điều hướng Bank; overviewDashboardBehaviorTest rerun PASS25s/exit0. Source application không đổi sau full run. Đây là JavaFX event dispatch, không phải bằng chứng physical keyboard.

Hai phát hiện code review độc lập đã sửa: idle time views phải cập nhật qua boundary/expiry/late Date; initial analytics context phải giữ ID đến catalog success, kể cả Retry. Native regression xác minh cả hai. Bộ response cũ không ghi đè scope mới. Refresh/preview/navigation không tạo dữ liệu.

Ba lỗi checksum CRLF lịch sử vẫn ghi riêng, không chạy lại server suite hoặc sửa expected checksum/migrations/archive: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Admin/Common PASS không phải full repository/backend PASS.

## File đã sửa trong nhiệm vụ này

| File | Vai trò |
|---|---|
| quizai-admin/.../controllers/TeacherOverviewWorkspace.java | Mới, async sections/layout/scope/lifecycle/time views |
| quizai-admin/.../controllers/TeacherOverviewModel.java | Mới, pure aggregates/time/deadline ordering |
| quizai-admin/.../components/DashboardComponents.java | Mới, hero/Canvas artwork/KPI grid/task/section/shortcut |
| quizai-admin/src/main/resources/css/overview.css | Mới, scoped premium overview skin/states |
| TeacherWorkspaceController.java | Overview dispatch và lifecycle; không thêm overview business vào assignment |
| ShellController.java | Typed class/assignment analytics handoff, minimal shell title change |
| TeacherAnalyticsWorkspace.java | Optional initial scope và giữ qua initial catalog Retry; không redesign009D/E |
| quizai-common/.../api/QuizApiClient.java | Read-only session HTTP Date presentation estimate, không đổi auth semantics |
| QuizApiClientTest.java | Date/auth session/logout regression |
| TeacherOverviewModelTest.java |4 new unit tests |
| OverviewDashboardBehavior.java | Mới, actual Shell login/navigation và HTTP fixtures/screenshots |
| QuizBuilderBehavior.java | Một locator login-landing cập nhật sang overview ID; business assertions giữ nguyên |
| quizai-admin/build.gradle | overviewDashboardBehaviorTest task; không dependency mới |
| DESIGN.md / docs/v2/CURRENT_STATUS.md | Component contracts và checkpoint |
| docs/v2/task009f-overview-dashboard/ |4 báo cáo, trước/sau và2 owner reference PNG chỉ dùng tài liệu |

Đường dẫn .../controllers và .../components nằm trong quizai-admin/src/main/java/com/quizai/admin/ui; common API tại quizai-common/src/main/java/com/quizai/common/api. Working tree còn các thay đổi009A/B/C/D/E từ trước; bảng này không nhận chúng là thay đổi009F. PRODUCT.md, base CSS, theme.css, sidebar/FXML không cần thay đổi.

## Skills và công cụ thực sự dùng

Impeccable local4.12.1: đã xác minh command table; critique đối chiếu ảnh, shape/layout quyết định vùng và responsive, colorize/typeset/bolder cho hero/KPI/chart, distill/clarify bỏ dữ liệu không chứng minh và sửa copy, delight cho hover/focus/giữ scope, harden/optimize cho partial errors/epochs/request budget, adapt/polish/audit qua ảnh native/bounds. Đây là một workflow, không phải13 phiên hoặc13 CLI runs. Context đã nạp trong phiên trước; không chạy lại, không doctor/init/hooks/web detector.

Superpowers đã đọc các khả năng installed: brainstorming/writing-plans cho tách vùng/mapping/plan trong brief đã được owner phê duyệt, TDD cho math/transport, systematic debugging cho layout/cache và test failures, executing-plans/verification cho triển khai inline và đọc kết quả, requesting-code-review cho một agent review read-only phạm vi009F. Không có subagent triển khai trùng lặp. Quyền triển khai/no-commit từ user giữ ưu tiên so với các bước approval/commit mặc định của skill. Metadata công cụ/plugins hiện có đã được xem; không cần plugin dịch vụ ngoài, không tải/cài thêm hoặc gọi provider.

## Giới hạn và dừng nghiệm thu

Chưa kiểm thử backend DEV, PostgreSQL TEST, physical keyboard/assistive technology/DPI khác. Native KeyEvent không chứng minh bàn phím vật lý. Overview Date expiry/unknown presentation có source guard; không chạy idle5 phút thật để chứng nhận đồng bộ thời gian mạng. Không benchmark production hàng chục nghìn câu; request count được chặn, response size vẫn theo API list hiện có.

Không backend/database/schema24 bảng/migrations/REST changes; không scoring/membership/release/snapshot/HMAC changes, Gemini/reset/stash/revert/commit/push. Không secrets, .agents, logs hoặc build output trong tài liệu bàn giao/Git staging. Source/ảnh legacy009A–E được giữ; regression có thể tái sinh các ảnh fixture AFTER của task cũ như task vốn thực hiện. Dừng tại TASK009F để chủ dự án nghiệm thu.
