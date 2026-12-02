# TASK-009E — Learning analytics dashboard

Ngày:2026-12-02. **QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1**.

## Kết quả

Đã triển khai Thống kê học tập bằng JavaFX native, tách số liệu luyện tập khỏi điểm assignment. FUNCTIONAL REGRESSION: PASS. VISUAL REVIEW: đã mở và đánh giá ảnh render. **OWNER VISUAL APPROVAL: PENDING**. REAL DEV GUI/REAL TEST DB chưa nghiệm thu.

## Mapping và giới hạn membership quan trọng

[Mapping REST trước triển khai](REST_MAPPING_AND_PLAN.md). Dashboard chỉ đọc danh sách lớp hợp lệ và `GET /api/classes/{classId}/study-summary`. Fields đã xác minh: studentId,email,completedSessions,totalQuestions,correctAnswers,accuracy. Không truy cập private documents/quizzes, raw practice answers, AI chat hoặc PostgreSQL từ JavaFX.

**Khác biệt với yêu cầu “chỉ membership episode hiện tại”:** SQL thực tế trong `V2StudySummaryService` trả thành viên đang thuộc lớp, nhưng cộng completed practice trong các khoảng membership hợp lệ, qua EXISTS bất kỳ episode phù hợp. Không chỉ giới hạn episode mới nhất. Response aggregate không có episode/timestamps để UI lọc lại. UI ghi rõ “Thành viên hiện tại; lượt hoàn thành trong các đợt tham gia lớp”. Không thay backend hoặc tuyên bố đã đáp ứng latest-episode-only. Nếu cần nghĩa đó, phải có yêu cầu mở rộng/điều chỉnh contract riêng được duyệt.

## Phép tính và dữ liệu

| Chỉ số | Quy tắc |
|---|---|
| Tham gia | completedSessions>0 / tổng thành viên response |
| Lượt hoàn thành | SUM(completedSessions) |
| Câu đã luyện tập | SUM(totalQuestions) |
| Tỷ lệ đúng tổng hợp | SUM(correctAnswers)/SUM(totalQuestions); tổng câu0→Chưa có dữ liệu |
| Donut kết quả | correctAnswers xanh; totalQuestions−correctAnswers hồng, nhãn Còn lại |
| Donut tham gia | Có completedSessions>0 / chưa có lượt hoàn thành |
| Bảng và activity | Individual accuracy từ response, null khác0%; metric số lượt/số câu/tỷ lệ |

Không lấy trung bình accuracy cá nhân. Không gọi phần còn lại là toàn bộ câu sai (có thể gồm bỏ trống), không suy diễn online/chăm chỉ/năng lực. Fixture24 thành viên:20 có lượt hoàn thành,60 sessions,624 câu,401 đúng,223 còn lại,weighted accuracy64.3%; participation83.3%. Đây là aggregate fixture có nhãn, không phải seed hoặc dữ liệu thật được chèn vào DEV.

## Giao diện và tương tác

Header chọn lớp, refresh thống kê, search sinh viên, xóa tìm kiếm và reload danh sách lớp. Bốn KPI; hai donut có số lượng/tỷ lệ/legend; hoạt động dạng thanh ngang native ListView ảo hóa và bảng chi tiết TableView. Tên/email có tooltip; status/numeric labels bảo đảm không phụ thuộc duy nhất vào màu.

Activity chuyển chỉ số và sort tăng/giảm hoặc email, mặc định10 người,20 hoặc toàn bộ. Màu ổn định theo studentId. Thanh số lượt/số câu theo max trong tập hiện ra; thanh accuracy luôn theo0–100%. Null accuracy không được vẽ thành kết quả0;0% thật vẫn hiển thị0%. Bảng numeric sort, null-last accuracy, progress và số đúng/tổng để đối chiếu.

Search chỉ lọc table/activity; KPI/donut giữ nguyên toàn lớp và có scope text. Không chọn lớp tùy ý. Đổi lớp/refresh ẩn số liệu cũ ngay, latest-request guard bỏ response trễ. Loading, lớp không có thành viên, có thành viên nhưng chưa có lượt hoàn thành, no search results, no classes,503/retry được phân biệt. Không có POST/PUT khi đọc/lọc/chuyển metric.

