# TASK-008 — Thiết kế lại không gian giảng viên

## Nguồn yêu cầu và trạng thái
- Yêu cầu trực tiếp của chủ dự án: giao diện hiện tại khó hiểu, dồn nhiều chức năng vào cùng trang; chia nhỏ thành các cụm liên quan, tối giản thao tác, thông báo rõ ràng. Đây là yêu cầu triển khai tiếp theo, không phải chứng nhận hoàn thành.
- Baseline GitHub chính thức: `Loc1st/QuizAI-Desktop`, `main`, commit `d097c437da7add0fd736a80f89d8cc96d5875079` (TASK-007). Kiểm tra lại HEAD và các thay đổi local trước khi sửa. Không giả định local luôn trùng baseline.
- Giữ CR-001, ERD V2 24 bảng, kiến trúc JavaFX / REST Spring Boot / PostgreSQL / Gemini. Thiết kế này thay phần bố cục Admin của đặc tả 2 bước cũ khi xung đột; không thay quy tắc bảo mật và nghiệp vụ đã duyệt.

## 1. Quản lý lớp học
- Trang `Lớp của bạn`: trạng thái trống có nút `+ Tạo lớp`; khi có lớp vẫn giữ nút tạo. Nhấn mở dialog nhập tên, Hủy/Tạo lớp; chỉ hiện lớp sau ACK.
- Mỗi thẻ lớp: tên, trạng thái `Đã bật mã` / `Đã tắt mã`, nút `Đổi tên` (dialog), công tắc bật/tắt mã, `Thành viên` (dialog danh sách), `Sao chép mã` (clipboard thật).
- Tách hành động đổi mã khỏi copy; nếu chỉ có HMAC và không còn mã plaintext khả dụng, giải thích và cho phép `Tạo mã mới` với xác nhận mã cũ mất hiệu lực. Không tự đổi mã khi bấm copy hoặc mở trang. Xem 02_CONTRACT.md về giới hạn mã lớp.
- Toast góc trên bên phải cho mọi thao tác hoàn tất/thất bại: tạo lớp, đổi tên, bật/tắt, tạo mã mới, sao chép. Lỗi tải thành viên cũng báo rõ. Không ghi mã tham gia vào toast/log.

## 2. Ngân hàng câu hỏi — chỉ xem
- Trang danh sách Môn học → chọn một môn → danh sách Chương / Chuyên đề → chọn chương → danh sách câu hỏi của chính giảng viên. Breadcrumb quay lại từng cấp, tìm kiếm trong phạm vi hiện tại.
- Thẻ câu hỏi: nội dung rút gọn, độ khó Dễ/Trung bình/Khó, trạng thái đã duyệt/chờ duyệt. Mở chi tiết đọc câu, các lựa chọn, đáp án và lịch sử phiên bản (nếu cần). Không tạo/sửa/duyệt câu trực tiếp tại đây; việc soạn/sửa/duyệt đi qua Tạo bộ đề. Nút dẫn sang luồng soạn với ngữ cảnh môn/chương nếu cần, không nhúng form.
- Câu cũ thiếu môn/chương không được mất: nhóm `Chưa phân loại` và lối dẫn tới luồng phân loại/sửa trong Tạo bộ đề. Không tự sửa bản ghi cũ.
- Độ khó là metadata của câu, không phải thư mục cấp ba; dùng chip lọc đơn giản. Không thêm tag tự do, cấp chương con, hay sở hữu môn học khi chưa có schema.

## 3. Tạo bộ đề — ba cách bắt đầu
Trang danh sách bộ đề + nút `+ Tạo bộ đề`. Chọn một trong ba thẻ có mô tả ngắn. Chỉ mở giao diện tương ứng, không đưa ba form lên cùng một trang. Dùng editor thống nhất cho câu hỏi, có danh sách câu, vùng nội dung, footer hành động rõ. Luồng chung: Chọn cách/soạn → Kiểm tra & lưu. Không chọn lớp trong bước soạn.

### 3.1 Tạo thủ công
1. Nhập tên bộ đề, chọn môn, chọn chương; cho phép tạo môn/chương mới bằng dialog tại ngữ cảnh này (danh mục chung, tái sử dụng mục đã có).
2. Nhấn `+ Thêm câu hỏi`: câu hỏi, bốn lựa chọn A–D mặc định (giữ khả năng 2–10 của hệ thống), radio một đáp án đúng, độ khó tiếng Việt (mặc định Trung bình). Các lần thêm tiếp theo giữ môn/chương. Có thể đổi chương cho từng câu trong cùng môn.
3. `Thêm vào bộ đề` lưu/nhận câu nháp theo quy tắc server; hiển thị rõ câu nằm trong danh sách đã thêm. Câu có sẵn có thể chọn từ chương qua picker phụ, không ép soạn lại.
4. Màn Kiểm tra & lưu: xem/sửa, đổi chương/độ khó, sắp xếp, bỏ khỏi bộ đề (không xóa câu trong ngân hàng), xác nhận duyệt câu nháp rồi lưu. Không tự approve từ việc nhập nội dung. Có nút `Giao cho lớp` sau khi lưu và nút quay về danh sách.

