# SPEC UI/UX được duyệt — Giảng viên tạo bộ đề (2 bước)

## 0. Quyết định đã chốt

**Duy nhất hai bước trong trình tạo bộ đề:**

**Bước 1. Tạo bộ đề → Bước 2. Kiểm tra & lưu**.

Sau lưu, hiển thị **"Giao cho lớp"** như một hành động **tùy chọn và độc lập**; không tự giao và không tạo bước thứ ba. Mục tiêu: giảng viên không phải đi vòng giữa Ngân hàng, AI, Duyệt, Bộ đề, Giao bài mới tạo được một bộ đề trắc nghiệm.

## 1. Điều hướng và tên gọi

- Một lối vào rõ ràng: **"Bộ đề" → "Tạo bộ đề"** từ sidebar hoặc Tổng quan. Màn hình danh sách "Bộ đề của tôi" có nút **"+ Tạo bộ đề"** nổi bật.
- Trên màn hình tạo: chỉ tiêu đề, thanh tiến trình **1. Tạo bộ đề / 2. Kiểm tra & lưu**, nội dung chính, một hàng nút cuối màn hình.
- Không tạo menu sidebar riêng cho từng bước. Không bắt người dùng đi sang màn "Duyệt AI" rồi trở lại.
- "Ngân hàng câu hỏi" vẫn tồn tại để quản lý câu hỏi/phiên bản; từ wizard có thể chọn câu hỏi có sẵn mà không rời luồng.
- Các menu cũ trùng tác vụ có thể ẩn/gộp khỏi sidebar, **không xóa chức năng backend hoặc phá điều hướng đang được dùng**. Tính năng hoãn phải được ghi đúng trạng thái.

## 2. Bước 1 — Tạo bộ đề

**Phần A (nhìn thấy ngay):**
- Nhập **Tên bộ đề** (bắt buộc, trim, không chỉ khoảng trắng).
- Khu vực **"Thêm câu hỏi"** chỉ có ba lựa chọn cấp 1:
  1. **Từ ngân hàng** — đang hoạt động.
  2. **Tự soạn** — đang hoạt động.
  3. **Tạo bằng AI — Sắp có** — card hiển thị rõ trạng thái **không khả dụng**; không gọi Gemini và không trả dữ liệu giả.
- Hiển thị bộ đếm đơn giản: **"Đã thêm N câu hỏi"**, không cần bảng thống kê hay phân bổ độ khó.
- Không hỏi lớp, lịch giao, thời gian thi, số lần làm, công bố điểm/đáp án trong wizard.

**Nhánh "Từ ngân hàng":**
- Chọn ngân hàng (hoặc xem tất cả theo khả năng API), tìm/lọc nhẹ nếu có dữ liệu; danh sách từng câu hiển thị **nội dung rút gọn + trạng thái đã duyệt + nút Thêm/Bỏ**.
- Chỉ chọn **versionId** của phiên bản `APPROVED` cho bộ đề; phiên bản DRAFT không được lén chọn. Cho phép xem phiên bản lịch sử đã duyệt khi cần qua thao tác phụ.
- Chuyển ngân hàng/lọc không làm mất danh sách câu đã thêm; không chọn trùng cùng versionId.

**Nhánh "Tự soạn":**
- Một biểu mẫu MCQ một đáp án đúng: ngân hàng lưu trữ câu (bắt buộc theo API hiện tại), nội dung câu, 2–10 lựa chọn, chọn **đúng 1 đáp án đúng**. Mặc định hiển thị 4 lựa chọn; thêm/xóa trong giới hạn. Môn/chủ đề/độ khó là các chi tiết phụ, không che nội dung soạn.
- Nếu chưa có ngân hàng, hiển thị hướng dẫn ngắn **"Tạo ngân hàng"** ngay trong ngữ cảnh, không đẩy người dùng qua nhiều menu; không tạo ngân hàng âm thầm.
- **Lưu câu hỏi tạo bản nháp (`DRAFT`)** theo nghiệp vụ hiện tại; phải duyệt trước khi phiên bản ấy được đưa vào bộ đề. Người dùng có thể chuyển sang bước 2 để duyệt, không phải mở menu phụ.
- Dùng API thật. Không hiện "Đã lưu" nếu server không xác nhận thành công.

**Điều kiện đi tiếp:**
- Tên bộ đề hợp lệ và đã có ít nhất một câu hỏi được thêm hoặc một câu hỏi nháp mới cần duyệt. Nếu chưa đủ, hiện lỗi ngắn ngay dưới trường/liên quan, **không chuyển bước**.
- Giữ tên đề, danh sách đã chọn, thứ tự và nội dung đang nhập khi chuyển qua lại; nếu nội dung chưa gửi server, phải cảnh báo trước khi mất.

## 3. Bước 2 — Kiểm tra & lưu

