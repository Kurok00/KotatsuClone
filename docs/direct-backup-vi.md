# Chuyển bản sao lưu trực tiếp giữa hai điện thoại

Tài liệu mô tả tính năng **Direct backup sync** có trong bản thử nghiệm này.
Khác với [chuyển lịch sử bằng QR](qr-history-transfer-vi.md), tính năng này gửi
**toàn bộ bản sao lưu** qua mạng Wi-Fi cục bộ; mã QR chỉ dùng để ghép hai thiết bị.

## 1. Trải nghiệm người dùng

1. `Settings → Backup & restore → Transfer via QR code → Direct backup sync`.
2. Chọn:
   - **Send backup to another device**
   - **Receive backup from another device**
3. Thiết bị gửi tạo bản sao lưu tạm, mở một cổng HTTP ngẫu nhiên và hiển thị mã QR.
4. Thiết bị nhận quét mã, xác nhận việc khôi phục, tải bản sao lưu rồi hợp nhất dữ liệu.
5. Hai thiết bị phải ở cùng một mạng Wi-Fi (hoặc cùng mạng LAN).

Bản sao lưu gồm tất cả các phần mà Kotatsu hỗ trợ: lịch sử, yêu thích, thể loại,
bookmark, cài đặt, nguồn, scrobbling, thống kê và bộ lọc đã lưu.

## 2. Định dạng mã QR

```
KTSNET1:<sessionId>:<port>:<token>:<host>
```

| Trường | Ý nghĩa |
| --- | --- |
| `KTSNET1` | Magic + phiên bản giao thức |
| `sessionId` | 8 ký tự hex, dùng để kiểm tra yêu cầu |
| `port` | Cổng TCP của máy gửi |
| `token` | Token dùng một lần, không chứa ký tự đặc biệt |
| `host` | Địa chỉ IPv4 của máy gửi trong mạng LAN |

Mã QR chứa token nên chỉ nên hiển thị cho thiết bị cần nhận. Máy nhận gọi:

```
GET http://<host>:<port>/backup
X-Kotatsu-Session: <sessionId>
X-Kotatsu-Token: <token>
```

Máy gửi trả về `application/zip` với `Content-Length`. Yêu cầu sai phiên hoặc sai
token nhận `403` và máy gửi tiếp tục chờ; sau một lần tải thành công, cổng được đóng.

## 3. Khôi phục

Máy nhận dùng `BackupRepository.restoreBackup()` với toàn bộ `BackupSection`,
tức là cùng ngữ nghĩa với việc chọn tất cả mục trong màn hình Restore hiện có:
dữ liệu được upsert, không xoá dữ liệu cục bộ không có trong bản sao lưu.
Cài đặt của máy gửi sẽ ghi đè cài đặt tương ứng trên máy nhận.

Trước khi tải, máy nhận hiển thị hộp thoại xác nhận vì cài đặt của máy gửi có
thể ghi đè cài đặt cục bộ. Sau khi khôi phục xong, màn hình nhận tự đóng và hiển
thị toast thành công. Màn hình gửi cũng tự đóng sau khi truyền xong.

## 4. Kiến trúc mã nguồn

```
app/src/main/kotlin/org/koitharu/kotatsu/backups/qr/
├── domain/
│   ├── DirectBackupCodec.kt      # mã hoá / phân tích KTSNET1
│   ├── DirectBackupServer.kt     # tạo bản sao lưu tạm, phục vụ HTTP một lần
│   └── DirectBackupClient.kt     # tải bản sao lưu qua HTTP
└── ui/
    ├── DirectBackupSendActivity.kt
    ├── DirectBackupSendViewModel.kt
    ├── DirectBackupReceiveActivity.kt
    └── DirectBackupReceiveViewModel.kt
```

Các thay đổi phụ trợ:

- `BackupsSettingsFragment` — mục chọn Direct backup sync.
- `AppRouter.openDirectBackupSend()` / `openDirectBackupReceive()`.
- `AndroidManifest.xml` — hai activity; quyền `CAMERA` dùng chung với QR transfer.
- `values/strings.xml`, `values-vi/strings.xml` — chuỗi giao diện.

## 5. Kiểm thử

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*DirectBackup*" --console=plain
.\gradlew.bat :app:assembleDebug --console=plain
```

`DirectBackupCodecTest` kiểm tra định dạng QR. `DirectBackupServerTest` chạy một
máy chủ thật trên loopback, tải file qua `DirectBackupClient` và so sánh nội dung.

## 6. Hạn chế đã biết

- Không mã hoá: dữ liệu đi qua HTTP trong mạng LAN. Chỉ dùng trên mạng tin cậy.
- Máy gửi chỉ phục vụ một lần tải thành công; nếu kết nối bị ngắt giữa chừng,
  phải bắt đầu lại.
- Không xác thực người gửi ngoài token ngẫu nhiên nằm trong QR; chỉ quét mã từ
  thiết bị mà bạn tin tưởng.
- Địa chỉ LAN được chọn tự động (ưu tiên `wlan`, sau đó `eth`). Nếu thiết bị có
  nhiều giao diện mạng, địa chỉ trong QR có thể không tới được từ máy kia.
- Cần quyền camera trên máy nhận.
