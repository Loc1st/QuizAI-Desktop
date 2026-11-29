# QuizAI Desktop V2 — Handoff cho Codex: tạo bộ đề 2 bước

**Ngày:** 2026-11-22  
**Trạng thái:** UI/UX **đã được chủ dự án phê duyệt**; **chưa triển khai code** trong gói này.  
**Repository chính:** `https://github.com/Loc1st/QuizAI-Desktop`  
**Checkpoint trước đổi UI:** `checkpoint/v2-pre-ui-ai` — `0763fb7950728b6fd4c05c4e5998a9916311ab33`.

## Dùng bộ file này

1. Sao chép thư mục `docs/v2/teacher-quiz-2step/` vào **đúng** project local `D:\HK1 nam 3\DACS4\QuizAI-Desktop` (giữ cấu trúc thư mục).
2. Trong Codex đang mở project đó, đưa yêu cầu: **"Đọc và thực hiện `docs/v2/teacher-quiz-2step/CODEX_TASK.md`. Tuân thủ các tài liệu trong cùng thư mục. Chỉ triển khai local, chưa push GitHub."**
3. Codex phải kiểm tra source local và branch thực tế trước khi sửa; không suy đoán tên file mới hoặc endpoint không tồn tại.
4. Sau khi Codex triển khai, chạy các bài test có thể chạy offline và nghiệm thu GUI thật. Chỉ sau đó mới cân nhắc commit/push sang branch tính năng riêng.

## Thứ tự tài liệu (ưu tiên từ cao xuống thấp)

1. `01_APPROVED_UX_SPEC.md`: quyết định sản phẩm **bất biến đối với task này**.
2. `02_IMPLEMENTATION_CONTRACT.md`: ràng buộc kiến trúc, API và vị trí source đã đối chiếu.
3. `03_ACCEPTANCE_TEST_MATRIX.md`: điều kiện hoàn thành; yêu cầu bằng chứng.
4. `04_TEXT_WIREFRAMES.md`: bố cục màn hình và nội dung giao diện.
5. `CODEX_TASK.md`: tác vụ thực thi dành cho Codex.

Nếu tài liệu này xung đột scope hệ thống, ưu tiên `docs/v2/QUIZAI_ACTIVE_SCOPE_v2.md`, CR-001 và ERD V2 đã duyệt đối với **nghiệp vụ, bảo mật, dữ liệu**; đối với **luồng UI tạo bộ đề**, dùng `01_APPROVED_UX_SPEC.md`.

## Phạm vi bàn giao

- **Có:** JavaFX Admin, luồng tạo bộ đề, menu liên quan, kiểm thử hành vi và trạng thái lỗi.
- **Không:** thay đổi database/migration, sửa JavaFX Student không liên quan, tích hợp Gemini thật trong task này, tạo giao diện web, thêm chức năng ngoài CR-001.
- **Chưa hoàn thành:** các file trong gói là **đặc tả / hướng dẫn Codex**, không phải source code JavaFX đã được cập nhật. Không báo "UI PASS" trước khi chạy GUI/test.

**Chú ý:** Các hình minh họa cũ trong cuộc trò chuyện có nơi hiển thị 3 bước; đó là ý tưởng tham khảo, **không phải thiết kế được duyệt**. Thiết kế được duyệt chỉ có **2 bước**, và "Giao cho lớp" là thao tác tách riêng **sau khi đã lưu**.
