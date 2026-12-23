# Yêu cầu

Mỗi yêu cầu có một mã cố định. Mã được dùng trong [danh mục kiểm thử](TESTING.md) và trong [nhật ký thay đổi](../CHANGELOG.md). Yêu cầu mới lấy số tiếp theo, yêu cầu bỏ đi thì ghi "đã bỏ" chứ không dùng lại số.

## Chức năng

| Mã | Yêu cầu | Từ bản |
|---|---|---|
| R01 | Gợi ý giờ dậy theo chu kỳ 90 phút, cộng thời gian chìm vào giấc ngủ, xếp từ ngắn đến dài; có chợp mắt 15 và 30 phút | 2.1 |
| R02 | Gợi ý giờ đi ngủ khi đã biết giờ muốn dậy; bỏ những giờ đã qua | 2.1 |
| R03 | Đặt báo thức ở giờ bất kỳ bằng bánh xe, chỉnh nhanh ±5 phút trước khi xác nhận | 2.1 |
| R04 | Báo thức phát một bài ngẫu nhiên từ các playlist Spotify đang bật | 2.1 |
| R05 | Thêm, sửa, xóa, khôi phục playlist; kiểm tra link; thử phát | 2.1 |
| R06 | Spotify không phát được sau thời gian đã chọn (mặc định 30 giây) thì dùng chuông dự phòng: chuông của máy, hoặc một bài người dùng chọn trong máy, được chép vào ứng dụng nên xóa file gốc vẫn reo. Bài đó không phát được thì dùng chuông của máy | 2.1, chỉnh được từ 2.2.2, chọn bài từ 2.9 |
| R07 | Reo được khi máy khóa bằng vân tay, mã PIN hoặc hình vẽ; nạp sẵn playlist lúc đặt. Spotify kẹt ở "đang kết nối" thì lần lượt thử lệnh phát và nút phát của tai nghe | 2.2.1 |
| R08 | Chỉ nghe thấy bài mới, không nghe bài cũ rồi mới đổi | 2.2.2 |
| R09 | Tự kéo âm lượng khi reo dù máy đang tắt tiếng, xong trả lại như cũ; tắt được | 2.2.2 |
| R10 | Tự bật Wi‑Fi trước báo thức nếu không có mạng (mặc định tắt); báo trước khi máy đang mất mạng. Chỉ thử bật khi có báo thức; máy nào bắt chạm xác nhận mỗi lần thì ứng dụng nhận ra, nói rõ và không hỏi lúc sắp reo | 2.2.2, nhận ra máy hỏi từ 2.9 |
| R11 | Báo lại sau 1 đến 30 phút, hoặc không có nút báo lại | 2.1 |
| R12 | Năm cách tắt: chạm, vuốt, giữ, chạm 10 lần, giải toán | 2.2 |
| R13 | Bộ màu, 16 kiểu đồng hồ, hình động trên thẻ; màn hình báo thức chỉnh riêng, có xem trước | 2.1, đồng hồ và hình động từ 2.7 |
| R14 | Hiệu ứng nút bấm và âm thanh khi chọn; thêm được âm thanh riêng dưới 3 giây | 2.1, 2.2 |
| R15 | Tiếng Việt và tiếng Anh; mỗi ngôn ngữ là một ô có lời chào riêng, thêm ngôn ngữ chỉ bằng một file, câu chưa dịch hiện tiếng Anh | 2.1, một file mỗi ngôn ngữ từ 2.4 |
| R16 | Tự tìm và tải bản mới từ GitHub mỗi lần mở ứng dụng và vài lần mỗi ngày ở chế độ nền; thẻ báo bản mới nằm đầu trang cho đến khi cài; người dùng chạm để cài | 2.1, mỗi lần mở từ 2.5 |
| R17 | Lần mở đầu tiên hỏi ngôn ngữ, tự kéo âm lượng, tự bật Wi‑Fi, nạp sẵn playlist; người cập nhật từ bản cũ không bị hỏi. Ngôn ngữ của máy được chọn sẵn. Ngôn ngữ chọn bằng ô, ba câu còn lại trả lời bằng hai nút Có, Không, không kèm hình hay lời nhắc | 2.3, chọn sẵn từ 2.4, hai nút từ 3.0 |
| R18 | Năm cách chọn giờ: bánh răng, cuộn phẳng, mặt đồng hồ, nút cộng trừ, bàn phím số; có hình minh họa và nút mở thử | 2.4 |
| R19 | Bảng xác nhận nói rõ ngày reo, ngủ được mấy chu kỳ, còn bao lâu, phát gì, âm lượng nào, có đang mất mạng không | 2.4 |
| R20 | Âm lượng chỉnh bằng dãy vạch, thời gian chìm vào giấc ngủ chỉnh bằng cung tròn, kèm ví dụ giờ và nút chọn nhanh | 2.4 |
| R21 | Màn hình báo thức có lời chào và lời nhắn: ngẫu nhiên mỗi lần reo (không lặp câu vừa hiện, không chào buổi sáng lúc chiều tối), chọn câu có sẵn, hoặc tự viết trong bảng bật lên có xem trước | 2.5, bảng tự viết từ 2.6 |
| R22 | Mỗi lựa chọn trong cài đặt cho thấy nó làm gì: cách tắt, hiệu ứng nút, âm thanh, cỡ đồng hồ đều có hình hoặc chạy thử tại chỗ | 2.5 |
| R23 | Hình nền động cho màn hình báo thức, chọn từ các ô chạy thử tại chỗ, hoặc đổi theo thời tiết; đứng yên khi máy tắt hiệu ứng | 2.6 |
| R24 | Màn hình báo thức hiện thời tiết lúc reo, nhiệt độ 12 giờ tới và một lời nhắc; mặc định tắt. Chọn nơi bằng cách gõ tên hoặc dùng vị trí của máy; có lựa chọn mở sẵn trang bật vị trí. Dữ liệu được lưu sẵn cho lúc mất mạng và không bao giờ làm chậm báo thức | 2.6 |
| R25 | Phần có hơn 4 lựa chọn xếp thành dải trượt ngang, mở ra là thấy ngay ô đang chọn; có thanh kéo và nút xem tất cả trong bảng cuộn dọc. Vuốt chéo luôn cuộn trang. Gợi ý giờ ở tab Ngủ vẫn xếp dọc | 2.7 |
| R26 | Thẻ và đồng hồ chuyển động 60 hình mỗi giây, giờ trên thẻ luôn dễ đọc; phần khuất khỏi màn hình thì không dựng và không vẽ, máy tắt hiệu ứng thì đứng yên | 2.7 |
| R27 | Mỗi playlist có một hình động: chia ngẫu nhiên, 12 playlist liền nhau không trùng hình, giữ nguyên khi thêm playlist mới; đổi được cả loạt hoặc chọn riêng từng cái | 2.7 |
| R28 | Nạp playlist, thử phát và lúc reo chỉ mở những playlist người dùng đã khai báo, không ghé trang nào khác. Mỗi lần nạp mở Spotify tối đa 3 lần và luôn dừng trong khoảng 45 giây; mất mạng thì chỉ mở một lần. Người dùng quay lại ứng dụng thì không kéo họ đi nữa. Chưa nạp được thì nói rõ và có nút nạp lại | 2.8 |
| R29 | Có nhật ký các bước vừa chạy và lỗi làm ứng dụng dừng, chỉ lưu trên máy. Người dùng xem trọn nội dung rồi tự gửi file, chép hoặc đăng lên GitHub. Không ghi lời chào tự viết, nơi ở; không bao giờ tự gửi | 2.8 |
| R30 | Báo thức đã qua giờ mà không reo (máy tắt ứng dụng và bỏ luôn báo thức) thì lần mở sau ứng dụng nói rõ báo thức nào bị lỡ, vì sao và mở được trang cài đặt để sửa. Âm lượng nhạc đang bằng 0 mà không cho tự tăng thì báo ngay lúc đặt | 2.9.2 |

