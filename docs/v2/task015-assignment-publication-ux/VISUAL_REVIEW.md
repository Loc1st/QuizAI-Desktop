# TASK-015 — Native visual review

## Evidence

BEFORE là ảnh native cùng màn thiết lập lưu trước TASK-015 ở `build/task014/native-verified/`, sao chép sang `before/`; không render source cũ đè working tree. AFTER là JavaFX chạy source mới với HTTP/component fixtures có nhãn kiểm thử, không HTML/WebView, không phải GUI kết nối DEV.

Stage được kiểm tra ở1024×720,1280×800,1920×1080. Ảnh Scene không gồm viền/titlebar Windows nên có thể là1008×681,1264×761,1904×1041. Dialog/Popup có kích thước riêng; suffix là kích thước owner. `screenshots.csv` ghi kích thước và SHA256 từng ảnh. Không có dữ liệu cá nhân/secret thật.

Kiểm tra manifest phát hiện lần chụp Student waiting đầu chưa chờ chiều cao resize xong. Đã tăng assertion chờ cả hai chiều và chạy lại native suite (`build/task015-student-evidence.log`, exit0); sáu ảnh Student cuối khớp đúng các Scene dimensions nêu trên. Bộ bàn giao có43 ảnh, không dùng ảnh capture lỗi để xác nhận responsive.

| Nhóm | Evidence |
|---|---|
| Chọn bộ đề | `after/selection-quizzes-{size}.png` |
| Form/tóm tắt | `before/assignment-setup-{size}.png`, `after/assignment-step2-settings-{size}.png` |
| Người nhận | `after/assignment-recipients-{size}.png` |
| Danh sách / ACK publish | `after/assignment-list-{size}.png`, `after/authoring-assignment-published-{size}.png` |
| Xác nhận giao/công bố | `after/assignment-confirm.png`, `publication-confirm.png` |
| Công bố / hẹn / lỗi409 / loading | `after/publication-{settings,schedule,conflict,loading}-{size}.png` |
| Calendar / clock | `after/calendar-popup.png`, `clock-popup.png`, `clock-exact-minute.png` |
| Toast | `after/error-toast.png`, `success-toast.png` — component fixture; không chứng minh nghiệp vụ publish |
| Student có điểm / chờ | `after/student-{score,waiting}-{size}.png` |

## Critique và refinement

- Tách tên bài khỏi nhóm người nhận, giải thích mở/đóng/thời lượng; CTA Kiểm tra & giao rõ nghĩa. Preset có tint/viền selected, custom controls thu gọn.
- Ở1024px tóm tắt xếp dưới form, footer ngoài scroll. Cửa sổ rộng dùng form max1240 chia65/35. Không thu nhỏ chữ để ép hai cột.
- Helper thời gian bị ellipsis trong render đầu đã sửa bằng wrap/chiều cao tự nhiên. Mặt đồng hồ ban đầu có nút chữ nhật chồng nhau: thay bằng mốc tròn trong suốt, kim và Spinner đủ từng phút.
- Clock label theo model mới; fixed → relative tính lại close kể cả preset không đổi. Regression kiểm tra cả hai trạng thái.
- Popup công bố giữ semantics native; CTA tím phân biệt Hủy/Về mặc định; clock icon đổi từ fill đen sang nét tím. Nội dung dài cuộn trong dialog, pending/error không làm mất form.
- Toast overlay có icon/heading/close, bám owner khi resize; helper lỗi vẫn tồn tại.
- Student terminal bỏ progress autosave/vùng làm bài khóa, giới hạn panel860px, dùng Làm mới kết quả; chỉ mở review khi backend cho phép.

Đã mở ảnh native trực tiếp ở ba kích thước, kiểm tra hierarchy, spacing, clipping, popup và render lại sau refinement. Không tự chấm điểm hoặc tuyên bố owner approval.

## Giới hạn

Calendar dùng tên tháng/ngày theo locale JavaFX của máy; trường ngày format dd/MM/yyyy. Recipient dùng panel mở rộng. Không coi ảnh popup là kiểm thử screen reader hoặc physical Robot. GUI DEV end-to-end và owner acceptance vẫn theo [ACCEPTANCE.md](ACCEPTANCE.md).
