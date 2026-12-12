# Đánh giá & đề xuất cải thiện UI/UX — Kotatsu (9.4.1)

Tài liệu này tổng hợp kết quả đọc mã nguồn Kotatsu và các đề xuất cải thiện UI/UX.
Mỗi đề xuất đều gắn với file/thành phần cụ thể trong repo để có thể triển khai ngay.

## 1. Kiến trúc hiện tại (tóm tắt)

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Kotlin 2.2, Java 11 target |
| UI | View system + ViewBinding, Material 3 (1.14 alpha), `adapterdelegates4` |
| Kiến trúc | MVVM, Hilt DI, Coroutines/Flow |
| Dữ liệu | Room (`MangaDatabase`), SharedPreferences mở rộng (`AppSettings`) |
| Điều hướng | Activity + Fragment, `AppRouter` tập trung |
| Nguồn truyện | thư viện `kotatsu-parsers` (JitPack) |
| Khác | Coil 3 (ảnh), CameraX *(chưa có)*, WorkManager, ACRA |

Điểm mạnh đáng giữ: Material 3 + dynamic color, AMOLED, nav rail cho tablet/foldable,
bottom navigation tuỳ biến được (`NavItem`), quick filters, tap-grid trong reader,
backup định kỳ + Telegram, đồng bộ qua hệ thống Account.

## 2. Vấn đề UX quan sát được

### 2.1. Onboarding & khôi phục dữ liệu
- `WelcomeSheet` chỉ hiện đúng một lần khi `MainActivity` phát `onFirstStart`
  (`MainActivity.kt:153`), không thể mở lại từ Cài đặt.
- Chip "Restore backup" trong welcome mở file picker trước, chưa có lựa chọn
  "chuyển từ điện thoại cũ" (QR / sync), nên người dùng mới thường bỏ qua.
- Không có bước giải thích "bật nguồn truyện" — người mới vào Explore thấy trống.

### 2.2. Sao lưu / khôi phục (`settings/userdata/BackupsSettingsFragment`)
- Màn hình chỉ có 3 dòng preference (`pref_backups.xml`), không hiển thị:
  lần sao lưu gần nhất, dung lượng, phạm vi dữ liệu, số mục.
- `RestoreDialogFragment` chọn **tất cả** section mặc định và bấm Restore là chạy
  ngay, không có bước xác nhận, không có chế độ "gộp thay vì ghi đè".
- Kết quả khôi phục chỉ báo qua notification; nếu người dùng từ chối
  `POST_NOTIFICATIONS` thì `BaseBackupRestoreService.showResultNotification()`
  return sớm ⇒ **không có phản hồi nào trong app**.
- Không có "Undo" cho các thao tác xoá lịch sử.

### 2.3. Lịch sử đọc
- Danh sách phẳng, không nhóm theo thời gian (Hôm nay / Hôm qua / Tuần này).
- Không có hành động chia sẻ/đồng bộ lịch sử ở menu overflow (`opt_history.xml`).
- Xoá lịch sử là hành động phá huỷ, dialog 4 lựa chọn nhưng không có hoàn tác.

### 2.4. Cài đặt
- 9 mục cấp 1, phân cấp sâu, **không có tìm kiếm cài đặt**.
- Trạng thái hiện tại của nhiều tuỳ chọn chỉ đọc được khi mở từng màn hình.

### 2.5. Reader
- Đã rất đầy đủ (tap grid, zoom, timer, color filter, volume keys, info bar).
- Thiếu: thanh tua trang có thumbnail preview, chỉ báo "còn x trang" khi chạm,
  và gợi ý cử chỉ ở lần đọc đầu.

## 3. Đề xuất ưu tiên

Ký hiệu: **Impact** / **Effort** (S/M/L).

### P0 — Nên làm ngay

