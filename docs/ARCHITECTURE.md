# Kiến trúc

Viết bằng Kotlin ([vì sao](adr/0001-kotlin.md)), giao diện bằng Jetpack Compose ([vì sao](adr/0003-compose.md)), không Gradle. Ngoài Compose và những gì nó cần, không dùng thư viện nào. Mã nằm trong `src/vn/local/sleepspot/`, chia thành các lớp. Lớp trên được gọi lớp dưới, không bao giờ ngược lại; `tools/check_layers.py` kiểm tra điều này mỗi lần build.

```mermaid
flowchart TD
    top["(gốc)<br/>tên mà Android biết"] --> ui
    ui["ui<br/>màn hình, các tab"] --> widget["ui.widget<br/>nút, đồng hồ, màu, âm thanh"]
    ui --> alarm["alarm<br/>đặt giờ, reo"]
    ui --> update["update<br/>tìm và tải bản mới"]
    ui --> spotify
    ui --> weather["weather<br/>thời tiết, tìm nơi ở"]
    alarm --> weather
    weather --> data
    alarm --> spotify["spotify<br/>điều khiển Spotify, playlist, mạng"]
    spotify --> data["data<br/>thiết lập, danh sách đã lưu"]
    update --> data
    widget --> data
    data --> core["core<br/>phép tính thuần, không dính Android"]
```

Mọi lớp đều dùng được `core` và `data`.

| Lớp | Việc | File chính |
|---|---|---|
| `core` | Chu kỳ ngủ, đọc link Spotify, so phiên bản, phép toán để tắt báo thức, ngôn ngữ, giá trị mặc định. Chạy được không cần điện thoại nên có test | `SleepPlan`, `TimeEntry`, `Gauge`, `SpotifyLink`, `Release`, `Sum`, `Greeting`, `Weather`, `Loading`, `Calling`, `Lang`, `Defaults` |
| `data` | Nơi duy nhất đọc và ghi thiết lập; nạp file ngôn ngữ và file mặc định; tải từ mạng; nhật ký để báo lỗi | `Prefs`, `DefaultFiles`, `Journal`, `Languages`, `Store`, `Web`, `Xiaomi`, `Ringing`, `Parts` |
| `spotify` | Mở playlist, phát, trộn bài, nạp sẵn, thử phát, bật Wi‑Fi | `Spotify`, `Playlists`, `Attempt`, `Preload`, `TrialPlay`, `Net` |
| `weather` | Lấy và lưu dự báo từ Open‑Meteo; tìm nơi theo tên hoặc theo vị trí của máy | `Forecast`, `Here` |
| `alarm` | Hẹn giờ với Android; dịch vụ reo và chuông dự phòng | `Alarms`, `RingService`, `Backup` |
| `update` | Tải bản mới, kiểm tra rồi giao cho Android cài | `Updater` |
| `ui.widget` | Các mảnh giao diện không biết gì về màn hình chứa chúng | `Pieces` (chữ, nút, ô nhập), `Theme`, `Saved`, `Beat` (nhịp chung), `Drawing` (hình tự vẽ), `ClockFace`, `Motion`, `Layer`, `Cover`, `TimeInput`, `Level`, `StopView`, `Strip`, `Press`, `Clicks` |
| `ui` | Bốn tab, bảng chọn giờ, màn hình báo thức, câu hỏi lần đầu | `Shell`, `Cards`, `Tiles`, `Sheets`, `MainScreen`, `SleepTab`, `AlarmTab`, `LooksTab`, `SettingsTab`, `RingScreen` |
| gốc | Vỏ mỏng mang tên đã khai trong `AndroidManifest.xml` | `MainActivity`, `AlarmService`, `MediaAccess`… |

## Quy tắc

1. **Không đổi tên lớp ở thư mục gốc.** Android gắn quyền truy cập thông báo, báo thức đang chờ và biểu tượng màn hình chính với những tên này. Lớp dưới gọi chúng qua `data/Parts`.
2. **Không đổi tên khóa trong `Prefs`.** Chúng đang nằm trên máy người dùng. `PrefsTest` giữ danh sách.
3. **Phép tính mới đặt ở `core` và có test.** `core` không được import `android.*`.
4. **`ui.widget` không biết màn hình nào dùng nó.** Cần báo ngược lên thì nhận một hàm gọi lại.
5. **Không viết chữ cho người dùng trong mã.** Mọi câu nằm trong `assets/lang/`, mã gọi `tr("nhóm.tên", giá trị…)`. Xem [TRANSLATING.md](TRANSLATING.md).
6. **Ghi nhật ký bằng `Journal.note`, không dùng `Log`.** Không đưa vào đó chữ người dùng tự viết hay vị trí.
7. **Giá trị mặc định không viết trong mã.** Chúng nằm trong `assets/defaults/`, xem bảng dưới ([vì sao](adr/0002-default-files.md)). Đổi mặc định của một thiết lập là đổi luôn cho người chưa từng chỉnh nó.
8. **Giao diện mới dùng lại các mảnh có sẵn.** Xem [DESIGN.md](DESIGN.md).

## Giá trị mặc định

| File trong `assets/defaults/` | Có gì |
|---|---|
| `settings.properties` | Giá trị ban đầu của mọi thiết lập |
| `playlists.properties` | Playlist có sẵn: mã, tên, bật hay tắt |
| `themes.properties` | Các bộ màu của ứng dụng và nền màn hình báo thức |
| `lists.properties` | Độ dài giấc ngủ được gợi ý, lời chào, âm thanh khi chọn, các nút chọn nhanh |

`App` nạp chúng trước mọi việc khác, test đọc đúng những file này. Hằng số của thuật toán, như thời gian chờ Spotify, vẫn nằm trong mã cạnh chỗ dùng.

## Giao diện biết điều gì đã đổi bằng cách nào

- **Thiết lập:** đọc bằng `Prefs.X.now()`. Ai ghi vào `Prefs`, ở lớp nào cũng vậy, thì đúng những mảnh đang đọc thiết lập đó được vẽ lại. Danh sách playlist và âm thanh cũng thế, qua `Saved.version`.
- **Thứ không phải thiết lập** (mạng, quyền, Spotify đang làm gì): gọi `shell.watch()` trước khi đọc. `shell.refresh()` chạy khi quay lại ứng dụng, mỗi phút, và khi `spotify` báo qua `Preload.front`.
- **Chuyển động:** `Beat.time`, chỉ đọc trong lúc vẽ.

## Một lần báo thức

```mermaid
sequenceDiagram
    participant U as ui (AlarmSheets)
    participant A as alarm (Alarms)
    participant P as spotify (Preload)
    participant R as alarm (RingService)
    participant S as Spotify
    U->>A: đặt giờ
    U->>P: nạp sẵn playlist nếu máy có khóa
    P->>S: mở playlist, không tiếng, rồi dừng
    Note over A: trước giờ reo 90 giây
    A->>S: đánh thức Spotify, bật Wi‑Fi nếu cần
    Note over A,R: đến giờ
    A->>R: reo
    R->>S: mở playlist (hoặc phát tiếp nếu máy khóa)
    R->>S: trộn bài, sang bài mới, rồi mới tăng tiếng
    alt Spotify im lặng quá thời gian đã chọn
        R->>R: chuông của máy
    end
```