## Visual review và khác biệt

BEFORE là summary dạng card đơn giản/control cũ, không có chart hoặc KPI, phần trăm dài khó quét. AFTER dùng V1 white panels/lavender background, title26px, section17px, body13–14px, padding24/gap16/radius10.1280/1920 có4 KPI và2chart ngang;1024 KPI2 cột và chart xếp dọc, cuộn để đến activity/table. Header không che thao tác, bảng có scroll riêng cho nhiều thành viên. Lớp không có thành viên chỉ hiện KPI và một empty state gọn, không lặp nhiều chart/list trống.

Đã mở các ảnh3 kích thước cùng ảnh table/empty/loading/error. Sửa từ quan sát native: donut không đồng tâm, legend cắt số, KPI xuống3+1, table header dư padding và null text bị ellipsis tại1024. Không dùng detector HTML/CSS. Functional PASS được tách khỏi visual review; chưa có owner approval.

Không bổ sung đồ thị theo ngày/tuần/tháng, môn/chương, thời gian học hoặc AI usage vì REST không có field. Không tạo mức độ thành thạo hoặc xếp hạng năng lực.24 rows fixture kiểm tra default10 và all bằng virtualization; chưa benchmark tải production hàng chục nghìn thành viên. Phạm vi latest membership episode chưa thể nghiệm thu như mô tả ở trên.

## Ảnh BEFORE/AFTER

BEFORE3 ảnh source cũ giữ riêng [before/](before/). AFTER có toàn bộ shell/sidebar và nhãn fixture:

| Trạng thái |1024×720|1280×800|1920×1080|
|---|---|---|---|
|Tổng quan|[1024](after/learning-overview-1024x720.png)|[1280](after/learning-overview-1280x800.png)|[1920](after/learning-overview-1920x1080.png)|
|Bảng chi tiết, đã cuộn|[1024](after/learning-activity-table-1024x720.png)|[1280](after/learning-activity-table-1280x800.png)|[1920](after/learning-activity-table-1920x1080.png)|
|Không khớp tìm kiếm|[1024](after/learning-no-result-1024x720.png)|[1280](after/learning-no-result-1280x800.png)|[1920](after/learning-no-result-1920x1080.png)|
|Đang tải, ẩn dữ liệu cũ|[1024](after/learning-loading-1024x720.png)|[1280](after/learning-loading-1280x800.png)|[1920](after/learning-loading-1920x1080.png)|
|Lớp không có thành viên|[1024](after/learning-no-members-1024x720.png)|[1280](after/learning-no-members-1280x800.png)|[1920](after/learning-no-members-1920x1080.png)|
|Chưa có lượt hoàn thành|[1024](after/learning-zero-practice-1024x720.png)|[1280](after/learning-zero-practice-1280x800.png)|[1920](after/learning-zero-practice-1920x1080.png)|
|Lỗi mạng/HTTP|[1024](after/learning-error-1024x720.png)|[1280](after/learning-error-1280x800.png)|[1920](after/learning-error-1920x1080.png)|
|Không có lớp|[1024](after/learning-no-classes-1024x720.png)|[1280](after/learning-no-classes-1280x800.png)|[1920](after/learning-no-classes-1920x1080.png)|

BEFORE: [1024](before/learning-1024x720.png), [1280](before/learning-1280x800.png), [1920](before/learning-1920x1080.png).

## Kiểm thử và môi trường

Java21 Temurin21.0.13, JavaFX21 native trên Windows. Lần regression đầy đủ cuối: exit0, **BUILD SUCCESSFUL trong1m29s**,16 actionable tasks; sáu task bắt buộc cùng một task dashboard mới đều PASS:

```powershell
./gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest :quizai-admin:analyticsDashboardBehaviorTest --continue --console=plain
```

