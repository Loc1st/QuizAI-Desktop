# TASK-009C-FIX — Assignment question selection UX

Ngày: 2026-12-02. QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 được giữ nguyên.

## Kết quả và phạm vi

Đã sửa source JavaFX thật cho bước chọn nguồn, danh sách bộ đề và chọn câu từ ngân hàng. TASK-009C được chủ dự án tạm chấp nhận; **OWNER VISUAL APPROVAL cho bản FIX: PENDING**. Functional regression và visual review được đánh giá riêng.

Quy tắc một môn là yêu cầu mới được chủ dự án phê duyệt trực tiếp trong TASK-009C-FIX: chỉ áp dụng khi chọn câu trực tiếp để giao. Tạo bộ đề và bộ đề có sẵn vẫn có thể chứa nhiều môn. Không thêm ràng buộc backend hoặc đổi REST/schema.

| Hạng mục | Kết quả |
|---|---|
| FUNCTIONAL REGRESSION | PASS — cả sáu Admin tasks, Java21, native localhost HTTP fixture |
| VISUAL REVIEW | Đã render native và mở ảnh; tiếp tục chờ chủ dự án duyệt |
| REAL DEV GUI | NOT VERIFIED — chưa chạy với tài khoản/cấu hình DEV thật |
| REAL TEST DB | NOT VERIFIED — chưa chạy PostgreSQL TEST thật |
| REAL GEMINI | NOT RUN — không bật hoặc gọi provider |

## Thay đổi giao diện

Màn chọn nguồn chỉ còn hai card đồng nhất, căn giữa, cùng một hàng ở cả ba kích thước kiểm tra. Icon tile80px, card272px, gap16px, CTA tím. Form bộ đề/ngân hàng chỉ xuất hiện sau khi chọn phương thức; vùng preview trống được bỏ. Stepper dùng ba vòng tròn số nối bằng đường kẻ, có bước active; header được gọn lại ở desktop. Khối thiết lập/người nhận/thời gian và nội dung xác nhận cuối giữ nghiệp vụ và cấu trúc hiện có.

Danh sách bộ đề là trang riêng: search theo tên và metadata thực, Làm mới bộ đề, selected state, tên/số câu/môn/chương tổng hợp từ catalog và đúng question versions. Nút Xem toàn bộ đề nằm trên danh sách để truy cập ngay; preview là dialog cuộn, hiển thị mọi câu, phương án và nhãn đáp án đúng. Không có quiz/assignment POST khi tìm, chọn, làm mới hoặc xem.

Ngân hàng dùng component dành riêng cho Assignment. Ba panel phân loại theo V1: môn selectable, chương ComboBox (Tất cả chương / chương cụ thể / Chưa phân loại chương), độ khó segmented. Không tự chọn môn. Trước khi chọn môn có hướng dẫn, không để ListView trống lớn. Search nói rõ phạm vi nội dung trong môn đang chọn, có xóa từ khóa và Làm mới.

Kết quả dùng ListView ảo hóa: checkbox có accessible text, nội dung wrap/preview220 ký tự, tên chương, phiên bản, badge độ khó không wrap và icon xem chi tiết. Space chọn/bỏ dòng; Enter mở chi tiết. Chỉ câu APPROVED, cùng môn và được API owner-scoped trả về mới được chọn.

Panel đã chọn chiếm30% tại workspace từ900px trở lên; dưới900px xuống dưới danh sách. Có số câu thật, tên môn, số theo chương, số Dễ/Trung bình/Khó, danh sách cuộn, bỏ từng câu/bỏ tất cả, Lên/Xuống và xem toàn bộ. Thống kê chương có vùng cuộn giới hạn chiều cao để nhiều chương không đẩy danh sách quá dài. Danh sách chọn giữ đúng snapshot phiên bản và thứ tự. Delete bỏ dòng; Alt+Up/Down đổi thứ tự trong danh sách chọn.

