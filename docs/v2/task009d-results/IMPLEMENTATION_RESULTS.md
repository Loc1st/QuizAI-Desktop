# TASK-009D — Teacher results dashboard

Ngày:2026-12-02. **QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1**.

## Kết quả

Đã triển khai màn Kết quả kiểm tra bằng source JavaFX thật, tách khỏi Tạo và giao bài. FUNCTIONAL REGRESSION: PASS. VISUAL REVIEW: đã thực hiện trên ảnh native sau render; **OWNER VISUAL APPROVAL: PENDING**. REAL DEV GUI/REAL TEST DB chưa nghiệm thu.

## Mapping và nghiệp vụ

[Mapping REST trước triển khai](REST_MAPPING_AND_PLAN.md). Đã đối chiếu V2ApiClient/ApiModels, TeacherExamService.results và ExamPolicy.bestScore. Catalog lấy từ `/api/classes` và owner-scoped `/api/v2/teacher/assignments`; results từ `/api/v2/teacher/assignments/{id}/results`. Chỉ chọn bài PUBLISHED; draft/publish vẫn ở Tạo và giao bài.

Bốn KPI đếm recipient response rows, đếm bestScore không null, trung bình chỉ các bestScore không null và max bestScore. Backend đã chọn điểm tốt nhất của lượt hợp lệ; UI không tính lại eligibility. Chỉ khi hiển thị mới nhân normalized score với10. Điểm0 giữ là0, null giữ “Chưa có điểm”. Phân bố một lần mỗi người theo `[0,.5)`, `[.5,.7)`, `[.7,.9)`, `[.9,1]`; không gọi dưới5 là trượt. Donut chỉ chứng minh đã có điểm/chưa có điểm, không gọi là đã nộp.

Fixture có10 người nhận,9 có điểm, trung bình6.83/10, cao nhất10/10; histogram2/2/2/3. Một người có3 lượt:5/10,9.5/10 và đang làm/chưa có điểm; drawer hiển thị đủ3 lượt, chart chỉ vẽ2 lượt đã chấm. Đây là dữ liệu test có nhãn, không được đưa vào runtime ứng dụng.

## Giao diện và tương tác

Header riêng với lớp, bài giao, tìm tên bài, Làm mới và công bố điểm/đáp án. Bốn KPI, BarChart4 màu, donut tình trạng điểm và TableView ảo hóa. Bảng tìm email, sort số thực, null luôn ở cuối khi sort điểm; attempts maximum lấy từ Assignment.maxAttempts. Text status, tooltip và bảng cung cấp thông tin tương đương chart.

Enter/Xem/double-click mở detail drawer; Escape/Đóng giữ từ khóa, table snapshot, selection và scroll. Lịch sử hiển thị email, best score, số lượt, mọi attempt/status/ngày nộp/bắt đầu/hạn; trạng thái được Việt hóa. Không dựng đáp án từng câu hoặc mastery khi REST không cung cấp.

Dialog công bố dùng DatePicker+HH:mm địa phương, lịch điểm và đáp án độc lập, mode Việt hóa. Không thu hồi/dời release đã khả dụng: backend vẫn quyết định. Giữ timestamp đến giây nếu không thay input. Ngày không tồn tại bị chặn trước PUT. Chỉ báo thành công sau ACK; pending khóa gửi/đóng,4xx giữ form, unknown/503 khóa gửi lại và hướng dẫn đóng/làm mới để đối chiếu. Đóng dialog vẫn giữ khóa theo assignment ID; chỉ sau catalog GET thành công mới cho mở lại editor. GET refresh không tự retry PUT.

Đổi lớp/bài ẩn ngay dữ liệu cũ; latest-request epoch chặn response cũ và callback sau khi rời màn. Empty/no assignment/no search result/loading/503/retry tách biệt. Không POST khi lọc, xem hoặc điều hướng.

## Visual review và khác biệt

Trước sửa: danh sách card dài, lẫn các control nghiệp vụ với kết quả, không có KPI/charts/table hoặc phân cấp dashboard. Sau sửa: đúng cấu trúc header→4KPI→2chart→table→drawer yêu cầu, palette V1 và màu visualization đã chỉ định.1280/1920 có4 KPI và chart đôi;1024 có2 cột KPI, chart xếp dọc và cuộn. Giữ chữ13–14px thay vì thu nhỏ. CTA/header cố định, nội dung cuộn phía dưới; không có footer đè bảng.

Đã phát hiện và sửa từ ảnh thật: TilePane rounding làm KPI3+1; Arc tự layout làm donut lệch tâm; legend bị rút gọn; header TableView chịu padding theme cũ; dialog notice bị cắt; ảnh table chưa cuộn lại sau resize. Ảnh cuối đã được mở lại. Drawer overlay ở1024/1280, dock ở1920; không đổi bố cục màn khác.

Không có ảnh comp riêng cho D/E trong yêu cầu này; visual review dựa trên brief bố cục và V1, không tuyên bố pixel-match hoặc owner acceptance. TableView có chiều cao giới hạn và scroll riêng; email dài có tooltip. Tên đầy đủ sinh viên chưa có trong results contract nên hiển thị email. API không có đáp án từng câu, mastery/chapter trend hoặc firstAvailable timestamps; không tự thêm hoặc suy diễn.

## Ảnh BEFORE/AFTER

BEFORE3 ảnh chụp source cũ giữ ở [before/](before/), không ghi đè bằng AFTER. AFTER có shell/sidebar và nhãn HTTP fixture:

| Trạng thái |1024×720|1280×800|1920×1080|
|---|---|---|---|
|Tổng quan|[1024](after/results-overview-1024x720.png)|[1280](after/results-overview-1280x800.png)|[1920](after/results-overview-1920x1080.png)|
|Lịch sử/drawer|[1024](after/results-detail-1024x720.png)|[1280](after/results-detail-1280x800.png)|[1920](after/results-detail-1920x1080.png)|
|Bảng điểm, đã cuộn|[1024](after/results-table-1024x720.png)|[1280](after/results-table-1280x800.png)|[1920](after/results-table-1920x1080.png)|
|Chưa ai có điểm|[1024](after/results-ungraded-1024x720.png)|[1280](after/results-ungraded-1280x800.png)|[1920](after/results-ungraded-1920x1080.png)|
|Không có người nhận|[1024](after/results-empty-1024x720.png)|[1280](after/results-empty-1280x800.png)|[1920](after/results-empty-1920x1080.png)|
|Lỗi đọc và retry|[1024](after/results-error-1024x720.png)|[1280](after/results-error-1280x800.png)|[1920](after/results-error-1920x1080.png)|
|Không có bài đã giao|[1024](after/results-no-assignments-1024x720.png)|[1280](after/results-no-assignments-1280x800.png)|[1920](after/results-no-assignments-1920x1080.png)|

BEFORE: [1024](before/results-1024x720.png), [1280](before/results-1280x800.png), [1920](before/results-1920x1080.png).

Dialog native: [Đang chờ ACK](after/publication-pending.png), [Backend từ chối](after/publication-rejected.png), [Kết quả ghi chưa rõ](after/publication-unknown.png).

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