- Hiển thị tên bộ đề (được chỉnh sửa), danh sách câu theo thứ tự có **số thứ tự, nội dung rút gọn, trạng thái, nút Xem/Sửa/Bỏ** và điều khiển lên/xuống hoặc kéo-thả nếu đã hỗ trợ.
- Người dùng mở một câu để thấy đầy đủ đáp án, đáp án đúng, giải thích nếu có; chỉnh sửa thông qua version mới nếu API yêu cầu, **không sửa đè phiên bản đã được duyệt/đã giao**.
- Câu mới đang `DRAFT`: nút **"Kiểm tra & duyệt"**; phải nhận kết quả duyệt thành công từ server rồi mới tính phiên bản ấy vào danh sách đủ điều kiện lưu.
- Nếu sửa thành phiên bản mới, chọn chính xác phiên bản mới **sau khi được duyệt**; không tự động thay phiên bản đã chọn bằng phiên bản nháp mới.
- Nút chính **"Lưu bộ đề"**; nút phụ **"Quay lại"**. Không cần nút "Lưu nháp" cho bộ đề nếu backend không có hợp đồng lưu nháp thật. Không giả vờ lưu draft vào bộ nhớ mà báo là đã lưu server.
- Khi bấm lưu: trim tên, 1–200 **versionId** hợp lệ, tất cả `APPROVED`, không trùng; giữ thứ tự, gọi **`v2.createQuiz(title, orderedVersionIds)`**. Khóa nút khi yêu cầu đang xử lý; chỉ thông báo thành công sau khi API trả về.
- Nếu API lỗi: không xóa danh sách câu, không tự lặp request; hiển thị lỗi có thể hiểu được và hành động thử lại an toàn. Nếu kết quả request không xác định (ví dụ timeout sau khi backend có thể đã ghi), tải lại danh sách để tránh tạo bộ đề trùng khi bấm liên tục.

## 4. Hoàn tất — không phải bước thứ ba

Hiển thị trạng thái thành công và hai lựa chọn:
- **"Về danh sách bộ đề"** — mở danh sách và thấy bộ đề vừa lưu từ server.
- **"Giao cho lớp"** — mở màn giao bài đang có, **chọn sẵn bộ đề vừa tạo** nếu điều hướng hỗ trợ; giáo viên vẫn tự cấu hình lớp/lịch/số lượt/công bố, xác nhận và xuất bản độc lập. Không publish/snapshot assignment chỉ vì đã lưu quiz.

## 5. AI là công việc riêng, không đánh tráo tiến độ

- Theo `CURRENT_STATUS.md`, backend có đường code Gemini và trích xuất tài liệu, nhưng **Gemini runtime thật chưa được nghiệm thu**.
- Trong phiên UI simplification này: ô **"Tạo bằng AI — Sắp có"** phải disable với giải thích **"Chưa sẵn sàng; dùng Từ ngân hàng hoặc Tự soạn"**.
- Không hiển thị spinner có kết quả fake; không thông báo AI đã tích hợp; không tự bật bằng API key không được kiểm chứng.
- Khi đến task AI sau này: PDF/DOCX/TXT/văn bản dán nằm **bên trong** nhánh AI, không tạo thêm nhiều thẻ nguồn cấp 1. Câu AI vẫn cần teacher approve đúng version.

## 6. Giảm độ rối có thể kiểm chứng

**Bỏ khỏi màn chính wizard:** bảng phân bổ độ khó, cảnh báo AI nhiều tầng, cài đặt Gemini, giải thích quy trình dài bên phải, danh mục môn/chủ đề dạng quản trị, nhiều form CRUD luôn mở, cấu hình giao bài, lịch công bố, điểm số, trạng thái kỹ thuật DB/API.

**Vẫn truy cập được khi cần:** quản lý môn/chủ đề trong nơi phù hợp; quản lý ngân hàng/lịch sử phiên bản; lịch sử giao bài và kết quả; thông số lớp và chính sách assignment. "Ẩn chi tiết" không có nghĩa xóa nghiệp vụ.

## 7. Ngôn ngữ, khả năng sử dụng, khả năng tiếp cận

- Tiếng Việt tự nhiên: "Tạo bộ đề", "Từ ngân hàng", "Tự soạn", "Tạo bằng AI — Sắp có", "Tiếp tục", "Quay lại", "Kiểm tra & duyệt", "Lưu bộ đề", "Giao cho lớp".
- Một hành động chính mỗi màn. Nút vô hiệu có mô tả lý do. Hiển thị trạng thái đang tải, danh sách rỗng và lỗi retry.
- Dùng `Segoe UI`, theme sáng hiện hữu, màu tím làm điểm nhấn; tránh quá nhiều khung lồng nhau và gradient; chữ đọc được ở cửa sổ desktop 1280×800 và không bị cắt ở khoảng 1024×720.
- Tab/Shift+Tab, Enter/Space cho control, focus rõ, nhãn ô nhập, tooltip cho nút chỉ có icon; không dựa duy nhất vào màu để diễn đạt đúng/sai hoặc DRAFT/APPROVED.

## 8. Ngoài phạm vi

Không thay Spring Boot API contract chỉ để tạo UI mới trừ khi chứng minh được thiếu chức năng bắt buộc; không thay V1/V2 database, Flyway V1–V5, ERD 24 bảng, bảo mật assigned exam, cơ chế autosave/snapshot, hay thêm chức năng offline bị hoãn bởi CR-001.
