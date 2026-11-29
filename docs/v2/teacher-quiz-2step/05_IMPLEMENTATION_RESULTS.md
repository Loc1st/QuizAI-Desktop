# Kết quả triển khai local — 2026-11-22

Đã triển khai JavaFX Admin thật, dùng `V2ApiClient` hiện hữu. Chưa nghiệm thu GUI với PostgreSQL DEV thật. Không chạy backend, migration, thao tác DB hay Gemini trong phiên này.

## Thay đổi

- `QuizBuilderController.java`, `quiz-builder.fxml`: trang danh sách từ server, wizard đúng hai bước, ba nguồn đã duyệt; AI bị khóa và có lý do. Hàng nút cuối cố định khi nội dung cuộn.
- Tự soạn MCQ 2–10 lựa chọn, mặc định 4, một đáp án đúng; tạo ngân hàng tại chỗ; lưu DRAFT, xem/duyệt rõ ràng; sửa bằng phiên bản mới, chỉ thay phiên bản cũ sau xác nhận duyệt. Chọn lịch sử bằng đúng versionId.
- Giữ tên/thứ tự/câu đã chọn và form đang nhập qua bước/nguồn; xác nhận rời trang, đăng xuất, đóng cửa sổ. Hết phiên đăng nhập cũng cảnh báo; chọn ở lại giữ form, chọn đăng xuất xác nhận mất nội dung để đăng nhập lại.
- Lưu qua REST, khóa thao tác trong lúc chờ, giữ dữ liệu khi lỗi. Với lỗi mạng/5xx không xác định kết quả, chỉ cho thử lại sau khi tải danh sách và người dùng đối chiếu. Không tự suy đoán rằng quiz có cùng tên là kết quả lần lưu đó.
- Sidebar/overview có lối vào Bộ đề; chức năng ngân hàng, danh mục, lịch sử phiên bản, cập nhật quiz, lớp, giao bài, kết quả và thống kê được giữ. REVIEW vẫn là route nội bộ, không còn mục sidebar trùng; LATE vẫn hoãn.
- `ShellController`, `TeacherWorkspaceController`, application: truyền ID quiz đã lưu sang form giao bài; không tự tạo/publish assignment.
- `AsyncController`: bổ sung nhánh xử lý lỗi tùy tác vụ, vẫn dùng JavaFX thread và bỏ callback khi view đóng.
- `JavaFxSmoke`, `TeacherBehavior`, `QuizBuilderBehavior`: bổ sung render/HTTP fixture, giữ regression lớp/ngân hàng/assignment/publish/results/summary.

## Bằng chứng

Lệnh Java 21 (Gradle Wrapper giữ nguyên):

```powershell
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest --console=plain --no-build-cache --rerun-tasks
```

Kết quả đã chạy: `BUILD SUCCESSFUL`; 208 test offline, 0 failure/error/skipped (chỉ tính `test` và `v2SchemaTest`; không cộng XML integrationTest lịch sử). Bốn FXML native render PASS. Suite hành vi có 7 nhóm PASS; nhóm wizard có nhiều assertion cho UX-01…UX-19. Fixture sử dụng socket HTTP loopback và các controller thực; không phải backend Spring Boot/DB E2E.

| Phạm vi | Trạng thái / bằng chứng |
|---|---|
| UX-01–03 | PASS HTTP_FIXTURE: vào từ sidebar, hai bước, ba nguồn, AI disable; không request AI |
| UX-04–06 | PASS hành vi chính HTTP_FIXTURE: giữ lựa chọn qua filter, không trùng, chỉ approved, lịch sử đúng ID; chưa tự động hóa đầy đủ biến thể 2 câu A → B → A trong builder |
| UX-07–10 | PASS HTTP_FIXTURE: rỗng ngân hàng, tạo tại chỗ, giới hạn 2/4/10, DRAFT → duyệt server → ID response |
| UX-11 | PASS HTTP_FIXTURE: POST version mới, giữ bản cũ khi nháp; duyệt thay đúng vị trí trong đề nhiều câu |
| UX-12–14 | PASS HTTP_FIXTURE: thiếu tên/câu, chặn nháp, trim, đúng thứ tự ID, khóa double click |
| UX-15 | PASS HTTP_FIXTURE với 500 và đối chiếu trước thử lại; timeout mạng sau commit thật NOT_RUN |
| UX-16–19 | PASS HTTP_FIXTURE: giữ form cả hai chiều bước/nguồn, danh sách đọc server, assignment preselect, cancel/confirm navigation/logout; 401 cancel giữ nội dung |
| UX-20 | NATIVE render hai cửa sổ 1280×800, 1024×720, xác nhận nút Tiếp tục nằm trong viewport; kiểm tra keyboard thủ công toàn bộ NOT_RUN |
| REG-21 | PASS HTTP_FIXTURE cho lớp/ngân hàng/version/assignment/publish/results/summary; không suy thành real API E2E |
| SEC-22 | Diff chỉ Admin/docs; không sửa common/server/Gradle/migration/credentials. Không gọi PostgreSQL/Gemini |
| REAL_GUI_DEV | NOT_RUN — chưa chạy phiên đăng nhập JavaFX với backend V2 DEV thật |

Ảnh native **dữ liệu fixture** (file build, không commit): `quizai-admin/build/quiz-wizard-evidence/wizard-1280.png`, `wizard-1024.png`. Log build: `build/teacher-quiz-verification.log`.

## Hạn chế / chưa nghiệm thu

- Chưa có real GUI DEV E2E, PostgreSQL integration, Gemini thật, full Student E2E, timeout sau commit thật, hoặc kiểm tra tay toàn bộ bàn phím. Không yêu cầu người dùng gửi secret.
- Giới hạn 200 câu được chặn trong code; chưa có stress/native automation cho đề đủ 200 câu rồi sửa. Khi thay phiên bản, bản nháp tạm cùng tồn tại với bản cũ cho đến duyệt, không được gửi quiz vượt giới hạn.
- API Question hiện không trả trường giải thích; hiển thị đầy đủ nội dung và các đáp án có trong DTO, không bịa giải thích.
- State là bộ nhớ trong phiên; đã cảnh báo trước khi rời, không tuyên bố draft quiz đã lưu server. Các câu đã lưu nháp vẫn nằm trên server.
- Review độc lập phát hiện mất editor khi đổi nguồn, hết phiên không cảnh báo, lệch vị trí khi thay version và chặn sửa ở mức 200; đã sửa, thêm regression cho ba tình huống đầu. Không có commit/push/merge; giữ branch checkpoint theo working tree dirty có sẵn.

## Chạy để nghiệm thu

Với backend đã được người dùng khởi động và xác minh đúng V2 DEV, chạy:

```powershell
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
$env:QUIZAI_API_BASE_URL = 'http://127.0.0.1:8080'
.\gradlew.bat :quizai-admin:run
```

Đăng nhập bằng thông tin riêng, vào **Bộ đề → + Tạo bộ đề**. Không chạy bootRun/deploy/migration tự động để chuẩn bị task UI này.