### 3.2 Nhập từ PDF — nhập đề có sẵn, KHÔNG phải sinh đề mới
1. Chọn môn và tên bộ đề, chọn PDF đề trắc nghiệm dạng văn bản.
2. Server trích xuất và nhận diện câu/đáp án từ chính văn bản; hiển thị toàn bộ các câu nhận diện được, giữ thứ tự và nội dung nguồn. Câu thiếu phương án, lỗi công thức, không nhận diện được đáp án phải báo rõ, không im lặng bỏ qua.
3. Editor mỗi câu: sửa tự do nội dung, A–D, tick một đáp án đúng; chọn chương thuộc môn, độ khó. Nếu PDF có khóa đáp án rõ ràng, tick gợi ý từ khóa; nếu không có hoặc mâu thuẫn, chưa chọn và yêu cầu giảng viên xác nhận. Không bịa đáp án hoặc câu mới. Có thể gán chương/độ khó hàng loạt, sửa từng câu sau đó.
4. Xem lại, xác nhận duyệt từng câu hoặc duyệt tập câu đã kiểm tra một cách rõ ràng, lưu câu và bộ đề. Không ghi câu vào DB trong bước preview; upload metadata/file riêng là được phép nếu có thao tác tải tệp rõ ràng.
5. MVP PDF có lớp text, không OCR, không cam kết hỗ trợ mọi bố cục/công thức/hình/scan. Báo lỗi dễ hiểu và cho sửa thủ công. Dùng tệp mẫu tự tạo hoặc được phép sử dụng để kiểm thử.

### 3.3 AI tạo đề
- Mở thẻ `Tạo bằng AI`; vùng tùy chọn mở dần theo lựa chọn (có thể dùng TitledPane/accordion, không dùng slider số cho lựa chọn phân loại).
- Chọn môn trước. Hai chế độ: `Toàn bộ môn` (dựa vào các chương đang có trong danh mục) hoặc `Theo chương` (chọn một hoặc nhiều chương, có thể nhập prompt riêng mỗi chương). Prompt chung, số câu, độ khó; hiển thị phân bổ số câu theo chương trước khi gọi AI. Không tự invent chương hoặc gọi vô hạn.
- AI nhận tên/mô tả chương thật từ server, prompt của giáo viên, yêu cầu MCQ; nếu cần tài liệu làm căn cứ cho phép chọn tài liệu/paste. Không biến câu hỏi AI sinh ra thành bản sao đề PDF.
- Kết quả vào editor kiểm tra giống PDF: từng câu thuộc đúng môn/chương, cho sửa câu/đáp án/độ khó, xác nhận duyệt trước lưu bộ đề. Có thể sửa lại số câu hoặc thử lại khi lỗi, không sinh/ghi trùng âm thầm.
- Nếu chưa có Gemini key hoặc runtime chưa nghiệm thu, hiển thị rõ chưa khả dụng; không giả lập AI trong ứng dụng thật. Chỉ bật tính năng sau kiểm tra thật. Prompt không được xem là nguồn học liệu chính xác tuyệt đối.

## 4. Tạo và giao bài
Trang `Bài giao` (menu `Tạo và giao bài`): danh sách bài giao + nút `+ Giao bài`. Mở quy trình riêng:
1. Chọn lớp/đối tượng nhận (cả lớp hoặc thành viên được chọn). Chọn `Bộ đề có sẵn` là đường nhanh mặc định; hoặc `Chọn câu hỏi` theo môn → chương (có thể nhiều chương trong một môn) → chọn câu đã duyệt, có lọc độ khó, đếm số câu và chọn tất cả kết quả lọc có xác nhận. Không bắt buộc môn/chương đối với bộ đề có sẵn.
2. Xem trước toàn bộ câu và thứ tự; nếu chọn câu lẻ, hệ thống dùng API tạo bộ đề tái sử dụng rồi dùng quizId cho assignment, không bypass quy tắc snapshot. Hiển thị rõ bộ đề được lưu, tránh tạo trùng nếu bước giao thất bại.
3. Thiết lập tên bài, giờ mở/đóng, thời lượng, số lượt; cấu hình công bố điểm và đáp án độc lập trong phần nâng cao có nhãn rõ, mặc định giữ kín cho tới khi giáo viên chọn. Kiểm tra số người nhận và đề cuối cùng, xác nhận `Giao bài` trước khi publish. Chỉ báo đã giao khi server xác nhận PUBLISHED; nếu chỉ tạo DRAFT thì báo bản nháp. Không tự gửi hoặc publish chỉ vì lưu bộ đề.
4. Sinh viên nhận bài qua REST refresh hiện có, làm/nộp như trước. Không hứa WSS realtime nếu chưa triển khai. Giữ snapshot bất biến, ACK, thời hạn, điểm cao nhất và quyền xem kết quả.

## Bố cục tổng thể
Sidebar: Tổng quan; nhóm Giảng dạy gồm Quản lý lớp học, Ngân hàng câu hỏi, Tạo bộ đề (đích Bộ đề), Tạo và giao bài; nhóm Theo dõi gồm Kết quả kiểm tra, Thống kê tổng hợp. Không xóa chức năng báo cáo đang có. Không hiển thị mục late-review đã hoãn. Không có menu AI riêng trùng luồng. Ưu tiên một nhiệm vụ mỗi trang/dialog; nút chính nổi bật; tiếng Việt dễ hiểu, tránh UUID, enum và thông báo kỹ thuật. Toast có nội dung cụ thể và lỗi inline khi cần sửa form. UI 1024×720 và 1280×800; bàn phím/focus/scroll được kiểm tra thật.
