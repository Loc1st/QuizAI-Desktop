# TASK-008 — Kết quả triển khai

Cập nhật 2026-11-30. **Đã triển khai code A–D; chưa nghiệm thu hoàn tất TASK-008.** Bằng chứng hiện tại là unit/schema tests và JavaFX thật gọi HTTP fixture trên localhost. REAL_TEST_DB, REAL_DEV_GUI và REAL_GEMINI đều **NOT_RUN** vì process không có TEST/DEV password hoặc Gemini key. Không dùng fixture để chứng nhận PostgreSQL hay Gemini thật.

## Những thay đổi đã thực hiện

- **Lớp học:** màn riêng, popup tạo/đổi tên/thành viên, trạng thái mã theo ACK, bật/tắt, xác nhận tạo mã mới, clipboard thật và toast góc phải. Copy không rotate. Cache plaintext chỉ trong session; logout/đổi tài khoản/hết phiên/tắt mã làm mất cache. Trước copy, server xác minh mã còn đúng HMAC và thuộc lớp của owner; không trả digest/plaintext từ endpoint kiểm tra.
- **Ngân hàng:** shell mở màn chỉ xem Môn → Chương → Câu, breadcrumb/tìm kiếm/lọc độ khó tiếng Việt, tổng hợp mọi bank của owner và nhóm Chưa phân loại. Chi tiết/lịch sử chỉ đọc. Luồng sửa/phân loại/đưa câu nháp cũ vào bước kiểm tra nằm trong Tạo bộ đề; không di chuyển/xóa câu cũ.
- **Thủ công:** ba cách bắt đầu riêng, editor 4 lựa chọn mặc định/2–10 hợp lệ, danh mục môn/chương chung và dialog tạo tại ngữ cảnh; giữ nơi lưu/môn/chương cho lần thêm tiếp. Sửa câu tạo version, duyệt rõ đúng version rồi mới lưu quiz. Có chọn câu đã duyệt theo môn/nhiều chương/độ khó và lịch sử version. Sau lưu mới có Giao cho lớp.
- **Giao bài:** danh sách và form riêng, đường nhanh quiz có sẵn hoặc picker câu đã duyệt; câu chọn lẻ được lưu thành quiz tái sử dụng trước assignment. Xem trước, đếm người nhận, cấu hình thời gian/số lượt và releases độc lập; xác nhận mới tạo/publish, chỉ báo đã giao nếu ACK PUBLISHED. Giữ quiz đã được ACK khi giao thất bại; kết quả không rõ phải đối chiếu danh sách, không tự retry POST. Back có xác nhận giữ form; lỗi 4xx cho sửa lại.
- **PDF:** upload tài liệu qua REST hiện hữu, preview server deterministic từ PDF text đã trích xuất, không Gemini, không ghi câu/quiz trong preview. Hiển thị câu nguồn/cảnh báo, phân loại hàng loạt hoặc từng câu, sửa nội dung/options/đáp án, lưu nháp rồi duyệt riêng. Giữ thứ tự nguồn dù kiểm tra câu 2 trước câu 1. Provenance MANUAL + source_document_id được kiểm tra owner và giữ qua version.
- **AI:** UI chọn chương/toàn môn, prompt chung/riêng, phân bổ trước khi gọi, học liệu dán tùy chọn. Backend lấy tên môn/chương thật, preview tối đa 200 câu, batch tối đa 20, JSON đúng 4 lựa chọn/1 đáp án, từ chối trùng/sai/lỗi cả lượt và không lưu một phần. Ngân sách provider tổng 45 giây; mỗi call tối đa 25 giây hoặc thời gian còn lại; desktop chờ tối đa 60 giây. Không sửa endpoint student. UI chỉ cho gọi khi backend có key/model hợp lệ **và** operator đã bật `QUIZAI_TEACHER_AI_ACCEPTED=true` sau nghiệm thu thật. Cờ mặc định false, không bật trong phiên này.

## REST và database

