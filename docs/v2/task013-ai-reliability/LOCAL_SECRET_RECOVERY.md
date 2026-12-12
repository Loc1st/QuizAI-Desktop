# TASK013 — xác định cấu hình local trước nghiệm thu thật

Kiểm tra ngày 2026-12-13. Chỉ kiểm tra source và metadata cấu hình; không xác thực database, gọi Google, giải mã credentials, đọc backup, đổi mật khẩu hoặc HMAC. Gemini/PostgreSQL runtime acceptance vẫn **NOT_RUN**.

## Kết quả đã xác minh

| Nguồn | Kết quả |
|---|---|
| `application-v2-dev.yml`, `application-v2-test.yml` | Chỉ tham chiếu biến môi trường; không chứa mật khẩu mặc định. |
| Process/User/Machine của phiên agent | Không có các biến kết nối DEV/TEST, HMAC hoặc Gemini key. Không kết luận về môi trường của Terminal khác đã mở. |
| `.env`, `.env.local`, `.env.development`, `.env.test` ở root | Không tìm thấy. Spring Boot/runner hiện tại cũng không tự nạp file `.env`. |
| IntelliJ datasource qua IDE tool | Danh sách rỗng. `.idea/workspace.xml` không nhắc tới ba biến bí mật cần khôi phục. |
| Bốn Windows PowerShell profile hiện hành | Không tồn tại; Documents thực tế nằm ở `D:\My User\Documents`. |
| PSReadLine ConsoleHost history | Không có chuỗi tên ba biến bí mật. Không xuất nội dung lịch sử. Giá trị nhập bằng `Read-Host -AsSecureString` không phải câu lệnh history. |
| `%APPDATA%\postgresql\pgpass.conf`, `%USERPROFILE%\.pgpass` | Không tìm thấy ở vị trí chuẩn; `PGPASSFILE`/`PGSERVICEFILE` không được đặt trong process agent. |
| DBeaver | Có connection `quizai_v2_dev`, `127.0.0.1:5432`, database `quizai_v2_dev`, `save-password=true`, native authentication. Không tìm thấy connection V2 TEST trong file này. Username/password chưa được xác minh. Flag lưu mật khẩu không chứng minh mật khẩu còn đúng hay là của role cần dùng. |
| Kho DBeaver | Có `%APPDATA%\DBeaverData\workspace6\General\.dbeaver\credentials-config.json`. Chỉ xác nhận file tồn tại; không mở, giải mã hoặc sao chép nội dung. |
| pgAdmin | Có `%APPDATA%\pgAdmin\pgadmin4.db`. Không mở nội dung; chưa xác minh saved connection/role/password. |
| `.gradle/task004/demo-checkpoint.dpapi` | Có file. Đối chiếu **source tạo checkpoint**, đây là trạng thái/tài khoản/request demo, không lưu mật khẩu PostgreSQL hoặc HMAC. Không giải mã file. |

Không dùng mật khẩu demo Student/Teacher làm mật khẩu PostgreSQL. Không dùng key trong unit tests/native fixtures làm HMAC DEV. Không lấy credentials của legacy `quizai_dev`, `quizai_test`, `quizai_practice` thay cho V2.

## 1. Kiểm tra Terminal cũ trước

Giữ nguyên các Terminal/backend đang chạy. Trong **từng Terminal cũ đã dùng để khởi động thành công V6**, dán khối sau. Nó chỉ in tên và trạng thái, không in giá trị:

```powershell
$task013Names = @(
    'QUIZAI_V2_DEV_DB_PASSWORD',
    'QUIZAI_V2_TEST_DB_PASSWORD',
    'QUIZAI_CLASS_JOIN_CODE_KEY'
)
foreach ($task013Name in $task013Names) {
    $task013Present = -not [string]::IsNullOrWhiteSpace(
        [Environment]::GetEnvironmentVariable($task013Name, 'Process')
    )
    [pscustomobject]@{ Name = $task013Name; Present = $task013Present }
}
```

