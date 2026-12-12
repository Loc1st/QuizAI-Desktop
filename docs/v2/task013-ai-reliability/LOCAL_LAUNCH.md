# Chạy QuizAI local bằng IntelliJ hoặc BAT

Luồng local được chủ dự án yêu cầu ngày 2026-12-13. Thay cho việc nhập secret mỗi lần chạy, Backend đọc file riêng trên máy. Không thay đổi nghiệp vụ hoặc schema V6.

## Thiết lập một lần

1. Mở `config/quizai-local.json`. File đã được tạo từ `config/quizai-local.example.json` nếu trước đó chưa có; launcher không ghi đè file riêng.
2. Điền `QUIZAI_GEMINI_API_KEY`, `QUIZAI_V2_DEV_DB_PASSWORD`, `QUIZAI_V2_TEST_DB_PASSWORD`. Giữ chuỗi JSON hợp lệ: nếu mật khẩu có dấu `"` hoặc `\`, escape theo JSON. Không đưa nội dung file vào chat/Git.
3. Giữ `QUIZAI_HMAC_FILE` trỏ tới `%LOCALAPPDATA%\QuizAI\join-code-hmac.secure.xml`. Không nhập HMAC plaintext vào JSON. Helper chỉ đọc SecureString bằng tài khoản Windows gốc, không tạo/ghi lại key. Key được chuyển qua pipe riêng trong lúc bootstrap; không đi vào command line, log hoặc môi trường desktop.
4. Giữ các target local chuyên dụng DEV/TEST ở port5432. Có thể điền `JAVA_HOME` nếu launcher không tự tìm thấy JDK21 trong JAVA_HOME, `.jdks`, Program Files Java hoặc Eclipse Adoptium.

File riêng bị `.gitignore` loại trừ. File mẫu được theo dõi bởi Git, không chứa secret. Allowlist mặc định gồm đúng ba model chủ dự án đã duyệt: `gemini-3.1-flash-lite,gemini-3.5-flash-lite,gemini-2.5-flash-lite`. Teacher consent mặc định true theo yêu cầu mới; đây là bật quyền sử dụng, không phải bằng chứng nghiệm thu đã PASS. Discovery/probe/cache/cooldown/quota/deadline/fallback TASK013 vẫn hoạt động. Không dùng một model cố định làm lựa chọn duy nhất.

Mật khẩu TEST phục vụ kiểm thử/diagnostics, không bắt buộc cho việc khởi động Backend DEV. Thiếu hoặc sai Gemini key không ngăn các chức năng không dùng AI hoạt động. DEV password và HMAC cũ là điều kiện bắt buộc để khởi động V2.

## Sử dụng hằng ngày

Nhấp đúp `Start-All.bat`: kiểm tra JDK21, PostgreSQL TCP5432 và target; chỉ build các artifact bị thay đổi/thiếu; khởi động Backend; chờ successful guarded startup; sau đó mở Teacher và Student bằng JavaFX native. Không có prompt mật khẩu/key. Port mặc định18081, API `http://127.0.0.1:18081`, cả hai lấy từ JSON và phải khớp nhau.

Các file riêng: `Start-Backend.bat`, `Start-Teacher.bat`, `Start-Student.bat`. Teacher/Student yêu cầu Backend do launcher này quản lý đã sẵn sàng. Runner cũ hoặc process lạ chiếm port sẽ không được tự sử dụng/dừng; chọn port trống hoặc đóng process cũ theo quyền của chủ dự án.

`Stop-All.bat` chỉ điều khiển PID do launcher ghi nhận, sau khi đối chiếu executable và thời điểm tạo process. Desktop được yêu cầu đóng qua window để giữ xác nhận nội dung chưa lưu/lượt thi. Nếu còn dialog, xác nhận trong ứng dụng rồi chạy Stop-All lại; Backend được giữ nguyên cho tới khi desktop đóng. Backend sau đó được dừng, PostgreSQL service/process ngoài launcher không bị đụng tới. `Restart-All.bat` dùng cùng quy trình đóng rồi khởi động. Không restart trong lượt thi đang làm chỉ để đổi cấu hình AI.

Nếu sửa JSON khi Backend đang chạy, dùng `Restart-All.bat`. Launcher so sánh metadata file cấu hình và từ chối coi process cũ là cấu hình mới. Không tự ngắt phiên để reload key. Logs/receipt nằm trong `build/local-run/`, ngoài Git; receipt chỉ chứa PID, thời điểm, executable, port và metadata file, không chứa secret.

