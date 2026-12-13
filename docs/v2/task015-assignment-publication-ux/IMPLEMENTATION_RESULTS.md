# TASK-015 — Kết quả triển khai

## Chức năng

- Giữ wizard ba bước. Mặc định vào danh sách bộ đề; tìm tên/môn/chương, lọc theo danh mục thật, nêu lý do không sử dụng được. Handoff quizId từ builder giữ nguyên.
- Thiết lập chia thông tin, người nhận, thời gian, công bố. Tên tự điền khi chưa có tên riêng. Người nhận phân biệt đang tải, tải lỗi và lớp trống; tìm/chọn tất cả/bỏ chọn khi giao một phần lớp.
- Mở ngay được chốt bằng database clock, không dùng mốc lúc mở form. Preset đóng30/60/120/1440 phút, duration15/20/30/45/60/90, lượt1/2/3/5; custom Spinner không yêu cầu gõ. Lịch cố định không tự dịch.
- `TimePicker` native 24 giờ, mặt đồng hồ, Spinner đủ00–23/00–59, phút nhanh, chọn chính xác13:37, Hủy/Xác nhận, owner/focus/accessibility. Calendar readonly dd/MM/yyyy. Cùng control dùng cho mở, đóng và công bố.
- Publication dialog chung: điểm OPEN/CLOSE/FIXED/MANUAL, đáp án CLOSE/FIXED/MANUAL trong draft mới; timestamp/null V6 thật. Bài cũ vẫn KEEP và trạng thái/lock từ backend. Reset chỉ đổi form, không ghi.
- Tóm tắt sống, form65/35 ở cửa sổ rộng và xếp dọc khi hẹp; footer nằm ngoài ScrollPane. Trường tên/lớp thiếu được đánh dấu và focus; helper lỗi vẫn giữ sau toast.
- Admin Toast overlay góc phải trên, icon/tiêu đề/đóng, timeout và bám cửa sổ khi resize; pending không báo thành công. Create/publish giữ ACK và uncertain reconciliation cũ.
- Student terminal chỉ sau ACK: tổng điểm thang10 hoặc chờ công bố, số câu/lượt và điều kiện đáp án. Không giữ thanh autosave/vùng làm bài khóa trên màn hình kết quả. Có Làm mới kết quả, quay về danh sách, Xem đáp án chỉ khi backend cho phép.

## File TASK-015

Production mới: Admin `components/AssignmentSchedule.java`, `components/TimePicker.java`; server `exams/AssignmentScheduling.java`.

Production sửa: Admin `TeacherWorkspaceController.java`, `PublicationDialog.java`, `Toast.java`, `css/publication.css`; Client `ExamController.java`; server `ExamDtos.java`, `TeacherExamService.java` (chỉ normalization intent trước nghiệp vụ V6 cũ).

Test mới: `AssignmentSchedulingTest`, `V2AssignmentPublicationIntegrationTest`, native `SchedulingBehavior` và Gradle task tương ứng. Fixture hiện có AuthoringWorkflowBehavior/TeacherBehavior/PublicationBehavior/StudentBehavior được cập nhật theo nhãn/mặc định mới, giữ các assertion nghiệp vụ cũ. Publication screenshots ghi vào build TASK-015, không ghi đè TASK-012.

Các file dirty TASK-011/012/013/014 từ đầu phiên được bảo toàn. Không reset/clean/commit/push. Diff migrations, V2 schema guard/release, cấu hình local, BAT và IntelliJ không có thay đổi TASK-015.

## Verification

| Kiểm tra | Kết quả | Evidence |
|---|---|---|
| Common | PASS42/42 | `quizai-common/build/test-results/test/` |
| Admin / Client unit | PASS14/14 và23/23 | module `build/test-results/test/` |
| Full server | **231/234 PASS, 3 FAIL lịch sử** | `build/task015-final-regression.log`, server test report |
| V6 schema / deployment guards | PASS67/67 và26/26 | server `build/test-results/v2SchemaTest`, `v6DevDeploymentTest` |
| PostgreSQL18 TEST + MVC/security/services thật | PASS1/1 | `build/task015-postgres-final.log`, integrationTest report |
| Native publication | PASS | final-regression + admin-polish log |
| Native Teacher authoring/assignment | PASS | admin-polish log; `build/task015/native-verified/` |
| Native Teacher/Student behavior | PASS | final-regression; Student polish log |
| Student resize evidence cuối | PASS | `build/task015-student-evidence.log`; đúng cả width/height trước capture |
| Clock/scheduling/toast | PASS | final-regression; `build/task015/controls/` |
| JavaFX FXML smoke cả hai module | PASS | final-regression log |
| Compile, server assemble, desktop build/check/distZip/distTar/installDist | PASS | final-regression (các task này thành công); admin/student polish logs |
| GUI → Backend process → DEV end-to-end mới | NOT_RUN | Owner checklist riêng |
| Gemini thật | NOT_RUN / không cần cho TASK-015 | Không phát sinh request Google |
| Owner visual approval | PENDING | Không tự nghiệm thu thay owner |

Full Gradle command có exit1 vì ba lỗi lịch sử; không gọi toàn hệ thống PASS. Ba lỗi không được sửa expected checksum:

1. `FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1`.
2. `LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift`.
3. `P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables`.

PostgreSQL TEST chạy `V2Readiness.verify` thật (identity/owner/PostgreSQL18/table set/integrity/Flyway validate6) trước fixture. Request authenticated MVC tạo assignment default thật, publish, hai Student thi đồng thời về trạng thái, một Student autosave rồi submit; score normalized1 hiển thị độc lập, correctOptionKey vắng, Student còn lại vẫn IN_PROGRESS. Duplicate submit giữ cùng attempt. Công bố đáp án sớm bị chặn. Bài có cửa sổ1phút/duration20phút có deadline đúng closesAt. Transaction rollback so sánh lại count/UUID/content fingerprints của24 bảng; không xuất nội dung cá nhân. Đây không phải GUI-to-DEV acceptance hoặc load test request song song.

## Bảo toàn và giới hạn

- Database schema impact **NONE**, V6/24 bảng. V6 SQL SHA256 `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; frozen release SHA256 `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9` giữ nguyên. Không đổi bytes migrations V1–V6/checksum/guard.
- Mở ngay chốt khi create draft; nếu publish thất bại rồi được tiếp tục muộn, giữ timestamp đã ACK, không tự dịch lịch. Xem API_AND_SECURITY.
- Không thêm policy engine, scheduler, score/answer enum columns, thông báo push hay chức năng thu hồi nội dung đã mở.
- Lịch Student dự kiến chỉ hiển thị khi DTO có dữ liệu đáng tin cậy; không suy đoán lịch từ clock JavaFX. Không thêm thời gian làm bài nếu thiếu dữ liệu chắc chắn.
- Student toast toàn ứng dụng không được xây dựng lại; TASK-015 cải tiến overlay Admin đang có. Student giữ helper lỗi/uncertain và loading hiện có để tránh thay đổi luồng thi.
- Không xác nhận physical Robot/assistive technology testing, GUI DEV E2E, backend restart trong lúc thi thật, hoặc toàn bộ biến thể timezone chỉ từ native fixtures. Có validation DST ambiguous/nonexistent cho lịch cố định; backend dùng Instant.

Khởi động lại cả backend, Teacher và Student bằng launcher hiện có sau khi lưu draft/kết thúc lượt thi. Xem [ACCEPTANCE.md](ACCEPTANCE.md).
