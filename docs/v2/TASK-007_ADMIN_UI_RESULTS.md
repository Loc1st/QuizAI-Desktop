# TASK-007 — Kết quả đơn giản hóa Admin

Ngày: 2026-11-22. Triển khai local trên `checkpoint/v2-pre-ui-ai`; giữ các thay đổi chưa commit của task trước. Không commit/push/merge, không chạy backend/migration, không sửa PostgreSQL hay Flyway.

## Giao diện đã triển khai

**Ngân hàng câu hỏi:** tiêu đề đúng, thanh tìm kiếm, một selector ngân hàng (bao gồm Tất cả), nút chính **+ Thêm câu hỏi**, danh sách thẻ có trạng thái và phiên bản. Bấm nội dung câu mở trang chi tiết để xem đáp án, sửa thành phiên bản mới, xem lịch sử và duyệt chính xác phiên bản. Không còn form MCQ/AI/catalog hay danh sách/cập nhật bộ đề trong bố cục mặc định.

**Bộ lọc nâng cao:** chỉ tải danh mục và hiện môn/chủ đề/độ khó sau khi mở. Tìm kiếm và đổi ngân hàng không ghi/xóa câu. Lỗi tải có retry, không hiển thị câu của ngân hàng trước dưới selector mới. Khi đang xem A nhưng tạo câu vào B, câu chỉ xuất hiện trong danh sách B.

**Quản lý:** menu phụ mở trang Tạo ngân hàng hoặc Môn học / chủ đề. MCQ vẫn có 2–10 lựa chọn, mặc định 4, đúng một đáp án; lưu DRAFT qua REST thật, duyệt riêng. Đổi số lựa chọn cũng được tính là nội dung chưa lưu. Có cảnh báo khi quay về danh sách, đổi màn, đăng xuất hoặc đóng cửa sổ; chọn ở lại giữ form. API lỗi giữ nội dung và không báo thành công giả.

**Bộ đề:** danh sách từ server, **+ Tạo bộ đề**, giữ wizard hai bước. Chức năng cập nhật danh sách câu cũ đã chuyển từ Ngân hàng sang **Chỉnh sửa bộ đề**; tải chính xác các phiên bản lịch sử và gửi PUT cùng quizId, không tạo quiz mới. Bước duyệt kiểm tra cả questionId/versionId/status trước khi thay lựa chọn. Giao lớp chỉ là hành động tùy chọn với quiz đã lưu.

**AI:** hiển thị Sắp có, disabled ở wizard và trang thêm câu. Không còn đường UI cũ gọi Gemini khi runtime chưa nghiệm thu. Backend tài liệu/AI và REST contract giữ nguyên; không tuyên bố AI runtime PASS.

## File thay đổi trong TASK-007

