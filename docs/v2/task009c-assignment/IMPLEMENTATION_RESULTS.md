# TASK-009C — Assignment workspace

Ngày thực hiện: 2026-12-02. QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1 được giữ nguyên.

## Trạng thái bàn giao

| Hạng mục | Kết quả |
|---|---|
| FUNCTIONAL REGRESSION | PASS — sáu Admin tasks; native JavaFX + HTTP fixture localhost |
| VISUAL REVIEW | Đã render, mở ảnh và điều chỉnh tại cả ba kích thước; chờ chủ dự án nghiệm thu |
| OWNER VISUAL APPROVAL | PENDING — không tự đánh dấu PASS |
| REAL DEV GUI | NOT VERIFIED — chưa chạy với cấu hình/tài khoản DEV thật |
| REAL TEST DB | NOT VERIFIED — chưa chạy với PostgreSQL TEST thật |
| REAL GEMINI | NOT RUN — không bật hoặc gọi provider |

Không tiếp tục sửa giao diện TASK-009B. Các thay đổi chưa commit của TASK-009A/009B được bảo toàn. Không commit/push, reset/stash/revert hoặc thay backend, REST contract, schema, migrations, auth/HMAC hay nghiệp vụ thi.

## Triển khai thực tế

Trang quản lý có một tiêu đề, mô tả, search theo tên, Làm mới và CTA Giao bài mới. Bộ lọc trạng thái/lớp hoạt động trên dữ liệu owner-scoped đã tải. Tổng số lấy từ danh sách trả về; “Đã giao” đếm PUBLISHED (bao gồm bài đã đóng). “Đã kết thúc (theo giờ đóng)” là suy ra từ PUBLISHED + closesAt tại thời điểm render, không phải trạng thái database mới.

Hàng bài giao dùng GridPane với cột icon48px, metadata co giãn và cột thao tác210px. Badge không wrap; tên và metadata được wrap. Lịch công bố điểm và đáp án được Việt hóa theo semantics hiện có. Chỉ hiển thị thời lượng/số lượt tối đa có trong contract; không bịa tổng số lượt sinh viên đã làm hoặc thời gian cập nhật. Xem kết quả tiếp tục GET dữ liệu thật theo assignment ID. Empty state có icon clipboard80px, hướng dẫn và CTA; không-khớp-bộ-lọc có thao tác xóa lọc riêng. Loading vô hiệu hóa thao tác phụ thuộc; lỗi giữ snapshot và cho Làm mới.

Wizard gồm ba bước, dùng lại cùng các control và state trong suốt Quay lại/Tiếp tục:

1. Bộ đề có sẵn: ListView native có search, tên/số câu và selected state; xem trước tải đúng các questionVersionId theo thứ tự. Nguồn ngân hàng tái sử dụng QuestionPicker với môn/chương/độ khó/search, chỉ câu APPROVED. Không ghi quiz trong bước này.
2. Thiết lập: ba nhóm Lớp và người nhận, Thời gian làm bài, Công bố kết quả. Bố cục65/35 tại desktop; tóm tắt xuống dưới khi hẹp. Đổi lớp làm sạch recipients cũ. DatePicker dd/MM/yyyy + giờ HH:mm đồng bộ model thời gian hiện có, giữ ZoneId.systemDefault và chuyển đổi UTC của luồng cũ. Điểm/đáp án là hai lịch độc lập; cảnh báo lộ đáp án trước lượt tiếp theo được giữ.
3. Kiểm tra: tóm tắt tên/lớp/người nhận/cấu hình và toàn bộ câu hỏi, tất cả phương án, đáp án đúng có nền xanh + nhãn. Không cắt còn hai câu. Nội dung dài cuộn, footer Quay lại/Xác nhận luôn ở ngoài ScrollPane.

Chuyển từ Giao cho lớp của Bộ đề giữ quiz ID và tự vào bước thiết lập. Chỉ điều hướng không POST. Rời form ra danh sách có confirmation hủy nội dung; Quay lại giữa ba bước giữ form. Alert xác nhận cuối, rời trang và publish bản nháp trong ASSIGN có CSS V1, icon và nút tiếng Việt.

Create/publish vẫn dùng guards hiện có: chỉ ghi sau xác nhận, giữ preparedQuiz khi create assignment bị422, đối chiếu bản nháp sau503 publish, ngăn tạo lại khi kết quả chưa rõ. Không tự retry POST. Chỉ gọi là “Đã giao” khi ACK PUBLISHED; không tự approve hoặc thay snapshot/version/thứ tự. Công bố điểm không tự công bố đáp án.

## Sai lệch ban đầu và nguyên nhân

Ảnh BEFORE cho thấy form dài gộp lựa chọn, preview và thiết lập trên một mặt phẳng; ComboBox/Spinner/TitledPane còn skin xám mặc định, preview thiếu phân cấp và nút xác nhận nằm trong phần cuộn. Chưa có workspace thống nhất với shell để đánh giá tỷ lệ.

