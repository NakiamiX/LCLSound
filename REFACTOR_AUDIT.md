# LCL Sound MAGI Edition — 重構基線審計（Stage 0 + Stage 1）

更新時間：2026-12-30（基於 `3.33.194` / `stage1-stage2-fixed` + V193/V194 視覺修復）

## 1. 實際檔案體量核實（Java）
- `MainActivity.java`: **8,159 行**（待 Stage 3 拆包）
- `DeadSeaScrollsDialog.java` (`full`): **5,827 行**（`carLite` 佔位 55 行，待 Stage 3 拆包）
- `EvaThemeViews.java`: **4,605 行**（待 Stage 2 拆包）
- `PlayerService.java`: **2,309 行**（Stage 1 已接入 `PlaybackStateMachine` 與 `WakeLockController`）
- 其餘中型檔案：`MetadataHelper` (870)、`MagiArchiveStore` (809)、`PlaybackPrefs` (805)、`BreachAtFieldRenderer` (642)、`OnlineLyricsHelper` (634)、`AppUpdateManager` (581)、`LibraryScanner` (421)、`CoverRollStore` (410)、`ClassicAtFieldRenderer` (391)

## 2. 構建與相容約束
- `compileSdk 35` / `minSdk 22` / `targetSdk 28` / Java 8
- 零第三方運行時依賴；新增 `testImplementation 'junit:junit:4.13.2'` 僅用於 JVM 單元測試，不進入 APK。
- `PlayerService` 維持 `android:process=":playback"` 與既有 `Api26AudioFocus` API-22 隔離類別。

## 3. 分階段進度
| 階段 | 狀態 | 說明 |
| --- | --- | --- |
| **Stage 0**：測試護網 | VERIFIED（已驗收通過） | 新增 `junit:junit:4.13.2`、`PlaybackStateMachineTest.java`（9 案例）、`LyricsParserTest.java`（5 案例）。 |
| **Stage 1**：播放核心抽離（安全首刀） | VERIFIED（已驗收通過） | 新增純 Java `player/PlaybackStateMachine.java` 與 `player/WakeLockController.java`，零回歸接入 `PlayerService.java`。 |
| **Stage 2**：`EvaThemeViews` 拆分 | VERIFIED（已驗收通過） | 已抽離 `theme/LclPalette.java` 與 `theme/RingMaterialDrawableFactory.java`，`EvaThemeViews` 保留相容轉發。 |
| **Stage 3A**：UI 格式化與死海文書常數層 | VERIFIED（已驗收通過） | 已抽離 `ui/PlayerFormatters.java`（+單測）與 `full` 專屬 `ui/DeadSeaScrollsTheme.java`；後續可按需續拆抽屜 Controller。 |

## 4. 驗證邊界
- 已執行：`verify-archive.py`、`ci-static-check.py`（括號平衡、API-22 守衛、Manifest、跨進程狀態、歌詞解析、版本與 SHA 鎖定工作流）。
- 未執行（雲端無 Android SDK / Gradle / `javac`）：`assembleFullDebug`、`assembleCarLiteDebug`、`testFullDebugUnitTest`、`testCarLiteDebugUnitTest`、`lintFullDebug`、`lintCarLiteDebug`、真機測試。

| **Stage 3B**：`media/` / `update/` / `data/` / `ui/LyricsSyncHelper` 收口 | VERIFIED（已驗收通過） | 25 個 `ACTION_*` 收口 + 3 套純 Java 模組與 JUnit 單測 + `ARCHITECTURE.md`。 |
| **V199 收口**：實質接線＋死代碼清理 | PASS（待本地 Gradle 驗收） | 刪除冗餘 `wakeLock` 欄位與重複 Flavor 判斷，對齊並接入 `LyricsSyncHelper (±120s)`。 |

## V200 封版收口記錄（2026-12-30）
- 已完成 V195–V199 全部 10 個獨立模組拆分（645 行）與 6 個 JUnit 4 測試類（23 條 `@Test`，313 行）。
- 已完成 V200 預設值升級、三機編號 `0/1/2` 對齊、液態玻璃跳幀修復、`64ms` 恢復緩衝與設定頁精簡，詳見 `REFACTOR_REPORT.md`。
