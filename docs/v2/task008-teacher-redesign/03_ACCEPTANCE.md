# TASK-008 — Kiểm thử và nghiệm thu

## Thứ tự thực hiện
A. UI shell/toast và quản lý lớp. B. Ngân hàng chỉ xem + danh mục + tạo thủ công + giao bài. C. Nhập PDF thật (không phụ thuộc Gemini). D. Gemini theo chương/toàn môn. E. Regression, GUI DEV và báo cáo. Không trì hoãn A/B vì chưa có Gemini key; C/D là chức năng mới, không coi fixture là runtime.

## Matrix nghiệm thu
| ID | Thao tác | Kết quả cần đạt |
|---|---|---|
| A01 | Tài khoản teacher chưa có lớp; nhấn + | Dialog nhập tên, không có form dài trên danh sách; Hủy không ghi DB |
| A02 | Tạo lớp, tên trống, lỗi mạng, click đôi | Validate; chỉ một yêu cầu đang chạy; toast sau ACK; lỗi giữ input |
| A03 | Rename lớp | Popup, tên mới giữ sau reload; không đổi mã hoặc membership |
| A04 | Tắt/bật mã | Trạng thái đúng response; mã tắt không join; bật có mã mới theo service hiện hữu |
| A05 | Copy mã sau tạo/enable/rotate, reload/login lại | Clipboard thật; không copy digest/null/mã đã biết hết hiệu lực; không rotate âm thầm; khi mã không còn khả dụng có xác nhận tạo mã mới |
| A06 | Thành viên lớp trống/có dữ liệu; teacher khác | Dialog tải đúng class, rỗng/lỗi rõ; backend chặn foreign owner |
| B01 | Ngân hàng Môn → Chương → Câu | Đếm và danh sách đúng owner/subject/topic; quay lại dễ; không form tạo/sửa/duyệt trực tiếp |
| B02 | Lọc độ khó, tìm kiếm, đổi môn | Tiếng Việt, reset filter phụ thuộc hợp lý, không trộn dữ liệu từ request cũ |
| B03 | Câu cũ thiếu subject/topic; nhiều bank | Còn truy cập được; không di chuyển/xóa ngầm |
| B04 | Tạo môn/chương từ luồng soạn | Tái dùng catalog chung; xử lý mã trùng; topic thuộc subject; không tự tạo mỗi lần |
| B05 | Tạo bộ đề thủ công, thêm 3 câu nhiều chương | Giữ ngữ cảnh, 4 lựa chọn mặc định, 2–10 hợp lệ, đúng một đáp án; danh sách tăng đúng |
| B06 | Nhập thiếu, chọn sai, click đôi, Back/Hủy | Báo rõ; không mất nháp chưa xác nhận; không báo thành công giả |
| B07 | Chỉnh nội dung/độ khó/chương của câu đã duyệt | Tạo version mới; bản cũ/assignment cũ bất biến |
| B08 | Chọn câu có sẵn, xem lại, duyệt và lưu | Đúng version IDs/thứ tự; không lưu nháp chưa duyệt; 1–200 câu; mở lại còn nguyên |
| B09 | Giao đề đã lưu hoặc chọn câu lẻ theo môn/chương | Xem đề cuối; tạo quiz khi cần, lấy quizId thật; không trùng quiz do retry mù |
| B10 | Lớp/recipients, giờ, số lượt, release, confirm | Đúng policy server, giữ release độc lập; xác nhận mới publish; draft không báo đã giao |
| B11 | Student join/nhận bài/start/save/submit/results | ACK thật, quyền thời hạn, ẩn đáp án/điểm chưa release, điểm cao nhất và snapshot giữ nguyên |
| C01 | PDF text có câu 1–3, A–D, answer key cuối file | Preview đầy đủ nội dung/đáp án nguồn, đúng thứ tự; chưa ghi câu/quiz |
| C02 | PDF không có key/mâu thuẫn/thiếu option | Cảnh báo từng câu, đáp án chưa chọn; giảng viên sửa/tick; không invent |
| C03 | PDF scan, encrypted, MIME sai, quá giới hạn, công thức không đọc | Lỗi trung thực, không giả hỗ trợ OCR; hướng dẫn nhập thủ công |
| C04 | PDF thuộc một môn, nhiều chương, sửa nội dung/đáp án | Gán chương/độ khó từng câu hoặc batch; duyệt rõ; lưu provenance nếu hỗ trợ; mở lại đúng |
| C05 | Upload/preview không thuộc owner, parser lỗi | Từ chối; không lộ nội dung private; không ghi câu nửa chừng |
| D01 | AI chưa cấu hình/key lỗi/quota/timeout | Chức năng chưa khả dụng hoặc thông báo lỗi thật; không fake output; giữ prompt |
| D02 | Chọn chương và prompt riêng | Gửi đúng context server; kết quả đúng chapter ID, số câu và định dạng MCQ |
| D03 | Chọn toàn môn có 3 chương | Preview phân bổ; sinh có giới hạn; mỗi câu gắn đúng chương; không tự chế chapter |
| D04 | AI JSON sai/đáp án trùng/lỗi một batch | Validate, báo phần lỗi, không tự lưu hoặc retry trùng; không dùng câu sai |
| D05 | Review sửa/duyệt/lưu câu AI | APPROVED đúng version; provenance, không auto-approve, không duplicate quiz |
| D06 | Student đang thi gọi AI endpoint | Backend guard từ chối; không chỉ ẩn nút |
| E01 | Native GUI 1024×720, 1280×800, bàn phím | Footer/nút chính thấy được, scroll hợp lý, focus/dialog/Tab/Enter/Escape, toast không che nút |
| E02 | Full regression + schema/SQL history | Không giảm test hoặc bỏ assertion; migration hashes unchanged; offline và live evidence tách riêng |

## Lệnh kiểm thử đã có từ baseline (PowerShell, Java 21)
```powershell
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest --console=plain --no-build-cache --rerun-tasks
```
Bổ sung test mới trong source set/module thích hợp. Kiểm tra tên task thật từ build.gradle. Nếu môi trường đã cache dependency có thể dùng --offline; không hạ test để đạt PASS. Native fixture không kết nối PostgreSQL/Gemini thật.

TEST-only integration: `& '.\quizai-server\Invoke-V2IntegrationTests.ps1'` nếu script local đã kiểm tra và TEST credentials có sẵn theo guard; không trỏ DEV. Không tự bật Flyway. DEV GUI chỉ khi chủ dự án tự cung cấp credentials an toàn, backend đã xác minh đúng target. Các thao tác tạo lớp/câu/đề/giao bài sẽ ghi dữ liệu DEV mới; dùng dữ liệu kiểm thử riêng và không xóa dữ liệu cũ. AI runtime chỉ khi key server hợp lệ; không ghi log secrets hoặc tài liệu private.

## Báo cáo cần có
Cập nhật một báo cáo `docs/v2/task008-teacher-redesign/IMPLEMENTATION_RESULTS.md` và tóm tắt `docs/v2/CURRENT_STATUS.md`. Ghi file sửa, API mới/đổi, DB impact, kết quả từng nhóm A–E, số test PASS/FAIL/SKIP, ảnh JavaFX thật cho từng cụm, các giới hạn PDF/AI/copy mã, những gì chưa chạy. Mỗi kết quả ghi FIXTURE / REAL_TEST_DB / REAL_DEV_GUI / REAL_GEMINI. Không tuyên bố hoàn thành khi còn NOT_RUN. Chờ chủ dự án duyệt trước commit/push.
