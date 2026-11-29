# Ma trận nghiệm thu — Không có "PASS" nếu chưa kiểm chứng

**Phân loại bằng chứng:** `UNIT/HTTP_FIXTURE` = test logic/UI với fixture; `NATIVE_FXML` = mở/render cửa sổ; `REAL_GUI_DEV` = thao tác JavaFX thật đến PostgreSQL V2 DEV; `NOT_RUN` = chưa nghiệm thu. Mỗi hàng báo rõ loại bằng chứng.

| ID | Tình huống cần kiểm chứng | Điều kiện PASS |
|---|---|---|
| UX-01 | Mở từ sidebar `Bộ đề → Tạo bộ đề` | Có **đúng 2 bước**; `Giao bài` không nằm trong stepper. |
| UX-02 | Trang đầu hiển thị | Tên đề, "Từ ngân hàng", "Tự soạn", "Tạo bằng AI — Sắp có", bộ đếm và Tiếp tục; không có khung thống kê/cấu hình lịch giao. |
| UX-03 | AI chưa tích hợp thật | Card AI disabled + tooltip/label nêu lý do; không gọi endpoint Gemini/không fake dữ liệu. |
| UX-04 | Thêm 2 câu từ ngân hàng A, sang B rồi quay lại | Câu được chọn giữ nguyên theo `versionId`, không nhân đôi, đúng thứ tự. |
| UX-05 | Chọn câu DRAFT từ ngân hàng | Không thể thêm làm câu đủ điều kiện; chỉ chọn `APPROVED` hoặc đưa vào luồng duyệt rõ ràng. |
| UX-06 | Chọn phiên bản lịch sử đã duyệt | Đúng `versionId` lịch sử; không bị thay bằng bản nháp mới. |
| UX-07 | Chưa có ngân hàng, chọn Tự soạn | Có cách tạo/chọn ngân hàng ngay trong ngữ cảnh, không âm thầm viết sai ngân hàng. |
| UX-08 | Tự soạn MCQ với 2, 4, 10 lựa chọn | Cho phép 2–10, mặc định 4, đúng một đáp án; thiếu thông tin thì chặn lưu. |
| UX-09 | Tự soạn và lưu lần đầu | Server tạo DRAFT, hiện rõ "Chờ duyệt"; không báo đã có trong quiz hợp lệ khi chưa duyệt. |
| UX-10 | Bước 2 duyệt câu nháp | Gọi API `approve`, dùng `APPROVED versionId` từ server rồi mới cho lưu quiz. |
| UX-11 | Chỉnh câu đã duyệt | Có version mới; không sửa đè version cũ; nếu version mới DRAFT thì không được tự chọn ngay. |
| UX-12 | Không tên đề / không câu / còn draft chưa duyệt | Chặn `Lưu bộ đề`, chỉ đúng trường cần sửa, không gửi `createQuiz`. |
| UX-13 | Lưu bộ đề hợp lệ | Gửi một lần `createQuiz(title, orderedVersionIds)`, đúng số lượng, thứ tự, trạng thái; hiện tên/ID server trả về. |
| UX-14 | Double click hoặc request đang chạy | Nút Lưu bị khóa khi pending; không tạo hai bộ đề do double click. |
| UX-15 | Server lỗi/timeout | Không mất nội dung/selection; không báo thành công giả, không blind retry khi không biết server đã commit chưa. |
| UX-16 | Chuyển bước qua lại | Giữ tên đề, số câu, thứ tự và nội dung chưa lưu (hoặc cảnh báo trước khi hủy phần chưa lưu). |
| UX-17 | Sau lưu chọn Về danh sách | Bộ đề đã tạo nằm trong danh sách đọc lại từ API. |
| UX-18 | Sau lưu chọn Giao cho lớp | Trang assignment mở đúng quiz đã lưu, chưa tự tạo/publish assignment; lớp, lịch, lượt làm chỉ nhập ở đây. |
| UX-19 | Điều hướng khỏi wizard khi chưa lưu / Logout | Thông báo mất dữ liệu, xử lý lựa chọn ở lại/rời trang; không treo shell. |
| UX-20 | Khung hình 1280×800 và 1024×720 | Không cắt nút chính và control quan trọng; nội dung cuộn hợp lý, keyboard focus rõ. |
| REG-21 | Ngân hàng, version, lớp, assignment/results hiện hữu | Nghiệp vụ cũ vẫn hoạt động bằng API thật; không tạo menu câm/placeholder. |
| SEC-22 | Assigned exams, DB, AI và credential | Không thay behavior cấm AI khi thi, không thay Flyway/schema, không log secret, không làm mất dữ liệu. |

## Tự động hóa tối thiểu

- Bổ sung `guiBehaviorTest` cho `UX-01` đến `UX-18` ở mức loopback HTTP fixture (không nhất thiết mọi test là full keyboard automation; cần các case quan trọng).
- Bổ sung FXML mới vào `javafxSmokeTest`, nếu có thêm FXML.
- Giữ kiểm thử logic `versionId`, validate form, state trên UI, in-flight guard, handling lỗi và trạng thái AI.
- **Không xóa/skips test cũ** để bảo đảm Gradle PASS. Thay assertion cũ theo giao diện mới nếu hành vi nghiệp vụ vẫn hợp lệ.
- Khi chạy được trên Windows, dùng lệnh:

```powershell
Set-Location 'D:\HK1 nam 3\DACS4\QuizAI-Desktop'
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest --console=plain
```

Nếu không có JavaFX display (ví dụ Codex chạy headless), báo rõ `NATIVE_FXML NOT_RUN`; không đánh dấu PASS.

## Nghiệm thu GUI thật sau khi offline PASS

- Chỉ dùng backend đã khởi động đúng `quizai_v2_dev` và được startup guard xác minh. Không sử dụng TEST/V1 để tạo demo GUI.
- Tạo dữ liệu demo mới có tên dễ nhận diện; không xóa/truncate dữ liệu cũ.
- Đăng nhập TEACHER bằng thông tin riêng trong Terminal, tạo ngân hàng/câu nháp, duyệt câu, chọn vài câu đã duyệt, tạo quiz, quay về danh sách, chuyển `Giao cho lớp`; kiểm tra assignment mới **chỉ** xuất hiện sau khi người dùng tạo/giao.
- Có thể thử Student riêng nếu kiểm tra kết nối assignment; **không tuyên bố full Student E2E** chỉ từ fixture Admin.
- Ghi bằng chứng PASS/FAIL không chứa mật khẩu, API key, token, HMAC hoặc dữ liệu riêng tư. Không cần chạy migration hay gọi Gemini.

## Điều kiện hoàn thành task

1. Các testcase chính `UX-01` đến `UX-19` có bằng chứng; các trường hợp chưa chạy phải báo `NOT_RUN`.
2. Gradle compile/build và các kiểm thử hiện có không có regression chưa giải thích.
3. JavaFX Admin thực tế render được wizard **2 bước**, AI disabled, mở được nhánh ngân hàng/tự soạn.
4. Không chạm Flyway/ERD, không tác động dữ liệu PostgreSQL ngoài các thao tác demo được người dùng thực hiện.
5. Báo danh sách file sửa, commit local nếu có, và hướng dẫn chạy GUI; **không push GitHub nếu chưa được yêu cầu**.
