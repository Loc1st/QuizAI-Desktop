# TASK-009A — Kết quả triển khai

## TASK-009A final polish — 2026-12-02

QUESTION BANK — OWNER APPROVED DESIGN REFERENCE V1.

| Hạng mục | Trạng thái |
|---|---|
| OWNER VISUAL APPROVAL | PASS — chủ dự án duyệt List1280×800, Detail1280×800, List1024×720, Large-data1920×1080 |
| FINAL POLISH | PASS — giữ nguyên bố cục/palette; bổ sung pressed states, CSS component contracts, scrollbar states; loading trung tính và error riêng |
| NATIVE FIXTURE TEST | PASS — cả năm task Admin yêu cầu, Java21; native Stage ở1024×720,1280×800,1920×1080 |
| REAL DEV GUI | Chưa nghiệm thu; chưa có cấu hình DEV runtime trong phiên này |
| REAL TEST DB | Chưa nghiệm thu; chưa có cấu hình TEST runtime trong phiên này |

Lệnh chạy: `gradlew.bat :quizai-admin:build :quizai-admin:check :quizai-admin:javafxSmokeTest :quizai-admin:bankBrowseBehaviorTest :quizai-admin:guiBehaviorTest --console=plain`, JDK21.0.13. Exit0, BUILD SUCCESSFUL. Hai unit tests PASS; smoke7/7 FXML; bank native fixture gồm62 môn/1004 câu, filters/search/chips/history/exact-version navigation/loading/empty/503/retry/Tab/Enter/Escape; hồi quy TASK008 gồm PDF và guards PASS. Không chạy backend hoặc các test không liên quan trong phiên polish.

Ba lỗi checksum CRLF cũ vẫn được ghi nhận riêng theo lần chạy trước: FullSchemaSourceContractTest, P2ASourceContractTest, LocalDatabaseDeploymentTest. Không chạy lại toàn build/server suite, không đổi expected checksum, archive hoặc migrations. Không suy diễn full build PASS từ Admin PASS.

Design System V1 tiếp tục opt-in `.qa-design`; button hierarchy, input/search, selectable button, chip, badge, panel/list/detail/dialog/toast, typography/spacing/states được ghi trong DESIGN.md. Popup toast là hợp đồng CSS tái sử dụng, chưa thay Toast ở màn khác. Không đổi backend/API/DB/nghiệp vụ, không Gemini/reset/commit/push. Không triển khai trang Tạo bộ đề ở phiên này.

### Phạm vi sửa trong lần final polish

- `quizai-design.css`: hoàn thiện armed/pressed, button hierarchy tertiary, input/search aliases, list-row contract, toast variants, inset utilities và scrollbar scoped; palette/geometry bình thường giữ nguyên.
- `BankBrowseController.java`: gán class search/input; pseudo-class error cho feedback dựa trên trạng thái progress để loading không mang màu lỗi. Không đổi truy vấn hoặc nghiệp vụ.
- PRODUCT.md / DESIGN.md: xác nhận reference V1 từ phê duyệt của chủ dự án; ghi component contracts và scope áp dụng.
- CURRENT_STATUS.md / báo cáo này / SCREENSHOTS.md /15 PNG: cập nhật kết quả và provenance của lần native capture mới.

Đã xem render list1024, detail1280 và large-data1920 sau polish; native test chụp đủ cả ba kích thước cho list/detail/no-result/error/large-data. Native CSS không có warning trong output kiểm thử. Không đổi layout, cỡ chữ hoặc palette để tạo thêm thay đổi. Tiếng Việt, chip/badge và wrap/scroll giữ hành vi đã kiểm thử. Hover/armed/focus/disabled được chuẩn hóa trong CSS; physical keyboard/Robot và screen reader chưa nghiệm thu. Các class toast/dialog tái sử dụng chưa là bằng chứng cho runtime Popup riêng.

Thông tin “chưa thể nghiệm thu độ khớp ảnh gốc” ở phần lịch sử bên dưới đã được thay thế bằng OWNER VISUAL APPROVAL: PASS ở phiên này. DEV/TEST vẫn chưa nghiệm thu.

## Lịch sử triển khai 2026-12-01

Ngày: 2026-12-01. Đã triển khai source JavaFX thật; sẵn sàng chủ dự án kiểm tra trong môi trường có cấu hình. Chưa thể nghiệm thu DEV, PostgreSQL TEST hoặc độ khớp ảnh gốc. Không tự chuyển sang màn khác.

## Phạm vi và kết quả

Ngân hàng dùng BankBrowseController/BankBrowseModel/bank-browse.fxml hiện có. Ba panel môn/chương/độ khó, search toàn cục trong phạm vi lựa chọn, chip xóa, Chưa phân loại, list ảo hóa, số lượng thực, loading/empty/error/refresh thật. Môn/chương lấy REST, không hardcode danh mục. Bỏ môn xóa chương; chương chỉ xuất hiện trong môn tương ứng. Độ khó là metadata, không phải thư mục. Không có chevron thu gọn giả.

