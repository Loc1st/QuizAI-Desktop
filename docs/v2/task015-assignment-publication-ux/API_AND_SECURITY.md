# TASK-015 — Scheduling, publication và bảo mật V6

## Contract tương thích

Giữ endpoint `POST /api/v2/teacher/assignments`, các trường timestamp và constructor request cũ. Thêm các trường **tùy chọn trong request**, không phải cột database:

| Trường | Ý nghĩa |
|---|---|
| `openImmediately: true` | Lấy clock database sau lock ngắn trong transaction create |
| `closesAfterMinutes` | Khoảng mở thật 1–525600 phút, tính từ opensAt |
| `scoreTiming` | OPEN → opensAt; CLOSE → closesAt; FIXED → timestamp gửi; MANUAL → NULL |
| `answerTiming` | CLOSE → closesAt; FIXED → timestamp gửi; MANUAL → NULL; OPEN bị từ chối |

Không gửi các trường mới thì giữ nguyên timestamp/null của client cũ. Mode lạ bị từ chối. `AssignmentScheduling` chuyển request intent thành request timestamp thông thường trước validation/INSERT; không lưu enum mới và không suy diễn mode của bài lịch sử.

Giới hạn duration 1–1440 phút, maxAttempts 1–100 giữ nguyên. Backend cho phép duration dài hơn khoảng mở: deadline vẫn là `min(start + duration, closesAt)`. UI giải thích vào muộn còn ít thời gian; không tự đổi duration.

Mở ngay chốt tại **transaction tạo draft**, sau xác nhận của giảng viên. Publish vẫn là request riêng theo kiến trúc hiện có. Nếu publish lỗi và draft được tiếp tục sau đó, timestamp bất biến đã ACK được giữ; không tự dịch lịch hoặc tạo draft mới. Không có transaction phân tán hay retry ghi mù quáng.

## Mặc định chỉ cho bài mới

- Mở ngay; đóng sau 60 phút; 20 phút/lượt; tối đa 1 lượt; tất cả thành viên hiện tại.
- Điểm: scoreReleaseAt = opensAt. Chỉ attempt terminal và có kết quả chấm hợp lệ mới được xem tổng điểm.
- Đáp án: answerReleaseAt = closesAt; AFTER_ASSIGNMENT_CLOSE. Tất cả điều kiện an toàn ở backend vẫn bắt buộc.
- Lịch cố định không dịch theo giờ mở/đóng mới; lịch đáp án sớm hơn giờ đóng bị chặn. Chọn manual gửi NULL thật.
- Bài cũ mở dialog ở KEEP, hiển thị timestamp thực tế; không áp dụng mặc định mới qua việc tải màn hình.

## Quyền và chống rò rỉ

Teacher lấy từ authenticated principal; backend kiểm tra sở hữu lớp/bộ đề/câu hỏi, APPROVED version, membership và người nhận tại thời điểm ghi. Không tin recipient cache hoặc số lượng trên UI. Snapshot đề và recipient dùng UUID cũ.

Student API kiểm tra ownership từng attempt. Score chỉ trả khi terminal, tới mốc công bố và `normalized_score != NULL`. Điểm trả ở thang normalized 0–1; JavaFX format lên thang10, không tự chấm. Khi chưa được phép, score vắng mặt, không giả 0.

Đáp án cần qua cả ExamPolicy và `ExamStore.answersSafe`; giờ đóng toàn bài, lịch, attempt hợp lệ và trạng thái hoàn tất được kiểm tra ở server. Tổng điểm công bố sớm không mở correctOptionKey, explanation, per-question correctness hoặc answer key. AFTER_VALID_SUBMISSION cũ vẫn không được bỏ qua giờ đóng. Không đổi các guard TASK-012.

Autosave ACK/revision, start/submit request ID, idempotence, timeout finalizer, AI guard và reconciliation không thay thuật toán. Unknown create/publish không replay; assignmentId/quizId ACK được giữ để đối chiếu. API chưa ACK thì không thông báo giao thành công. Đóng popup / Hủy / Escape không ghi dữ liệu.

Database impact: **NONE**. V6, 24 bảng, migrations V1–V6, frozen release, HMAC và credentials giữ nguyên. Không migration, DEV fixture, Google request, hoặc thay dữ liệu lịch sử.
