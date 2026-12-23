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
| Ô có hình | Chọn một trong vài kiểu; đến 4 kiểu thì xếp hai cột | `Tiles.options`, `Tiles.tile` |
| Dải trượt | Hơn 4 kiểu: các ô nằm ngang, thanh kéo bên dưới, nút "Xem tất cả" mở bảng cuộn dọc | `Tiles.options`, `Row`, `SlideBar` |
| Dòng chọn | Chọn một trong nhiều câu chữ | `Tiles.line` |
| Thước kéo | Một con số theo nấc; giá trị nằm trong bong bóng ngay trên vạch đang chọn | `Screen.ruler`, `VolumeBars` |
| Nút chọn nhanh | Các giá trị hay dùng, ngay dưới thước | `Tiles.quick` |
| Công tắc | Bật hoặc tắt; biểu tượng sáng lên khi bật | `Screen.toggle` |
| Hình động | Nền chuyển động của thẻ và màn hình báo thức; nói rõ chữ nằm bên trái hay ở giữa để hình nhạt đi ở đó | `Motion` |
| Hình playlist | Nhận ra một playlist; động khi đang bật, đứng yên khi tắt | `Cover` |
| Xuất hiện | Các mảnh hiện lần lượt khi mở trang, thẻ hoặc bảng | `Enter` |
| Vệt sáng | Lướt qua nút màu nhấn | `Glint` |
| Lời nhắc | Điều nên biết, không bấm được | `Tiles.tip` |
| Thẻ chuyển màu | Mốc giờ và báo thức; thanh vạch cho biết số chu kỳ | `Ui.card`, `CycleBar` |

## Chuyển động

- Thứ gì chuyển động cũng lấy nhịp từ `Beat`: cả trang vẽ chung một nhịp, 60 hình mỗi giây, phần khuất thì dừng. Đừng tự đặt hẹn giờ.
- Hình lặp lại thì vẽ một lần thành `Layer` rồi dời đi, đừng vẽ lại từng nét ở mỗi hình.
- Ô trong dải (`Row`), dòng trong bảng (`Tiles.all`) và ruột thẻ gập (`Later`) chỉ được tạo khi sắp nhìn thấy. Đổi một ô thì sửa đúng ô đó, đừng gọi `render()` nếu phần khác không đổi.
- Phần kéo ngang chỉ nhận ngón tay khi vuốt gần ngang (`Row.across`).
- Máy tắt hiệu ứng thì mọi thứ đứng yên và vẫn đọc được.

## Số đo

- Bo góc: thẻ 20, bảng trượt 28, ô nhập và lời nhắc 14, nút bo tròn hẳn.
- Biểu tượng tròn 40, hình bên trong 21. Khoảng cách giữa hai thẻ 16, giữa hai ô 10.
- Chữ: tiêu đề trang 28, đầu bảng 18, tên mục 16, ghi chú 13.
- Số to dùng chữ đậm, màu chữ thường, không quá 44. Nét mảnh chỉ dành cho mặt đồng hồ.
- Màu luôn lấy từ `Ui` (BG, CARD, GOLD, ON, TEXT, DIM), không viết mã màu riêng, trừ chữ trắng trên thẻ chuyển màu.

## Biểu tượng ứng dụng

Trăng màu nhấn ở trên, năm vạch nhạc trắng ở dưới, trên nền hoàng hôn từ xanh đêm qua tím đến cam. Có bản một màu cho kiểu biểu tượng theo hình nền của Android 13 (`ic_launcher_mono`). Mọi nét nằm trong vòng tròn bán kính 33 ở giữa ô 108, vì mỗi máy cắt viền một kiểu.

## Trước khi xong

Xem ở một màu tối và một màu sáng, bằng tiếng Việt và tiếng Anh. Mọi phần kéo được phải kêu theo nấc, rung nhẹ, và không cản cuộn trang.
