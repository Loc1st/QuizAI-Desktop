# TASK-015 — Nghiệm thu owner

## Khởi động

Kết thúc các lượt thi đang làm và lưu các draft cần giữ trước khi restart. Từ thư mục gốc, dùng **Restart-All.bat** để chạy backend và cả hai desktop với cấu hình local hiện có. Hoặc Start-Backend.bat, chờ readiness, rồi Start-Teacher.bat và Start-Student.bat. Không cần migration hay nhập lại secrets.

TASK-015 sửa cả server/Admin/Client nên phải chạy lại cả ba process để tải source đã đóng gói. Các process đang dùng của người dùng không bị tự dừng trong phiên triển khai.

## Checklist với dữ liệu nghiệp vụ được phép

- [ ] Từ bộ đề vừa lưu, chọn Giao bài ngay: giữ quizId thật, tên tự điền và mở bước thiết lập.
- [ ] Từ Tạo và giao bài, tìm/lọc bộ đề; cảnh báo bộ đề chưa có câu hoặc phiên bản chưa duyệt.
- [ ] Chọn lớp có thành viên. Đổi lớp không giữ người nhận cũ. Chọn một số người, tìm kiếm, chọn tất cả/bỏ chọn.
- [ ] Lớp trống: helper giữ lại và toast đỏ góc trên phải; không gửi. Lỗi mạng không hiển thị thành lớp trống.
- [ ] Mặc định mở ngay/đóng1giờ/20phút/1lượt. Quay lại không mất draft.
- [ ] Hẹn mở bằng calendar và clock; chọn giờ lẻ, phút37; Hủy không đổi; Enter/Escape và Tab hoạt động.
- [ ] Preset30/60/120/1440 phút; đổi giờ mở dịch close tương đối, không dịch close cố định.
- [ ] Thời lượng và lượt tùy chỉnh; đọc giải thích vào thi muộn.
- [ ] Popup công bố: điểm sau nộp/khi đóng/hẹn/thủ công; đáp án khi đóng/hẹn/thủ công. Về mặc định chỉ đổi form.
- [ ] Cố định lịch đáp án rồi dời giờ đóng qua lịch đó: yêu cầu sửa lịch, không ghi.
- [ ] Kiểm tra & giao không tự gửi. Xác nhận mới create/publish. Toast xanh sau ACK, bài xuất hiện trong danh sách.
- [ ] Mất ACK/publish lỗi: không tạo lại; đối chiếu draft đã ACK, tiếp tục theo thao tác có sẵn.
- [ ] Student vào muộn có deadline giới hạn bởi close; autosave chưa ACK không báo đã lưu; submit uncertain không báo thành công.
- [ ] Student nộp trước close: thấy điểm tổng, không thấy đáp án/correctness. Một Student khác vẫn được thi.
- [ ] Chờ công bố điểm không hiện số0; refresh sau release không cần đăng xuất.
- [ ] Đáp án chỉ mở sau đủ điều kiện an toàn. Không truy cập chéo attempt/lớp/giảng viên.
- [ ] Mở các bài cũ: lịch không thay; bộ đề, câu hỏi, tài khoản và mã tham gia vẫn hoạt động.
- [ ] Kiểm tra cả Teacher và Student ở1024×720,1280×800,1920×1080; footer/popup/toast/keyboard.

Native fixture screenshots và PostgreSQL TEST tự động đã có evidence riêng. Checklist owner ở trên chưa được tự đánh dấu; **không có owner visual approval hoặc DEV GUI end-to-end acceptance mới trong TASK-015**.
