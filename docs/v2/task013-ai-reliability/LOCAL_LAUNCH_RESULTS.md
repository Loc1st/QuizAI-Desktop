# Kết quả triển khai local launcher — 2026-12-13

## Đã triển khai

- File cấu hình riêng `config/quizai-local.json` bị Git ignore; mẫu không chứa secret. Không ghi đè file riêng đã có. Ba ô key/password còn rỗng tại lần kiểm tra cuối.
- Bootstrap Backend tự đọc file khi chạy main local, nạp HMAC cũ từ SecureString XML qua pipe riêng. Thử đọc file thật PASS; file mã hóa không đổi, không tạo key mới, không in secret. Profile/guard V6 và pipeline deploy không bị thay thế.
- Sáu BAT ở root và bốn IntelliJ Gradle Run configurations. JDK21 discovery, PostgreSQL reachability, incremental artifact reuse, readiness trước khi mở desktop, kiểm tra process identity và không tái sử dụng cấu hình đã thay đổi.
- JavaFX desktop dùng `javaw`/Normal; Backend chạy Hidden. Chờ marker sau `Stage.show()`. Không truyền key/password/HMAC/config riêng qua môi trường desktop. Stop tôn trọng xác nhận chưa lưu/lượt thi; không kill theo tên java, không dừng PostgreSQL/process ngoài receipt.
- Giữ đường dẫn private documents của runner cũ, không di chuyển/xóa file. Read-only diagnostics có tùy chọn lấy password từ JSON, không prompt lại.
- Lỗi AI có public code và bản dịch cố định, không trả raw provider response. Continue giải thích điều kiện chưa đủ bằng footer/toast, không tự sinh câu hỏi.
- Task opt-in `:quizai-server:geminiLiveCheck` dùng production GeminiClient, chỉ kiểm tra synthetic text/MCQ qua Google thật khi có key; không gọi database, không nằm trong build/check/startup.

## Kết quả thực tế

| Kiểm tra | Kết quả | Evidence |
|---|---|---|
| Local configuration Java | 6/6 PASS | Server test XML, local-targeted-tests.log |
| Full backend tests | 218/221; 3 lỗi lịch sử bên dưới | local-final-regression-verified.log, server/build/reports/tests/test |
| Common | 40/40 PASS | common test XML; local-final-assembly.log |
| Admin | 14/14 PASS, build/check/installDist PASS | local-window-fix.log, local-final-assembly.log |
| Client | 23/23 PASS, build/check/installDist PASS | cùng các log build cuối |
| V2 schema | 67/67 PASS | v2SchemaTest XML |
| DEV deployment guards | 26/26 PASS | v6DevDeploymentTest XML; không deploy database |
| PowerShell launcher | 14 guard checks PASS, mock process launch | local-window-fix.log, local-final-assembly.log |
| Packaged Teacher và Student | Hai auth windows JavaFX thật mở/đóng bình thường, fixture isolated | local-packaged-desktop-verified.log; packaged-desktop-49ed49ae95bd47239533fe3690a9aed2/summary.json |
| Teacher authoring | Native fixture PASS: Continue feedback,503 safe error, giữ prompt, no writes, retry, double-submit, review/save | local-launch-verification.log |
| Student documents/Tutor | Native HTTP fixture PASS | local-final-regression-verified.log |
| TASK012 popup | Native fixture PASS | cùng log full regression |
| Native FXML | 7 Admin +7 Client PASS | local-launch-verification.log |
| V6/frozen hashes | Khớp accepted hashes; không V7/migration mới | local-launch-results.json |
| Google thật | **BLOCKED: private key chưa điền** | Inspect chỉ in presence=false |
| PostgreSQL runtime/business acceptance | **BLOCKED: private passwords chưa điền** | Không kết nối bằng credential/chạy integration thật trong lần này |

Log/evidence nhắc tên ở bảng nằm dưới `build/task013/`, trừ Gradle XML/reports nằm trong module tương ứng. Summary gộp: `build/task013/local-launch-results.json`. Native Teacher screenshots riêng tại `build/task013/local-launch-native/`, Student ở `build/task013/local-launch-student/`. Đã mở trực tiếp ảnh Teacher error1024x720,1280x800,1920x1080: message đọc được, footer tiếp cận được, scroll giữ nội dung không clipping ngang. Ảnh là native fixtures, không phải Google/PG thật hay owner visual approval.

Ba failures CRLF lịch sử giữ nguyên:

- `FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1`.
- `P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables`.
- `LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift`.

Full regression exit1 chỉ do ba failures này. Targeted implementation suites và final assembly exit0. Không sửa checksum/expected bytes để làm xanh. Một lệnh verification ban đầu dùng nhầm tên Student task nên không chạy test; đã chạy lại đúng `aiLearningStudioBehaviorTest`, log `local-final-regression-verified.log` là evidence dùng trong bảng.

Packaged desktop smoke đầu tiên không xác nhận được cửa sổ khi dùng Hidden/MainWindowHandle. Đã sửa thành javaw/Normal và marker JavaFX, build lại, chạy lại PASS; fixture lỗi trước được đóng riêng sau khi đối chiếu PID/start time/executable. Không dừng Backend đang dùng hay bất kỳ phiên đăng nhập thật nào.

## Phần nghiệm thu còn lại

Chủ dự án điền ba secret một lần trong JSON, giữ file HMAC cũ, rồi dùng Start-All hoặc QuizAI Full System. Port18081 đã trả kết nối TCP trong một lần preflight; launcher từ chối sử dụng process chưa có receipt xác minh. Nếu còn process cũ, chủ dự án đóng nó hoặc đổi đồng thời port/API URL trong JSON sang port trống. Không tự dừng process lạ.

Lần thử launcher sau cùng dừng trước startup với `LOCAL_DEV_PASSWORD_MISSING`. Không tự tạo mật khẩu/key/fixture DEV. Sau khi có cấu hình hợp lệ: chạy readiness local-config, Gemini provider check, rồi nghiệm thu Teacher/Student bằng tài khoản và tài liệu được phép sử dụng. Provider check không thay thế session/ownership/exam acceptance. Không tuyên bố TASK013 real acceptance hoàn tất ở checkpoint này.

Hướng dẫn sử dụng: [LOCAL_LAUNCH.md](LOCAL_LAUNCH.md). Không thay đổi schema, migrations V1–V6, frozen release, HMAC, dữ liệu, password; không commit/push.