Footer Quay lại/Tiếp tục được giữ ngoài ScrollPane; Quay lại ở bước chọn nguồn trở về hai card. Nếu có nội dung đã chọn thì hỏi xác nhận. Quay lại từ Thiết lập giữ nguyên môn, chương, tìm kiếm, độ khó và thứ tự. Lối về danh sách bài giao vẫn có confirmation hiện có. Nút Quay lại nằm trong footer cố định thay vì lặp thêm một nút trong toolbar.

## Ràng buộc chọn câu và thời điểm ghi

`AssignmentQuestionSelection` lưu theo questionId, giữ chính xác questionVersionId; chặn bản trùng cùng câu dù version khác. Bộ lọc chỉ thay danh sách kết quả; không thay danh sách đã chọn. Chọn tất cả/Bỏ chọn kết quả chỉ tác động tập đang lọc. Giới hạn200 câu hiện có được giữ.

Đổi môn khi có lựa chọn dùng dialog: “Đổi môn học sẽ bỏ các câu hỏi đang chọn. Bạn có muốn tiếp tục không?”. Hủy giữ cả môn, keyword và câu; đồng ý xóa câu cũ rồi tải đúng chương của môn mới, đưa bộ lọc về trạng thái phù hợp. Không cho chọn câu thiếu môn. Câu có môn nhưng topicId null chỉ nằm trong nhóm Chưa phân loại chương của chính môn đó; không sửa metadata và có hướng dẫn phân loại qua Tạo bộ đề.

Kiểm tra một môn/APPROVED/unique questionId/versionId được thực hiện khi chọn, trước chuyển bước và ngay trước handler ghi hiện có. Component không gọi create/approve/update question. `QuestionPicker` cũ của Quiz Builder không bị sửa hoặc áp giới hạn mới; mode Assignment được tách thành component riêng và tái sử dụng nhãn metadata/LineIcon/CSS V1.

Create quiz từ câu đã chọn vẫn chỉ diễn ra sau xác nhận giao, giữ preparedQuiz khi gặp422. Unknown write/publish503 vẫn chặn blind rePOST, đối chiếu bản nháp rồi publish đúng assignment ID. Không tự tạo bản sao khi Back/Next; không tự approve hoặc thay snapshot. Bộ đề có sẵn đi qua nhánh quiz ID và không chịu giới hạn một môn.

## File sửa trong TASK-009C-FIX

| File | Thay đổi |
|---|---|
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherWorkspaceController.java | Tách source pages, method cards, stepper, browse/search/metadata/preview, kiểm tra direct selection trước bước và trước ghi |
| quizai-admin/src/main/java/com/quizai/admin/ui/components/AssignmentQuestionPicker.java | Mới: UI mode Assignment, REST loading/error/retry, filters, virtual lists, selected summary, dialogs/preview |
| quizai-admin/src/main/java/com/quizai/admin/ui/components/AssignmentQuestionSelection.java | Mới: model lựa chọn một môn, unique questionId, phiên bản/thứ tự và validation |
| quizai-admin/src/main/resources/css/assignment.css | Bổ sung scoped styles cho source cards, stepper, selection panel, native list/control/error/interaction states |
| quizai-admin/src/test/java/com/quizai/admin/ui/AssignmentQuestionSelectionTest.java | Mới: ba regression tests về eligibility, filter/order, duplicate và cap/reload |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/AuthoringWorkflowBehavior.java | Native regression mới, dữ liệu fixture nhiều câu/hai môn, server ACK đa môn, ảnh shell/dialog, geometry và scrollbar assertions |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/TeacherBehavior.java | Điều hướng phương thức mới; assertion historical preview chuyển tới review nơi nội dung được render, giữ assertions nghiệp vụ |
| PRODUCT.md / DESIGN.md / docs/v2/CURRENT_STATUS.md | Ghi nhận giới hạn riêng của quick assignment, component và checkpoint |
| docs/v2/task009c-assignment/QUESTION_SELECTION_FIX_PLAN.md | Kế hoạch thực hiện |
| docs/v2/task009c-assignment/question-selection-fix/SCREENSHOTS.md | Chỉ mục BEFORE/AFTER và hash |
| docs/v2/task009c-assignment/QUESTION_SELECTION_FIX_RESULTS.md | Báo cáo này |