| Kiểm tra | Kết quả thực tế |
|---|---|
| Admin build / check | PASS;10 JUnit,0 failures/errors/skips (5 analytics mới,3 assignment selection,2 bank) |
| javafxSmokeTest | PASS,7/7 FXML và khởi động/render native |
| guiBehaviorTest | PASS; lớp/bank, MCQ2–10, PDF fixture, quiz editor/version/approval, assignment/recipient/time/publish và summary |
| authoringWorkflowBehaviorTest | PASS; catalog create/reuse,3 câu/2 chương, exact-version approval/order, multi-subject quiz, assignment-only one-subject, preview/cancel/reconciliation/PUBLISHED ACK, keyboard Enter/Escape |
| bankBrowseBehaviorTest | PASS; subject/chapter/search/difficulty/chips, history, exact-version navigation, empty/loading/error,3 sizes |
| analyticsDashboardBehaviorTest | PASS; native dashboards, math boundaries/null0, search/sort, details, release ACK/rejection/unknown, empty/error/retry và stale responses |
| Functional regression | PASS, tách biệt đánh giá hình ảnh |
| HTTP fixture | PASS — native JavaFX gọi isolated loopback HttpServer, fixture có nhãn trên shell và email @fixture.invalid |
| Real DEV GUI | NOT VERIFIED — chưa chạy với tài khoản/cấu hình backend DEV thật |
| Real TEST DB | NOT VERIFIED — chưa kiểm thử runtime PostgreSQL TEST thật |
| Gemini | NOT RUN — không bật hoặc gọi provider; AI-positive regression chỉ là HTTP fixture |
| Owner visual approval | PENDING — chỉ chủ dự án có quyền duyệt |

Lịch sử kiểm tra được giữ trung thực: lần native đầu phát hiện sort giảm dần đưa điểm null lên trước và empty assignment sau refresh chưa đúng; source đã sửa. Test harness ban đầu nhận ProgressBar là ProgressIndicator loading, nay loại ProgressBar khỏi phép kiểm tra spinner. Một lượt chạy cả bộ thất bại ở `AuthoringWorkflowBehavior.openBuilder` do lookup ô tìm kiếm cũ trả null trong capture cuối; rerun nguyên trạng PASS47s và lần toàn bộ sau đó PASS. Chưa xác định được nguyên nhân sự kiện thoáng qua này; không đổi assertion hoặc source Builder để che lỗi.

Sau full regression, tiếp tục polish copy tiếng Việt, padding/wrap header/ô tỷ lệ, empty state không có thành viên và guard công bố chưa rõ kết quả. Build/check/guiBehaviorTest/analyticsDashboardBehaviorTest sau phần wrap/empty PASS32s. Bổ sung guard không mở lại release editor chưa đối chiếu; kết quả chạy cuối được ghi ở phần hoàn thiện bên dưới. Không chạy lại backend hoặc full repository suite không liên quan.

Ba lỗi checksum CRLF lịch sử được ghi nhận riêng: `FullSchemaSourceContractTest`, `P2ASourceContractTest`, `LocalDatabaseDeploymentTest`. Không chạy lại server suite, không đổi expected checksum, migrations hoặc bytes archive. Admin PASS không có nghĩa toàn repository/backend PASS.

## Kích thước và cách chụp

PNG là snapshot Scene của **Stage native đang hiển thị**, bao gồm toàn bộ shell/sidebar; không dựng lại bằng HTML hoặc mockup. Viền/titlebar hệ điều hành không nằm trong Scene PNG. Tên file ghi kích thước Stage, kích thước PNG/Scene nhỏ hơn do window decorations:

| Stage | Scene / PNG | Workspace rộng | Body content rộng khi có scrollbar | Content trong padding24px |
|---|---|---|---|---|
|1024×720|1008×681|770px|761px|713px|
|1280×800|1264×761|1026px|1017px|969px|
|1920×1080|1904×1041|1666px|1657px|1609px|

Shell sidebar238px/topbar80px ở fixture. Body scroll theo chiều dọc; chiều cao nội dung thay đổi theo trạng thái, không phải chiều cao viewport. Ảnh table được đặt vị trí cuộn sau khi resize/layout hoàn tất. Dialog có Scene riêng. Đã mở ảnh native để đánh giá hierarchy, tỷ lệ panel, alignment, type, màu, icon, spacing, density và responsive; không dùng detector web làm bằng chứng.

