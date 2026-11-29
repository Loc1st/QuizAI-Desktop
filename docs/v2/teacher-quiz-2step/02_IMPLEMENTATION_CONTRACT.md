# Hợp đồng triển khai — đối chiếu source thật ở checkpoint

## Nguồn đối chiếu

Cấu trúc dưới đây được đối chiếu với GitHub public `Loc1st/QuizAI-Desktop`, commit `0763fb7950728b6fd4c05c4e5998a9916311ab33`. **Codex phải xác nhận lại code trên máy trước khi chỉnh** vì local có thể đã phát triển thêm.

| Vị trí | Hiện trạng đã kiểm tra | Hướng xử lý |
|---|---|---|
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/TeacherWorkspaceController.java` | `renderBank()` đang hiển thị form tạo ngân hàng, lọc, AI, danh mục, tự soạn, duyệt, danh sách câu và tạo quiz **trên cùng một trang**. `loadAssignments()` tách riêng. | Trích phần tạo quiz thành wizard/state rõ ràng; giữ quản lý ngân hàng ở màn riêng. Không bắt buộc rewrite toàn controller. |
| `quizai-admin/src/main/java/com/quizai/admin/ui/navigation/Screen.java` | Có `OVERVIEW, CLASSES, BANK, REVIEW, ASSIGN, RESULTS, LATE, SUMMARY`; chưa có `QUIZZES` riêng. | Có thể thêm `QUIZZES` làm lối vào một nghĩa; giữ route cũ tương thích nơi cần, không dùng nhiều route cho cùng wizard. |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/SidebarController.java` | Tự render tất cả `Screen.values()`, chỉ `LATE` disable. | Dùng danh sách navigation được chọn thay vì bung mọi enum; ẩn mục trùng/hoãn khỏi menu chính (route vẫn có thể tồn tại). |
| `quizai-admin/src/main/java/com/quizai/admin/ui/controllers/ShellController.java` | Mỗi lần `navigate()` load lại `/fxml/workspace.fxml`, hủy controller cũ. | Bảo toàn trạng thái wizard và cảnh báo khi rời trang có input chưa lưu; sau lưu chuyển sang Assignment kèm quizId đúng. |
| `quizai-admin/src/main/resources/fxml/workspace.fxml` | Có `ScrollPane` và `VBox workspace`; page render động. | Có thể thêm `quiz-builder.fxml` hoặc render component JavaFX riêng; đảm bảo layout thực chạy và dùng chung `theme.css`. |
| `quizai-admin/src/main/resources/css/theme.css` | Theme sáng với token `-qa-primary` (tím), card/navigation style. | Tái sử dụng, bổ sung class rõ ràng; không cần import thư viện UI/web mới. |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/TeacherBehavior.java` | Native JavaFX + loopback HTTP fixture, đã kiểm thử các control hiện hữu. | Bổ sung/điều chỉnh test cho wizard; không xóa test chỉ để có màu xanh. |
| `quizai-admin/src/guiSmoke/java/com/quizai/admin/ui/JavaFxSmoke.java` | Hiện smoke `/fxml/shell.fxml`, `/fxml/auth.fxml`, `/fxml/workspace.fxml`. | Nếu tạo FXML mới thì **bổ sung** vào smoke. |
| `quizai-common/src/main/java/com/quizai/common/api/V2ApiClient.java` | Đã có endpoint cho bank, câu hỏi, versions, approve, quiz, assignment. | Tái sử dụng API thật; ưu tiên không tạo endpoint mới. |
| `docs/v2/CURRENT_STATUS.md` | Ghi nhận GUI WIP, Gemini runtime chưa nghiệm thu. | Cập nhật đúng tình trạng sau triển khai; không tự chuyển Gemini sang PASS. |

## API đã có: luồng đề nghị

1. Load danh sách: `v2.banks()`, `v2.questions(bankId)`, `v2.versions(questionId)` khi cần lịch sử, `v2.quizzes()`.
2. Tạo ngân hàng trong ngữ cảnh nếu cần: `v2.createBank(name)` (phải hiển thị rõ tên ngân hàng đã tạo).
3. Tự soạn: `v2.createQuestion(body)` với `bankId`, `stem`, `difficulty`, `options`; trường phân loại tùy chọn phù hợp hợp đồng hiện hành. Response tạo **bản nháp**.
4. Chỉnh sửa: `v2.createVersion(questionId, body)` tạo version mới; không ghi đè version đã duyệt/được giao.
5. Duyệt: `v2.approve(question)` và **dùng `versionId` từ response**; chỉ chọn phiên bản `APPROVED`.
6. Lưu quiz: `v2.createQuiz(title, List<UUID> orderedVersionIds)`; có `v2.updateQuiz(id,title,versions)` cho chức năng sửa quiz riêng nếu cần, không tự chuyển draft create thành update sai ngữ nghĩa.
7. Giao bài **sau đó**: màn `Screen.ASSIGN` sử dụng `v2.createAssignment(body)` và `v2.publish(id)`; `assignmentForm()` hiện đang yêu cầu classId, quizId, thời gian và chính sách. Không tự publish khi lưu quiz.

Lưu ý: API `v2.questions(bankId)` trả các câu/phiên bản theo logic server hiện tại; **không giả định câu mới nhất đã duyệt**. Cần kiểm tra `approvalStatus` và `versionId` thật, hiển thị version lịch sử khi cần.

## Trạng thái UI tối thiểu cần lưu trong bộ nhớ (không phải DB)

```
QuizWizardState
  step                1 | 2
  title               String
  sourceMode          BANK | MANUAL | AI_DISABLED
  selected            ordered, unique versionIds (+ metadata hiển thị)
  pendingDrafts       server-created draft question/version refs to review
  editing             unsaved manual text/option fields
  bankFilter          optional bank UUID
  busy                boolean for in-flight request
  lastSavedQuiz       optional server response UUID
  dirty               whether user changes need confirmation
