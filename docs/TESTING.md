# Kiểm thử

## Tự động

`./check.sh <thư mục platform>` kiểm tra quy tắc giữa các lớp, các file ngôn ngữ, rồi chạy test. `build.sh` gọi nó trước tiên, và GitHub chạy lại mỗi lần đẩy mã lên. Không cần tải thêm gì.

| Test | Yêu cầu |
|---|---|
| `SleepPlanTest` | R01, R02, R03, R15, R19 |
| `TimeEntryTest` | R18 |
| `GaugeTest` | R20 |
| `LangTest` | R15 |
| `GreetingTest` | R21 |
| `SpotifyLinkTest` | R05 |
| `SumTest` | R12 |
| `ReleaseTest` | R16, C03 |
| `PrefsTest` | C01 |
| `check_lang.py` | R15: đủ câu, đúng chỗ điền số, không còn chữ nằm trong mã |
| `check_layers.py` | C01, C05, quy tắc kiến trúc |

## Trên máy thật

Phần dính tới Spotify, màn hình khóa và âm lượng chỉ thử được trên máy. Trước mỗi bản phát hành, đi hết bảng này.

| Mã | Các bước | Kết quả đúng | Yêu cầu |
|---|---|---|---|
| T01 | Cài mới, trả lời các câu hỏi, thử nút quay lại | Đi hết 4 câu, lựa chọn được lưu | R17 |
| T02 | Cài đè lên bản phát hành trước | Không bị hỏi lại, thiết lập và quyền còn nguyên | C01, R17 |
| T03 | Đặt báo thức, tắt màn hình, mở khóa kiểu vuốt | Bài mới từ playlist đang bật | R04, R08 |
| T04 | Như T03 với máy khóa bằng mã PIN hoặc vân tay | Playlist được nạp lúc đặt, reo khi máy vẫn khóa | R07 |
| T05 | Tắt mạng rồi để báo thức reo | Chuông của máy sau thời gian đã chọn | R06 |
| T06 | Tắt Wi‑Fi, bật "Tự bật Wi‑Fi" | Wi‑Fi bật trước giờ reo | R10 |
| T07 | Âm lượng nhạc về 0 trước khi reo | Vẫn kêu, tắt xong âm lượng về 0 | R09 |
| T08 | Lần lượt năm cách tắt, và báo lại | Tắt đúng cách; báo lại đúng số phút | R11, R12 |
| T09 | Mở bốn tab bằng cả hai ngôn ngữ, một màu tối và một màu sáng | Không chữ nào bị cắt hay lẫn ngôn ngữ | R13, R15 |
| T10 | Khởi động lại máy khi có báo thức | Báo thức vẫn reo | C01 |
| T11 | Chọn giờ bằng từng cách trong năm cách, rồi chỉnh ±5 ở bảng xác nhận | Giờ được đặt đúng như đã chọn, số chu kỳ đổi theo | R18, R19 |
| T12 | Kéo ngang dãy vạch âm lượng, kéo mặt trăng trên cung tròn, rồi cuộn trang bắt đầu từ dãy vạch và từ giữa cung | Giá trị đổi khi kéo, không đổi khi cuộn | R20 |
| T13 | Thêm tạm một file ngôn ngữ chỉ có vài câu | Hiện trong danh sách, câu thiếu là tiếng Anh | R15 |
| T14 | Cài một bản có số phiên bản thấp hơn bản mới nhất trên GitHub rồi mở | Thẻ báo bản mới hiện trong vài giây, còn nguyên sau khi bấm "Thôi", kể cả khi mất mạng | R16 |
| T15 | Chọn lời chào ngẫu nhiên, cho reo hai lần | Hai câu khác nhau, hợp với giờ | R21 |

Máy MIUI chặn `adb shell input`, nên có `TestReceiver` để bấm hộ. Chỉ adb gọi được nó:

```bash
adb shell am broadcast -n vn.local.sleepspot/.TestReceiver -a SET --ei sec 20
```

Các lệnh khác nằm trong `TestReceiver.java`.

## Chưa thử được

- Chế độ Im lặng riêng của MIUI.
- Cả một đêm không cắm sạc.
