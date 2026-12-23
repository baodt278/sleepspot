# Nhật ký thay đổi

## 3.0

- Toàn bộ mã viết lại bằng Kotlin, giao diện viết lại bằng Jetpack Compose. Thiết lập và báo thức đang chờ giữ nguyên khi cập nhật (C01).
- Đang chỉnh âm lượng, thời gian hay một công tắc thì dòng tóm tắt trên thẻ đổi theo ngay (R22).
- Ba câu hỏi có hay không ở lần mở đầu tiên chỉ còn hai nút, bỏ hình nền, dấu ✓ ✕ và dòng "Đổi lại lúc nào cũng được" (R17).
- Giá trị mặc định chuyển ra `assets/defaults` (C06).
- Ứng dụng nặng 1,6 MB, trước là 0,35 MB, vì có thêm Compose (C07).

## 2.9.3

- Trên Xiaomi, nút "Tự khởi chạy trong nền" mở thẳng danh sách của máy; trước đây mở nhầm trang không có công tắc này trên HyperOS (R30).
- "Không hạn chế pin" là dòng riêng, có dấu đã cấp (R30).

## 2.9.2

- Máy khóa và Spotify kẹt ở "đang kết nối" thì ứng dụng đổi cách bấm phát, thay vì lặp mãi lệnh Spotify không nghe (R07).
- Spotify khởi động chậm sau khi bật lại máy thì được gọi lại sau 10 giây, không đợi tới 40 giây (R04, R28).
- Báo thức bị máy xóa khi vuốt đóng ứng dụng: lần mở sau ứng dụng báo và chỉ chỗ sửa (R30).
- Lúc đặt báo thức, nói rõ nếu âm lượng nhạc đang là 0 (R30).

## 2.9.1

- Biểu tượng mới: trăng ở trên, vạch nhạc bên dưới, nền hoàng hôn (R13).

## 2.9

- Chuông dự phòng: chọn chuông của máy hoặc một bài nhạc có sẵn trong máy, có nút nghe thử (R06).
- Mở ứng dụng khi chưa đặt báo thức không còn xin bật Wi‑Fi (R10).
- Trên máy bắt xác nhận mỗi lần bật Wi‑Fi, như Xiaomi chạy HyperOS, ứng dụng nói rõ là không tự bật được và nhắc bật Wi‑Fi hoặc dữ liệu di động trước khi ngủ (R10).
- Trên Android 14, bảng "Sửa playlist" không còn bị dãy hình đẩy mất các nút Xóa, Thử phát và Lưu (R05).
- Khi mất mạng, nếu Spotify đang giữ sẵn playlist đã nạp thì ứng dụng vẫn bấm phát, để dùng được nhạc đã tải về trong Spotify (R04).
- Biểu tượng mới cùng kiểu với ứng dụng: trăng và vạch nhạc trên nền chuyển màu; đổi màu theo hình nền trên Android 13 trở lên (R13).

## 2.8

- Sửa lỗi nhảy qua lại không dứt giữa playlist và Bài hát đã thích khi đặt báo thức lúc mất mạng hoặc mạng chậm. Ứng dụng giờ chỉ mở playlist bạn đã khai báo (R28).
- Chưa nạp được playlist thì thẻ báo thức nói rõ lý do và có nút "Nạp playlist" (R28).
- "Thử phát" không còn báo nhầm "Không phát được" khi mất mạng, hoặc khi Spotify đang tạm dừng ở chính playlist đó (R28).
- Thêm "Báo lỗi" trong Cài đặt: xem các bước ứng dụng vừa chạy rồi tự gửi đi (R29).

## 2.7