Thư mục tài liệu private được giữ ở `quizai-server/.quizai-private-documents`, tương ứng working directory của runner chính thức trước đây. Đổi cách khởi động không chuyển/xóa/đọc nội dung các file đã nhập.

## IntelliJ IDEA

Reload Gradle project một lần, đặt Gradle JVM là Java21. Bốn cấu hình chia sẻ trong `.run/`:

- **QuizAI Backend** → `localBackend`.
- **QuizAI Teacher** → `localTeacher`.
- **QuizAI Student** → `localStudent`.
- **QuizAI Full System** → `localAll`.

Chọn cấu hình rồi nhấn Run. Chúng dùng cùng script với BAT, không đặt secrets trong XML/IDE environment. Gradle chuẩn bị artifact bằng incremental tasks; launcher không gọi Gradle lồng bên trong Gradle. Các task kết thúc sau khi mở process nền; dùng Stop-All để đóng bộ ứng dụng đã mở. Không dùng nút Stop của task Gradle đã kết thúc để suy ra Backend đã dừng.

Chạy trực tiếp main `QuizAIServerApplication` không chọn profile cũng tự tìm file JSON từ root/module và nạp key cũ. File local có ưu tiên cao hơn environment cũ cho các trường nó quản lý; command-line Spring có thể override và các guard hiện có vẫn kiểm tra. Khi đã chọn profile legacy hoặc V2 bằng command line/environment mà không bật `--quizai.local.enabled=true`, cơ chế local không can thiệp, giữ tương thích runner/test/deployment cũ. Spring test contexts và Flyway deployment runners không chạy bootstrap local này.

## Chẩn đoán không cần nhập lại secret

Kiểm tra cấu trúc target/trạng thái các ô, không kết nối database hoặc Google:

```powershell
& .\scripts\Start-QuizAiLocal.ps1 -Action Inspect
```

Kiểm tra catalog/history DEV và TEST bằng chính diagnostic pipeline chỉ đọc có sẵn, lấy password từ JSON:

```powershell
& .\quizai-server\Invoke-V2ReadinessDiagnostics.ps1 -LocalConfigPath .\config\quizai-local.json
```

Không migrate/repair/clean. Java readiness/Flyway validation vẫn chạy fail-closed lúc Backend khởi động. Khác biệt identity/schema/checksum không được bỏ qua.

Kiểm tra Gemini thật riêng, sau khi đã điền key và chấp nhận chi phí của allowlist:

```powershell
.\gradlew.bat :quizai-server:geminiLiveCheck --offline --console=plain --no-daemon --no-configuration-cache
```

Gradle `--offline` chỉ áp dụng dependency resolution; task này chủ động gọi Google thật bằng production GeminiClient. Dùng ngữ cảnh học thuật tổng hợp, tạo5 câu theo định dạng Teacher,5 câu theo định dạng Student và một trả lời Tutor. Chỉ lưu trạng thái/count/model vào `.gradle/task013-live/provider-*/summary.json`, không lưu nội dung/key. Task không gọi PostgreSQL, không xác minh ownership/session/GUI; không dùng PASS này để tuyên bố toàn bộ luồng nghiệp vụ đã nghiệm thu. Không chạy task trong build/check/startup tự động.

## Lỗi AI đã sửa và giới hạn bằng chứng

Source trước đây bỏ nội dung lỗi HTTP và ánh xạ mọi lỗi5xx thành “Máy chủ chưa sẵn sàng”. Đã thêm code lỗi public ổn định cho cấu hình/project/quota/model/safety/output, Common chỉ ánh xạ code đã biết sang tiếng Việt; không hiển thị raw provider body. Bảo vệ401/account re-auth vẫn giữ nguyên.

“Tiếp tục” không sinh câu hỏi: nó chỉ kiểm tra tên và danh sách câu. Trước đây danh sách rỗng có thể chỉ báo ở feedback phía trên vùng scroll. Đã thêm hướng dẫn tại footer và toast lỗi/focus khi không thể đi tiếp. Native regression kiểm tra thao tác không tự gọi provider, lỗi503 giữ prompt và không lưu câu hỏi/bộ đề, thử lại vẫn chống double-submit. Không tự báo thành công trước ACK.

Nguyên nhân provider thực tế (key/quota/model/timeout) chỉ kết luận sau khi chạy bằng cấu hình thật. Các lỗi UI/source đã được chứng minh bằng regression không thay thế real Google/PostgreSQL acceptance.