## Ràng buộc

| Mã | Ràng buộc |
|---|---|
| C01 | Cập nhật không được làm mất thiết lập, quyền đã cấp hay báo thức đang chờ |
| C02 | Mọi bản phát hành ký bằng cùng một khóa; khóa không bao giờ nằm trong kho mã |
| C03 | Bản cập nhật tải về phải đúng mã SHA‑256, tên gói, khóa ký và số phiên bản cao hơn |
| C04 | Ứng dụng chỉ gọi mạng tới Spotify, GitHub và, khi người dùng chọn nơi xem thời tiết, Open‑Meteo; Open‑Meteo chỉ nhận tên nơi đã gõ và vị trí làm tròn khoảng 1 km. Không theo dõi người dùng |
| C05 | Android 10 trở lên; `targetSdkVersion` giữ ở 28 vì Android chỉ cho tự bật Wi‑Fi đến mức đó |
| C06 | Giá trị mặc định (thiết lập, playlist, bộ màu, danh sách lựa chọn) nằm trong `assets/defaults/`, không viết trong mã |
| C07 | Mọi thứ tải về để build (trình biên dịch, thư viện) có phiên bản cố định và được so mã SHA‑256 trong kho mã |

## Giới hạn đã biết

- Android không cho ứng dụng nào tự bật dữ liệu di động.
- HyperOS (Xiaomi, Android 14) bắt chạm xác nhận mỗi lần ứng dụng bật Wi‑Fi. Lúc người dùng đang ngủ thì không ai chạm, nên phải để Wi‑Fi hoặc dữ liệu di động bật sẵn. Mục "Quyền khác" không có lựa chọn cho phép luôn (Redmi Note 13 Pro 5G, HyperOS 1.0.3).
- HyperOS có thể tắt ứng dụng và xóa báo thức khi người dùng vuốt đóng ứng dụng. Bật "Tự khởi chạy trong nền" cho SleepSpot thì hết (người dùng xác nhận trên Redmi Note 13 Pro 5G, HyperOS 1.0.3). Ứng dụng không tự bật được, chỉ mở đúng trang và báo lại ở lần mở sau (R30).
- Android cũng không cho ứng dụng tự bật vị trí (GPS). Ứng dụng chỉ mở được đúng trang để người dùng gạt.
- Khi máy khóa, Spotify không cho đổi playlist. Nếu nghe nhạc khác sau khi đặt báo thức, báo thức phát từ danh sách nghe sau cùng.
