# UI Remake Implementation Log

## Phase 1 — Audit
- Deliverable: `docs/UI_REMAKE_AUDIT.md`.
- Result: stack and feature map documented; no business-logic changes.

## Phase 2 — Design System (foundation + applied tokens)
- Color tokens mapped onto existing Material3 names (no parallel theme):
  - `app/src/main/res/values/colors_kotatsu.xml` (light brand variant)
  - `app/src/main/res/values-night/colors_kotatsu.xml` (Violet Glow / dark)
  - Dark: bg `#090B14`, surface `#171A29`, elevated `#20243A`, primary `#8B5CF6` (primary token `#A78BFA` for readable on-dark accent), glow `#A78BFA`, accent `#60A5FA`, text `#F5F5FA` / `#A3A6BC`.
- Spacing/shape tokens in `app/src/main/res/values/dimens.xml`:
  - `screen_padding = 20dp`, `list_selector_corner = 16dp`
  - `remake_screen_padding`, `remake_section_spacing`, `remake_card_spacing`, `remake_card_radius`, `remake_button_radius`, `remake_chip_radius`, `remake_min_touch`.
- Reusable base styles in `app/src/main/res/values/styles.xml`:
  - Card radius/button radius shape overlays
  - `Widget.Kotatsu.Button.Primary` / `.Secondary` (48dp min touch, 14dp radius)
  - `Widget.Kotatsu.Card.Remake` (16dp radius, elevated surface)
  - `Widget.Kotatsu.Chip.Remake` (48dp min touch, 24dp radius)
- Applied in existing UI without touching business logic:
  - Detailed list item (`item_manga_list_details.xml`) now uses a rounded card surface (`bg_manga_card.xml`) with clipped ripple; used by History and other detailed lists.
  - List card spacing uses `remake_card_spacing` (12dp) for `MANGA_LIST_DETAILED`.
  - List content padding uses `remake_screen_padding` (20dp).
  - Details metadata card (`layout_details_table.xml`) now uses `Widget.Kotatsu.Card.Remake`.

## Phase 3 — History (incremental slice started)
- History card now receives real history data:
  - `MangaListMapper.toListModel(..., history)` passes `MangaHistory.updatedAt` into the UI model.
  - `MangaDetailedListModel.lastReadAt` (computed `DateTimeAgo`) is bound by `MangaListDetailedItemAD`.
  - History list shows a localized last-read line with real percent (from `ReadingProgress.percentToString`) when progress is valid.
- No fake data: chapter number/title is not available from the history list query (manga row has no chapter relation), so it is not displayed.
- Card presentation: rounded surface (`bg_manga_card.xml`), 12dp card spacing, 20dp list side padding.

## Not yet implemented (remaining phases)
- Phase 3 remaining: History screen header (title/search/overflow), explicit filter bar/section styling, context menu on card, empty/error state restyling.
- Phase 2 optional: loading skeleton component (existing loading state remains).
- Phase 4: Details Immersive Hero (collapsing hero, hero controls, CTA bar wiring).
- Phase 5: integration state checks.
- Phase 6: QA on device/foldable/rotation; release build.
