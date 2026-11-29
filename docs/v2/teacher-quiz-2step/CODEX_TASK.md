# CODEX TASK — Implement approved teacher quiz wizard (2 steps)

**ĐỌC TRƯỚC:** `README.md`, `01_APPROVED_UX_SPEC.md`, `02_IMPLEMENTATION_CONTRACT.md`, `03_ACCEPTANCE_TEST_MATRIX.md`, `04_TEXT_WIREFRAMES.md` trong thư mục này; đọc thêm `docs/v2/QUIZAI_ACTIVE_SCOPE_v2.md` và `docs/v2/CURRENT_STATUS.md`.

## Mục tiêu

Chuyển quy trình tạo bộ đề giảng viên của **QuizAI Desktop JavaFX V2** từ nhiều form/menu lẫn nhau thành **chính xác 2 bước**:

1. **Tạo bộ đề:** nhập tên và thêm câu hỏi bằng **Từ ngân hàng / Tự soạn / Tạo bằng AI — Sắp có (disabled)**.
2. **Kiểm tra & lưu:** xem/sửa/duyệt, kiểm tra version `APPROVED`, lưu quiz lên server thật.

Sau lưu: **Về danh sách bộ đề** hoặc **Giao cho lớp** (mở assignment screen chọn sẵn quiz; không tự giao). **Không có bước thứ ba.**

## Trước khi sửa

1. `pwd`, `git status --short`, `git branch --show-current`, `git remote -v`, `git log -1 --oneline`; xác minh project **`D:\HK1 nam 3\DACS4\QuizAI-Desktop`** và remote chính thức `Loc1st/QuizAI-Desktop`. Không dùng repository `QuizAI-Desktop-V2` làm đích.
2. Checkpoint `0763fb7950728b6fd4c05c4e5998a9916311ab33` là mốc trước UI; **không reset nếu local có commit/thay đổi mới**. Nếu working tree có thay đổi người dùng, bảo toàn chúng, không `git clean`, không ghi đè.
3. Đọc source thực tế của `TeacherWorkspaceController`, `Screen`, `ShellController`, `SidebarController`, `V2ApiClient`, `TeacherBehavior`, `JavaFxSmoke`, CSS/FXML trước khi quyết định sửa file nào.
4. Nếu có thể tạo branch tính năng mà không làm mất nội dung, đặt `feature/teacher-quiz-2step`; nếu branch đã tồn tại hoặc local dirty, không cưỡng ép chuyển branch.

## Triển khai

- Tách hoặc tái cấu trúc màn **"Bộ đề của tôi"** và wizard có state nhất quán. Dùng JavaFX thuần, REST hiện hữu; có thể tạo controller, model trạng thái, FXML và CSS nhỏ nếu cần.
- Chỉ dùng 3 lựa chọn nguồn cấp 1 đã duyệt; **AI disabled, ghi "Sắp có"**, không AI mock, không bổ sung 4–5 nguồn thành nhiều menu.
- Giữ danh sách `versionId` theo thứ tự; chỉ `APPROVED` được gửi vào `createQuiz`. Câu tự soạn tạo DRAFT -> duyệt server -> đưa version đã duyệt vào đề; không auto-approve ngầm.
- Nút Lưu là một request server thật; có loading/error, chống double-submit và không đánh mất input khi lỗi. Sau lưu mở list hoặc assignment (quiz được preselect) mà **không publish**.
- Rút menu sidebar cho dễ tìm nhưng không xóa khả năng quản lý ngân hàng, môn/chủ đề, lớp, assignment, kết quả; không làm hỏng đường đi hiện có.
- Điều hướng rời wizard đang dirty phải có cảnh báo; không tự tuyên bố nội dung trong RAM đã lưu.
- Không đụng schema/Flyway/migration, quyền truy cập, AI/exam guard hoặc dữ liệu thật. Không thực thi migration và không xóa/reset/truncate DB.

## Kiểm thử thực sự

1. Viết/cập nhật unit và **native JavaFX loopback fixture tests** theo ma trận UX-01…UX-20; đặc biệt `DRAFT → approve → createQuiz`, chọn đúng historical `versionId`, giữ selection qua filter, validation, lỗi API, không auto-assignment, AI disabled.
2. Đảm bảo `javafxSmokeTest` render FXML mới và `guiBehaviorTest` không bị vô hiệu hóa. Sửa assertion cũ cho UX mới nếu cần, giữ regression coverage.
3. Chạy `build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest` với Java 21 trong môi trường có GUI; báo số PASS/FAIL thực. Không đánh đồng fixture với real PostgreSQL.
4. Nếu không có mật khẩu local/GUI display, **không hỏi user gửi secret**, không dùng dữ liệu giả để tuyên bố real DEV E2E PASS; để hướng dẫn một lệnh khởi động JavaFX cho người dùng nghiệm thu.
5. Cập nhật `docs/v2/CURRENT_STATUS.md` bằng những gì đã thực sự kiểm chứng; **Gemini runtime tiếp tục là pending**.

## Tiêu chí bàn giao

- GUI "Bộ đề" rõ ràng; wizard **2 bước**; ba lựa chọn nguồn; giao bài tách riêng.
- Có thao tác hoàn chỉnh để giảng viên tạo và lưu quiz có câu hỏi `APPROVED` thông qua REST thật.
- Bảo vệ trạng thái unsaved, errors, approval/version, UI desktop/keyboard.
- Giữ nguyên V2 24 bảng, migrations, backend business logic và dữ liệu.
- Báo cuối: file thay đổi, ảnh/chụp màn hình UI nếu có, những acceptance case PASS/FAIL/NOT_RUN, kết quả Gradle, hạn chế còn lại, cách chạy thử và Git status.
- **Chỉ triển khai local, KHÔNG tự push/force push/merge hay sửa `main`**. Chờ người dùng duyệt giao diện và kết quả trước khi push branch mới.

**Quan trọng:** Không viết lại tài liệu thay vì code. Phải thực sự cập nhật Java/FXML/CSS và test, chứ không chỉ dựng mockup. Không nói "hoàn thành" khi chưa có bằng chứng thực thi.
