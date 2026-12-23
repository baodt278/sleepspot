# SleepSpot

Hướng dẫn cho AI làm việc trong kho này. Chỉ ghi điều máy không tự kiểm được, giữ dưới 60 dòng.

## Lệnh

- Lần đầu: `tools/get_kotlin.sh` (91 MB) và `python3 tools/libs.py` (23 MB); hỏi trước khi tải
- Kiểm tra tài liệu, quy tắc, ngôn ngữ và chạy test: `./check.sh <thư mục platform android-37.2>`
- Build APK: `./build.sh <thư mục platform android-37.2> <thư mục build-tools 37>`
- Nâng thư viện: sửa `ROOTS` trong `tools/libs.py`, chạy `python3 tools/libs.py resolve`
- Điều khiển ứng dụng khi thử: `TestReceiver`, xem [docs/TESTING.md](docs/TESTING.md)

## Đọc trước khi làm

- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md): ứng dụng phải làm được gì
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): các lớp và quy tắc giữa chúng
- [docs/DESIGN.md](docs/DESIGN.md): giao diện ghép từ những mảnh nào
- [docs/LESSONS.md](docs/LESSONS.md): lỗi đã gặp, đừng lặp lại

## Cách làm

1. Yêu cầu mới: thêm dòng `R…` trước, rồi mới viết mã. Chỗ nào có nhiều cách hiểu thì hỏi.
2. Mỗi thay đổi một nhánh tách từ `main`. Phép tính đặt ở `core` và có test.
3. Sửa lỗi: làm lỗi hiện lại được trước, sửa sau. Ghi vào LESSONS nếu mất công tìm.
4. Kiểm tra báo lỗi thì sửa mã, không tắt kiểm tra.
5. Cập nhật `CHANGELOG.md` và `docs/TESTING.md` cùng lúc với mã.
6. Luôn thử cả cài mới và cài đè lên bản đã phát hành: người dùng đang có dữ liệu cũ.
7. Báo xong thì nói kết quả thật, kể cả phần chưa thử được trên Spotify thật hay máy thật.

## Không được

- Đổi tên lớp ở gói gốc, khóa trong `Prefs`, số hoặc tên đã lưu của một lựa chọn.
- Nâng `targetSdkVersion` khỏi 28 (mất khả năng tự bật Wi‑Fi).
- Đưa `debug.keystore`, APK hay thông tin riêng của người dùng vào kho mã.
- Tìm cách vượt lớp bảo vệ của MIUI, HyperOS hay màn hình khóa.

## Phải hỏi trước

Phát hành, đẩy lên GitHub, tải thêm thư viện hay công cụ, thêm quyền, thêm nơi ứng dụng gửi dữ liệu tới, bỏ một yêu cầu.

## Nói chuyện với người dùng

Tiếng Việt, ngắn, từ thường ngày, kết quả trước.