| Endpoint | Ý nghĩa |
|---|---|
| POST `/api/classes/{id}/join-code/verify` `{code}` | TEACHER owner-only; chỉ trả `{valid}`; so HMAC constant-time, giới hạn 30 lần/phút/IP; không log mã |
| POST `/api/v2/teacher/import/pdf-preview` `{documentId,subjectId}` | Tài liệu READY/PDF của chính owner, môn active; chỉ preview |
| GET `/api/v2/teacher/generation/availability` | `{available,reason}`, không trả key |
| POST `/api/v2/teacher/generation/preview` | `{subjectId,chapters:[{topicId,count,prompt}],prompt,difficulty,documentId?}` |

Preview trả `{sourceDocumentId,questions:[{sourceIndex,stem,options:[{text,correct}],subjectId,topicId,difficulty,warnings}],warnings}` và `Cache-Control: no-store`. Không có questionId/versionId/quizId giả trong preview.

Create-question nhận thêm `sourceDocumentId`/`origin` tùy chọn; constructor Java sáu trường cũ vẫn tương thích. Nguồn thuộc owner, READY; origin chỉ MANUAL/AI. Version mới không đổi nguồn của câu. Teacher quiz create/update kiểm APPROVED tại server; student generate giữ nguyên.

**DB impact: không thêm/sửa bảng, không migration, không SQL thực thi.** Dùng `subjects/topics`, metadata version và `questions.source_document_id/origin` trong 24 bảng hiện có. `git diff --exit-code` trên cả hai thư mục migrations V1–V8 legacy và V1–V5 V2 trả 0. Không reset/repair/seed/copy DB. Copy mã qua phiên mới cần rotate có xác nhận; HMAC không thể khôi phục plaintext. Không thay chính sách CR-001, snapshot, deadline/releases, điểm cao nhất hoặc phạm vi riêng tư student.

## File triển khai và kiểm thử

- Admin mới: `ui/controllers/ClassManagementController.java`, `BankBrowseController.java`, `BankBrowseModel.java`; `ui/components/Toast.java`, `CatalogSelection.java`, `QuestionPicker.java`; `fxml/class-management.fxml`, `bank-browse.fxml`.
- Admin sửa: `QuizBuilderController.java`, `TeacherWorkspaceController.java`, `AsyncController.java`, `ShellController.java`, `SidebarController.java`, `navigation/Screen.java`, `css/theme.css`, `build.gradle`. Giữ các controller/FXML cũ trong source; shell chuyển tới các màn mới.
- Common: sửa `QuizApiClient.java` (session cache/verify/timeout); mới `TeacherAuthoringApiClient.java` (chỉ DTO/REST, không server internals).
- Server: sửa `classes/ClassService.java`, `security/SecurityRateLimitFilter.java`, `v2/foundation/V2ClassController.java`, `v2/ai/GeminiClient.java`, `v2/exams/ExamDtos.java`, `TeacherExamService.java`; mới `v2/ai/TeacherAuthoringDtos.java`, `TeacherAuthoringController.java`, `TeacherAuthoringService.java`, `PdfQuizParser.java`.
- Tests: mới `BankBrowseModelTest`, `ClassManagementBehavior`, `AuthoringWorkflowBehavior`, `ClassCodeCacheTest`, `TeacherAuthoringApiClientTest`, `ClassCodeVerificationTest`, `ClassCodeRateLimitTest`, `V2ClassCodeSecurityTest`, `PdfQuizParserTest`, `TeacherAuthoringServiceTest`, `TeacherAuthoringWebTest`, `TeacherAuthoringPersistenceTest`; mở rộng `GeminiClientTest`, `JavaFxSmoke`, `TeacherBehavior`, `QuizBuilderBehavior`. Không giảm test/đổi checksum assertion để đạt PASS.

## Kết quả chạy thực tế

Java 21.0.13; Gradle Wrapper giữ nguyên. Sandbox ban đầu không được mở lock ở cache Gradle; cùng lệnh được chạy với quyền truy cập cache đã được auto-review cho phép. Không tải thêm dependency mới.

```powershell
$env:JAVA_HOME = 'C:\Users\ndlnd\.jdks\temurin-21.0.13'
.\gradlew.bat build :quizai-admin:javafxSmokeTest :quizai-admin:guiBehaviorTest :quizai-admin:classManagementBehaviorTest :quizai-client:javafxSmokeTest :quizai-client:guiBehaviorTest --continue --offline --console=plain --no-build-cache --rerun-tasks
```

