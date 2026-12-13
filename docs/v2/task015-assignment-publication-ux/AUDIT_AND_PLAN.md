# TASK-015 — Audit và phạm vi triển khai

## Luồng và source đã kiểm tra

| Điểm vào | Source chính | Nghiệp vụ giữ lại / thay đổi |
|---|---|---|
| Bộ đề vừa lưu → Giao bài | `QuizBuilderController`, `ShellController`, `TeacherWorkspaceController` | Giữ quizId ACK từ TASK-014; không tự giao |
| Danh sách, chọn bộ đề, thiết lập, kiểm tra, create/publish | `TeacherWorkspaceController`, `AssignmentQuestionPicker`, `AssignmentQuestionSelection`, `V2ApiClient` | Giữ ba bước và đối chiếu ghi chưa rõ; bổ sung tìm/lọc, mặc định và lịch trực quan |
| Công bố từ danh sách/kết quả | `PublicationDialog`, `TeacherAnalyticsWorkspace`, `publication.css` | Một dialog dùng chung, giữ lịch thực tế của bài cũ và khóa nội dung đã công bố |
| Lịch nhập liệu | `TeacherWorkspaceController.timeInput` | Thay ô giờ nhập tay bằng `TimePicker`; model cũ giữ nội bộ để tương thích |
| Thông báo | Admin `Toast`, `AsyncController` | Tái sử dụng popup overlay; bổ sung icon, tiêu đề, đóng, di chuyển theo cửa sổ |
| Ghi và phân quyền | `ExamController`, `ExamDtos`, `TeacherExamService`, `ExamStore` | Giữ ownership, membership, recipient snapshot, approved versions và create/publish riêng |
| Thi, điểm, đáp án | `StudentExamService`, `ExamPolicy`, `ExamTimeoutFinalizer`, `ExamStore` | Giữ server grading, deadline, answer-safe guards và whitelist payload |
| Student danh sách/kết quả/review | Client `ExamController`, `StudentExamModel`, `StudentResultsWorkspace`, `StudentExperienceComponents` | Cải thiện màn hình terminal; giữ route lịch sử/kết quả và refresh từ backend |
| Schema | V4 assignments/attempts, V5 triggers, V6 identity; V2 readiness/release | Chỉ đọc; không đổi schema, migration, constraint, checksum |

## Vấn đề trước thay đổi

- Mốc mở/đóng được lấy từ lúc mở form; phải nhập giờ bằng bàn phím. Các khái niệm khoảng mở bài và thời lượng mỗi lượt thiếu phân biệt.
- Điểm mặc định đợi giờ đóng; không có draft intent độc lập để theo giờ mở khi giảng viên chỉnh lịch.
- Nguồn bộ đề có thêm lựa chọn trung gian; tên và phân loại chưa được dùng đầy đủ trong tìm kiếm.
- Trạng thái tải lỗi / lớp trống / chưa tải chưa được phân biệt đủ rõ.
- Student terminal vẫn trình bày như màn hình đang thi, làm trạng thái kết quả thiếu nổi bật.

## Kế hoạch đã thực hiện

1. Dùng timestamp V6 thật và helper server nhỏ để chốt mở ngay bằng database clock, không thêm cột policy.
2. Shared native `TimePicker`, `AssignmentSchedule`, preset và custom controls; giữ footer ngoài vùng cuộn.
3. Mở rộng dialog V6 đang có; draft lựa chọn riêng cho điểm/đáp án, lịch bài cũ giữ nguyên.
4. Tìm/lọc bộ đề; kiểm tra danh sách recipient, lỗi có nội dung giữ lại; thông báo sau ACK.
5. Student terminal hiển thị điểm tổng hoặc chờ công bố; review chỉ khi backend cho phép.
6. Unit, full regression, JavaFX native fixtures và PostgreSQL TEST rollback; chụp ảnh, mở trực tiếp, sửa rồi render lại.

Impeccable local 4.12.1: áp dụng hướng Operate, audit native, critique, clarify, distill, layout/adapt, harden và polish. Không có command Normalize trong phiên bản local; không giả lập command hoặc điểm duyệt của owner. Không dùng subagent, hooks, doctor/init, thư viện UI mới hay WebView.