```

Tên class và cấu trúc Java không bắt buộc giống ví dụ; **hành vi phải tương đương**. Bắt buộc tránh việc `renderBank()` hoặc `loadBank()` tái tạo control và làm mất input/các `selectedVersions` khi filter/tải lại. Tách render pure state khỏi gọi HTTP khi có thể. Các callback async phải cập nhật JavaFX thread an toàn và hủy/không cập nhật view đã đóng.

## Giao diện và các đường đi

- Sidebar: vẫn có **Lớp học**, **Ngân hàng câu hỏi**, **Bộ đề**, **Giao bài**, **Kết quả** và trang tổng quan; mục ít dùng/hoãn không làm rối menu chính. Tận dụng route cũ nhưng **không xóa access** cho các chức năng được CR-001 giữ lại.
- Trang **Bộ đề của tôi** dùng dữ liệu `v2.quizzes()` và nút **+ Tạo bộ đề**.
- Wizard 2 bước có thể là FXML mới hoặc controller JavaFX riêng (ưu tiên nhỏ, dễ test). Phần quản trị danh mục không xuất hiện trong wizard mặc định.
- Sau lưu, câu trả lời của API quyết định trạng thái thành công. `Giao cho lớp` phải mở trang assignment với quiz tạo xong được chọn sẵn; có thể truyền ID bằng context trong ShellController hoặc phương thức navigation nội bộ. Không dùng state global lộ dữ liệu, không tự create/publish assignment.
- Người dùng đóng cửa sổ/đăng xuất giữa chừng: không hiện "đã lưu" đối với nội dung chỉ nằm trong RAM; yêu cầu xác nhận trước khi rời form dirty, không ngăn đăng xuất đúng cách.

## Biên kỹ thuật và bảo mật

- Chỉ JavaFX Admin gọi REST qua `QuizApiClient`/`V2ApiClient`, **không truy cập JDBC/PostgreSQL trực tiếp**.
- Không thay `quizai-server/src/main/resources/db/migration-v2/V1`–`V5`, Flyway, DDL 24 bảng, credentials, HMAC key, runtime E2E evidence, log/fixture dữ liệu thật.
- Đúng một đáp án MCQ; duyệt trước khi chọn; tối đa 200 phiên bản câu trong quiz; không lấy nội dung/đáp án từ assignment snapshot trái quyền.
- Không bổ sung API tạo AI giả; chỉ bật tính năng thực sau task Gemini riêng và bằng chứng runtime thật. Hiện màn AI disable, có lý do.
- Không dùng Gradle build cache hay fake HTTP fixture để tuyên bố GUI-PostgreSQL E2E đã PASS.
- Không force push/merge/push tự động trong task này; giữ commit checkpoint trước UI.

## Điểm cần Codex xác nhận trước khi code

- Contract server của quiz `DRAFT`/được phép chỉnh sửa; không suy từ tên button.
- Khi `approve()` đổi trạng thái, response dùng `versionId` nào; xử lý đúng version đã duyệt.
- Tại sao `renderBank()`/`loadBank()` có thể làm mất dữ liệu và async session hết hạn.
- Có cần trạng thái thông báo khi server đã tạo quiz nhưng client timeout, để tránh duplicate.
- Những test cũ đang xác định UI cũ: **chuyển assertion** cho luồng mới, giữ nguyên coverage nghiệp vụ.
