# Thêm một ngôn ngữ

*[English below](#adding-a-language)*

Mỗi ngôn ngữ là một file trong `assets/lang/`. Không phải sửa mã.

1. Chép `en.properties` thành file mang mã ngôn ngữ, ví dụ `fr.properties`, `ja.properties`, `pt-BR.properties`.
2. Dòng `language=` ghi tên ngôn ngữ bằng chính tiếng đó, ví dụ `language=Français`. Đây là tên hiện ở chỗ chọn ngôn ngữ. Dòng `hello=` là câu "Chào buổi sáng" hiện trên ô của ngôn ngữ đó.
3. Dịch phần sau dấu `=`. Giữ nguyên phần trước.
4. Chạy `python3 tools/check_lang.py`.

Quy ước trong file:

- `{0}`, `{1}` là chỗ ứng dụng điền số hoặc tên. Đặt ở đâu trong câu cũng được, nhưng phải có đủ.
- `\n` là xuống dòng.
- Khóa kết thúc bằng `.one` dùng khi số đầu tiên là 1. Ngôn ngữ không cần thì bỏ đi.
- Câu chưa dịch cứ xóa dòng đó, ứng dụng hiện tiếng Anh thay vào.

Tiếng Việt và tiếng Anh luôn phải đủ mọi câu. Khi thêm một câu mới trong mã, thêm khóa vào cả hai file này; thiếu thì build dừng lại và nói thiếu câu nào.

Chưa hỗ trợ ngôn ngữ viết từ phải sang trái, và ngôn ngữ có nhiều hơn hai dạng số ít, số nhiều.

---

## Adding a language

Each language is one file in `assets/lang/`. No code has to change.

1. Copy `en.properties` to a file named after the language code, such as `fr.properties` or `pt-BR.properties`.
2. Set `language=` to the language's own name, such as `language=Français`. It is shown where the language is chosen, and `hello=` is the "Good morning" on its tile.
3. Translate what follows each `=`, and leave what comes before it.
4. Run `python3 tools/check_lang.py`.

`{0}` and `{1}` are filled in by the app; put them anywhere in the sentence, but keep them all. `\n` is a line break. A key ending in `.one` is used when the first number is 1; leave it out if your language does not need it. Delete the lines you have not translated yet and the app shows them in English.

Right-to-left languages, and languages with more than two plural forms, are not supported yet.
