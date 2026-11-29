# Wireframes chữ — chính xác 2 bước (JavaFX Desktop)

> Bản phác thảo bố cục này **thay** các ảnh tham khảo cũ có 3 bước. Không tạo sidebar hướng dẫn dài hoặc panel cảnh báo đồ sộ.

## Màn A — Bước 1: Tạo bộ đề

```text
┌─────────────────┬─────────────────────────────────────────────────────────────┐
│ QuizAI          │  Bộ đề của tôi / Tạo bộ đề mới                             │
│                 │  [● 1. Tạo bộ đề] ───────── [○ 2. Kiểm tra & lưu]          │
│ Tổng quan       │                                                             │
│ Lớp học         │  Tên bộ đề *                                                 │
│ Ngân hàng       │  [ Kiểm tra chương 2 — Cấu trúc dữ liệu                ]     │
│ BỘ ĐỀ     ●     │                                                             │
│ Giao bài        │  Thêm câu hỏi                                               │
│ Kết quả         │  [📚 Từ ngân hàng] [✎ Tự soạn] [✧ AI • Sắp có (disabled)]  │
│                 │                                                             │
│                 │  Nếu chọn "Từ ngân hàng":                                  │
│                 │  [Chọn ngân hàng ▾] [Tìm câu hỏi ...                     ]  │
│                 │  ☐ Câu: Stack là gì?                   [Thêm]              │
│                 │  ☐ Câu: Queue là gì?                   [Thêm]              │
│                 │                                                             │
│                 │  Nếu chọn "Tự soạn":                                       │
│                 │  [Ngân hàng nhận câu ▾]  [+ Tạo ngân hàng]                 │
│                 │  [Nội dung câu hỏi                                       ]  │
│                 │  A [.....................] ( )                               │
│                 │  B [.....................] (●)  ← Đáp án đúng               │
│                 │  C [.....................] ( )                               │
│                 │  D [.....................] ( )                               │
│                 │  [+ Lựa chọn]  [Lưu câu hỏi (chờ duyệt)]                    │
│                 │                                                             │
│                 │  Đã thêm: 3 câu   |   Chờ duyệt: 1 câu                      │
│                 │                                    [Hủy] [Tiếp tục →]      │
└─────────────────┴─────────────────────────────────────────────────────────────┘
```

**Không render đồng thời cả danh sách ngân hàng lẫn form tự soạn**; hình trên minh họa hai trạng thái của cùng vùng nội dung. Card AI có nhãn *Sắp có*, bị vô hiệu. Không đưa chọn lớp/lịch thi vào đây.

## Màn B — Bước 2: Kiểm tra & lưu

```text
┌─────────────────┬─────────────────────────────────────────────────────────────┐
│ QuizAI          │  Bộ đề của tôi / Tạo bộ đề mới                             │
│                 │  [✓ 1. Tạo bộ đề] ───────── [● 2. Kiểm tra & lưu]          │
│ Tổng quan       │                                                             │
│ Lớp học         │  Kiểm tra bộ đề: [Kiểm tra chương 2 — CTDL            ]      │
│ Ngân hàng       │                                                             │
│ BỘ ĐỀ     ●     │  3 câu hỏi • 1 câu chờ duyệt                                │
│ Giao bài        │                                                             │
│ Kết quả         │  1. LIFO dùng cấu trúc dữ liệu nào?        [Đã duyệt]       │
│                 │     [Xem] [Sửa] [Bỏ]                         [↑] [↓]        │
│                 │  2. Queue hoạt động thế nào?              [Đã duyệt]       │
│                 │     [Xem] [Sửa] [Bỏ]                         [↑] [↓]        │
│                 │  3. Độ phức tạp tìm kiếm?                 [Chờ duyệt]       │
│                 │     [Kiểm tra & duyệt] [Sửa] [Bỏ]           [↑] [↓]        │
│                 │                                                             │
│                 │  ⚠ Còn 1 câu cần duyệt trước khi lưu bộ đề.                │
│                 │                                                             │
│                 │                       [← Quay lại] [Lưu bộ đề (disabled)]   │
└─────────────────┴─────────────────────────────────────────────────────────────┘
```

Nút "Lưu bộ đề" chỉ bật khi mọi version được chọn đã APPROVED; thông báo lỗi hiển thị đúng ngữ cảnh. Không có sidebar thống kê AI hoặc bước "Giao bài" thứ ba.

## Màn C — Sau khi lưu thành công

```text
                 ✓ Đã lưu bộ đề thành công
                 Kiểm tra chương 2 — Cấu trúc dữ liệu
                             3 câu hỏi

            [Về danh sách bộ đề]   [Giao cho lớp →]

   "Giao cho lớp" mở màn Giao bài với bộ đề này được chọn sẵn,
   NHƯNG KHÔNG tự tạo, publish hay công bố bài kiểm tra.
```

## Style và phân cấp

- Giữ màu sáng/điểm nhấn tím từ `quizai-admin/src/main/resources/css/theme.css`.
- Nội dung chính rộng; sidebar hẹp; không dùng sidebar thứ hai bên phải.
- Một CTA chính ở cuối bước; nút phụ nền trung tính.
- Labels và lỗi ngắn, gần field; badges tình trạng có text, không phụ thuộc màu.
- Nút "AI • Sắp có" nhìn thấy nhưng không bấm được, có tooltip mô tả lý do.
- Layout dùng JavaFX `VBox`, `HBox`, `BorderPane`, `ScrollPane`/`ListView` theo nhu cầu; không cần WebView.
