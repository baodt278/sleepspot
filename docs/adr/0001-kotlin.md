# 0001. Viết ứng dụng bằng Kotlin

- **Ngày:** 2026-12-23
- **Trạng thái:** đang dùng

## Hoàn cảnh

Đến bản 2.9.3 ứng dụng viết bằng Java, vì lúc đầu chỉ cần JDK có sẵn là build được. Google đã chọn Kotlin làm ngôn ngữ chính cho Android, và Jetpack Compose chỉ dùng được từ Kotlin. Chủ dự án muốn chuyển sang.

## Chọn gì, vì sao

Chuyển hết một lần, từ lớp dưới lên lớp trên, không giữ lẫn hai ngôn ngữ. Trình biên dịch Kotlin 2.5.0 dùng thẳng từ dòng lệnh, `tools/get_kotlin.sh` tải đúng một bản và so mã SHA‑256.

- **Giữ Java:** vẫn chạy tốt, nhưng không dùng được Compose.
- **Rust:** hợp với phần tính nặng, mà ứng dụng này gần như không có. Màn hình, báo thức, quyền đều phải gọi qua Android.
- **Chuyển dần, hai ngôn ngữ lẫn nhau:** build phức tạp hơn và phải thêm mã nối, trong khi mã chỉ khoảng 7.000 dòng.
- **Thêm Gradle:** chưa cần, xem thêm [0003](0003-compose.md).

## Đổi lại phải chịu gì

- Build cần thêm một trình biên dịch 91 MB và lâu hơn, khoảng 35 giây.
- Thư viện của Kotlin nặng 1,9 MB, nên phải có R8 bỏ phần không dùng. Lúc chuyển xong Kotlin, APK là 377 KB; bản Java là 348 KB.
- Lớp ở thư mục gốc vẫn giữ nguyên tên, để quyền và báo thức đang chờ không mất.