Nếu có HMAC/mật khẩu, tiếp tục dùng **chính Terminal đó** cho bước 4. Initializer tái sử dụng giá trị đã có mà không hiển thị. Một Terminal mới không kế thừa môi trường của Terminal cũ; việc đặt biến ở Terminal không cập nhật ngược vào IDE/Codex. Không dump environment/heap của process Java khác, không đóng backend đang giữ cấu hình còn dùng được.

## 2. Xác định mật khẩu PostgreSQL đã lưu

Mở DBeaver bằng tài khoản Windows hiện tại. Chọn connection **quizai_v2_dev** → Edit Connection. Kiểm tra Host `127.0.0.1`, Port `5432`, Database `quizai_v2_dev`, Username **quizai_v2_dev**. Metadata file không cho biết username; phải xác nhận qua UI.

Nếu password đã lưu và UI cho phép chủ máy xem/copy, dùng ngay trong prompt ẩn của bước 4, không đưa vào câu lệnh, screenshot hoặc chat. Dùng Test Connection để xác minh cấu hình. Nếu username là `postgres` hay role khác, kết nối đó chưa cung cấp password của dedicated role `quizai_v2_dev`; không sửa role/password database để làm cho khớp.

Có thể chạy truy vấn metadata sau trong SQL editor mới của connection, sau khi kiểm tra không có transaction đang chỉnh sửa dữ liệu:

```sql
BEGIN READ ONLY;
SELECT current_database() AS database_name,
       session_user AS login_role,
       current_user AS effective_role,
       inet_server_addr()::text AS server_address,
       inet_server_port() AS server_port,
       current_setting('server_version') AS server_version,
       pg_get_userbyid(d.datdba) AS database_owner,
       (SELECT pg_get_userbyid(nspowner)
          FROM pg_namespace WHERE nspname = 'public') AS public_schema_owner
FROM pg_database d
WHERE d.datname = current_database();
ROLLBACK;
```

DEV phải là database/login/owner `quizai_v2_dev`; TEST tương ứng `quizai_v2_test`. Kiểm tra cả `session_user` và `current_user` để tránh nhầm `SET ROLE` với credential đăng nhập của role đó. Query không trả hàng dữ liệu người dùng hay password hashes. Đây chỉ là xác minh identity, chưa phải readiness/Flyway acceptance.

Với TEST: chưa tìm thấy saved connection V2 TEST trong DBeaver. Kiểm tra connection đã lưu trong pgAdmin qua UI, password manager hoặc ghi chú riêng đã dùng khi migration TEST thành công. Không mở `pgadmin4.db`/kho credentials bằng script và không truy vấn `pg_authid`. PostgreSQL không cung cấp lại plaintext password qua SQL. Nếu không còn bản lưu hoặc Terminal cũ, cần chủ sở hữu cấu hình cung cấp lại password hiện có bằng kênh riêng; phần xác thực TEST bị **BLOCKED**, không tự reset password hay sửa `pg_hba.conf` sang trust.

## 3. Xác định HMAC cũ

`Invoke-V2MvpDemo.ps1` chỉ nhận `QUIZAI_CLASS_JOIN_CODE_KEY` từ process environment hoặc prompt ẩn. Nó không lưu key vào checkpoint. `JoinCodeCodec` dùng nguyên byte UTF-8 của key, tối thiểu 32 byte, để tính HMAC-SHA256 của mã lớp. Database lưu digest không thể dùng để khôi phục key. Backup database cũng không phải bản lưu biến môi trường HMAC.

