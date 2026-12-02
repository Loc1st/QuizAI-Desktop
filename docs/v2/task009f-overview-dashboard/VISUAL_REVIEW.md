# TASK009F — Visual reference review

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1. Mode: Operate. **OWNER VISUAL APPROVAL: PENDING**.

## Đối chiếu trực tiếp

Đã mở cả hai ảnh owner cung cấp, ảnh BEFORE native và AFTER native với shell ở1024×720,1280×800,1920×1080. Không dựa riêng vào CSS/FXML, không dùng detector web. [Ảnh và provenance](SCREENSHOTS.md).

Reference1: header/4KPI gọn, chart lớn bên trái, trạng thái bên phải, hàng xử lý/kết quả/shortcut và activity thấp. Reference2: welcome lavender khoảng174px trên vùng nội dung, copy/CTA bên trái, laptop/books/plant bên phải;4KPI, hàng chart/donut/tasks, hàng danh sách/kết quả. Chọn cấu trúc và điểm nhấn hero của reference2, kết hợp phân cấp gọn của reference1, giữ V1.

| Khu vực | Triển khai / khác biệt có chủ đích |
|---|---|
| Hero | Lavender gradient nhẹ, greeting30px và3 CTA thật, native flat-vector checklist/laptop/books/plant;204px desktop,154px khi hẹp và bỏ minh họa trang trí để giữ nội dung |
| KPI |4 cột desktop,2 cột1024; value32px, accent purple/blue/green/amber; không dải viền màu trang trí, không tăng trưởng giả |
| Charts | Native4-color status bar +3-color difficulty donut + task panel ngang ở1920; chart pair và tasks xuống hàng ở1280; xếp dọc1024 |
| 7-day activity / preparation | Không có lịch sử đủ coverage hoặc chuẩn phần trăm chuẩn bị; thay bằng dữ liệu assignment và độ khó có căn cứ |
| Question type | Không vẽ tự luận/ghép nối/đúng-sai ngoài contract; difficulty dùng latest question versions |
| Action queue | Chờ duyệt, thiếu phân loại, assignment DRAFT; không checkbox giả, không urgency hoặc release eligibility suy diễn |
| Assignment list |5 bài theo closesAt thật, tên rõ theo hạn nộp; không gọi recent theo createdAt không tồn tại |
| Results / practice | Chọn scope trước khi GET, tách riêng; null/0, bestScore và weighted accuracy theo009D/E |
| Shortcuts |6 nút native, caption/icon/focus/hover; điều hướng qua Shell thật |

## Sai lệch được phát hiện và sửa sau render

Lần đầu hero co tại1280 khiến artwork tràn; vùng KPI giữ chiều cao hai hàng sau chuyển sang bốn cột. Chỉ tăng padding/minHeight chưa giải quyết. Đo bounds native cho thấy preferred/min height đã đổi nhưng VBox vẫn giữ allocated height từ lần layout trước. Sửa scoped deferred requestLayout của body/ScrollPane sau width change, đồng thời grid KPI có4/2 cột và chiều cao tương ứng. Ảnh sau sửa không còn tràn hoặc khoảng trắng140px. Behavior assertions kiểm tra gap16px sau resize.

Primary icon ban đầu cùng màu nền, đã thêm white stroke riêng trong primary button. Drawer/summary handoff được kiểm tra bằng fixture; lỗi API riêng không làm mất panel còn lại. Native chart không animation; theme không còn gray gradient Modena trong overview controls. Dữ liệu lớn không sinh vô hạn row UI: assignment list5, aggregate có lựa chọn, catalog chỉ4 reads.

## Visual self-review —89/100

Đây là điểm tự đánh giá của người triển khai, không phải owner approval, đánh giá chức năng hoặc kết quả detector. Mục tiêu nội bộ90 chưa được xác nhận đạt sau các vòng refinement hợp lý.

| Tiêu chí | Điểm | Bằng chứng / hạn chế |
|---|---|---|
| Visual hierarchy |9/10|Hero→KPI→charts/tasks→scoped detail, heading/value rõ |
| Brand consistency |8/8|V1 surfaces/type/primary và approved chart colors |
| Composition |9/10|3 panels ngang1920,2+stack1280; ít thông tin hơn comp vì không dựng trend giả |
| Icon quality |6/8|Một line-icon system; hero flat vector sạch nhưng chưa tinh xảo như minh họa3D reference |
| Typography |9/10|Segoe UI tiếng Việt,30/32/17/13–14px; không co font khi hẹp |
| Alignment |8/8|Grid KPI/cột danh sách và top alignment; native bounds regression |
| Spacing |6/8|Gap16/padding24 nhất quán; hero rộng còn khoảng thoáng và một số panel cao không đồng nhất |
| Chart readability |9/10|Axes/count/tooltip/legend, explicit zero/empty, màu có ngữ nghĩa |
| Information density |7/8|Dữ liệu rõ và bounded; phần tự học/shortcuts cần cuộn ở1280/1024 |
| Interaction clarity |8/8|CTA thật, loading/retry riêng, selected scope và return destination rõ |
| Accessibility |5/6|Native buttons/combos, focus, accessible names và label/value; chưa test screen reader thật |
| Overall polish |5/6|Không clipping quan trọng sau resize; asset chưa ngang độ chi tiết comp |
| Tổng |89/100|Còn khoảng cách về minh họa và độ cô đọng với comp, không tự nâng điểm để đạt ngưỡng |

## Technical audit của JavaFX

Scoped CSS đúng thứ tự base→analytics→overview; các popup/control native tái dùng V1. Hover/armed/focus cho KPI/shortcut, primary icon có contrast, controls tối thiểu38px. Data chart có numeric legend/table-equivalent bars/rows; không chỉ dựa vào màu. Main thread chỉ dựng số vùng hữu hạn; GET async, epochs và active/session cleanup. Time callback nhẹ, chỉ rerender khi nhóm thời gian thực sự thay đổi, không GET. Typography/keyboard đã kiểm tra native control, chưa xác minh physical mouse hit testing, OS accessibility hoặc DPI ngoài phiên hiện tại.

Code review độc lập đã nêu2 vấn đề: idle time state và initial detail-context mất sau lỗi catalog. Đã sửa timer/expiry/late-clock refresh và giữ ID đến catalog ACK; native regression kiểm tra cả hai. Các mục còn lại ở điểm số trên là giới hạn thẩm mỹ/kiểm thử, không khẳng định đã được owner chấp nhận.