**Lệnh đầy đủ exit 1 / BUILD FAILED**, 38 tasks executed, vì ba test lịch sử dưới đây; các task native vẫn chạy nhờ `--continue`.

| Bộ kiểm tra | PASS | FAIL | SKIP |
|---|---:|---:|---:|
| Admin unit | 1 | 0 | 0 |
| Common unit/HTTP transport | 32 | 0 | 0 |
| Server unit/HTTP/security | 155 | 3 | 0 |
| V2 schema offline | 60 | 0 | 0 |
| **Tổng JUnit** | **248** | **3** | **0** |

Client và TCP không có JUnit source trong lượt này; build/compile/package đã thực thi. Native JavaFX **5/5 task PASS**: Admin smoke, Admin behavior, class management behavior, Client smoke, Client behavior. Smoke render thật 7 FXML Admin + 5 FXML Client. Lần chạy lại Admin behavior sau bổ sung ảnh assignment cũng PASS.

Lượt native cuối trên source hiện tại, có thêm `:quizai-admin:authoringWorkflowBehaviorTest`, chạy tất cả **6/6 task PASS**, exit0, 14 tasks executed với `--no-build-cache --rerun-tasks`. Log `.gradle/task008/final-all-native.log`; ảnh được sinh lại, gồm chip lọc độ khó và preview đầy đủ MCQ.

Ba FAIL đều tại kiểm tra checksum ERD archive có sẵn:

1. `FullSchemaSourceContractTest.all37TablesHaveExactlyTheSignedDictionaryColumnsWithoutChangingV1`
2. `LocalDatabaseDeploymentTest.freezesReviewedMigrationAndAcceptanceBytesAndDetectsSnapshotDrift`
3. `P2ASourceContractTest.sourceMatchesApprovedChecksumAndExactlySixDictionaryTables`

Đã xác định nguyên nhân bằng đọc byte: archive local có 382 CRLF, signed SHA-256 `fcc748c1fe4371b3470eb8956dcdcb882fe9f98ed293e98ec86f3c6bea6aee30`; blob HEAD dùng LF, SHA `5ff37a672d9a76ce4092301f53064a850304fed0ace74d8f71fa9db766aa31ab`, đúng giá trị đã khóa. Chỉ chuẩn hóa CRLF→LF trong bộ nhớ cho ra SHA mong đợi. SQL working copies cũng đang CRLF trong checkout. **Không sửa archive, migrations hay test để che lỗi.** Cần xử lý chính sách checkout newline riêng trước khi đòi full build xanh tại workspace này.

Để xác minh nguyên nhân và toàn bộ code, đã tạo bản sao build riêng tại `.gradle/task008/lf-verification`, chỉ chuẩn hóa newline text sang LF như Git blob, không mang secrets/ignored files và không thay byte source gốc. Lệnh `.\gradlew.bat -p .gradle/task008/lf-verification build --offline --console=plain --no-build-cache` **exit0 / BUILD SUCCESSFUL**, 31 tasks executed; **251 JUnit PASS / 0 FAIL / 0 SKIP** trong bản sao LF. Đây là bằng chứng build source ở newline chuẩn, không phải build xanh của checkout CRLF gốc, không kết nối DB và không phải nghiệm thu runtime. Log `.gradle/task008/lf-verification.log`; bản sao cuối gồm 348 file, kiểm tra lại bằng `--rerun-tasks` và log `.gradle/task008/final-lf-build.log`.

Startup Spring Boot profile **default không DB**: PASS, `Started QuizAIServerApplication`, localhost:18088; tiến trình kiểm tra đã dừng. Đây không phải startup V2 authenticated/DB. Logs nằm `.gradle/task008/`, JUnit XML/HTML ở `*/build/test-results` và `*/build/reports/tests`.