Nguyên nhân nằm ở root ScrollPane không có vùng footer, các node tạo động chỉ nhận theme chung, thiếu scope/design stylesheet trên workspace và control con. Mô hình form đã có nghiệp vụ đúng nên được giữ; bổ sung container từng bước, layout có cột và stylesheet riêng thay cho thay nghiệp vụ.

Trong vòng kiểm tra ảnh thực tế đã sửa: panel tóm tắt bị kéo cao vô ích, hàng thời gian quá dài, insets/minWidth khiến card tràn cạnh phải ở1024px, hướng dẫn picker bị cắt, thông báo validation còn sau khi sửa giờ, và icon/nút Modena trong confirmation. Đây là sửa source và render lại, không phải detector web.

## File thay đổi trong TASK-009C

| File | Nội dung |
|---|---|
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherWorkspaceController.java | Workspace/list/filter, persistent three-step form, DatePicker, summary, full preview, dialogs; giữ API/write guards |
| quizai-admin/src/main/resources/fxml/workspace.fxml | BorderPane + footer, giữ ScrollPane cho nội dung; footer mặc định unmanaged |
| quizai-admin/src/main/resources/css/assignment.css | Mới; scoped .qa-design.assignment-workspace, dùng looked-up colors V1 |
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/ShellController.java | Chỉ title shell ASSIGN thành Giảng dạy để tránh lặp tiêu đề trang |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/TeacherBehavior.java | Locator/điều hướng ba bước; giữ assertions recipients, thời gian, releases, publish và results |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/AuthoringWorkflowBehavior.java | Native shell captures, nhiều/empty/loading/error/no-result, validation, Back/Next, picker/version/order, DatePicker, reconciliation và độc lập release |
| DESIGN.md | Hợp đồng component assignment, không đổi palette V1 |
| docs/v2/CURRENT_STATUS.md | Checkpoint TASK-009C và giới hạn nghiệm thu |
| docs/v2/task009c-assignment/PLAN.md | Kế hoạch giới hạn trong Operate surface |
| docs/v2/task009c-assignment/SCREENSHOTS.md | Chỉ mục ảnh và SHA-256 |
| docs/v2/task009c-assignment/IMPLEMENTATION_RESULTS.md | Báo cáo này |

quizai-design.css và theme.css được tái sử dụng, không đổi nội dung ở nhiệm vụ này. Các file TASK-009A/009B khác đã modified/untracked từ trước; git diff so với HEAD không đại diện riêng delta của TASK-009C. Không thêm .agents/secrets/logs/build outputs vào Git.

## Functional regression

JDK Temurin21.0.13, JavaFX native Windows. Lệnh trên source ứng dụng cuối:

```text
gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:authoringWorkflowBehaviorTest :quizai-admin:bankBrowseBehaviorTest --continue --console=plain
```

Exit0, BUILD SUCCESSFUL,54s,15 actionable tasks (11 executed,4 up-to-date). build/check PASS; hai JUnit PASS,0 failures; smoke7/7 FXML PASS. Không suy diễn thành full repository/backend build PASS.

| Regression | Bằng chứng native fixture |
|---|---|
| Bộ đề có sẵn / vào từ Giao cho lớp | guiBehaviorTest: chọn ListView, preselection và shell navigation |
| Câu hỏi lẻ / đúng phiên bản / thứ tự | authoringWorkflowBehaviorTest: chọn hai chương, exact ordered approved version IDs, một reusable quiz |
| Đổi lớp / người nhận | guiBehaviorTest: recipients cũ bị xóa; body giữ đúng subset người nhận, duration, max attempts |
| Thời gian | Close không sau open không chuyển bước/không POST; DatePicker và HH:mm đồng bộ submit model |
| Back/Next | Không create quiz/assignment; tên và cấu hình giữ nguyên |
| Preview | Cả nội dung/thứ tự và bốn phương án của từng câu được assert; correct labels rõ |
| Cancel cuối | Không quiz/assignment/publish POST |
| Create422 | Tái sử dụng prepared quiz, không nhân bản |
| Publish503 / unknown write | Bản nháp được đối chiếu; cấm blind rePOST, publish lại đúng assignment ID sau thao tác người dùng |
| Publish ACK / results | PUBLISHED theo fixture ACK; GET results render dữ liệu máy chủ |
| Releases độc lập | Điểm có lịch, đáp án null vẫn được giữ kín; body release mode/giờ được assert |
| Danh sách / trạng thái | Search no-result khác empty; filter ended khớp bốn closesAt trong chín bài fixture |
| Loading / HTTP503 / retry | Có GET đang chờ thật, controls disabled, giữ snapshot lỗi, Làm mới sau lỗi |
| TASK009A/B/PDF/AI | Các assertions regression hiện có tiếp tục PASS; AI-positive chỉ localhost fixture, không provider thật |