Không sửa source QuizBuilderController, QuestionPicker cũ, BankBrowseController, FXML, base quizai-design.css hoặc theme.css trong FIX. Các file modified/untracked từ009A/B/C trước đó được giữ; git diff so với HEAD không phải delta riêng của nhiệm vụ này. Không reset/stash/revert/commit/push; không thay backend/common contract, migrations, database, auth/HMAC/chấm điểm; không đưa .agents/secrets/logs/build outputs vào Git.

## Functional regression

Lệnh kiểm tra cuối dùng Temurin21.0.13, JavaFX native Windows:

```text
gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest --continue --console=plain
```

Lần chạy cuối trên source bàn giao: exit0, BUILD SUCCESSFUL in 1m13s,15 actionable tasks (10 executed,5 up-to-date). Tổng5 JUnit PASS,0 fail/skip (BankBrowseModel2 + AssignmentQuestionSelection3); smoke7/7 FXML native PASS. Không suy diễn thành full repository/backend build PASS.

| Task | Kết quả |
|---|---|
| :quizai-admin:build | PASS |
| :quizai-admin:check | PASS |
| :quizai-admin:javafxSmokeTest | PASS —7/7 FXML |
| :quizai-admin:guiBehaviorTest | PASS |
| :quizai-admin:authoringWorkflowBehaviorTest | PASS — bao gồm single-subject, refresh/error, multi-subject Builder/quiz publish |
| :quizai-admin:bankBrowseBehaviorTest | PASS |

| Kịch bản | Bằng chứng |
|---|---|
| Hai phương thức, không chọn mặc định, Next disabled | Native controller và screenshot; geometry assertion hai card bằng nhau ở ba Stage sizes |
| Chọn bộ đề / search / refresh / metadata | Native ListView, search, selected ID; metadata lấy từ owner versions/catalog; không có horizontal scrollbar |
| Một môn, nhiều chương | Chọn câu ở chương1 rồi chương2, xác nhận danh sách vẫn có cả hai |
| Độ khó + search + chương | Khó không khớp thì kết quả rỗng nhưng câu đã chọn còn nguyên; MEDIUM/topic2 được giữ qua Back |
| Bulk chọn/bỏ tập lọc | Chọn tất cả chương2 thêm đúng câu; bỏ chương2 giữ câu chương1; chọn lại không tạo duplicate |
| Danh sách lớn / bỏ / thứ tự | Chọn70 câu APPROVED thực trong HTTP fixture, virtualization; bỏ từng câu, bỏ tất cả; Lên/Xuống đổi đúng version order |
| Đổi môn / Cancel | Dialog nêu hậu quả; hủy giữ môn/search/câu cũ |
| Đổi môn / OK | Xóa lựa chọn rồi tải chương đúng môn; kết quả không chứa môn khác |
| Chờ duyệt / thiếu môn / trùng version cùng câu | Native eligibility và JUnit chặn; static guard từ chối mixed-subject/ineligible list |
| Chưa phân loại chương | Native nhóm topicId null chỉ có câu của đúng môn; câu thiếu subject bị loại |
| Preview | Đề có ba câu kiểm tra cả câu thứ ba và toàn bộ bốn phương án; selected preview đúng hai câu/thứ tự; correct labels rõ |
| Back/Next | Giữ subject/topic/query/difficulty/order; counters không có create quiz/assignment/publish |
| Refresh / lỗi503 / retry | GET thật đang chờ, Next disabled; lỗi giữ hai lựa chọn, khóa Next; retry khôi phục readiness và nhãn chương |
| Keyboard | Native ListView KEY_PRESSED Space chọn/bỏ; handlers Enter/Delete/Alt+Up/Down có accessible actions. Chưa nghiệm thu bàn phím vật lý toàn luồng |
| Cancel /422 /503 / unknown write | Assertions cũ về không ghi khi Cancel, prepared quiz reuse, draft reconciliation, không blind rePOST tiếp tục chạy |
| Bộ đề nhiều môn và Tạo bộ đề | Dùng UI Quiz Builder cũ chọn câu ở hai môn, lưu đúng ordered version IDs; chọn quiz đó trong Assignment, publish ACK PUBLISHED, không create thêm quiz |
| TASK008/009A/B | PDF, catalog/version/approve, auth/navigation guards, bank search/filter/history/exact edit route tiếp tục regression |