- Mọi thẻ đều chuyển động: 17 hình động cho thẻ, thay cho họa tiết đứng yên; chọn một hình hoặc cho đổi theo thời tiết (R13, R26).
- Chạy đủ 60 hình mỗi giây; chỉ dựng và vẽ phần đang nhìn thấy (R26).
- Thêm 8 kiểu đồng hồ, thành 16 kiểu; kim quay liền mạch, số đổi êm (R13).
- 16 hình động cho playlist: mỗi playlist tự nhận một hình, đổi ngẫu nhiên cả loạt bằng một nút hoặc tự chọn trong "Sửa playlist" (R27).
- Phần nào nhiều lựa chọn thì xếp thành dải trượt ngang, có thanh kéo và nút "Xem tất cả" (R25).
- Vuốt chéo thì cuộn trang, chỉ vuốt gần ngang mới trượt dải (R25). Bật tắt playlist không còn khựng (R26).
- Thẻ giờ ở tab Ngủ to hơn (R13).
- Hình trên thẻ nhạt đi ở phía có chữ để giờ luôn dễ đọc (R26).
- Âm lượng, thời gian chờ và cỡ đồng hồ hiện trong bong bóng chạy theo vạch đang kéo; số to ở mọi màn dùng chung một kiểu chữ đậm (R20, R22).
- Viết lại những câu khó hiểu, như dòng nói về thời gian chìm vào giấc ngủ (R15).

## 2.6

- Hình nền động cho màn hình báo thức: 9 kiểu, hoặc đổi theo thời tiết (R23).
- Màn hình báo thức cho biết thời tiết và có cần mang ô không. Chọn nơi ở bằng cách gõ tên hoặc dùng vị trí của máy (R24).
- Khi máy tắt vị trí, ứng dụng mở sẵn trang bật vị trí nếu bạn cho phép (R24).
- Bỏ hình mặt trăng trên màn hình báo thức; đồng hồ và lời chào nằm giữa (R13).
- Tự viết lời chào trong một bảng bật lên, xem trước ngay khi gõ, bấm Lưu mới đổi (R21).

## 2.5

- Mở ứng dụng là thấy bản mới: kiểm tra mỗi lần mở thay vì 6 giờ một lần, có thẻ báo ở đầu trang cho đến khi cài (R16).
- Kiểm tra bản mới không còn dùng tới giới hạn 60 lượt mỗi giờ của GitHub (R16).
- Lời chào có sẵn 8 câu, có chế độ ngẫu nhiên, thêm dòng lời nhắn bên dưới (R21).
- Làm lại phần chọn ngôn ngữ và mọi cài đặt còn lại: ô có hình minh họa, thước kéo, nút chọn nhanh, biểu tượng cho từng mục (R15, R22).
- Cùng một kiểu thiết kế cho cả ứng dụng, từ câu hỏi lần đầu đến màn hình báo thức; thẻ gợi ý giờ cho thấy số chu kỳ. Quy tắc ghi trong docs/DESIGN.md.

## 2.4

- Năm cách chọn giờ (R18), bảng xác nhận báo thức mới (R19).
- Âm lượng và thời gian chìm vào giấc ngủ có giao diện riêng (R20).
- Chọn ngôn ngữ từ danh sách; lần mở đầu tiên chọn sẵn ngôn ngữ của máy (R15, R17).
- Bên trong: chữ của mỗi ngôn ngữ nằm trong một file riêng, có bước kiểm tra tự động.

## 2.3

- Hỏi ngôn ngữ và ba lựa chọn khi mở lần đầu (R17).
- Xếp lại các mục trong tab Báo thức, Giao diện và Cài đặt; chạm cả dòng để bật tắt.
- Sửa lỗi: báo thức có thể phát playlist khác với playlist đã nạp sẵn (R07).
- Bên trong: chia mã thành các lớp, gom thiết lập về một chỗ, thêm test tự động và tài liệu. Tính năng không đổi.

## 2.2.2

- Vào thẳng bài mới, không nghe bài cũ trước (R08).
- Tự kéo âm lượng (R09), tự bật Wi‑Fi (R10), chỉnh được thời gian chờ chuông dự phòng (R06).
- Màn hình giải toán dễ hiểu hơn (R12).

## 2.2.1

- Reo được khi máy khóa bằng vân tay, mã PIN hoặc hình vẽ (R07).

## 2.2

- Năm cách tắt báo thức (R12) và hiệu ứng nút bấm (R14).

## 2.1.1

- Bỏ thẻ tự chọn giờ dậy, vì chạm vào đồng hồ đã làm việc đó.

## 2.1

- Bản công khai đầu tiên.
