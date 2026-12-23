# Kiểm thử

## Tự động

`./check.sh <thư mục platform>` kiểm tra tài liệu, quy tắc giữa các lớp, các file ngôn ngữ, rồi chạy test. `build.sh` chạy nó cùng lúc với việc build, và GitHub chạy lại mỗi lần đẩy mã lên.

| Test | Yêu cầu |
|---|---|
| `SleepPlanTest` | R01, R02, R03, R15, R19 |
| `TimeEntryTest` | R18 |
| `GaugeTest` | R20 |
| `DealTest` | R27 |
| `LoadingTest` | R28 |
| `CallingTest` | R04, R28 |
| `WifiTryTest` | R10 |
| `LangTest` | R15 |
| `GreetingTest` | R21 |
| `WeatherTest` | R23, R24 |
| `SpotifyLinkTest` | R05 |
| `SumTest` | R12 |
| `ReleaseTest` | R16, C03 |
| `PrefsTest` | C01 |
| `DefaultsTest` | C06, R13 |
| `check_lang.py` | R15: đủ câu, đúng chỗ điền số, không còn chữ nằm trong mã |
| `check_layers.py` | C01, C05, C06, quy tắc kiến trúc |
| `check_docs.py` | Mã yêu cầu, test và phiên bản trong tài liệu khớp với mã |

## Trên máy thật

Phần dính tới Spotify, màn hình khóa và âm lượng chỉ thử được trên máy. Trước mỗi bản phát hành, đi hết bảng này.