Có các lần thử giữa chừng thất bại do locator nút preview cũ, assertion đặt tại vùng inline preview đã bỏ, timing khi mở dialog/nguồn đang loading; đã sửa hành trình/locator và scheduling event, không xóa assertions nghiệp vụ. Kiểm tra ảnh cũng phát hiện/fix nhãn chương trống sau reload items, CSS list-cell áp nhầm ComboBox, chiều cao GridPane dư (đổi cột kết quả/summary sang HBox/VBox, theo dõi cả Scene height để resize), scrollbar ngang và selector màu error bị ghi đè. Không vô hiệu hóa test hoặc sửa expected business values để ép PASS.

Ba lỗi checksum CRLF lịch sử vẫn ghi riêng: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Không chạy lại server/full suite không liên quan; không sửa checksum/archive/migrations. Admin PASS không có nghĩa full repository/backend PASS.

## Visual review và giới hạn

[Ảnh BEFORE/AFTER và SHA-256](question-selection-fix/SCREENSHOTS.md). BEFORE được sao chép trước khi sửa từ checkpoint009C, giữ originals. Mọi ảnh FIX mới nằm trong thư mục riêng, không ghi đè docs/v2/task009c-assignment/after.

| Outer Stage | Scene / kích thước PNG | Workspace ngang sau padding |
|---|---|---|
|1024×720|1008×681|722px;713px khi có scrollbar|
|1280×800|1264×761|978px;969px khi có scrollbar|
|1920×1080|1904×1041|1618px;1609px khi có scrollbar|

Ảnh Scene bao gồm shell/sidebar238px và topbar80px, không gồm viền/titlebar Windows. Dialog được chụp Scene riêng. Session label nêu HTTP fixture · kiểm thử. Fixture có dữ liệu minh họa, không phải DEV hoặc PostgreSQL thật. Các PNG builder khác trong cùng folder chỉ là regression capture, không phải redesign009B.

Đã sửa locator ảnh cuộn từ ScrollPane đầu tiên (sidebar shell) sang ScrollPane chứa workspace; ảnh cuối trang có assertion vị trí cuộn thật. Đã mở kiểm tra ảnh hai phương thức, quiz browser, chưa chọn môn, panel chọn nhiều chương/70 câu, màn cuộn cuối ở1024px, preview, dialog đổi môn, loading/error. Tỷ lệ, font, màu metadata, nút/icon/selected/focus và spacing theo V1. Không dùng detector HTML/CSS làm bằng chứng native. Functional PASS độc lập với **OWNER VISUAL APPROVAL: PENDING**.

Khác biệt/giới hạn: Quay lại ở footer cố định thay vì lặp toolbar; chapter là ComboBox để dành chỗ cho câu hỏi, hỗ trợ chọn lần lượt nhiều chương; dưới900px workspace panel đã chọn xuống dưới và cần cuộn dọc. Tên chương dài có thể ellipsis trong ComboBox; đầy đủ trong popup, metadata/preview. Preview là dialog cuộn thay vì vùng inline. Dữ liệu question/catalog tải từ API hiện có, metadata quiz cần các GET history; latency với owner lớn cần nghiệm thu trên runtime thật. Chưa nghiệm thu DEV/TEST DB, Gemini, DPI khác, screen reader hoặc toàn bộ phím vật lý. Không tự đánh dấu owner approval.

Dừng ở TASK-009C-FIX để chủ dự án nghiệm thu; không chuyển màn hình hoặc task khác.

Bộ ảnh bàn giao: 12 BEFORE, 28 AFTER dành riêng selection, có hash trong chỉ mục. `git diff --check` PASS. Ảnh/nội dung source009C cũ được giữ; không có commit/push.
