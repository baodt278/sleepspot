# Ngôn ngữ thiết kế

Mọi màn hình ghép từ cùng một bộ mảnh. Thêm phần mới thì dùng lại mảnh có sẵn trong `ui/Tiles`, `ui/Screen` và `ui/widget`, đừng vẽ kiểu riêng.

## Nguyên tắc

1. **Cho thấy, đừng chỉ gọi tên.** Một lựa chọn phải cho người dùng thấy nó làm gì: hình vẽ, ví dụ thật hoặc chạy thử ngay tại chỗ.
2. **Kết quả ở trên, cách chỉnh ở dưới.** Giá trị hiện tại luôn đọc được trên đầu thẻ, kể cả khi thẻ đang gập.
3. **Một thao tác là xong.** Có nút chọn nhanh cho các giá trị hay dùng; thước kéo chỉ để chỉnh lẻ.
4. **Màu nhấn chỉ dùng cho thứ đang chọn hoặc việc chính.** Mỗi màn có nhiều nhất một nút màu nhấn lớn.
5. **Giải thích một câu, bằng từ thường ngày.** Nói điều người dùng nhận được, không nói cách máy làm.

## Các mảnh

| Mảnh | Dùng khi | Mã |
|---|---|---|
| Thẻ gập | Một nhóm cài đặt; có biểu tượng tròn, tên, giá trị hiện tại | `Screen.fold` |
| Đầu bảng | Dòng đầu của mọi thẻ mở sẵn và mọi bảng trượt lên | `Tiles.header` |
| Ô có hình | Chọn một trong vài kiểu, xếp hai cột | `Tiles.grid`, `Tiles.tile` |
| Dòng chọn | Chọn một trong nhiều câu chữ | `Tiles.line` |
| Thước kéo | Một con số theo nấc | `Screen.ruler` |
| Nút chọn nhanh | Các giá trị hay dùng, ngay dưới thước | `Tiles.quick` |
| Công tắc | Bật hoặc tắt; biểu tượng sáng lên khi bật | `Screen.toggle` |
| Hình động | Nền chuyển động nhạt màu, nằm sau chữ trắng; ô chọn cũng chạy thật | `Motion` |
| Lời nhắc | Điều nên biết, không bấm được | `Tiles.tip` |
| Thẻ chuyển màu | Mốc giờ và báo thức; thanh vạch cho biết số chu kỳ | `Ui.card`, `CycleBar` |

## Số đo

- Bo góc: thẻ 20, bảng trượt 28, ô nhập và lời nhắc 14, nút bo tròn hẳn.
- Biểu tượng tròn 40, hình bên trong 21. Khoảng cách giữa hai thẻ 16, giữa hai ô 10.
- Chữ: tiêu đề trang 28, đầu bảng 18, tên mục 16, ghi chú 13.
- Màu luôn lấy từ `Ui` (BG, CARD, GOLD, ON, TEXT, DIM), không viết mã màu riêng, trừ chữ trắng trên thẻ chuyển màu.

## Trước khi xong

Xem ở một màu tối và một màu sáng, bằng tiếng Việt và tiếng Anh. Mọi phần kéo được phải kêu theo nấc, rung nhẹ, và không cản cuộn trang.
