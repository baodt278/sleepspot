# Quy trình phát triển và phát hành

1. **Yêu cầu.** Ghi vào [REQUIREMENTS.md](REQUIREMENTS.md) với mã mới, hoặc sửa mã đã có.
2. **Thiết kế.** Chọn lớp theo [ARCHITECTURE.md](ARCHITECTURE.md). Đổi quy tắc giữa các lớp thì sửa tài liệu và `tools/check_layers.py` cùng lúc.
3. **Code.** Mỗi thay đổi một nhánh riêng tách từ `main`. Phép tính đặt ở `core` kèm test.
   Lựa chọn khó đổi lại về sau thì ghi vào [adr/](adr/). Giá trị mặc định đặt ở `assets/defaults`.
4. **Kiểm thử.** `./build.sh …` phải qua hết. Thêm bước vào [TESTING.md](TESTING.md) nếu yêu cầu cần thử trên máy, rồi chạy các bước liên quan.
5. **Rút kinh nghiệm.** Lỗi nào mất công tìm thì thêm một dòng vào [LESSONS.md](LESSONS.md).
6. **Phát hành.**
   1. Tăng `versionCode` và `versionName` trong `AndroidManifest.xml`, ghi vào [CHANGELOG.md](../CHANGELOG.md).
   2. Đi hết bảng "Trên máy thật" trong TESTING.md.
   3. Build bằng khóa chính thức. Kiểm tra `git ls-files` không có khóa hay APK.
   4. Gộp vào `main` (`--ff-only`), đẩy lên, chờ GitHub báo xanh.
   5. Tạo release `vX.Y`, đính kèm APK. Ghi chú gồm tiếng Việt, một dòng `---`, rồi tiếng Anh; ứng dụng đọc đúng định dạng này.
   6. Tải APK từ release về, so SHA‑256 với bản đã thử.

Mất khóa ký thì người dùng không cập nhật được nữa, nên phải sao lưu `debug.keystore` ở nơi riêng tư.
