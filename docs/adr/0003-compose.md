# 0003. Giao diện bằng Jetpack Compose, vẫn không dùng Gradle

- **Ngày:** 2026-12-23
- **Trạng thái:** đang dùng

## Hoàn cảnh

Giao diện cũ tự dựng từng View và vẽ lại cả trang sau mỗi thay đổi. Google khuyên dùng Compose cho ứng dụng Android mới, và chủ dự án muốn chuyển sang.

## Chọn gì, vì sao

Compose 1.13.1: phần `foundation`, `ui` và `activity-compose`. Hình tự vẽ (đồng hồ, hình động, bánh răng) vẫn vẽ bằng `android.graphics`, nằm trong lớp `Drawing` và đặt vào Compose qua `Moving`, nên giữ đúng nét cũ.

- **Material 3:** không dùng. Ứng dụng có ngôn ngữ thiết kế riêng, thêm nó chỉ nặng hơn.
- **Gradle:** không dùng. `tools/libs.py` tự tìm mọi thư viện cần có, ghi phiên bản và mã SHA‑256 vào `tools/libs.lock`; `build.sh` gọi thẳng trình biên dịch, `aapt2` và R8. Build đọc được từ đầu đến cuối trong một file ngắn.
- **Compose cũ hơn, để khỏi nâng bộ Android:** bản 1.13 cần Android platform 37.1 trở lên khi build. Điều này không đổi máy nào cài được: `minSdkVersion` vẫn là 29, `targetSdkVersion` vẫn là 28.

## Đổi lại phải chịu gì

- APK từ 0,35 MB lên 1,6 MB. Build cần tải thêm khoảng 160 MB và mất khoảng một phút.
- Mã của Compose chưa được Android biên dịch sẵn trong ngày đầu cài, nên thẻ dựng lâu hơn; trang phải dựng trước một màn hình để cuộn không khựng.
- Không có Gradle thì phần khai báo trong `AndroidManifest.xml` của thư viện không tự gộp vào. Hiện không thư viện nào cần điều đó; nâng phiên bản thì phải xem lại.
- `graphics-path` có mã riêng cho từng loại chip, dùng trên Android 13 trở xuống. `tools/libs.py` lấy nó ra và `build.sh` đóng vào APK, khoảng 10 KB mỗi loại.
