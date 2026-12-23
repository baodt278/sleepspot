# Kiến trúc

Java thuần, không thư viện ngoài, không Gradle. Mã nằm trong `src/vn/local/sleepspot/`, chia thành các lớp. Lớp trên được gọi lớp dưới, không bao giờ ngược lại; `tools/check_layers.py` kiểm tra điều này mỗi lần build.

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
| `core` | Chu kỳ ngủ, đọc link Spotify, so phiên bản, phép toán để tắt báo thức, ngôn ngữ. Chạy được không cần điện thoại nên có test | `SleepPlan`, `TimeEntry`, `Gauge`, `SpotifyLink`, `Release`, `Sum`, `Greeting`, `Weather`, `Loading`, `Calling`, `Lang` |
| `data` | Nơi duy nhất đọc và ghi thiết lập, kèm giá trị mặc định; nạp file ngôn ngữ; nhật ký để báo lỗi | `Prefs`, `Journal`, `Languages`, `Store`, `Ringing`, `Parts` |
| `spotify` | Mở playlist, phát, trộn bài, nạp sẵn, thử phát, bật Wi‑Fi | `Spotify`, `Playlists`, `Attempt`, `Preload`, `TrialPlay`, `Net` |
| `weather` | Lấy và lưu dự báo từ Open‑Meteo; tìm nơi theo tên hoặc theo vị trí của máy | `Forecast`, `Here` |
| `alarm` | Hẹn giờ với Android; dịch vụ reo và chuông dự phòng | `Alarms`, `RingService`, `Backup` |
| `update` | Tải bản mới, kiểm tra rồi giao cho Android cài | `Updater` |
| `ui.widget` | Các mảnh giao diện không biết gì về màn hình chứa chúng | `Ui`, `Theme`, `ClockFace`, `TimeInput`, `Level`, `StopView`, `Beat` (nhịp chung), `Layer`, `Row`, `Later`, `Motion`, `Cover`, `Clicks` |
| `ui` | Bốn tab, bảng chọn giờ, màn hình báo thức, câu hỏi lần đầu | `Screen`, `Tiles`, `MainScreen`, `SleepTab`, `AlarmTab`, `LooksTab`, `WeatherCard`, `SettingsTab`, `ReportSheet`, `RingScreen` |
| gốc | Vỏ mỏng mang tên đã khai trong `AndroidManifest.xml` | `MainActivity`, `AlarmService`, `MediaAccess`… |

## Quy tắc

1. **Không đổi tên lớp ở thư mục gốc.** Android gắn quyền truy cập thông báo, báo thức đang chờ và biểu tượng màn hình chính với những tên này. Lớp dưới gọi chúng qua `data/Parts`.
2. **Không đổi tên khóa hay mặc định trong `Prefs`.** Chúng đang nằm trên máy người dùng. `PrefsTest` giữ danh sách.
3. **Phép tính mới đặt ở `core` và có test.** `core` không được import `android.*`.
4. **`ui.widget` không biết màn hình nào dùng nó.** Cần báo ngược lên thì nhận một hàm gọi lại.
5. **Không viết chữ cho người dùng trong mã.** Mọi câu nằm trong `assets/lang/`, mã gọi `tr("nhóm.tên", giá trị…)`. Xem [TRANSLATING.md](TRANSLATING.md).
6. **Ghi nhật ký bằng `Journal.note`, không dùng `Log`.** Không đưa vào đó chữ người dùng tự viết hay vị trí.
7. **Giao diện mới dùng lại các mảnh có sẵn.** Xem [DESIGN.md](DESIGN.md).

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
