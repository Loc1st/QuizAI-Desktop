# TASK-015 — Checkpoint 2026-12-14

Đã hoàn thành audit source/incoming diff, Impeccable local và triển khai: server normalization mở ngay/đóng tương đối; native clock/calendar/preset; tìm/lọc bộ đề; recipient states/validation; popup V6 dùng chung; responsive summary/footer; Admin Toast; Student terminal result/refresh. Giữ nguyên ACK/revision/idempotence/security và source TASK-011–014.

Verification cuối:

- PASS Common42/Admin14/Client23, schema67/deployment26, scheduling4 unit.
- Server231/234 PASS; **3 FAIL legacy CRLF đã biết**; không sửa migration/checksum.
- PASS native publication, Teacher authoring/assignment, Teacher/Student behavior, clock/scheduling/toast, FXML smoke cả hai module.
- PASS PostgreSQL18 TEST thật: V6 readiness/Flyway6, authenticated assignment MVC, score sớm không lộ key, early-answer rejection, deadline khi vào muộn, idempotent submit và rollback fingerprints24 bảng.
- PASS server assemble, desktop compile/build/check/distZip/distTar/installDist.
- NOT_RUN GUI-to-DEV E2E mới, real Google (không cần), physical Robot/screen reader; owner visual acceptance PENDING.

Logs: `build/task015-final-regression.log` (exit1 chỉ3legacy), `task015-postgres-final.log`, `task015-admin-polish.log`, `task015-student-polish.log`, `task015-controls-evidence.log` (bốn log sau ở build/, exit0).

Native resize evidence cuối: `build/task015-student-evidence.log`, exit0; chờ cả chiều rộng/cao trước capture, đã thay ảnh chưa settle và cập nhật manifest43 ảnh.

Screenshots: before/, after/, screenshots.csv; raw native ở `build/task015/native-verified`, `build/task015/publication`, `build/task015/controls`, `quizai-client/build/student-gui-behavior`. Đã mở ảnh, refine và render lại; không ghi đè evidence lịch sử.

Chi tiết file và giới hạn: IMPLEMENTATION_RESULTS.md, API_AND_SECURITY.md, VISUAL_REVIEW.md. V6/frozen release/private configuration/BAT/IDE/HMAC không đổi; không DEV fixtures/migration/commit/push.

Hành động tiếp theo: owner lưu draft/kết thúc lượt thi hiện tại rồi chạy Restart-All.bat để tải lại backend/Admin/Client đã sửa; nghiệm thu theo ACCEPTANCE.md. Không tự dừng process người dùng hoặc ký duyệt GUI thay owner.
