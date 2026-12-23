# SleepSpot

Báo thức theo chu kỳ giấc ngủ cho Android, đánh thức bạn bằng một bài ngẫu nhiên trên Spotify.

*[English below](#english)*

<p>
<img src="docs/vi_sleep.png" width="16%" alt="Tab Ngủ">
<img src="docs/vi_confirm.png" width="16%" alt="Xác nhận báo thức">
<img src="docs/vi_wheel.png" width="16%" alt="Chọn giờ">
<img src="docs/vi_look.png" width="16%" alt="Năm cách chọn giờ">
<img src="docs/vi_music.png" width="16%" alt="Tab Báo thức">
<img src="docs/vi_ring.png" width="16%" alt="Màn hình báo thức">
</p>

## Tính năng

- **Giờ dậy theo chu kỳ 90 phút**, tính cả thời gian để chìm vào giấc ngủ. Có chợp mắt 15 và 30 phút, hoặc tự chọn giờ bất kỳ.
- **Nhạc chuông là bài ngẫu nhiên** từ các playlist bạn bật. Thêm, sửa, xóa playlist, kiểm tra link và thử phát ngay trong ứng dụng.
- **Chạy cả khi máy khóa** bằng vân tay, mã PIN hoặc hình vẽ. Lúc đó Spotify không cho đổi playlist, nên ứng dụng nạp sẵn một playlist ngay khi bạn đặt báo thức (tắt được trong tab Báo thức).
- **Có chuông dự phòng**: nếu Spotify không lên tiếng sau 30 giây (chỉnh được từ 10 đến 120 giây), ứng dụng dùng chuông báo thức của máy hoặc một bài nhạc bạn chọn trong máy.
- **Tự kéo âm lượng** khi reo dù máy đang tắt tiếng, xong trả lại như cũ. Tắt được.
- **Tự bật Wi‑Fi** trước báo thức nếu máy không có mạng (tùy chọn, mặc định tắt). Máy Xiaomi chạy HyperOS bắt bấm xác nhận mỗi lần nên không tự bật được.
- **Năm cách chọn giờ**: bánh răng, cuộn phẳng, mặt đồng hồ, nút cộng trừ hoặc bàn phím số.
- **Giao diện**: 20 bộ màu, 16 kiểu đồng hồ, 17 hình động trên thẻ.
- **Màn hình báo thức tùy chỉnh được**: màu nền, hình nền động hoặc hình theo thời tiết, kiểu và cỡ đồng hồ. Lời chào ngẫu nhiên mỗi lần reo, chọn câu có sẵn hoặc tự viết. Có nút xem trước.
- **Thời tiết khi thức dậy** (tùy chọn): nhiệt độ, có cần mang ô không, hình nền đổi theo trời. Gõ nơi bạn ở hoặc dùng vị trí của máy.
- **Nhiều cách tắt báo thức**: chạm, vuốt, giữ 2 giây, chạm 10 lần hoặc giải toán.
- **Hiệu ứng khi bấm nút**: lún xuống, nảy, lắc, mờ đi, hoặc tắt hẳn.
- **Âm thanh khi chọn giờ và kéo thanh trượt**, thêm được âm thanh của riêng bạn.
- **Hỏi vài câu khi mở lần đầu**: ngôn ngữ, tự kéo âm lượng, tự bật Wi‑Fi, nạp sẵn playlist. Đổi lại lúc nào cũng được.
- **Tiếng Việt và tiếng Anh.** [Thêm ngôn ngữ khác](docs/TRANSLATING.md) chỉ cần một file.
- **Tự động cập nhật** từ trang Releases của kho này.
- **Báo lỗi**: xem các bước ứng dụng vừa chạy rồi tự gửi đi khi có gì trục trặc.

## Cài đặt

1. Cần Android 10 trở lên và đã cài Spotify.
2. Tải `SleepSpot-….apk` ở [bản phát hành mới nhất](../../releases/latest) rồi mở để cài.
3. Mở **Cài đặt › Quyền cần cấp** và cấp:
   - **Truy cập thông báo**: để điều khiển Spotify.
   - **Hiển thị trên ứng dụng khác**: để mở Spotify khi màn hình đang tắt.
   - Trên MIUI và HyperOS: cho phép hiện trên màn hình khóa, mở cửa sổ khi chạy nền, tự khởi chạy, và bỏ hạn chế pin.
4. Vào tab **Báo thức**, chạm **Thử báo thức sau 15 giây** trước khi dùng thật.

## Cập nhật hoạt động thế nào

Ứng dụng hỏi GitHub mỗi khi bạn mở nó và vài lần mỗi ngày ở chế độ nền. Bản mới được tải về và kiểm tra mã SHA-256, tên gói, số phiên bản, khóa ký. Android luôn bắt người dùng xác nhận, nên bạn cần chạm **Cài**. Tắt được trong **Cài đặt › Cập nhật**.

## Dành cho người phát triển

[Yêu cầu](docs/REQUIREMENTS.md) · [Kiến trúc](docs/ARCHITECTURE.md) · [Thiết kế](docs/DESIGN.md) · [Kiểm thử](docs/TESTING.md) · [Quy trình phát hành](docs/RELEASING.md) · [Quyết định](docs/adr/) · [Bài học](docs/LESSONS.md) · [Nhật ký thay đổi](CHANGELOG.md)

## Quyền riêng tư

Ứng dụng không có tài khoản, quảng cáo hay theo dõi. Nó chỉ gọi mạng tới Spotify (kiểm tra link playlist), GitHub (tìm bản mới) và, chỉ khi bạn chọn nơi xem thời tiết, [Open-Meteo](https://open-meteo.com/). Open-Meteo nhận tên nơi bạn gõ và vị trí làm tròn khoảng 1 km, không gì khác. Dữ liệu thời tiết của Open-Meteo.com, giấy phép [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

Nhật ký để báo lỗi chỉ nằm trên máy và không bao giờ tự gửi. Nó có tên máy, các cài đặt, link playlist và tên bài đã phát, không có lời chào bạn viết hay nơi bạn ở.

---

## English

A sleep-cycle alarm for Android that wakes you with a random song from Spotify.

<p>
<img src="docs/en_sleep.png" width="24%" alt="Sleep tab, light theme">
<img src="docs/en_patterns.png" width="24%" alt="Moving pictures for the cards">
<img src="docs/en_ringback.png" width="24%" alt="Greetings on the alarm screen">
<img src="docs/en_ring.png" width="24%" alt="Alarm screen">
</p>

### Features

- **Wake-up times in 90-minute cycles**, including the time you need to fall asleep. 15 and 30-minute naps, or any time you like.
- **A random song** from the playlists you turn on. Add, edit, delete, check and test playlists in the app.
- **Works on a locked phone** (fingerprint, PIN or pattern). Spotify cannot switch playlists then, so the app loads one when you set the alarm (can be turned off in the Alarm tab).
- **Fallback tone**: if Spotify stays silent for 30 seconds (adjustable from 10 to 120), the phone's own alarm or a song you picked from the phone plays.
- **Sets the volume by itself** while ringing, even on a muted phone, then puts it back. Can be turned off.
- **Turns on Wi‑Fi** before the alarm if there is no internet (optional, off by default). Not possible on Xiaomi phones with HyperOS, which ask for a tap every time.
- **Five ways to pick a time**: gears, flat list, clock dial, plus and minus, or a number pad.
- **Looks**: 20 themes, 16 clock faces, 17 moving pictures for the cards.
- **Customisable alarm screen**: background, moving picture or one that follows the weather, clock style and size, with a preview. The greeting can be random, ready-made or your own.
- **Weather when you wake up** (optional): how warm it is, whether to take an umbrella, and a background that matches the sky. Type your place or use the phone's location.
- **Several ways to stop the alarm**: tap, slide, hold for 2 seconds, tap 10 times or solve sums.
- **Button effects**: sink, bounce, shake, fade, or none.
- **Click sounds** for the time wheels and sliders, including your own files.
- **A few questions on first launch**: language, automatic volume, Wi‑Fi and loading the playlist early. You can change them any time.
- **Vietnamese and English.** [Adding another language](docs/TRANSLATING.md) takes one file.
- **Automatic updates** from this repository's Releases.
- **Problem reports**: look at what the app just did, then send it yourself.

### Install

1. You need Android 10 or later, with Spotify installed.
2. Download `SleepSpot-….apk` from the [latest release](../../releases/latest) and open it.
3. In **Settings › Permissions**, allow **Notification access** (controls Spotify) and **Display over other apps** (opens Spotify while the screen is off). On MIUI and HyperOS, also allow showing on the lock screen, pop-ups from the background and autostart, and remove battery limits.
4. In the **Alarm** tab, tap **Test the alarm in 15 seconds** before you rely on it.

### Updates and privacy

The app asks GitHub whenever you open it and a few times a day in the background. It checks a new version's SHA-256, package name, version and signing key before offering it. Android always asks you to confirm the install. There are no accounts, ads or tracking; the only network calls go to Spotify (playlist links), GitHub (updates) and, only if you choose a place for the weather, [Open-Meteo](https://open-meteo.com/). Open-Meteo gets the place name you type and a position rounded to about 1 km, nothing else. Weather data by Open-Meteo.com, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

The notes for a problem report stay on the phone and are never sent by themselves. They hold the phone model, settings, playlist links and songs played, but not the greeting you wrote or where you live.

### Build

No Gradle: Kotlin, Jetpack Compose and the Android command-line tools. You need JDK 17 or later, Python 3, the Android 37.2 platform and build-tools 37. The first two lines download the Kotlin compiler (91 MB, from JetBrains) and the libraries (23 MB, from Google and Maven Central) into `sdk/`, and check them against the SHA-256 kept here.

```bash
tools/get_kotlin.sh
python3 tools/libs.py
./build.sh "$ANDROID_HOME/platforms/android-37.2" "$ANDROID_HOME/build-tools/37.0.0"
```

The build also checks the documents, the rules between the code's layers and the language files, and runs the unit tests; `./check.sh <platform dir>` does only that.

The first build creates a local `debug.keystore`, which is ignored by Git. A build signed with your own key cannot install over an official release. What the app starts with, such as its playlists, themes and usual settings, stands in `assets/defaults/` and can be changed without touching code. `tools/make_sounds.py` made the click sounds.

### How the project is organised

These documents are in Vietnamese: [requirements](docs/REQUIREMENTS.md), [architecture](docs/ARCHITECTURE.md), [design](docs/DESIGN.md), [testing](docs/TESTING.md), [development and releases](docs/RELEASING.md), [decisions](docs/adr/), [lessons](docs/LESSONS.md), [changelog](CHANGELOG.md).

---

Built with [Kotlin](https://kotlinlang.org/) and [Jetpack Compose](https://developer.android.com/compose), both under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

SleepSpot is an independent project, not affiliated with or endorsed by Spotify.
