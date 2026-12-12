# UI Remake Test Report (incremental)

## Environment
- OS: Windows (win32)
- JDK: `C:\Program Files\Android\Android Studio\jbr` (OpenJDK 25.0.4)
- Android SDK: `C:\Users\PC\AppData\Local\Android\Sdk` (configured via gitignored `local.properties`)
- Gradle: wrapper 9.0.0, run with `--no-daemon` after stopping stale daemons (KSP was intermittently failing in daemon mode).

## Commands and results
| Command | Result |
|---|---|
| `.\gradlew.bat :app:assembleDebug --console=plain --no-daemon` | BUILD SUCCESSFUL |
| `.\gradlew.bat :app:testDebugUnitTest --console=plain --no-daemon` | BUILD SUCCESSFUL |

Unit test summary (from `app/build/test-results/testDebugUnitTest`):
- tests=13, failures=0, errors=0, skipped=1

Artifact:
- `app/build/outputs/apk/debug/app-debug.apk` produced.

## Artifact verification (REA)
- `inspect_android_package` on `app-debug.apk`:
  - package `org.koitharu.kotatsu.debug`, version `9.4.1` (1033), minSdk 23, targetSdk 36
  - class count 12677, resource count 1652
  - Evidence: `ev_89e10a385903277f0dc450de26be928f9d2839d214a7629d625bd2214c046373`
- `inspect_android_class` on `org.koitharu.kotatsu.list.ui.model.MangaDetailedListModel`:
  - field `lastReadAt` present, type `org.koitharu.kotatsu.core.ui.model.DateTimeAgo`
  - Evidence: `ev_43ac69848179dc9e85751485e049b23dbb3c382256aaa84dc8bb4fc4b1a446b0`
- These are static artifact facts; they do not prove runtime UI behavior.

## Not performed
- Manual device/emulator UI walkthrough (no device attached in this session).
- Foldable/rotation visual checks.
- Release build (`assembleRelease`) and lint.

## Known notes / risks
- Global `screen_padding` changed 16dp -> 20dp and `list_selector_corner` 12dp -> 16dp; these affect all screens using them. Build passes; visual regression check is still required.
- `item_manga_list_details.xml` is shared by detailed manga lists (History, Favorites, etc.); card styling and the new history line apply globally (history line is hidden when no history is supplied).
- KSP daemon instability observed; a clean stop/`--no-daemon` run succeeded. Not caused by the UI changes.
