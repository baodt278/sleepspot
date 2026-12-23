# Bài học

Lỗi nào mất công tìm thì ghi một dòng. Lặp lại lần hai thì viết thành kiểm tra tự động rồi ghi ở cột cuối.

| Chuyện gì xảy ra | Vì sao | Lần sau | Máy kiểm bằng |
|---|---|---|---|
| Nhảy qua lại không dứt giữa playlist và Bài hát đã thích | Không giới hạn số lần mở Spotify | Vòng thử lại nào cũng có số lần và thời gian tối đa | `LoadingTest` |
| Máy khóa, Spotify kẹt ở "đang kết nối", không phát | Chỉ lặp một lệnh mà Spotify không nghe | Lần lượt thử nhiều cách, ghi lại cách nào được nhận | |
| Báo thức không reo trên HyperOS | Máy xóa luôn báo thức khi vuốt đóng ứng dụng | Tự phát hiện báo thức bị lỡ và chỉ chỗ sửa | |
| Nút "Tự khởi chạy" mở nhầm trang | Trang của MIUI không còn công tắc đó trên HyperOS | Hỏi người dùng thấy gì trên máy thật, không suy từ máy khác | |
| Trên Android 14, nút Xóa trong "Sửa playlist" bị đẩy khỏi màn hình | Hình cao bằng khung chứa thì chiếm hết bảng | Hình trong dải trượt phải có chiều cao riêng, mở thử mọi bảng trên cả Android 10 và 14 | |
| Người dùng báo lỗi mà không biết ứng dụng đã làm gì | Không có nhật ký | Mỗi bước với Spotify đều ghi vào `Journal` | |
| Chuyển sang Kotlin, đồng hồ LED lệch vài điểm ảnh mà mắt không thấy | Rút gọn sai một phép cộng | So từng điểm ảnh với bản cũ, xem "So hai bản với nhau" trong TESTING.md | |
| Vuốt chéo từ dãy vạch âm lượng thì vạch cũng đổi theo | Trang cuộn thì mảnh chạy theo ngón tay, nên khoảng cách dọc đo trong mảnh ngắn dần | Ngón tay đã đi dọc thì thôi hẳn, đừng xét lại | |
| Cuộn khựng khi một thẻ mới hiện ra | Thẻ được dựng đúng lúc nó xuất hiện, dù trang đã được bảo dựng trước (`cacheWindow`) | Bảo làm trước chưa đủ, phải nhìn trong `atrace` xem nó có chạy thật không | |
| Dựng trước không bao giờ chạy, chạm thấy trễ | Hình động vẽ liên tục, nên sau một hình chậm thì hình nào cũng phải chờ hình trước, không còn lúc rảnh. Bản cũ có chỗ xử lý việc này, viết lại thì bỏ mất | Khi viết lại, đọc hết ghi chú "vì sao" của mã cũ trước khi bỏ. Chỗ xử lý nằm ở `WaitingLine` trong `Beat` | |
| Đo độ mượt ra số xấu và không ổn định | Máy ảo vẽ bằng phần mềm | Chạy máy ảo với `-gpu host` | |
| Chuông thử đặt sau 1 giây mà 5 giây sau mới reo | Android không nhận báo thức gần hơn 5 giây | Khi thử, chờ dòng `ring` trong nhật ký, đừng đếm giây | |
| Thử thời tiết trên máy ảo không hiện gì | Đã chỉnh giờ máy ảo lùi một ngày, dự báo chỉ có từ hôm nay | Trả giờ máy ảo về đúng trước khi thử phần cần mạng | |