Các assertions kiểm tra native DatePicker/hour editor và ended filter được bổ sung sau full run; chạy lại authoringWorkflowBehaviorTest riêng, kết quả ghi ở cuối báo cáo. Assertions nghiệp vụ cũ không bị loại bỏ. Có compile note unchecked cast ở locator ComboBox test, không phải test failure.

Ba lỗi checksum CRLF lịch sử: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Không chạy lại server/full suite không liên quan trong TASK-009C; không sửa expected checksum, archive hoặc migrations để che lỗi.

## Visual review và ảnh

[Chỉ mục BEFORE/AFTER, kích thước PNG và SHA-256](SCREENSHOTS.md). BEFORE là bản sao bằng chứng native checkpoint cũ, giữ nguyên originals; không giả là ảnh DEV. AFTER render từ source mới với shell/sidebar thật, session label HTTP fixture · kiểm thử. PNG là snapshot toàn Scene; border/title bar Windows không nằm trong snapshot. Dialog xác nhận có ảnh riêng.

| Stage ngoài | Scene / PNG | Vùng workspace ngang sau padding24 mỗi bên |
|---|---|---|
| 1024×720 | 1008×681 | 722px;713px khi scrollbar xuất hiện |
| 1280×800 | 1264×761 | 978px;969px khi scrollbar xuất hiện |
| 1920×1080 | 1904×1041 | 1618px;1609px khi scrollbar xuất hiện |

Shell sidebar238px, topbar80px. Chiều cao content phụ thuộc bước/dữ liệu, không phải chiều cao viewport: setup khoảng816px desktop/1084px hẹp, review909px, chín bài giao1767–1799px. Footer chiếm không gian riêng, không phủ nội dung.

Đã mở ảnh kiểm tra empty, nhiều bài, chọn bộ đề/picker, recipients, thiết lập, review, confirmation, loading và lỗi; đối chiếu tỷ lệ/phân cấp theo Question Bank V1. Title26px, section17px, body13–14px, gap12/16px, padding24/16px, radius8/10px, nút/input38px. Icon cùng LineIcon, màu tím V1; không asset mockup hoặc HTML. Các nút hàng bài giao nằm cùng cột, badge không xuống dòng. Form hẹp cuộn thay vì giảm chữ; footer vẫn truy cập được.

### Khác biệt và giới hạn còn lại

- TASK-009C không có ảnh comp riêng được cung cấp. Đánh giá theo brief và Question Bank V1; không tuyên bố pixel-match một ảnh chưa có.
- Quiz contract chỉ có id/title/status/questionVersionIds. Danh sách chọn bộ đề hiện hiển thị tên và số câu; chưa có nhãn môn/chương tổng hợp cho từng bộ đề. Môn/chương thực được dùng trong QuestionPicker. Không tạo metadata giả hoặc endpoint mới để lấp chỗ trống.
- Danh sách hiển thị số lượt tối đa theo assignment contract, không phải tổng số lượt thực tế của sinh viên. Dữ liệu kết quả được tải khi chọn Xem kết quả.
- Setup cần cuộn ở1024×720 và1280×800; tại1920×1080 ba nhóm chính hiển thị đầy đủ. Picker dùng cùng control hiện có trong card nguồn, cuộn dọc khi nhiều chương/câu. Không redesign QuestionPicker ở các màn khác.
- Stepper là ba nhãn có số và selected background; dùng Quay lại/Tiếp tục để chuyển bước có validation, không click nhảy bước tùy ý.
- Kịch bản native dùng localhost HTTP fixtures, gồm dữ liệu minh họa trong test; không đưa seed/dữ liệu mẫu vào DEV. Chưa nghiệm thu PostgreSQL thực, dữ liệu owner thực hoặc Gemini.
- Resize và control focus native đã render; chưa có nghiệm thu bàn phím vật lý/end-to-end screen reader, DPI khác hoặc popup lịch ở mọi nền tảng. Không coi event dispatch test của dialog catalog là bằng chứng bàn phím vật lý toàn workspace.
- Trạng thái ended được tính lại khi render/lọc/làm mới, không có timer tạo trạng thái máy chủ.

Dừng ở TASK-009C để chủ dự án kiểm tra trực tiếp. Không chuyển task tiếp theo.

## Kiểm tra bổ sung cuối

Sau khi bổ sung assertions cho DatePicker/hour editor hiển thị, filter ended và preview câu thứ ba cùng toàn bộ phương án (chống regression chỉ hiển thị hai câu đầu): `gradlew.bat :quizai-admin:authoringWorkflowBehaviorTest --console=plain` exit0, BUILD SUCCESSFUL31s (6 actionable tasks:2 executed,4 up-to-date). Source ứng dụng không đổi sau full six-task run. `git diff --check` không có lỗi whitespace. Ảnh AFTER được xuất lại từ lần native workflow cuối; chỉ mục ghi kích thước và hash thực của từng ảnh.