| File | Trách nhiệm |
|---|---|
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/QuestionBankController.java` (mới) | List, tìm/lọc, detail/version/approval, editor và quản lý ngân hàng/catalog |
| `quizai-admin/src/main/resources/fxml/question-bank.fxml` (mới) | View JavaFX ngân hàng riêng |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherWorkspaceController.java` | Bỏ phần bank/AI/quiz cũ; còn lớp, assignment/results/summary |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/ShellController.java` | Route BANK, alias REVIEW về BANK; guard form ngân hàng |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/QuizBuilderController.java` | Chuyển updateQuiz vào trang Bộ đề; giải quyết đúng historical IDs; kiểm tra response duyệt |
| `quizai-admin/src/main/resources/css/theme.css` | Thẻ câu hỏi có nút nội dung đọc được, focus rõ |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/TeacherBehavior.java` | Coverage bank mới và regression lớp/assignment/results/summary |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/QuizBuilderBehavior.java` | Update quiz, sai approval ID, shell guards, ảnh native cả hai trang |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/JavaFxSmoke.java` | Thêm FXML ngân hàng vào smoke |
| `docs/v2/CURRENT_STATUS.md`, báo cáo này, `docs/superpowers/plans/2026-11-22-task007-admin-ui.md` | Trạng thái/phạm vi/bằng chứng |

Các file wizard, navigation, application và AsyncController đang dirty từ task trước vẫn được bảo toàn; `git diff` so với checkpoint bao gồm cả task trước. Không thay server/common, REST contract, Gradle Wrapper, dependency hoặc migration V1–V5.

## Kiểm thử thực thi

Java 21 và Gradle Wrapper hiện hữu:

```powershell
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest --console=plain --no-build-cache --rerun-tasks
```

- Full offline build/check: **BUILD SUCCESSFUL**. **208 test**, 0 failure/error/skipped, chỉ tính `test` và `v2SchemaTest`; không cộng kết quả PostgreSQL integration lịch sử.
- **5 FXML native PASS**: shell, auth, workspace, quiz-builder và question-bank; cửa sổ được show/layout/snapshot thật.
- **8 nhóm hành vi native/HTTP fixture PASS**, kèm assertion bố cục mặc định ngân hàng và ảnh shell:
  - Tạo lớp và render mã server.
  - Tạo ngân hàng từ menu phụ, chọn đúng bank server trả về, chống double click.
  - MCQ 2/4/10 và guard khi thay đổi số lựa chọn.
  - Xem lịch sử giữ APPROVED/DRAFT, tìm kiếm/lọc/reset, lỗi GET 503 và retry không trộn ngân hàng.
  - Tự soạn → lỗi 422 giữ input → lưu DRAFT → approve → createVersion → approve; tạo môn/chủ đề từ trang riêng; lưu B không xuất hiện trong A.
  - Wizard create/update đúng ordered versionIds, double-submit, đối chiếu lỗi lưu, từ chối approval response sai ID; shell navigation/logout guards cho cả ngân hàng và wizard.
  - Thống kê tự học tổng hợp/null.
  - Assignment/recipient/release/publish/results từ response server.
- Các regression mới đã quan sát FAIL trước sửa (nút thêm chưa tồn tại, thiếu guard đổi lựa chọn, thiếu quiz update, trộn A/B, approval sai ID, stale list khi GET lỗi), sau sửa suite PASS.
- Review độc lập chỉ đọc đã được thực hiện; các lỗi trộn A/B và xác nhận sai versionId đã được sửa và có regression test.

Log local: `build/task007-verification.log`; ảnh và fixture không phải bằng chứng PostgreSQL DEV/Gemini thật.

## Ảnh JavaFX thật

Ảnh chụp Scene đang hiển thị, sau resize/layout trong shell; dữ liệu HTTP localhost fixture được đánh dấu bằng tài khoản `teacher@fixture.invalid`. Không phải mockup. Kích thước cửa sổ gồm viền hệ điều hành, vì vậy ảnh Scene bên trong nhỏ hơn kích thước cửa sổ.

- [Ngân hàng — cửa sổ 1024×720](../../quizai-admin/build/task007-evidence/bank-1024.png)
- [Ngân hàng — cửa sổ 1280×800](../../quizai-admin/build/task007-evidence/bank-1280.png)
- [Bộ đề — cửa sổ 1024×720](../../quizai-admin/build/task007-evidence/quizzes-1024.png)
- [Bộ đề — cửa sổ 1280×800](../../quizai-admin/build/task007-evidence/quizzes-1280.png)

Đã xem cả bốn ảnh; assertion kiểm tra nút chính nằm trong viewport ở cửa sổ nhỏ. Artifact trong `build/` có thể bị xóa khi chạy clean và không được commit.

## Chưa nghiệm thu

- **REAL_GUI_DEV / PostgreSQL DEV: NOT_RUN.** Không có credentials DEV/teacher được cung cấp trong biến môi trường hoặc file cấu hình local dành cho phiên này; không tìm kiếm secret nơi khác, không yêu cầu gửi mật khẩu, không tự boot server vì có thể kích hoạt Flyway. Không tác động dữ liệu PostgreSQL.
- **Gemini runtime: pending**; chỉ dùng Sắp có trong UI.
- Chưa kiểm tra tay toàn bộ Tab/Shift+Tab/Enter/Space, stress ngân hàng lớn hoặc 200 câu trong bộ đề, và timeout thật sau khi server đã commit. Busy guard chống double click trong lúc request pending; các POST ngân hàng/câu/catalog chưa có idempotency key phía backend, không tuyên bố chống mọi trường hợp retry sau mất ACK.
- `Question` DTO không có trường giải thích; không bịa nội dung chưa có trong REST.

Để nghiệm thu với backend DEV đã được xác minh sẵn, đặt Java 21 và `QUIZAI_API_BASE_URL`, rồi chạy ` .\gradlew.bat :quizai-admin:run`. Đăng nhập bằng thông tin riêng tại GUI. Không cần thay schema hoặc cấu hình Gemini cho task UI.
