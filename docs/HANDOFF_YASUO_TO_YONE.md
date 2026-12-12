# Bàn giao ca — Yasuo → Yone

Ngày: 2026-12-12
Repo máy này: `D:\Code\Projects\Kotatsu\repo`
Gốc: upstream `devel` @ `34f6e52`
Đích push: https://github.com/Kurok00/KotatsuClone
Nhánh ca này: `feat/direct-backup-sync` (từ `34f6e52`, **chưa** chứa commit
`0f27af7 UI remake` đang nằm trên `fork/devel` — yone cần merge/rebase hai bên)

## 1. Tóm tắt ca làm

Hoàn thiện **Direct backup sync**: chuyển toàn bộ bản sao lưu giữa hai điện thoại
qua Wi-Fi LAN, QR chỉ dùng để ghép nối (một QR duy nhất chứa
`KTSNET1:<sessionId>:<port>:<token>:<host>`), dữ liệu ZIP đi qua HTTP cục bộ.

Theo quyết định của người dùng, **QR history transfer đã bị xoá hẳn** (lịch sử
98 truyện không vừa một QR, và người dùng ưu tiên chuyển không dây): xoá
`QrSendActivity`/`QrReceiveActivity`, codec, ViewModel, manifest entry, layout,
string `qr_*` của history, test và `docs/qr-history-transfer-vi.md`. Các string
`qr_camera_*`/`qr_retry` được giữ lại vì màn hình Direct backup receive còn dùng.

Trạng thái: **build xanh + unit test xanh**, APK đã cài lên SM-S938B qua adb
Wi-Fi và người dùng xác nhận app chạy được. **Chưa** có bằng chứng test thật
2 máy (quét QR → tải ZIP → khôi phục/gộp) trong ca này.

## 2. Việc đã hoàn thành

### Sửa lỗi nghiêm trọng — `DirectBackupServer`
- Code cũ ghi response header qua `OutputStreamWriter(...).use{}`, đóng luôn
  socket stream nên body ZIP không bao giờ được gửi → mọi lần nhận đều thất bại.
- Nay ghi header dạng byte rồi stream file; request sai session/token nhận
  `403` và server tiếp tục chờ; tải thành công mới đóng cổng.
- Host injectable cho test; `localAddress()` ưu tiên interface `wlan`/`eth`.

### Test thật server/client
- `DirectBackupServerTest`: server loopback thật, request sai token → `403`,
  sau đó tải đủ 64 KiB và so sánh nội dung.

### Màn hình gửi (`DirectBackupSendActivity/ViewModel`)
- Trạng thái `isSent`, toast thành công + tự đóng, giữ sáng màn hình, insets,
  layout QR 280dp.

### Màn hình nhận (`DirectBackupReceiveActivity/ViewModel`)
- Hộp thoại xác nhận trước khi khôi phục (cài đặt máy gửi có thể ghi đè).
- Quyền camera: cho phép / mở Cài đặt / tự bật lại khi quay về; chống quét trùng.
- Trạng thái lỗi + nút Quét lại; xoá wrapper codec và `reset()` thừa.

### Lối vào & hộp thoại chọn (`BackupsSettingsFragment`, `pref_backups.xml`)
- Chỉ còn mục **Đồng bộ sao lưu trực tiếp** → chọn Gửi/Nhận.
- Sửa lỗi hộp thoại không hiện danh sách mục: `setMessage(...)` + `setItems(...)`
  trên `MaterialAlertDialogBuilder` làm items bị mất — đã bỏ `setMessage` khỏi
  hai hộp chọn. **Đừng thêm lại `setMessage` cùng `setItems`** nếu chưa kiểm chứng.

### Khác
- Đổi tên hiển thị app thành **Kotatzu** (`values/strings.xml` +
  `src/debug/res/values/strings.xml`); package giữ nguyên
  (`org.koitharu.kotatsu.debug` với bản debug).
- Dependencies CameraX 1.4.2 + ZXing 3.5.3 (`gradle/libs.versions.toml`,
  `app/build.gradle`); quyền `CAMERA` + camera feature optional trong manifest.
- Docs: `docs/direct-backup-vi.md`, `docs/ui-ux-review-vi.md` (roadmap cũ vẫn còn).

## 3. Bằng chứng verify

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
# BUILD SUCCESSFUL — 16 tests, 0 fail, 1 skip
# (DirectBackupCodec 2, DirectBackupServer 1, VersionId 5, ChapterPages 5, MultiMutex 3/1 skip)
```

Cài đặt lên máy:

```powershell
adb pair 192.168.0.251:37655 100050   # Successfully paired
adb install -r app/build/outputs/apk/debug/app-debug.apk   # Success
```

Lưu ý adb Wi-Fi: cổng **pairing** (hết hạn ngay khi thoát màn hình) khác cổng
**connect** (mDNS `_adb-tls-connect`, máy này là 36535 — số này từng gây nhầm
với cổng Direct backup). Kiểm tra bằng `adb mdns services` / `adb devices -l`.
Người dùng xác nhận app chạy được sau khi cài.

## 4. Việc còn lại (cho Yone)

1. **Test thật 2 máy cùng Wi-Fi**: gửi → quét 1 QR → xác nhận → tải ZIP → kiểm
   tra gộp dữ liệu (nêu rõ: setting máy gửi ghi đè máy nhận, restore dùng
   `EnumSet.allOf(BackupSection)`).
2. Merge `feat/direct-backup-sync` với `fork/devel` (commit UI remake `0f27af7`),
   xử lý xung đột nếu có (phạm vi file của hai bên ít giao nhau).
3. Dọn tồn dư: `MangaDao.findBySourceAndUrl()` hiện **không còn caller** (tàn
   dư QR history) — xoá hoặc giữ thì ghi rõ; comment `// QR history transfer`
   trong `app/build.gradle` giờ thực chất phục vụ Direct backup.
4. Kiểm tra thay đổi nhỏ ở `KotatsuApp.kt` (debug): đổi thứ tự
   `enableStrictMode()` sau `configureLeakCanary()` — không rõ chủ ý, giữ/xoá.
5. Roadmap tiếp theo trong `docs/ui-ux-review-vi.md` (P0: phản hồi trong app
   khi backup/restore, xác nhận/merge khi restore).

## 5. Cảnh báo / rủi ro

- Direct backup truyền ZIP qua **HTTP không mã hoá** trong LAN; bảo vệ duy nhất
  là token ngẫu nhiên nằm trong QR. Chỉ dùng trên mạng tin cậy.
- Quét QR là hành động nhạy cảm: token trong QR cho phép tải toàn bộ backup.
  Đã có hộp thoại xác nhận trước khôi phục, nhưng chưa có xác thực người gửi
  ngoài token.
- Nếu thiết bị có nhiều giao diện mạng (VPN/mobile), địa chỉ LAN trong QR có
  thể không tới được từ máy kia.
- Repo này chỉ có 1 commit gốc upstream; toàn bộ tính năng nằm ở working tree
  trước ca này — đợt commit đầu tiên sẽ khá lớn, đừng tách vụn làm mất dấu vết
  vì sao xoá QR history.

## 6. Trạng thái git lúc bàn giao

- Nhánh: `feat/direct-backup-sync`, dựa trên `34f6e52`.
- Remote `origin` = upstream `KotatsuApp/Kotatsu`; remote `fork` =
  `Kurok00/KotatsuClone`. Không push trực tiếp lên upstream.
- `fork/devel` HEAD `0f27af7` (UI remake + `HANDOFF_YASUO.md`) chưa nằm trong
  nhánh ca này.