Ưu tiên Terminal khởi động cũ ở bước 1; tiếp theo là password manager/ghi chú cấu hình riêng của chủ dự án hoặc Run Configuration local mà chủ dự án đã lưu ngoài các file đã kiểm tra. Phải dùng **đúng key cũ, nguyên vẹn**, không trim/đổi encoding/hash/base64 lại. Không tạo key mới, dùng key mẫu, dò key hoặc dùng Gemini key thay thế. Nếu không còn nguồn cũ, guarded backend startup bị **BLOCKED**. Không tắt guard hoặc đổi mã lớp để vượt blocker.

## 4. Cấu hình và nghiệm thu sau khi đã tìm đủ thông tin

Các biến không bí mật đã được xác định từ source:

| Target | JDBC URL | Username |
|---|---|---|
| DEV | `jdbc:postgresql://127.0.0.1:5432/quizai_v2_dev` | `quizai_v2_dev` |
| TEST | `jdbc:postgresql://127.0.0.1:5432/quizai_v2_test` | `quizai_v2_test` |

Chỉ chạy từ đây khi đã có password của hai role và đúng HMAC cũ. Trong backend Terminal PowerShell 5.1 (ưu tiên Terminal cũ còn các biến), build trước khi nhập các secret còn thiếu:

```powershell
Set-Location -LiteralPath 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat :quizai-server:assemble :quizai-client:classes :quizai-admin:classes --offline --console=plain --no-daemon --no-configuration-cache
if ($LASTEXITCODE -ne 0) { throw 'Build failed; stop acceptance' }
& .\quizai-server\Initialize-Task013LiveEnvironment.ps1
```

Initializer điền URL/role đúng contract, hỏi ẩn những secret còn thiếu, kiểm tra models.list bằng header và cho chủ dự án chọn allowlist theo quyền/chi phí. Không tự lưu secret ra đĩa. Không tự kết nối database hoặc sinh nội dung. Models.list thành công chưa chứng minh JSON/text generation thành công. Giữ nguyên consent Teacher hoặc chỉ bật khi chủ dự án chủ động nhập `ENABLE_TEACHER_AI`.

Sau setup thành công, xác minh cả database bằng script **chỉ đọc** có sẵn (script này hỏi lại mật khẩu ẩn):

```powershell
& .\quizai-server\Invoke-V2ReadinessDiagnostics.ps1 -PsqlPath 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
```

Chỉ tiếp tục khi cả hai có source/artifact readiness PASS: 24 bảng nghiệp vụ, 6 migrations thành công, 64 CHECK, đúng role/owner/checksum. Nếu không đạt, dừng và giữ evidence, không chạy script migration.

Khởi động trong cùng backend Terminal, dùng port 18081 nếu chưa bị chiếm:

```powershell
& .\quizai-server\Invoke-V2MvpDemo.ps1 -KeepServer -Port 18081
```

Không thêm `-E2E`/`-NewDemo`. Runner từ chối port bị chiếm, chạy Java readiness/Flyway validation trước khi phục vụ. Không dừng process khác để lấy port. Không tạo fixture DEV. Xem lệnh chạy Student và Teacher trong hai Terminal mới **không chứa secret backend** tại [LIVE_ACCEPTANCE_SETUP.md](LIVE_ACCEPTANCE_SETUP.md).

Chỉ gửi trạng thái Present, kết quả identity/readiness và đường dẫn summary không bí mật. Không gửi environment dump, PSReadLine history, password, HMAC, Gemini key, bearer token, kho credentials hoặc backup. Nếu thiếu HMAC/mật khẩu, giữ live acceptance BLOCKED tại đúng bước; offline/fixture PASS không thay thế nghiệm thu thật.

## Verification của hướng dẫn

V6 SQL SHA256 vẫn `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; frozen release SHA256 vẫn `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`. Không sửa source runtime, initializer, schema, migrations, frozen release hoặc dữ liệu trong lần kiểm tra này. Chỉ cập nhật tài liệu; không chạy lại Gradle suites cho thay đổi tài liệu. Các khối PowerShell được parse bằng Windows PowerShell 5.1, không thực thi credential setup/network/startup.