| Mã | Các bước | Kết quả đúng | Yêu cầu |
|---|---|---|---|
| T01 | Cài mới, trả lời các câu hỏi, thử nút quay lại | Đi hết 4 câu; ba câu sau chỉ có hai nút Có, Không, nút nổi màu là câu trả lời hiện tại; lựa chọn được lưu | R17 |
| T02 | Cài đè lên bản phát hành trước | Không bị hỏi lại, thiết lập và quyền còn nguyên | C01, R17 |
| T03 | Đặt báo thức, tắt màn hình, mở khóa kiểu vuốt | Bài mới từ playlist đang bật | R04, R08 |
| T04 | Như T03 với máy khóa bằng mã PIN hoặc vân tay | Playlist được nạp lúc đặt, reo khi máy vẫn khóa | R07 |
| T05 | Tắt mạng rồi để báo thức reo | Chuông của máy sau thời gian đã chọn | R06 |
| T06 | Tắt Wi‑Fi, bật "Tự bật Wi‑Fi" | Wi‑Fi bật trước giờ reo | R10 |
| T32 | Báo thức › Chuông dự phòng: chọn một file MP3 có tên bài, nghe thử, chọn một file hỏng; xóa file gốc, tắt mạng rồi cho reo | Hiện tên bài; file hỏng thì báo và giữ bài cũ; mất mạng vẫn reo bằng bài đã chọn, có ghi lý do | R06 |
| T33 | Trên HyperOS mới cài: đặt báo thức lúc có mạng, tắt mạng, chờ reo | Không có câu hỏi bật Wi‑Fi nào hiện trước hay trong lúc reo | R10 |
| T34 | Khởi động lại máy, tắt mạng, mở ứng dụng, đặt thử 15 giây rồi khóa máy bằng mã PIN | Spotify phát bài nghe gần nhất đã tải về; `adb logcat -s SleepSpot` cho thấy lệnh phát nào được nhận | R07 |
| T35 | Khởi động lại máy, có mạng, máy mở khóa, đặt thử 15 giây rồi về màn hình chính. Làm lại khi tắt "Hiển thị trên ứng dụng khác" và mở báo thức từ thông báo | Spotify được gọi lại sau mỗi 10 giây cho đến khi phát; mở màn hình báo thức thì gọi ngay | R04, R28 |
| T36 | Đặt báo thức rồi `adb shell am force-stop vn.local.sleepspot`, chờ qua giờ 30 giây, mở lại. Tắt "Tự tăng âm lượng", đưa âm lượng nhạc về 0 rồi mở bảng xác nhận | Thẻ nói báo thức nào không reo, có nút mở cài đặt; bảng xác nhận báo không nghe thấy gì | R30 |
| T37 | Trên HyperOS và MIUI: Cài đặt › Quyền cần cấp › Tự khởi chạy trong nền; làm lại từ thẻ báo thức bị lỡ | Mở đúng danh sách có công tắc cho SleepSpot | R30 |
| T31 | Trên Android 10 và Android 14: mở "Sửa playlist" từ nút bút chì và từ "Xem tất cả", bấm Xóa hai lần; mở lần lượt mọi bảng | Playlist biến mất, số đếm giảm; bảng nào cũng thấy đủ nút | R05 |
| T30 | Tắt Wi‑Fi, bật "Tự bật Wi‑Fi", mở ứng dụng khi chưa có báo thức; rồi đặt báo thức. Thử cả trên HyperOS | Mở ứng dụng thì không hỏi và không bật gì; đặt báo thức thì Wi‑Fi bật. Trên HyperOS có câu hỏi lúc đặt; sau đó tab Ngủ và Báo thức nói máy không cho tự bật | R10 |
| T07 | Âm lượng nhạc về 0 trước khi reo | Vẫn kêu, tắt xong âm lượng về 0 | R09 |
| T08 | Lần lượt năm cách tắt, và báo lại | Tắt đúng cách; báo lại đúng số phút | R11, R12 |
| T09 | Mở bốn tab bằng cả hai ngôn ngữ, một màu tối và một màu sáng | Không chữ nào bị cắt hay lẫn ngôn ngữ | R13, R15 |
| T10 | Khởi động lại máy khi có báo thức | Báo thức vẫn reo | C01 |
| T11 | Chọn giờ bằng từng cách trong năm cách, rồi chỉnh ±5 ở bảng xác nhận | Giờ được đặt đúng như đã chọn, số chu kỳ đổi theo | R18, R19 |
| T12 | Kéo ngang dãy vạch âm lượng, kéo mặt trăng trên cung tròn, rồi cuộn trang bắt đầu từ dãy vạch và từ giữa cung | Giá trị đổi khi kéo, không đổi khi cuộn | R20 |
| T13 | Thêm tạm một file ngôn ngữ chỉ có vài câu | Hiện trong danh sách, câu thiếu là tiếng Anh | R15 |
| T14 | Cài một bản có số phiên bản thấp hơn bản mới nhất trên GitHub rồi mở | Thẻ báo bản mới hiện trong vài giây, còn nguyên sau khi bấm "Thôi", kể cả khi mất mạng | R16 |
| T15 | Chọn lời chào ngẫu nhiên, cho reo hai lần | Hai câu khác nhau, hợp với giờ | R21 |
| T16 | Chạm "Tự viết", gõ rồi bấm "Thôi"; mở lại, gõ rồi bấm "Lưu"; mở lại, xóa hết rồi lưu | Thôi thì không đổi gì; Lưu thì hiện câu vừa viết; để trống thì về câu thường dùng | R21 |
| T17 | Trong Giao diện và Báo thức, đổi hiệu ứng nút, âm thanh khi chọn, cách tắt | Ô nào cũng cho thấy trước nó làm gì; nút và âm thanh đổi ngay | R14, R22 |
| T18 | Chọn từng hình nền động rồi bấm "Xem trước"; tắt hiệu ứng của máy và xem lại | Hình chạy mượt, chữ vẫn dễ đọc; máy tắt hiệu ứng thì hình đứng yên | R23 |
| T19 | Bật thời tiết, gõ một nơi có thật, một nơi không có, rồi gõ khi mất mạng | Hiện nơi để chọn; báo không thấy; báo không có mạng | R24 |
| T20 | Chạm "Dùng vị trí hiện tại" khi chưa cho phép, khi máy tắt vị trí, khi đã bật | Hỏi quyền; mở trang bật vị trí, bật xong quay lại thì tự tìm tiếp; tìm được thì bảng đóng lại | R24 |
| T21 | Bật thời tiết rồi cho reo khi có mạng và khi mất mạng | Reo đúng giờ như thường; mất mạng thì hiện dữ liệu đã lưu, chưa có thì để trống | R24 |
| T22 | Trong Giao diện, vuốt dải đồng hồ, kéo thanh bên dưới, vuốt dọc bắt đầu từ dải, rồi bấm "Xem tất cả" và chọn một kiểu | Dải trượt ngang, vuốt dọc thì cả trang cuộn; bảng đóng lại và dải dừng ở kiểu vừa chọn | R25 |
| T23 | Chọn lần lượt từng hình động và từng kiểu đồng hồ rồi về tab Ngủ; đo bằng `adb shell dumpsys gfxinfo vn.local.sleepspot` | Đọc rõ giờ trên mọi thẻ; khoảng 60 hình mỗi giây, "Missed Vsync" bằng 0 | R13, R26 |
| T24 | Bấm "Đổi hình ngẫu nhiên"; mở "Sửa playlist", chọn một hình rồi "Thôi", chọn lại rồi "Lưu" | Mọi hình đổi; Thôi thì giữ hình cũ, Lưu thì hiện hình mới | R27 |
| T25 | Vuốt chéo khoảng 45 độ bắt đầu từ một dải và từ thanh kéo; vuốt gần ngang | Vuốt chéo thì chỉ trang cuộn, dải đứng yên; gần ngang thì chỉ dải trượt | R25 |
| T26 | Bật tắt vài playlist liên tiếp, cuộn hết tab Giao diện khi mọi mục đang mở, xem `gfxinfo framestats` | Không hình nào trễ quá 50 ms, trang không nhảy chỗ | R26 |
| T27 | Đặt báo thức trên máy có khóa: khi mất mạng; khi có mạng; ngay sau khi buộc dừng Spotify; khi Spotify đang giữ đúng playlist đó và tạm dừng (chỉ bật một playlist). Theo dõi bằng `adb logcat -s SleepSpot` | Không mở trang nào ngoài playlist đã khai báo; mất mạng thì sang Spotify một lần rồi về, thẻ báo thức có nút "Nạp playlist"; các trường hợp khác nạp xong trong 45 giây; âm lượng trở về như cũ | R28, R07 |
| T28 | Đang nạp thì quay lại ứng dụng; hủy rồi đặt lại ngay; đổi giờ khi đang nạp | Không bị kéo sang Spotify nữa; chỉ một lượt nạp chạy; âm lượng trở về như cũ | R28 |
| T29 | Cài đặt › Báo lỗi: gõ mô tả, cuộn xem, chép, gửi file, đăng lên GitHub; làm ứng dụng dừng đột ngột rồi mở lại xem | File có mô tả, thông tin máy và nhật ký, có dòng `CRASH`; không có lời chào tự viết hay tọa độ | R29 |

