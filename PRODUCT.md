# QuizAI Desktop

## TASK-014 approved authoring scope

Teachers create and reuse questions by real subject/chapter/difficulty without selecting physical storage in the normal Shell workflow. New questions resolve internal storage per authenticated teacher and subject UUID. Historical banks/questions retain their identities and location. Catalog creation is shared, available through native popups inside authoring. The two-step review/save and existing assignment confirmation remain. Database remains V6 with24 business tables; no migration or history repartitioning is performed.

## Product truth
QuizAI Desktop phục vụ giảng viên quản lý lớp, ngân hàng câu hỏi riêng, soạn/duyệt bộ đề và giao bài; sinh viên tự học và làm bài được giao. Nguồn nghiệp vụ: docs/PROJECT_DECISIONS_v7.md và docs/REQUIREMENTS_BASELINE_v1.0.md; quyết định số cao hơn và Vòng 7 được ưu tiên.

## Platform and scope
Java 21, JavaFX/FXML/CSS cho hai ứng dụng desktop, Spring Boot và PostgreSQL ở server. REST xác thực và kiểm tra quyền sở hữu tại server. Ngân hàng của giảng viên không chia sẻ trong MVP. Chưa bổ sung tag tùy chỉnh, sinh nhiều mã đề, web app hoặc LaTeX renderer.

## Approved design foundation
Thiết kế Ngân hàng câu hỏi được chủ dự án duyệt trong TASK-009A là nền tảng thiết kế QuizAI Desktop: tím #7047EB, nền #F7F7FC, surface trắng, Segoe UI, phân cấp rõ và mật độ phù hợp desktop. DESIGN.md ghi tiêu chuẩn đã triển khai. Chủ dự án đã duyệt List1280×800, Detail1280×800, List1024×720 và Large-data1920×1080 trong phiên final polish ngày2026-12-02.

## Question bank surface
Giảng viên tìm câu hỏi thuộc quyền sở hữu, phân loại theo môn → chương và metadata độ khó, xem nội dung/đáp án/lịch sử chỉ đọc. Soạn/sửa chỉ thực hiện trong Tạo bộ đề, truyền đúng questionId và versionId. Không tạo bản sao khi điều hướng. Không có dữ liệu minh họa trong production/DEV; fixture chỉ tồn tại ở source set guiSmoke.

## Adoption boundary
TASK-009A chỉ áp dụng tiêu chuẩn mới ở Ngân hàng câu hỏi trong quizai-admin. Sidebar, login, tổng quan, lớp học, giao bài và Client giữ thiết kế hiện có. Màn Tạo bộ đề chỉ bổ sung nhận ngữ cảnh phiên bản, không redesign. Mở rộng tiêu chuẩn sang các màn khác cần nhiệm vụ tiếp theo sau nghiệm thu.

## QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1

OWNER VISUAL APPROVAL: PASS (2026-12-02, xác nhận trực tiếp của chủ dự án). Ngân hàng câu hỏi là trang tham chiếu chính thức cho các màn hình QuizAI Desktop sau này. QuizAI Design System V1 giữ nguyên palette, bố cục và typography đã duyệt. Chưa áp dụng `.qa-design` toàn ứng dụng. Trang Tạo bộ đề là nhiệm vụ sau, chưa thực hiện trong phiên này.

## Assignment quick selection — TASK009C-FIX

Owner-authorized rule (2026-12-02): chọn câu trực tiếp khi giao bài chỉ trong một môn, có thể qua nhiều chương. Đổi môn phải xác nhận bỏ lựa chọn. Muốn kết hợp nhiều môn thì dùng Tạo bộ đề và giao bộ đề đã lưu; các luồng này không bị giới hạn một môn. Đây là ràng buộc UI riêng của phương thức quick selection, không đổi REST/backend. QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 tiếp tục là chuẩn; phần Adoption boundary ở trên ghi phạm vi lịch sử TASK009A. TASK009B/009C đã mở rộng opt-in trong các nhiệm vụ riêng; chưa áp theme toàn ứng dụng.


## TASK-011 accounts

Owner-authorized account upgrade extends V2 users within the same24 tables: full registration, username/email/Vietnamese mobile login, own profile and password change. Existing email-only accounts remain usable with optional profile completion. No OTP/recovery/contact-verification claim. Authentication/profile surfaces now adopt V1; other product areas retain their accepted designs. PostgreSQL V6 runtime acceptance and owner visual review are pending.
