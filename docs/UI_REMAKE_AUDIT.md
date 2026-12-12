# UI Remake Audit (Phase 1)

## Scope / constraint
- Source: `C:\git\kotatsu` (branch `devel`, remote `https://github.com/KotatsuApp/Kotatsu`).
- Goal: UI/UX modernization only. Preserve existing business logic, data, navigation, reader, downloads, favorites, tracking, and sync.
- This audit is based on repository inspection (no assumptions).

## Stack (actual)
- Native Android app, single module: `:app`.
- Language/build: Kotlin + Gradle (`app/build.gradle`, Kotlin Android/KSP/Parcelize/Hilt/Room/Serialization).
- UI toolkit: **XML Views + Material 3** (`Theme.Material3.DayNight.NoActionBar`, ViewBinding). No Jetpack Compose UI.
- DI: Hilt. Async/state: Coroutines + Flow/StateFlow. DB: Room. Images: Coil 3. Navigation: custom `core/nav/AppRouter`.
- Min/target/compile SDK: 23 / 36 / 36 (from `app/build.gradle`).

## Relevant screens / entry points

### History
- Activity host: `app/src/main/kotlin/org/koitharu/kotatsu/history/ui/HistoryActivity.kt` (hosts fragment).
- Fragment/UI: `history/ui/HistoryListFragment.kt` extends `list/ui/MangaListFragment.kt` (shared list behavior: selection, swipe/refresh plumbing, fast scroll, pagination callback, list adapter wiring).
- Adapter: `history/ui/HistoryListAdapter.kt` (extends `MangaListAdapter`, section fast-scroll headers).
- Menu: `history/ui/HistoryListMenuProvider.kt` (`R.menu.opt_history`; clear history, stats visibility).
- ViewModel/state: `history/ui/HistoryListViewModel.kt`.
  - Observes real history via `HistoryRepository.observeAllWithHistory(...)`.
  - Supports grouping (`KEY_HISTORY_GROUPING`) + sort (`KEY_HISTORY_ORDER`), list mode, incognito banner, quick filters, pagination (`limit`/PAGE_SIZE).
  - Actions: clear (all/after timestamp), remove not-favorite, remove selected IDs (reversible), mark as read.
- Data/domain:
  - `history/data/HistoryRepository.kt`, `HistoryDao/Entity/HistoryWithManga/HistoryLocalObserver`.
  - `history/domain/model/MangaWithHistory.kt` (`Manga` + `MangaHistory`).
  - `history/domain/HistoryListQuickFilter.kt` (Downloaded, New chapters, Completed, Favorite, Not favorite, NSFW optional, popular tags/sources).
- Layouts: `res/layout/fragment_list.xml` (shared list container), `res/layout/item_manga_list_details.xml` (cover, progress, title/author/tags/badge).

### Manga details
- Activity/UI: `details/ui/DetailsActivity.kt` + `res/layout/activity_details.xml`.
  - Coordinator layout: appbar/toolbar, swipe refresh, scroll content, cover, title/subtitle, favorite chip, metadata table include, description, tags chips, scrobbling section, related carousel, bottom-sheet chapters/pages container (`ChaptersPagesSheet`), navbar dim.
- Metadata include: `res/layout/layout_details_table.xml` (source/author/translation/rating/state/chapters/local/progress, etc.).
- ViewModel/state: `details/ui/DetailsViewModel.kt` extends `details/ui/pager/ChaptersPagesViewModel.kt`.
  - Real data flows: manga details, history/progress (`HistoryRepository`/`HistoryInfo`), favorites (`interactor`), scrobbling, local size, related manga, branches/chapters, download, reading time/stats availability.
- Read/CTA/actions: `details/ui/ReadButtonDelegate.kt` (continue/read/incognito/forget/download/branch selection), favorite chip, download/favorite interactions, share/menu via `DetailsMenuProvider.kt`, related/bookmarks/scrobbling handlers in `DetailsActivity`.
- Chapters UI: bottom sheet + `details/ui/pager/chapters/ChaptersFragment.kt`, adapters/decorations under `details/ui/pager`/`details/ui/adapter`.
- Reader navigation: `core/nav/ReaderIntent` / router.

## Data / behavior to preserve (no logic rewrite)
- History grouping/time labels and real timestamps/progress (`MangaHistory`, percent/chapter/page/scroll).
- Existing filters/sort/list mode/incognito behavior and stats entry.
- Remove history / undo (`ReversibleHandle`), clear options, mark-as-read.
- Detail metadata binding from real models; hide missing fields (do not fabricate rating/views/author).
- Continue reading, chapter list/sorting/branch selection, download, favorite, scrobbling, related, share/open source, deep links.
- Existing Room/repos/use cases and navigation routes.

## UI/theme baseline
- Theme/colors: `res/values/colors_kotatsu.xml`, `res/values-night/colors_kotatsu.xml`, `res/values/themes.xml` (Material3 + dynamic/AMOLED/expressive overlays).
- Dimensions: `res/values/dimens.xml` (`screen_padding=16dp`, list spacing 8dp, cover/progress sizes, etc.).
- Components already present/reused: `CoverImageView`, `ReadingProgressView`, chips, Material buttons/cards, list adapters.

## Risks / gaps for remake
- XML/View architecture means “Compose component names” from spec must be mapped to styles/layouts/views, not a parallel Compose tree.
- Global theme/token changes can affect whole app (including AMOLED/Monet/expressive overlays); keep changes scoped and compatible.
- Spec requires fields that may be absent (rating/views/author). Must hide unavailable data.
- History screen currently uses shared list fragment; premium-card redesign must preserve paging/selection/menu/filter behavior.
- Details screen currently uses bottom-sheet chapters + existing action wiring; hero/CTA remake must not break chapter navigation/download/favorite.
- No existing `docs/` UI-remake artifacts; build/tests should be run after code changes.

## Phase plan (execution)
1. **Phase 1 (this doc):** audit + map files/features. No business-logic changes.
2. **Phase 2:** add/adjust design tokens (colors/dimens/styles) for Violet Glow / Premium surfaces; reusable view styles.
3. **Phase 3:** remake History item/layout/section presentation while keeping `HistoryListViewModel` + repository behavior.
4. **Phase 4:** remake Details hero/info/chapters/action bar while keeping `DetailsViewModel` + router/actions.
5. **Phase 5/6:** integration QA (states, navigation, long lists, missing data, rotation/foldable) + build/tests.

## REA usage note
REA skill was loaded per request. This task is ordinary source inspection in a complete repository (not a binary/package reverse-engineering target), so REA readiness/provider commands were not run; repository source tools were used.