Máy MIUI chặn `adb shell input`, nên có `TestReceiver` để bấm hộ. Chỉ adb gọi được nó:

```bash
adb shell am broadcast -n vn.local.sleepspot/.TestReceiver -a SET --ei sec 20
```

Các lệnh khác nằm trong `TestReceiver.kt`.

`TAP` tìm chữ theo cách trình đọc màn hình làm, nên bấm được thứ gì nghĩa là trình đọc màn hình cũng thấy nó. `TOUCH` kéo ngón tay trên một mảnh theo tên (`StopView`, `Row`, `Ticks`, `VolumeBars`, `SleepArc`, `GearWheel`, `Dial`).

## So hai bản với nhau

Khi viết lại mã mà không đổi giao diện, chụp cùng một loạt màn hình trên hai bản rồi so từng điểm ảnh: tắt hiệu ứng của máy (mọi hình động đứng yên), đặt cùng một giờ, cùng thiết lập. Bản 3.0 đã được so với 2.9.3 như vậy trên máy ảo Android 14: 50 màn hình, gồm đủ 16 kiểu đồng hồ, 20 bộ màu, 19 hình nền.

Giao diện Compose dựng chữ hơi khác nên không khớp từng điểm ảnh. Phần này đã được đặt cạnh nhau để so bằng mắt.

## Đo độ mượt

Máy ảo phải vẽ bằng chip đồ họa thật (`-gpu host`). Vẽ bằng phần mềm thì mỗi hình đều quá chậm và số đo không nói lên điều gì. Đo ngay sau khi cài, lúc Android chưa biên dịch sẵn mã (`cmd package compile --reset`), rồi ghi lại bằng `atrace … view gfx`. Chỉ tính phần việc của luồng giao diện, trừ thời gian chờ chip đồ họa (`postAndWait`).

| | 2.9.3 | 3.0 |
|---|---|---|
| Mở ứng dụng | 0,41 giây | 0,43 giây |
| Cuộn hết tab Giao diện, mọi mục đang mở: hình lâu nhất | 1 ms | thường 5 ms, có lần 14 ms |
| Cũng lúc đó, cả thời gian chờ (số giữa) | 16,6 ms | 2 ms |
| Mở một tab lần đầu | 13 ms | 20 đến 45 ms |

## Chưa thử được

- Bản 3.0 với Spotify thật, trên Android 10 và trên máy Xiaomi.
- Chế độ Im lặng riêng của MIUI.
- Cả một đêm không cắm sạc.