Chi tiết chỉ đọc ở phải: môn/chương, độ khó, toàn văn, toàn bộ phương án, đáp án đúng xanh + nhãn, trạng thái duyệt, lịch sử qua REST. Đóng/Escape giữ nguyên list và filters/keyword/scroll; Enter mở dòng đang chọn. Ở cửa sổ hẹp panel phủ trên toàn trang Ngân hàng để các nút không bị cắt; ở vùng nội dung rộng dock cạnh list.

CTA truyền Question vào Shell → QuizBuilder; builder GET lại versions theo questionId, chọn chính xác versionId rồi dùng questionEditor(previous). Điều hướng không POST, không tự tạo bản sao hoặc tự lưu bộ đề. Sửa chỉ tạo phiên bản qua hành động lưu hiện có.

## Files

| File | Thay đổi |
|---|---|
| PRODUCT.md | Sản phẩm, scope và nền tảng thiết kế đã duyệt |
| DESIGN.md | Tokens, typography, component/state, bố cục và giới hạn áp dụng |
| quizai-admin/src/main/resources/css/quizai-design.css | Design system opt-in `.qa-design`, JavaFX looked-up colors |
| quizai-admin/src/main/resources/fxml/bank-browse.fxml | StackPane native với overlay bên phải |
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/BankBrowseController.java | Ba panel, search, chips, ListView, refresh, chi tiết và keyboard |
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/BankBrowseModel.java | Giao các bộ lọc, phân biệt all/unclassified, search catalog + nội dung; giữ phương thức cũ |
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/ShellController.java | Truyền ngữ cảnh câu hỏi, tránh lặp title Ngân hàng |
| quizai-admin/src/main/java/com/quizai/admin/ui/controllers/QuizBuilderController.java | Nhận và nạp chính xác phiên bản vào editor hiện có |
| quizai-admin/src/test/java/com/quizai/admin/ui/BankBrowseModelTest.java | Regression search/catalog/difficulty/global/unclassified |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/BankBrowseBehavior.java | HTTP fixture riêng + tương tác native + chụp ba kích thước |
| quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/QuizBuilderBehavior.java | Cập nhật assertions theo ToggleButton/ListView mới, giữ kiểm tra read-only và guards; chọn rõ bank cho từng câu PDF |
| quizai-admin/build.gradle | Task bankBrowseBehaviorTest; không thêm dependencies |
| docs/v2/task009a-question-bank/PLAN.md | Kế hoạch và direction contract |
| docs/v2/task009a-question-bank/SCREENSHOTS.md, screenshots/*.png | 15 ảnh native và provenance/dimensions/SHA |
| docs/v2/task009a-question-bank/IMPLEMENTATION_RESULTS.md | Báo cáo này |

## Kiểm thử thực tế

Dùng Gradle Wrapper hiện có, JDK `temurin-21.0.13` qua JAVA_HOME cho process. Java mặc định của shell là17, không dùng nó để build. Gradle cần quyền truy cập cache user ngoài workspace; chạy bằng cơ chế escalation được cho phép. Không thay wrapper.

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `:quizai-admin:build :quizai-admin:check` | PASS; 2 unit tests, 0 fail |
| `:quizai-admin:javafxSmokeTest` | PASS; 7/7 FXML mở native Stage và snapshot thực |
| `:quizai-admin:bankBrowseBehaviorTest` | PASS; native JavaFX + HTTP fixture localhost, ba kích thước |
| `:quizai-admin:guiBehaviorTest` | PASS cuối; TASK007/008 authoring, PDF, versioning, validation, guards, assignment và summary |
| `:quizai-admin:classManagementBehaviorTest` | PASS; native HTTP fixture lớp, cancel/ACK/error/session/clipboard |
| `:quizai-admin:authoringWorkflowBehaviorTest` | PASS; native fixture authoring/catalog/chosen assignment; AI-positive chỉ fixture, không gọi Gemini |
| `build check --continue` toàn dự án | FAIL; server158 tests,155 pass/3 fail checksum cũ; common32 pass; V2 schema60 pass; admin2 pass. Tổng252 tests/249 pass/3 fail |
| `:quizai-server:v2IntegrationTest` | FAIL trước kết nối: `V2_TARGET_REJECTED[URL_MISSING]`; 1 test,0 pass. Không chứng nhận PostgreSQL TEST |
| `:quizai-server:bootRun --args='--spring.profiles.active=v2-dev'` | FAIL startup guard: thiếu `QUIZAI_V2_DEV_DB_URL`. Chưa có phiên DEV GUI đăng nhập/data thật |
| `git diff --check` | PASS |

Kiểm thử mới quan sát lỗi compile khi chưa có filtered(), sau đó qua; phát hiện và sửa mã hóa nhãn độ khó, clipping tên môn dài và chiều cao panel chi tiết ở720. Hồi quy cũ được cập nhật với labels/controls của giao diện mới; lỗi PDF fixture do chưa chọn bank ở câu nguồn1 được xử lý bằng thao tác chọn bank rõ ràng trong fixture, không bỏ validation hoặc thay nghiệp vụ.

### Ma trận hành vi Ngân hàng

| Yêu cầu | Bằng chứng native fixture |
|---|---|
| Danh mục môn / nhiều môn | 2 môn thường và stress62 môn, tên dài wrap, panel scroll; assertion chiều rộng ở1024 |
| Chọn môn/chương | Toán → Đạo hàm, 2 câu; không lộ chương của Vật lý; xóa môn xóa chương |
| Từng độ khó | EASY/MEDIUM/HARD và ALL giao với scope; không lẫn HARD khi MEDIUM |
| Search / xóa | Search tên chương “Đạo”, combined difficulty; clear keyword giữ filters; no-result; unit kiểm tra nội dung/case |
| Xóa chip | Môn/chương/độ khó/search và reset scope |
| Chưa phân loại | Câu legacy null truy cập được, không có mutation controls; gồm câu thiếu môn hoặc chương |
| Chi tiết | Enter mở,10 phương án và lịch sử REST; Đóng/Escape event dispatch đóng; state list giữ |
| Tạo bộ đề | Exact questionId/versionId, stem đúng trong editor; 0 POST trong cả browse/navigation |
| Refresh | GET dữ liệu thật từ fixture transport, giữ subject/chapter/difficulty/query còn hợp lệ |
| Loading/empty/error | Busy/disabled thật; server empty; HTTP503 giữ snapshot và có retry |
| Resize/scroll/keyboard | Native Stage1024×720,1280×800,1920×1080;1004 câu virtualized <100 cells; Tab đổi focus, Enter/Escape dispatch qua control thật |

Keyboard sử dụng KeyEvent JavaFX vào control thật; chưa xác minh phím vật lý/Robot hoặc screen reader/Windows high contrast. Lỗi mạng mô phỏng bằng HTTP503, chưa kiểm tra mất mạng DEV vật lý.

## Checksum cũ — giữ nguyên

Ba test FAIL: FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1; P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables; LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift.

Archived ERD sau phép thay relative links mà ApprovedLegacyErd đã quy định có SHA256 thực `fcc748c1fe4371b3470eb8956dcdcb882fe9f98ed293e98ec86f3c6bea6aee30`; expected `5ff37a672d9a76ce4092301f53064a850304fed0ace74d8f71fa9db766aa31ab`. Chỉ chuẩn hóa CRLF→LF trong bộ nhớ để chẩn đoán cho ra expected hash. Không ghi lại ERD, sửa checksum, migrations, hoặc vô hiệu hóa test. Không tuyên bố full build xanh.

## Ảnh native và đánh giá Impeccable

15 PNG ở [SCREENSHOTS.md](SCREENSHOTS.md), gồm list, detail, no-result,503 và large-data ở từng kích thước. Đây là kích thước ngoài Stage; scene PNG nhỏ hơn vì viền/titlebar Windows. Ảnh có nhãn HTTP fixture và dùng shell/sidebar FXML hiện hữu. Không phải ảnh DEV. Không lấy detector web làm bằng chứng.

Áp dụng Layout/Distill: một title, ba nhóm ổn định, list gọn và progressive disclosure ở panel. Clarify: tiếng Việt, phạm vi search và lỗi có đường phục hồi. Colorize/Typeset: palette đã duyệt, hierarchy26/17/14/13, native focus rõ. Harden: snapshot lỗi, loading, no-result,1004 câu/62 môn và long content. Polish: kiểm tra ảnh native ở ba kích thước, sửa clipping và khung chi tiết trước lần test cuối. Không chạy doctor/hooks/subagent.

Khác biệt/chưa xác minh so với ảnh đã duyệt: không có ảnh gốc trong đầu vào hoặc repo để đo độ khớp; không chứng nhận pixel fidelity. Bố cục hẹp cho search xuống dòng, chi tiết overlay toàn trang; rộng dock420px, hẹp tối đa460px. Panel không thu gọn nên không vẽ chevron. Preview220 ký tự, toàn văn trong detail. Nội dung toán chỉ văn bản, không LaTeX. Sidebar giữ thiết kế cũ. Các điểm này cần chủ dự án xem trực tiếp.

## Trạng thái bàn giao

Source, PRODUCT.md, DESIGN.md, scoped CSS và ảnh fixture đã có. Native và Admin checks PASS như bảng; nghiệm thu DEV và so ảnh gốc còn chờ môi trường/đầu vào. Không thay DB24 bảng, migrations, REST/auth/HMAC/thi; không Gemini, reset DB, commit hoặc push. Không thêm .agents, secrets, logs hoặc build output vào Git. Dừng ở TASK-009A để chủ dự án nghiệm thu.