Review độc lập UI/common và backend đã thực hiện. Các lỗi quan trọng đã sửa: thứ tự nguồn PDF, đường mở nháp cũ, unknown-write reconciliation, giữ editor/provenance khi hủy đổi nguồn, sửa lại assignment sau 400, Back xác nhận, parser không nuốt câu sau đáp án nội tuyến, ngữ cảnh giữa các batch AI. Native regression kiểm tra save PDF 2→1 vẫn giữ 1→2, hủy đổi nguồn giữ input/MANUAL provenance, không gửi lại câu trước đối chiếu, Back/confirm cancel và retry sau 400. Parser test tái hiện mất câu rồi PASS sau sửa.

Đã bổ sung `:quizai-admin:authoringWorkflowBehaviorTest` và chạy PASS: dialog tạo/tái sử dụng catalog; 3 câu thủ công/2 chương/giữ ngữ cảnh; mở lại DRAFT version3 và duyệt đúng ID không tạo câu mới; **AI-positive HTTP fixture** 3 chương/5 câu phân bổ2/2/1, prompt chung/riêng, preview không ghi, sửa/lưu ngược thứ tự/duyệt/lưu quiz đúng order và originAI; picker câu lẻ→quiz→assignment→publish, cancel không ghi, lỗi422 tái dùng quiz, lỗi503 publish đối chiếu DRAFT thay vì tạo trùng. Toàn bộ 8 phương án của 2 câu được kiểm tra trong preview giao bài. Đây không phải REAL_GEMINI.

Keyboard: dispatch JavaFX KeyEvent trên editor/dialog đã focus xác minh Enter chấp nhận và Escape hủy dialog mà giữ input. Thử Robot Enter ban đầu timeout, chưa phân biệt được native key delivery với xử lý dialog; **không tuyên bố bàn phím vật lý PASS**. Tab vật lý/mouse hit testing/assistive technology NOT_RUN. Báo cáo chi tiết cục bộ `.gradle/task008/authoring-native-report.md`.

## Acceptance matrix

`FIXTURE PASS` chỉ xác minh phạm vi test nêu trên; không thay REAL_TEST_DB/REAL_DEV_GUI/REAL_GEMINI.

| ID | Trạng thái / bằng chứng hoặc phần còn thiếu |
|---|---|
| A01–A06 | FIXTURE PASS: native dialog/ACK/error/double click/member/rename/toggle/clipboard/cache stale/confirm rotate; service/MVC owner/role/rate limit |
| B01–B02 | FIXTURE PASS: shell browse-only, breadcrumb null-category, search, pure model difficulty/all-bank filters; UI topic fetch dùng busy guard |
| B03 | FIXTURE PASS: model giữ null/all banks, native câu null truy cập được; runner mới mở lại DRAFT version3→duyệt đúngID→quiz, không POST câu mới |
| B04 | FIXTURE PASS: dialog tạo/tái sử dụng môn/chương chung, mã ổn định; không POST lại mục đã có |
| B05 | FIXTURE PASS: 3 câu thủ công qua2 chương, 4 options, đúng1 đáp án, giữ bank/môn/chương; bounds2–10 ở regression |
| B06–B08 | FIXTURE PASS: invalid/busy/cancel/input retention, exact version approval/new version/history/order/review/reconcile/save; bộ đề mở lại dùng ID lịch sử |
| B09 | FIXTURE PASS: quiz có sẵn preview lịch sử; picker môn/chương/search→2 câu→quiz→assignment→publish; đúng order và tái dùng quiz sau lỗi422 |
| B10 | FIXTURE PASS: đổi lớp xóa recipient cũ, giờ/lượt/releases, preview, số nhận, cancel/confirm/publish, lỗi400 cho thử lại |
| B11 | FIXTURE PASS: native Student autosave ACK/reorder/error/timeout lock/resume/submit/practice; real teacher→student DB flow NOT_RUN |
| C01–C02 | FIXTURE PASS: PDF thực do test sinh→PDFBox→parser, source order/key/missing/conflict/incomplete; native preview no-write và answer chưa chọn |
| C03 | PARTIAL: extractor scan/no-text, spoof/MIME/header/size checks; không chứng nhận mọi encrypted PDF, công thức, hình hoặc bố cục |
| C04–C05 | FIXTURE PASS: batch chapter/edit/đáp án/provenance, owner/non-PDF/preview no-write; real persistence/open-back DB NOT_RUN |
| D01 | FIXTURE PASS: acceptance/key gate, quota/malformed/duplicate/timeout paths; runtime UI gate false |
| D02–D04 | FIXTURE PASS: real catalog names/IDs, prompts, allocation/batching/context/strict MCQ/no partial save via service mocks/HTTP provider fixtures |
| D05 | FIXTURE PASS: 5 câu AI fixture→sửa/chương/độ khó→duyệt từngID→quiz, originAI/sourceNULL hợp lệ; REAL_GEMINI NOT_RUN |
| D06 | FIXTURE PASS: teacher role checks và regression assigned-exam AI guard; student contracts giữ nguyên |
| E01 | PARTIAL: native render/ảnh/resize/footer/scroll ở hai kích thước và focused Enter/Escape KeyEvent PASS; Robot key delivery chưa xác minh, Tab/mouse/assistive NOT_RUN |
| E02 | Checkout gốc: 248 PASS/3 FAIL/0 SKIP vì CRLF; bản sao LF full build251/251 PASS; native cuối6/6 PASS; migrations gốc unchanged |