1. **Trung tâm "Dữ liệu & chuyển máy"** (Impact cao / Effort M)
   - Gộp `Create backup`, `Restore`, `QR transfer`, `Periodic backup` vào một
     màn hình dạng dashboard.
   - Thẻ trên cùng: "Lần sao lưu gần nhất: …", "Kích thước: …", nút "Sao lưu ngay".
   - Hai thẻ lớn: **Gửi sang máy khác** / **Nhận từ máy khác** (QR).
   - File: `res/xml/pref_backups.xml`, `BackupsSettingsFragment.kt`.

2. **Chuyển lịch sử đọc giữa 2 điện thoại bằng QR** (Impact cao / Effort L)
   - Đã triển khai trong repo này: xem `docs/qr-history-transfer-vi.md`.
   - Entry point: Cài đặt → Dữ liệu & chuyển máy, và menu Lịch sử.

3. **Phản hồi trong app cho backup/restore** (Impact cao / Effort S)
   - Không phụ thuộc notification: hiện Snackbar/Dialog tổng kết
     (thành công / một phần / thất bại) ngay trong màn hình gốc.
   - Sửa `BaseBackupRestoreService.showResultNotification()` để luôn phát
     event nội bộ, notification chỉ là kênh phụ.

4. **Xác nhận + chế độ khôi phục** (Impact cao / Effort S)
   - Trong `RestoreDialogFragment`: thêm lựa chọn
     "Gộp (giữ dữ liệu mới hơn)" / "Ghi đè".
   - Hiển thị số mục ước tính cho từng section trước khi Restore.

### P1 — Cải thiện trải nghiệm

5. **Nhóm lịch sử theo thời gian** (Impact M / Effort M)
   - Thêm header "Hôm nay", "Hôm qua", "7 ngày qua", "Cũ hơn" trong
     `HistoryListAdapter` (dùng `ListItemType.HEADER` sẵn có).

6. **Tìm kiếm trong Cài đặt** (Impact M / Effort M)
   - `SearchView` lọc theo title/summary của `Preference`; mở đúng màn hình con.

7. **Hoàn tác khi xoá lịch sử** (Impact M / Effort S)
   - Dùng `ReversibleActionObserver` đã có trong dự án; thay dialog "clear"
     bằng Snackbar "Đã xoá N mục — Hoàn tác".

8. **Mở lại Welcome/Onboarding từ Cài đặt** (Impact M / Effort S)
   - Thêm preference "Xem lại hướng dẫn"; đồng thời thêm nút "Bỏ qua".

9. **Empty state có hành động** (Impact M / Effort S)
   - Lịch sử trống → nút "Khám phá truyện"; Nguồn trống → nút "Bật nguồn".

### P2 — Đánh bóng

10. Thanh tua trang có thumbnail trong reader.
11. Hiển thị tiến độ đồng bộ/xung đột khi bật sync tài khoản.
12. Kiểm tra contrast ở theme AMOLED cho `textColorSecondary` trên nền đen.
13. Nội dung mô tả (contentDescription) cho các nút icon quan trọng.

## 4. Nguyên tắc thiết kế đề xuất

- **Một hành động chính / màn hình**: mỗi màn hình chỉ có một CTA nổi bật.
- **Không chặn người dùng**: tác vụ dài chạy nền + tiến trình trong app,
  không chỉ notification.
- **Luôn có đường lùi**: thao tác phá huỷ phải có xác nhận hoặc Undo.
- **Giải thích dữ liệu**: trước khi ghi đè, nói rõ cái gì sẽ bị thay đổi.
- **Tôn trọng Material 3**: dùng token màu/typography sẵn có
  (`?attr/textAppearance*`, `?colorSurfaceContainer`), không hard-code màu.

## 5. Lộ trình gợi ý

| Giai đoạn | Nội dung |
|---|---|
| 1 | QR transfer + màn hình Dữ liệu & chuyển máy + phản hồi trong app |
| 2 | Nhóm lịch sử, Undo, empty state có hành động |
| 3 | Tìm kiếm cài đặt, xem lại onboarding, reader polish |