## Phạm vi an toàn

Không sửa backend/common/API contract, schema24 bảng, migrations, snapshot, scoring, membership, authentication/HMAC hoặc chính sách release. Không truy cập PostgreSQL trực tiếp từ JavaFX. Không reset/stash/revert/commit/push. Không đưa .agents, secrets, runtime logs hay build output vào các thư mục bàn giao. Các thay đổi source009A/B/C đang có được giữ; các behavior tasks vẫn dùng các assertions nghiệp vụ cũ. Dừng tại TASK009D/E để chủ dự án nghiệm thu.

## File source và tài liệu trong TASK009D/E

Các đường dẫn dưới đây là phần thay đổi của nhiệm vụ này; working tree còn có thay đổi009A/B/C từ trước.

| File | Thay đổi |
|---|---|
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherAnalyticsWorkspace.java` | Mới: hai dashboard tách khỏi assignment, filters/epochs, tables/detail, release dialog |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherAnalyticsModel.java` | Mới: aggregate/display thuần, score bins, weighted accuracy, null handling |
| `quizai-admin/src/main/java/com/quizai/admin/ui/components/AnalyticsComponents.java` | Mới: KPI/panel/donut/legend/native bars/progress/responsive/empty |
| `quizai-admin/src/main/resources/css/analytics.css` | Mới: opt-in V1 native visualization/control/table/dialog styles |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherWorkspaceController.java` | Dispatch RESULTS/SUMMARY sang dashboard riêng và lifecycle/leave guard; assignment flow giữ nguyên |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/ShellController.java` | Header shell chung Giảng dạy cho hai màn để tránh lặp title |
| `quizai-admin/src/test/java/com/quizai/admin/ui/TeacherAnalyticsModelTest.java` | Mới:5 JUnit tests |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/AnalyticsDashboardBehavior.java` | Mới: native HTTP fixture behaviors, snapshots BEFORE/AFTER và3 sizes |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/TeacherBehavior.java` | Summary locator sang TableView; giữ kiểm tra2/4/3/.75 và null từ DTO thật của fixture, thêm KPI/privacy assertion |
| `quizai-admin/build.gradle` | Task analyticsDashboardBehaviorTest, không thêm dependency |
| `DESIGN.md` | Visualization palette và reusable components, giữ reference V1 |
| `docs/v2/CURRENT_STATUS.md` | Checkpoint thực tế D/E |
| `docs/v2/task009d-results/REST_MAPPING_AND_PLAN.md` | Mapping REST→KPI/chart/table trước triển khai |
| `docs/v2/task009e-learning-analytics/REST_MAPPING_AND_PLAN.md` | Mapping và discrepancy membership episode |
| Hai IMPLEMENTATION_RESULTS.md + before/after PNG | Báo cáo, số liệu fixture, evidence và giới hạn nghiệm thu |

`PRODUCT.md`, base `quizai-design.css`, theme.css và các FXML không cần thay đổi cho D/E. Base CSS được tái sử dụng; analytics.css nạp sau nó trong scope riêng, không áp dụng theme toàn ứng dụng.


## Kết quả hoàn thiện trên source cuối

`build`, `check`, `analyticsDashboardBehaviorTest`: **PASS, exit0, BUILD SUCCESSFUL20s**,12 actionable tasks sau guard release cuối. Trước đó `guiBehaviorTest` cùng build/check/native analytics PASS32s sau thay đổi empty state và wrap; sáu task yêu cầu cùng analytics đã PASS trong lần full regression1m29s. Không có source application thay đổi sau lần20s này; chỉ cập nhật tài liệu.

Đã mở lại ảnh AFTER native gồm overview ba kích thước, drawer/table, dialog, lỗi và trạng thái thiếu dữ liệu. Có48 PNG AFTER và6 PNG BEFORE cộng cho hai màn; không tính log/build output là bằng chứng bàn giao. OWNER VISUAL APPROVAL vẫn PENDING. Giới hạn membership episode trong báo cáo learning chưa được giải quyết vì REST hiện tại không cung cấp cách tách episode.