## Ảnh JavaFX thật và cách đánh giá

Ảnh dùng dữ liệu HTTP fixture, không phải mockup hay dữ liệu DEV. Các file trong build/.gradle là evidence cục bộ, không tự commit.

- Lớp: [1024×720](../../../.gradle/task008/classes-1024x720.png), [1280×800](../../../.gradle/task008/classes-1280x800.png).
- Ngân hàng: [1024](../../../quizai-admin/build/task008-evidence/bank-1024.png), [1280](../../../quizai-admin/build/task008-evidence/bank-1280.png); [câu Chưa phân loại](../../../quizai-admin/build/task008-evidence/bank-questions-1024.png).
- Bộ đề: [danh sách](../../../quizai-admin/build/task008-evidence/quizzes-1024.png), [soạn](../../../quizai-admin/build/task008-evidence/wizard-1024.png).
- PDF review: [1024](../../../quizai-admin/build/task008-evidence/pdf-review-1024.png), [1280](../../../quizai-admin/build/task008-evidence/pdf-review-1280.png).
- Bài giao: [form](../../../quizai-admin/build/task008-evidence/assignment-form-1024.png), [đã giao](../../../quizai-admin/build/task008-evidence/assignments-1024.png), bản 1280 cùng thư mục.
- Kịch bản đầy đủ: [3 câu thủ công/2 chương](../../../build/task008-evidence/authoring-manual-review-1024x720.png), [phân bổ AI fixture](../../../build/task008-evidence/authoring-ai-allocation-1024x720.png), [AI fixture review](../../../build/task008-evidence/authoring-ai-review-1024x720.png), [chọn câu lẻ/xem đủ phương án](../../../build/task008-evidence/authoring-assignment-chosen-1024x720.png), [giao bản nháp đã đối chiếu](../../../build/task008-evidence/authoring-assignment-published-1024x720.png). Bản1280×800 tương ứng cùng thư mục `build/task008-evidence`.

Khi đã cấu hình credentials riêng trong môi trường máy chủ và xác minh target V2 DEV đúng, một lệnh mở backend và GUI là `.\gradlew.bat :quizai-server:bootRun :quizai-admin:run --parallel --console=plain` với `SPRING_PROFILES_ACTIVE=v2-dev`. Không bật Flyway; không dùng profile legacy. Task `run` thường xuyên chạy nên phải dùng `--parallel` cho hai module. Môi trường hiện tại chưa có credentials nên **chưa chạy lệnh DEV này**.

Đánh giá theo thứ tự: Lớp→tạo/rename/toggle/copy/member; Ngân hàng→môn/chương/Chưa phân loại; Tạo bộ đề→thủ công/thêm câu/review/duyệt/lưu; Bài giao→preview/thời gian/releases/confirm; PDF→chọn file/đối chiếu số câu/key/sửa/chương/duyệt/lưu; chỉ sau khi nghiệm thu Gemini riêng mới bật cờ AI. Không gửi secrets vào chat. Không tự commit/push/merge. Không tự chuyển sang task tiếp theo.
