# TASK009F — Native screenshot index

Native JavaFX Stage đang hiển thị, full Scene với shell/sidebar; PNG không gồm OS titlebar. Email `teacher@fixture.invalid`, tài khoản/dữ liệu và server loopback đều là HTTP fixture, không phải DEV/PostgreSQL thật. Fixture không được compile vào source set main.

| Kích thước Stage | Scene / PNG | Workspace sau sidebar | Nội dung sau scrollbar/padding24 |
|---|---|---|---|
|1024×720|1008×681|770px|713px|
|1280×800|1264×761|1026px|969px|
|1920×1080|1904×1041|1666px|1609px|

BEFORE chụp source cũ trước sửa. AFTER render source mới, chờ layout/pulse sau resize; viewport trên cùng và cuối trang được chụp riêng. Không dùng ảnh thiết kế làm background UI.

| Trạng thái |1024×720|1280×800|1920×1080|
|---|---|---|---|
|BEFORE|[1024](before/overview-1024x720.png)|[1280](before/overview-1280x800.png)|[1920](before/overview-1920x1080.png)|
|Tổng quan, chưa chọn aggregate|[1024](after/overview-1024x720.png)|[1280](after/overview-1280x800.png)|[1920](after/overview-1920x1080.png)|
|Đã chọn bài/lớp, phần trên|[1024](after/overview-selected-1024x720.png)|[1280](after/overview-selected-1280x800.png)|[1920](after/overview-selected-1920x1080.png)|
|Kết quả/tự học/shortcut, phần cuối|[1024](after/overview-selected-lower-1024x720.png)|[1280](after/overview-selected-lower-1280x800.png)|[1920](after/overview-selected-lower-1920x1080.png)|
|Tài khoản chưa có dữ liệu|[1024](after/overview-empty-1024x720.png)|[1280](after/overview-empty-1280x800.png)|[1920](after/overview-empty-1920x1080.png)|
|Loading từng khu vực|[1024](after/overview-loading-1024x720.png)|[1280](after/overview-loading-1280x800.png)|[1920](after/overview-loading-1920x1080.png)|
|Lỗi API câu hỏi, phần khác còn dùng được|[1024](after/overview-error-1024x720.png)|[1280](after/overview-error-1280x800.png)|[1920](after/overview-error-1920x1080.png)|

## References và provenance

[Owner reference1](reference/owner-reference-1.png), [Owner reference2](reference/owner-reference-2.png): hai ảnh do chủ dự án cung cấp trong prompt, bản sao dùng riêng cho đối chiếu tài liệu. Không dùng chúng làm dữ liệu hoặc asset UI.

Hero được vẽ bằng Canvas/JavaFX geometry trong DashboardComponents.Artwork, tự tạo trong repository, không tải ảnh stock hoặc icon library ngoài. Logo Q và checklist là đồ họa nhận diện; các dấu check minh họa không đại diện KPI. Không có shipping raster, Gemini hoặc image generation provider call.

Đã mở ảnh AFTER và đối chiếu trực tiếp hai references: hero/KPI/chart/task row ở3 sizes, phần lower, empty/loading/error. [Đánh giá chi tiết](VISUAL_REVIEW.md). UI test còn kiểm tra khoảng cách hero→KPI, KPI→chart sau resize, tránh khoảng trống giả do layout cache.
