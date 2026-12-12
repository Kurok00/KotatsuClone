# Bàn giao ca — Yone → Yasuo

Ngày: 2026-12-12
Repo: `C:\git\kotatsu`
Nhánh: `devel`
Đích push: https://github.com/Kurok00/KotatsuClone

## 1. Tóm tắt ca làm

Đã thực hiện Pha 1 → Pha 3 (một phần) của kế hoạch **Manga Reader UI Remake** (Violet Glow),
không thay đổi business logic (reader, data, API, download, favorite, navigation, progress).

Trạng thái: **build xanh + unit test xanh**, chưa kiểm tra UI trên thiết bị.

## 2. Việc đã hoàn thành

### Pha 1 — Audit
- `docs/UI_REMAKE_AUDIT.md`: stack, map màn History/Detail, dữ liệu cần giữ, rủi ro, kế hoạch 7 pha.
- Ghi chú: đã nạp skill REA nhưng không chạy quy trình REA readiness vì đây là phân tích source repo thông thường (skill REA tự nói bỏ qua trường hợp này).

### Pha 2 — Design system (token + style)
- `values-night/colors_kotatsu.xml` + `values/colors_kotatsu.xml`: map palette Violet Glow lên token Material3 sẵn có (không tạo theme song song).
  - Dark: bg `#090B14`, surface `#171A29`, elevated `#20243A`, primary/glow `#A78BFA`, accent `#60A5FA`, text `#F5F5FA` / `#A3A6BC`.
  - Light: biến thể violet tương ứng.
- `values/dimens.xml`: `screen_padding 16→20dp`, `list_selector_corner 12→16dp`, thêm `remake_screen_padding`, `remake_section_spacing`, `remake_card_spacing`, `remake_card_radius`, `remake_button_radius`, `remake_chip_radius`, `remake_min_touch`.
- `values/styles.xml`: `ShapeAppearanceOverlay.Kotatsu.Remake.Card/Button`, `Widget.Kotatsu.Button.Primary/Secondary`, `Widget.Kotatsu.Card.Remake`, `Widget.Kotatsu.Chip.Remake`.
- `drawable/bg_manga_card.xml` (mới): nền card bo 16dp.

### Pha 3 — History (lát cắt đầu)
- `list/domain/MangaListMapper.kt`: nhận `MangaHistory?`, map `updatedAt` → `DateTimeAgo`.
- `list/ui/model/MangaDetailedListModel.kt`: thêm `lastReadAt`.
- `list/ui/adapter/MangaListDetailedItemAD.kt`: bind dòng "thời gian đọc · %" từ dữ liệu thật.
- `history/ui/HistoryListViewModel.kt`: truyền `MangaHistory` thật vào mapper.
- `layout/item_manga_list_details.xml`: card bo góc + ripple, thêm `textView_history`.
- `layout/fragment_list.xml` + `list/ui/adapter/TypedListSpacingDecoration.kt`: padding 20dp, spacing card 12dp.
- `layout/layout_details_table.xml`: card metadata dùng style remake.

### Tài liệu
- `docs/UI_REMAKE_AUDIT.md`
- `docs/UI_REMAKE_IMPLEMENTATION.md`
- `docs/UI_REMAKE_TEST_REPORT.md`

## 3. Bằng chứng verify

Môi trường: JDK `C:\Program Files\Android\Android Studio\jbr` (OpenJDK 25.0.4), SDK `C:\Users\PC\AppData\Local\Android\Sdk`, `local.properties` (gitignored) đã trỏ SDK.

| Lệnh | Kết quả |
|---|---|
| `gradlew :app:assembleDebug --no-daemon` | BUILD SUCCESSFUL, APK 32.7 MB |
| `gradlew :app:testDebugUnitTest --no-daemon` | BUILD SUCCESSFUL, 13 tests / 0 fail / 1 skip |

REA (kiểm tra artifact APK, chỉ là dữ kiện tĩnh):
- `inspect_android_package`: `org.koitharu.kotatsu.debug` 9.4.1 (1033), minSdk 23, targetSdk 36, 12677 class, 1652 resource. Evidence `ev_89e10a38…`
- `inspect_android_class`: `MangaDetailedListModel.lastReadAt` có trong APK, kiểu `DateTimeAgo`. Evidence `ev_43ac6984…`

## 4. Việc còn lại (cho Yasuo)

- **Pha 3 nốt**: header History (title/search/overflow), style filter bar, context menu trên card, style empty/error state.
- **Pha 4**: Details Immersive Hero — collapsing hero, hero controls, CTA bar (giữ nguyên `ReadButtonDelegate`, `DetailsViewModel`, `DetailsMenuProvider`).
- **Pha 5**: kiểm tra trạng thái tích hợp.
- **Pha 6**: QA trên thiết bị (xoay màn hình, foldable, dark/AMOLED/Monet), `assembleRelease` + lint.

## 5. Cảnh báo / bẫy

- **File reader đang dirty từ trước, KHÔNG phải của ca này**: `reader/ui/ReaderViewModel.kt`, `reader/ui/pager/BasePagerReaderFragment.kt`. Không commit, không ghi đè, không xoá — để nguyên cho người sở hữu.
- Đổi token toàn cục (`screen_padding`, `list_selector_corner`) ảnh hưởng mọi màn → cần rà visual regression.
- `item_manga_list_details.xml` dùng chung cho History, Favorites, v.v. Dòng history tự ẩn khi không có dữ liệu.
- History list query **không có** chapter number/title (không có relation chapter) → không hiển thị chương để tránh dữ liệu giả; chỉ hiện thời gian đọc + % thật.
- KSP daemon có lúc fail ngẫu nhiên (`WorkerAssistedFactory` / DAO errors). Cách chữa: `gradlew --stop`, xoá `app/build/kspCaches`, rồi chạy `--no-daemon`.
- Hệ thống dùng JDK 27 mặc định sẽ lỗi `Unsupported class file major version 71` → luôn set `JAVA_HOME` sang JBR.

## 6. Trạng thái git lúc bàn giao

- Đã commit phần UI remake + docs.
- Hai file reader dirty được **để lại ngoài commit** theo đúng phạm vi ca.
- Remote `origin` vẫn là `KotatsuApp/Kotatsu` (upstream). Repo đích của ca là `Kurok00/KotatsuClone`.
