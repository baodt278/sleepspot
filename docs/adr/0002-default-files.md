# 0002. Giá trị mặc định nằm trong file, không nằm trong mã

- **Ngày:** 2026-12-23
- **Trạng thái:** đang dùng

## Hoàn cảnh

Playlist có sẵn, bộ màu và giá trị ban đầu của thiết lập nằm rải trong nhiều file mã. Muốn đổi một link playlist phải biết đọc mã.

## Chọn gì, vì sao

Bốn file `.properties` trong `assets/defaults`, cùng kiểu với file ngôn ngữ, nên dùng chung cách đọc và có thể ghi chú ngay trong file.

- **JSON:** không ghi chú được trong file.
- **`res/values` của Android:** phần `core` và test không đọc được khi không có Android.

## Đổi lại phải chịu gì

- Gõ sai tên thì chỉ biết khi chạy. `DefaultsTest`, `check_layers.py` và `check_lang.py` bắt lỗi này lúc build.
- File phải được nạp trước mọi thứ khác, nên `App.onCreate` gọi `DefaultFiles.load` ở dòng đầu.
- Nền màn hình báo thức được lưu bằng số thứ tự, nên chỉ được thêm vào cuối danh sách.
