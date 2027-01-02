## 3.33.329 (33629) — 2027-01-01
- **優化車機橫屏暴走左右排版**：`ProportionalHudLayer` 與 `LclSyncTurntableView` 對齊橫屏暴走中線（`0.415f → 0.425f`）、右邊界收至 `0.945f`、垂直框調至 `0.145f–0.865f`，平衡左右留白。
- **提升車機強光可讀性**：橫屏暴走標題由 `12sp → 15sp`、`SYNC RATIO` 由 `10sp → 11sp` 並提升對比度（日間 `alpha 190 → 235`、夜間 `180 → 210`），同時收緊歌詞區內距減少頂部空洞感。

### V273–V329 綜合更新總結（Release Notes）

### 一、播放與歌詞引擎升級（V273–V274, V304）
- 修復空歌詞誤報成功、QQ 音樂歌詞換行折疊問題與多源候選可解析性校驗；補齊精選長按菜單並升級播放歷史 SQLite V2 明細表（V273–V274）。
- 支援全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 渲染與背景返回穩幀（V304）。

### 二、MainActivity 與核心視圖大瘦身（V275–V303）
- 完成 `MainActivity` Phase A–G 分階段重構，主類由 7,197 行大幅收斂至約 3,584 行基線（V275–V301）。
- 熱路徑減壓優化並將 `EvaThemeViews.java`（4,565→1,295 行）徹底拆分為獨立自訂視圖（V302–V303）。

### 三、沉浸／暴走三態整合與設定精簡（V305–V318, V327–V329）
- 新增沉浸音樂模式與右側「歌詞 ⇄ 內嵌播放列表」滑動切換，收斂上滑手勢誤觸並精簡列表顯示（V305–V310）。
- 落實設定精簡（Less is More）：鎖定懸浮光暈與懸浮軌，清除冗餘死資源與舊分支（V311–V313）。
- 完成方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）、雙擊唱片切換暴走、非阻塞非常事態警告、A+C 退出機制、橫豎屏同步、豎屏暴走重複資訊欄修復與橫豎屏排版比例／強光可讀性優化（V314, V316–V317, V327–V329）。
- 死海文書大瘦身：13 篇故事正文零刪減外置至 `story_records.json`，統一故事渲染器精簡 Java 3,982 行，`timeline[]` 重組為 20 個大框架階段節點並對齊貢獻者排版（V315, V318）。

### 四、跨進程同步修復與動態切歌交互（V319–V326）
- 根治內嵌播放列表跨進程緩存不同步問題，改讀 `:playback` 即時廣播鏡像並補齊 `0ms` 樂觀高亮、超時與錯誤清理、`onResume()` 臨時佇列補拉與沉浸手勢競態修復（V319–V322）。
- 內嵌列表切歌平滑置中＋定型「微彈＋能量橫掃」組合動效，並修復短時間連續切歌防搶焦誤判 Bug（V323, V326）。
- 唱片新增上滑上一首／下滑下一首（保留左上一首／右下一首），並定型強化版「絲滑滾走」轉場（動態拖尾光帶＋外圈回彈＋入位高光閃爍）（V324–V326）。

### 構建與相容性
- 零第三方運行依賴（`minSdk 22` / `targetSdk 28` / `compileSdk 35` / Java 8），雙 Flavor（`full` + `carLite`），保留 `:playback` 獨立進程、3 套 AT 力場渲染器與 13 篇死海文書原文。

## 3.33.328 (33628) — 2027-01-01
- **優化豎屏暴走模式排版**：於 `ProportionalHudLayer` 新增 `portraitCombatActive` 狀態，豎屏暴走時將 `rightPanel`（暴走歌名＋狀態列＋歌詞）由 `0.568f` 上移至 `0.432f`（緊湊分屏 `0.382f`、摺疊寬屏 `0.452f`），高度比例擴至 `0.330f`，徹底消除唱片下方空白斷層。
- **修復 `onLayout` 復現問題**：`ProportionalHudLayer.onLayout()` 於暴走模式下固定保持 `midPanel` 為 `INVISIBLE`，避免重排時把普通資訊欄重新設回 `VISIBLE`。
- **細節比例微調**：微調豎屏暴走模式下 `combatMiniTitleView` 字級（`13.5sp`）與 `lyricScroll` 上下間距，讓整體層次緊湊均衡。

### V273–V328 綜合更新總結（Release Notes）

### 一、播放與歌詞引擎升級（V273–V274, V304）
- 修復空歌詞誤報成功、QQ 音樂歌詞換行折疊問題與多源候選可解析性校驗；補齊精選長按菜單並升級播放歷史 SQLite V2 明細表（V273–V274）。
- 支援全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 渲染與背景返回穩幀（V304）。

### 二、MainActivity 與核心視圖大瘦身（V275–V303）
- 完成 `MainActivity` Phase A–G 分階段重構，主類由 7,197 行大幅收斂至約 3,584 行基線（V275–V301）。
- 熱路徑減壓優化並將 `EvaThemeViews.java`（4,565→1,295 行）徹底拆分為獨立自訂視圖（V302–V303）。

### 三、沉浸／暴走三態整合與設定精簡（V305–V318, V327–V328）
- 新增沉浸音樂模式與右側「歌詞 ⇄ 內嵌播放列表」滑動切換，收斂上滑手勢誤觸並精簡列表顯示（V305–V310）。
- 落實設定精簡（Less is More）：鎖定懸浮光暈與懸浮軌，清除冗餘死資源與舊分支（V311–V313）。
- 完成方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）、雙擊唱片切換暴走、非阻塞非常事態警告、A+C 退出機制、橫豎屏同步、豎屏暴走重複資訊欄修復與排版比例重調（V314, V316–V317, V327–V328）。
- 死海文書大瘦身：13 篇故事正文零刪減外置至 `story_records.json`，統一故事渲染器精簡 Java 3,982 行，`timeline[]` 重組為 20 個大框架階段節點並對齊貢獻者排版（V315, V318）。

### 四、跨進程同步修復與動態切歌交互（V319–V326）
- 根治內嵌播放列表跨進程緩存不同步問題，改讀 `:playback` 即時廣播鏡像並補齊 `0ms` 樂觀高亮、超時與錯誤清理、`onResume()` 臨時佇列補拉與沉浸手勢競態修復（V319–V322）。
- 內嵌列表切歌平滑置中＋定型「微彈＋能量橫掃」組合動效，並修復短時間連續切歌防搶焦誤判 Bug（V323, V326）。
- 唱片新增上滑上一首／下滑下一首（保留左上一首／右下一首），並定型強化版「絲滑滾走」轉場（動態拖尾光帶＋外圈回彈＋入位高光閃爍）（V324–V326）。

### 構建與相容性
- 零第三方運行依賴（`minSdk 22` / `targetSdk 28` / `compileSdk 35` / Java 8），雙 Flavor（`full` + `carLite`），保留 `:playback` 獨立進程、3 套 AT 力場渲染器與 13 篇死海文書原文。

## 3.33.327 (33627) — 2027-01-01
- **修復豎屏暴走模式重複資訊欄**：`CombatStateApplier.apply()` 中將隱藏一般歌曲資訊欄（`mid`）的條件由 `expandCombatLyrics || portraitFull` 改為 `combat || portraitFull`，避免豎屏暴走時同時顯示一般歌名列與暴走特殊標題（`combatMiniTitleView`）。
- **防止切頁復現**：`MainActivity.applyRightPanelPage()` 由列表切回歌詞頁時同步檢查暴走模式與豎屏全螢幕歌詞，避免把 `midPanelRef` 錯誤設回 `VISIBLE`。

### V273–V327 綜合更新總結（Release Notes）

### 一、播放與歌詞引擎升級（V273–V274, V304）
- 修復空歌詞誤報成功、QQ 音樂歌詞換行折疊問題與多源候選可解析性校驗；補齊精選長按菜單並升級播放歷史 SQLite V2 明細表（V273–V274）。
- 支援全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 渲染與背景返回穩幀（V304）。

### 二、MainActivity 與核心視圖大瘦身（V275–V303）
- 完成 `MainActivity` Phase A–G 分階段重構，主類由 7,197 行大幅收斂至約 3,584 行基線（V275–V301）。
- 熱路徑減壓優化並將 `EvaThemeViews.java`（4,565→1,295 行）徹底拆分為獨立自訂視圖（V302–V303）。

### 三、沉浸／暴走三態整合與設定精簡（V305–V318, V327）
- 新增沉浸音樂模式與右側「歌詞 ⇄ 內嵌播放列表」滑動切換，收斂上滑手勢誤觸並精簡列表顯示（V305–V310）。
- 落實設定精簡（Less is More）：鎖定懸浮光暈與懸浮軌，清除冗餘死資源與舊分支（V311–V313）。
- 完成方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）、雙擊唱片切換暴走、非阻塞非常事態警告、A+C 退出機制、橫豎屏同步與豎屏暴走重複資訊欄修復（V314, V316–V317, V327）。
- 死海文書大瘦身：13 篇故事正文零刪減外置至 `story_records.json`，統一故事渲染器精簡 Java 3,982 行，`timeline[]` 重組為 20 個大框架階段節點並對齊貢獻者排版（V315, V318）。

### 四、跨進程同步修復與動態切歌交互（V319–V326）
- 根治內嵌播放列表跨進程緩存不同步問題，改讀 `:playback` 即時廣播鏡像並補齊 `0ms` 樂觀高亮、超時與錯誤清理、`onResume()` 臨時佇列補拉與沉浸手勢競態修復（V319–V322）。
- 內嵌列表切歌平滑置中＋定型「微彈＋能量橫掃」組合動效，並修復短時間連續切歌防搶焦誤判 Bug（V323, V326）。
- 唱片新增上滑上一首／下滑下一首（保留左上一首／右下一首），並定型強化版「絲滑滾走」轉場（動態拖尾光帶＋外圈回彈＋入位高光閃爍）（V324–V326）。

### 構建與相容性
- 零第三方運行依賴（`minSdk 22` / `targetSdk 28` / `compileSdk 35` / Java 8），雙 Flavor（`full` + `carLite`），保留 `:playback` 獨立進程、3 套 AT 力場渲染器與 13 篇死海文書原文。

## 3.33.326 (33626) — 2027-01-01
- **定型列表切歌動效（微彈＋橫掃）**：移除其餘效果、設定頁 `05 // 列表切歌動效` 切換選項與 `PlaybackPrefs.inline_list_switch_anim`，僅保留「微彈（縮放回彈）＋能量橫掃」組合效果，並分開管理兩路動畫防止互消。
- **修復連續切歌不即時跟隨**：根治程式化 `smoothScrollToPositionFromTop()` 觸發 `SCROLL_STATE_IDLE` 被誤判為手動滑動鎖定 3.5 秒的 Bug；改由非消費 `OnTouchListener`＋`inlineProgrammaticScroll` 精準識別真實手指操作，並於連切時取消舊滾動排隊。
- **強化版「絲滑滾走」唱片轉場**：移除粒子消散與設定頁 `06 // 唱片切歌動效` 選項及 `PlaybackPrefs.disc_swipe_anim`，僅保留並強化絲滑滾走（`460ms` 阻尼減速、±155°/±105° 景深旋轉、主題色動態拖尾光帶、外圈回彈波紋與入位高光閃爍）。

### V273–V326 綜合更新總結（Release Notes）

### 一、播放與歌詞引擎升級（V273–V274, V304）
- 修復空歌詞誤報成功、QQ 音樂歌詞換行折疊問題與多源候選可解析性校驗；補齊精選長按菜單並升級播放歷史 SQLite V2 明細表（V273–V274）。
- 支援全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 渲染與背景返回穩幀（V304）。

### 二、MainActivity 與核心視圖大瘦身（V275–V303）
- 完成 `MainActivity` Phase A–G 分階段重構，主類由 7,197 行大幅收斂至約 3,584 行基線（V275–V301）。
- 熱路徑減壓優化並將 `EvaThemeViews.java`（4,565→1,295 行）徹底拆分為獨立自訂視圖（V302–V303）。

### 三、沉浸／暴走三態整合與設定精簡（V305–V318）
- 新增沉浸音樂模式與右側「歌詞 ⇄ 內嵌播放列表」滑動切換，收斂上滑手勢誤觸並精簡列表顯示（V305–V310）。
- 落實設定精簡（Less is More）：鎖定懸浮光暈與懸浮軌，清除冗餘死資源與舊分支（V311–V313）。
- 完成方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）、雙擊唱片切換暴走、非阻塞非常事態警告、A+C 退出機制與橫豎屏同步（V314, V316–V317）。
- 死海文書大瘦身：13 篇故事正文零刪減外置至 `story_records.json`，統一故事渲染器精簡 Java 3,982 行，`timeline[]` 重組為 20 個大框架階段節點並對齊貢獻者排版（V315, V318）。

### 四、跨進程同步修復與動態切歌交互（V319–V326）
- 根治內嵌播放列表跨進程緩存不同步問題，改讀 `:playback` 即時廣播鏡像並補齊 `0ms` 樂觀高亮、超時與錯誤清理、`onResume()` 臨時佇列補拉與沉浸手勢競態修復（V319–V322）。
- 內嵌列表切歌平滑置中＋定型「微彈＋能量橫掃」組合動效，並修復短時間連續切歌防搶焦誤判 Bug（V323, V326）。
- 唱片新增上滑上一首／下滑下一首（保留左上一首／右下一首），並定型強化版「絲滑滾走」轉場（動態拖尾光帶＋外圈回彈＋入位高光閃爍）（V324–V326）。

### 構建與相容性
- 零第三方運行依賴（`minSdk 22` / `targetSdk 28` / `compileSdk 35` / Java 8），雙 Flavor（`full` + `carLite`），保留 `:playback` 獨立進程、3 套 AT 力場渲染器與 13 篇死海文書原文。

## 3.33.325 (33625) — 2027-01-01
- **修復編譯報錯**：於 `LclSyncTurntableView.triggerDiscSwipeTransition()` 補齊區域變數 `isUnit02` / `isUnit00` 定義（取自 `themeMode`），修復 V324 編譯錯誤。
- **補齊 V273–V325 Release 頁面總結**：依 `release.yml` 提取規則整合自 V273 起之重大架構重構、歌詞引擎升級、沉浸／暴走三態交互與切歌動效。

### V273–V325 綜合更新總結（Release Notes）

### 一、播放與歌詞引擎升級（V273–V274, V304）
- 修復空歌詞誤報成功、QQ 音樂歌詞換行折疊問題與多源候選可解析性校驗；補齊精選長按菜單並升級播放歷史 SQLite V2 明細表（V273–V274）。
- 支援全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 渲染與背景返回穩幀（V304）。

### 二、MainActivity 與核心視圖大瘦身（V275–V303）
- 完成 `MainActivity` Phase A–G 分階段重構：抽離 `PlayerCommandBridge`、`ExternalAudioIntentHandler`、`CoverDisplayController`、`LibraryScanCoordinator`、`TrackRowFactory`、`PlaylistCoordinator`、`FavoritesCoordinator`、`LyricsSession`、`OnlineLyricsCoordinator`、`SettingsDrawerHost`、`UpdateUiCoordinator`、`OrientationLayoutController`、`ProportionalHudLayer`、`FolderDrawerViewBuilder`、`DiscTapZoneHelper`、`CombatStateApplier`、`ProgressLyricSyncer`、`MainUiRefs`、`TrackChangeCoordinator`、`MainActivityReceivers`、`MainActivitySettingsHost` 與 `MainActivityHosts`，主類由 7,197 行大幅收斂至約 3,584 行基線（V275–V301）。
- 熱路徑減壓優化（消除 `draw` 階段 `RectF` 配置、復用歌詞動畫插值器、暫停態 `uiTicker` 降頻）（V302），並將 `EvaThemeViews.java`（4,565→1,295 行）徹底拆分為獨立自訂視圖（V303）。

### 三、沉浸／暴走三態整合與設定精簡（V305–V318）
- 新增**沉浸音樂模式**（隱藏底欄、封面滑動切歌、長按退出）與右側「歌詞 ⇄ 內嵌播放列表」滑動切換，收斂上滑手勢誤觸並精簡列表顯示（V305–V310）。
- 落實設定精簡（Less is More）：鎖定懸浮光暈與懸浮軌，清除冗餘死資源與舊分支，切歌 AT 力場綁定機體配色並移除切歌自動觸發（V311–V313）。
- 完成**方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）**：雙擊唱片切換暴走、非阻塞非常事態警告、暴走模式 A+C 退出機制，並統一橫豎屏暴走／沉浸排版與旋轉同步（V314, V316–V317）。
- **死海文書大瘦身**：13 篇故事正文零刪減外置至 `story_records.json`，統一故事渲染器精簡 Java 3,982 行，`timeline[]` 重組為 20 個大框架階段節點，並對齊貢獻者排版（V315, V318）。

### 四、跨進程同步修復與動態切歌交互（V319–V325）
- 根治內嵌播放列表跨進程 `SharedPreferences` 緩存不同步問題，改讀 `:playback` 即時廣播鏡像並加入 `0ms` 樂觀高亮、`1800ms` 超時與 `ACTION_TRACK_ERROR` 清理、`onResume()` 臨時佇列補拉與沉浸手勢競態修復（V319–V322）。
- **內嵌列表切歌平滑置中與四態高亮（V323）**：新增 `05 // 列表切歌動效` 四鍵即時切換（`雷達` / `橫掃` / `微彈` / `雙重 A+B`），含 `smoothScrollToPositionFromTop(320ms)` 與 3.5 秒手動瀏覽防搶焦保護。
- **唱片上下滑切歌與雙模式轉場（V324–V325）**：補齊 `Toast` 導入與 `isUnit02`/`isUnit00` 作用域修復；新增唱片**上滑上一首、下滑下一首**（保留左上一首／右下一首），並在設定頁新增 `06 // 唱片切歌動效`（`粒子消散` 64 顆封面取色零 GC 粒子 / `絲滑滾走` 方向旋轉進出）。

### 構建與相容性
- 零第三方運行依賴（`minSdk 22` / `targetSdk 28` / `compileSdk 35` / Java 8），雙 Flavor（`full` + `carLite`），保留 `:playback` 獨立進程、3 套 AT 力場渲染器與 13 篇死海文書原文。

## 3.33.324 (33624) — 2027-01-01
- **修復編譯報錯**：於 `SettingsDrawerViewBuilder.java` 補齊 `import android.widget.Toast;`，修復 V323 兩處 `Toast` 符號錯誤。
- **唱片上下滑切歌**：`DiscTapZoneHelper` 新增垂直滑動手勢（上滑上一首、下滑下一首），保留水平滑動（左上一首、右下一首），並傳遞滑動方向向量給動畫層。
- **唱片雙模式方向轉場（粒子消散／絲滑滾走）**：於 `LclSyncTurntableView` 實作零 GC 方向轉場動畫（預分配 64 顆封面取色粒子與 `256×256` 安全快照緩衝），並在設定頁 `SECTOR 02` 新增 `06 // 唱片切歌動效` 即時切換。

## 3.33.323 (33623) — 2027-01-01
- **四態動態高亮切換（A/B/C/A+B）**：於設定頁 `SECTOR 02` 新增「05 // 列表切歌動效」（`雷達` / `橫掃` / `微彈` / `雙重`），支援即時切換並持久化至 `PlaybackPrefs.inline_list_switch_anim`。
- **切歌平滑置中與防搶焦保護**：內嵌列表切歌後平滑滾動置中當前曲目（`smoothScrollToPositionFromTop`，`320ms`）；加入 `OnScrollListener` 3.5 秒手動瀏覽防搶焦保護。
- **主題與低配相容**：所有特效皆跟隨當前機體色（暴走／非常事態切換警戒紅），尊重 `isAnimationsEnabled()` 總開關，且 B 模式光束採用 `ViewOverlay`（API 18+，更低版本自動降級為 `alpha` 脈衝）。

## 3.33.322 (33622) — 2027-01-01
- **修復編譯報錯**：將 `MainActivity.inlinePlaylistAdapter` 由 `private` 改為 package-private，消除 `MainActivityReceivers` 4 處存取權限錯誤。

## 3.33.321 (33621) — 2027-01-01
- **修復編譯報錯**：將 `DiscTapZoneHelper.java` 中 `lastImmersiveTapMs`、`pendingImmersiveSingleTap` 與 `doubleTapWindowMs` 宣告上移至 `exitImmersiveTask` 與 `setOnTouchListener` 之前。

## 3.33.320 (33620) — 2027-01-01
- **防止假高亮卡死（P1）**：`ACTION_TRACK_ERROR` 時立即清零 `inlinePendingPath` 並刷新內嵌列表，另加 `1800ms` 超時兜底。
- **補齊 `onResume()` 臨時佇列同步（P1）**：當前處於精選／最近／最常且鏡像為空時主動帶 `includeQueue=true` 並即時 `refreshInlinePlaylistNow(false)`。
- **消除沉浸模式手勢競態（P2）**：`DiscTapZoneHelper` 滑動切歌／長按退出時同步取消 `pendingImmersiveSingleTap`。
- **修復死海文書短篇解鎖（P2）**：展開後若 `contentH <= viewH`（無需滾動），自動判定並解鎖下一篇。
- **切換臨時佇列即時廣播與死分支清理（P2/P3）**：`PlayerService.playTempList()` 切換後補發 `sendState(true)`；移除 `applyEvaSeekBarStyle()` 內已停用的 `style!=0` 死分支。

## 3.33.319 (33619) — 2027-01-01
- **根治內嵌列表跨進程不同步**：`rebuildInlineActiveRows()` 改讀 `ACTION_STATE` 廣播即時鏡像（`svcActiveQueueSource`、`svcFavorites`、`svcRecentPaths`、`svcMostPlayedPaths`），不再讀取會跨進程陳舊的 `SharedPreferences`。
- **補齊即時重建與自動定位**：`MainActivityReceivers` 在來源或佇列變更時立即呼叫 `refreshInlinePlaylistNow()`，切歌時即時刷新 `inlinePlaylistAdapter`。
- **0ms 即時高亮回饋**：點擊內嵌列表即刻設定 `inlinePendingPath` 並刷新 `▶` 高亮，廣播確認／`onTrackChanged` 後自動清除。

## 3.33.318 (33618) — 2027-01-01
- **對齊開發歷程貢獻者排版**：`DeadSeaScrollsDialog.addTimelineNodeCard()` 移除標題末尾的 `[actor]`，改為於標題下方獨立一行顯示貢獻者（`COLOR_MUTED`、`8.8f`、`MONOSPACE`、單行省略），與 `addVersionCard()` 一致。

## 3.33.317 (33617) — 2027-01-01
- **豎屏暴走保留唱片與手勢（選項 2）**：`CombatStateApplier` 移除 `expandPortraitCombat` 對唱片與 `discTapZone` 的強制隱藏，橫豎屏暴走下雙擊切換／長按返回手勢完全一致。
- **修正橫屏暴走 `onMeasure`／`onLayout` 錯位與沉浸留白**：`ProportionalHudLayer` 同步測量寬度至 `0.44f / 0.415f`，並在 `dockHidden`（沉浸）時將右側面板延伸至 `0.155f–0.880f`。
- **消除旋轉與切頁狀態打架**：`CombatStateApplier` 動畫前先 `mid.animate().cancel()`；`onConfigurationChanged()` 補調 `applyImmersiveMusicMode()` 並重算 `hideMidDivider`；更新 `discTapZone` 無障礙文案。

## 3.33.316 (33616) — 2027-01-01
- **修復內嵌滑動列表幽靈播放**：新增 `inlineActiveSource` / `inlineActivePaths` 與 `rebuildInlineActiveRows()` 同源更新；精選／最近／最常等臨時佇列點擊改發 `ACTION_PLAY_TEMP_LIST`，不再誤發 `ACTION_PLAY_QUEUE_INDEX` 被強制踢回出擊序列。
- **修復內嵌列表幽靈高亮與紅心刷新**：`InlinePlaylistAdapter.getView()` 臨時佇列改為僅按 `path` 精確匹配，`toggleFavoritePath()` 補上 `inlinePlaylistAdapter.notifyDataSetChanged()`。
- **暴走模式 A+C 退出機制**：`syncRatioView` 與 `combatMiniTitleView` 設為可點擊（點按直接退出暴走回沉浸／通常）；切入暴走時顯示提示「暴走模式（點按狀態列或長按封面退出）」。

## 3.33.315 (33615) — 2027-01-01
- **死海文書故事正文零刪減外置**：將 13 篇敘事作品正文、`log07` 時間表、`notice` 與 `FINAL REMARK` 原文無損抽離至 `app/src/full/assets/story_records.json`（`137,032` B / `48,556` 字元）。
- **統一故事卡片渲染器**：`DeadSeaScrollsDialog.java` 以 `StoryCardSpec`＋單一 `addStoryCard` 迴圈取代 3,382 行重複卡片建構碼與 899 行硬編碼字串，由 `5,829` 行精簡至 `1,965` 行（**-3,864 行**）。
- **收斂解鎖狀態 API**：`MagiArchiveStore.java` 將 24 個重複 `is/set*Unlocked` 方法合併為通用 `isStoryUnlocked` / `setStoryUnlocked`（保留原 SharedPreferences Key 與舊鍵無損遷移），由 `809` 行精簡至 `691` 行（**-118 行**）。
- **開發歷程 `timeline[]` 全量重組**：移除重複亂序的 V137 / V179–V188 散條，將 126 條歷史細項合併改寫為 **20 個大框架階段節點**（含 V313–V315）。

## 3.33.314 (33614) — 2027-01-01
- **方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）**：主畫面左下角按鈕點按直接進入沉浸模式（不再彈確認框），長按封面（`>=650ms`）統一返回通常待機並恢復底欄。
- **沉浸模式雙擊唱片切換暴走**：`DiscTapZoneHelper` 新增 `260ms` 雙擊判定與 `onToggleCombatFromImmersive()`，單擊延遲 `260ms` 執行播放／暫停，通常模式不受影響。
- **非阻塞非常事態警告覆蓋層**：復用 `EvaEmergencyAlertBackdropView`，同會話首次進入暴走顯示 `1150ms` 全橫幅 `EMERGENCY // BERSERK-01`（暴走模式已同步啟動），後續切換僅觸發 `260ms` 紅色閃光，點按任意處立即關閉。

## 3.33.313 (33613) — 2027-01-01
- **移除切歌自動釋放 AT 力場**：清除 `TrackChangeCoordinator` 自動觸發邏輯與 `triggerAtTrackSwitchDeploy()`，`isAtFieldAutoDeployEnabled()` 固定為 `false`。
- **滑動列表自動跟隨當前播放來源**：新增 `inlineActiveRows` / `rebuildInlineActiveRows()`，播放精選／最近／最常列表時自動顯示對應佇列並捲動至當前曲目。
- **清除死程式碼與 6 個未使用圖資**：刪除左上角 Logo、右上角 NERV 標誌引用及 `logo_lclsound_unit*.webp`、`nerv_classic_unit*.webp`。
- **修復暴走模式橫屏長歌詞侵入唱片**：`ProportionalHudLayer` 將 `combatExpanded` 左邊界從 `0.345f` 右移至 `wideLand ? 0.44f : 0.415f`。

## 3.33.312 (33612) — 2027-01-01
- **徹底清除死程式碼**：移除 `RingMaterialDrawableFactory`、`LclSyncTurntableView` 中的經典／液態玻璃／陶瓷環分支（僅保留懸浮光暈），以及 `EvaThemeViews` `EvaSeekBarDrawable` / `EvaSeekThumbDrawable` 中的同步格／警示紋／雙軌分支（僅保留懸浮軌）。
- **預設常數對齊與歷程更新**：`VisualPreset` 全預設統一為 `ringStyle=2`、`seekBarStyle=0`；`magi_archive.json` `timeline[]` 補齊 V306–V312 共 3 個里程碑節點。

## 3.33.311 (33611) — 2027-01-01
- **設定精簡（Less is More）**：移除「唱片外圈與按鍵材質」、「切歌 AT 力場」、「進度軌樣式」、「LCL 同步環與歌詞動效」4 項冗餘設定列，SECTOR 02 收斂為 `4項 / 3項`。
- **固定材質與進度軌**：`PlaybackPrefs.getRingStyle()` 鎖定「懸浮光暈」（`2`），`getSeekBarStyle()` 鎖定「懸浮軌」（`0`）。
- **AT 力場綁定機體配色**：新增 `atFieldStyleForTheme()`（UNIT-01 絕對屏障／UNIT-02 撕裂突破／UNIT-00 經典力場），切換主題時同步套用。

## 3.33.310 (33610) — 2027-01-01
- **滑動列表綁定當前播放佇列並自動定位當前曲目**：新增 `InlinePlaylistAdapter` 直接綁定 `allPlaylistRows`（不受彈窗過濾詞影響），切換至列表頁時刷新並自動捲動至正在播放曲目。
- **還原正確歌名優先順序**：移除 V308 破壞性正則 `cleanTrackDisplayTitle()`，並於 `MainActivityHosts.playlistHost()` 補齊 `TrackMetaOverrideStore` 覆寫，統一遵循「手動修改歌名 ＞ 音訊內嵌標籤歌名 ＞ 無副檔名檔名」。

## 3.33.309 (33609) — 2027-01-01
- **橫屏列表分隔線同步隱藏**：`MainActivity.applyRightPanelPage()` 與 `CombatStateApplier` 聯動 `hudBg.setHideMidDivider()`，切至列表頁時同步隱藏橫屏漸變橫線。
- **豎屏列表避開唱片外圈與沉浸排版重調**：`ProportionalHudLayer` 豎屏列表頂界調整為 `0.468f`（緊湊 `0.405f`、寬折疊 `0.480f`），並新增 `LclSyncTurntableView.setImmersiveMode()` 重新平衡橫豎屏沉浸構圖與邊距。
- **記憶使用者自訂視覺效果開關**：`PlaybackPrefs` 新增 `user_effect_overrides`，手動修改唱片材質、氛圍、AT 力場、動效、夜航或進度條樣式後，進出「沉浸唱片」預設不再覆寫使用者設定。
- **列表切回歌詞即時置中**：`recenterActiveLyric(boolean immediate)` 支援切回歌詞頁時刷新間距並即時置中當前句，高度尚未完成量測時自動補測。

## 3.33.308 (33608) — 2027-01-01
- **收斂上滑手勢誤觸設定、精簡列表僅顯示歌名，並將沉浸音樂模式併入「沉浸唱片」預設**：
  - MainActivity.java：dispatchTouchEvent() 上滑開啟設定改為僅在 bottomDockBar 可見範圍內觸發（沉浸模式與歌詞／列表滾動區不再誤觸）
  - MainActivity.java：新增 cleanTrackDisplayTitle() 清理前導曲號、副檔名與重複「歌手 - 」前綴，播放列表與精選列表統一顯示乾淨歌名
  - MainActivity.java / SettingsDrawerViewBuilder.java / MainActivitySettingsHost.java：移除冗餘的獨立「沉浸音樂模式」開關，直接併入現有「沉浸唱片」預設按鈕（點選即開啟／切換其他預設即退出）

## 3.33.307 (33607) — 2027-01-01
- **修復滑切播放列表時歌名欄仍被強制顯示與列表空白的兩個根因**：
  - ProportionalHudLayer.java：新增 rightPanelListMode 狀態旗標，修復 onLayout() 每幀將 midPanel 強制設回 VISIBLE 的 Bug；橫屏與豎屏切換至列表時皆正確隱藏歌名／狀態欄並將列表擴展至原本歌名區頂部
  - MainActivity.java：保存 inlinePlaylistView 欄位，於 applyRightPanelPage(1) 時保證動態補綁 playlistAdapter，且若 filteredPlaylistRows 為空而佇列非空則即時觸發 rebuildPlaylistRowsFromProxy() 刷新列表

## 3.33.306 (33606) — 2027-01-01
- **修復 V305 沉浸模式底部色差、手機封面滑動失效、移除 LRC·LIST 標籤並讓歌名區隨列表一併切換**：
  - DiscTapZoneHelper.java：修復首幀 ACTION_MOVE 過 slop 即置位 cancelled 導致滑動永遠觸發不了的 Bug（拆分為 holdCancelled 與 swipeHandled），並將左滑上一首／右滑下一首放寬至全模式（手機豎屏與橫屏皆可用）
  - MagiHudBackgroundView.java：新增 setImmersiveMode(boolean)，沉浸模式隱藏底欄時跳過 78%–100% 不透明 OLED 黑 bottomScrim，消除原底欄區域與上方頁面的色差斷層
  - LyricsPanelBuilder.java：移除多餘的 LRC · LIST 標籤列，保留純淨左右手勢切換
  - ProportionalHudLayer.java / MainActivity.java：切至播放列表時同步隱藏上方歌曲名／狀態區（midCol），讓播放列表完整占據右側高度；midCol 同時支援左右滑動切換回來

## 3.33.305 (33605) — 2027-01-01
- **新增沉浸音樂模式（隱藏底欄／封面左右滑切歌／長按退出）與右側歌詞⇄播放列表手勢切換**：
  - PlaybackPrefs.java / SettingsDrawerViewBuilder.java / MainActivitySettingsHost.java：新增「沉浸音樂模式」開關（full=04 / carLite=05）與右側面板頁面記憶（right_panel_page）
  - DiscTapZoneHelper.java：支援封面左滑上一首、右滑下一首、點擊播放／暫停，沉浸模式下長按封面（≥650ms）立即退出並恢復底欄；未開啟沉浸模式的豎屏仍保留完整 AT 力場交互
  - ProportionalHudLayer.java / MainActivity.java：底欄隱藏（GONE）時自動釋放底部空間並擴展右側內容區高度，同時清除底部背景遮罩邊界
  - LyricsPanelBuilder.java / MainActivity.java：右側資訊框新增極簡 LRC · LIST 標籤與水平左右滑動切換（不干擾上下滾動），直接復用現有 playlistAdapter 與 ACTION_PLAY_QUEUE_INDEX 播控

## 3.33.304 (33604) — 2027-01-01
- **全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 與背景返回穩幀（併補齊開發歷程 V251–V304）**：
  - OnlineLyricsCoordinator.java：新增 batch_lrc_checkpoint.txt 原子寫入斷點續傳（.tmp 覆寫），中斷／中止／進程被殺後下次點擊自動跳過已完成與已存在曲目並保留未命中曲目重試，全部完成後自動清除檢查點
  - OnlineLyricsHelper.java：LyricCandidate 新增 wordTimed 標記，pickBetterCandidate() 與 searchAcrossTiers() 改為優先匹配逐字歌詞（僅於強匹配逐字時提前短路）；tryNetEase() 內掃描前 3 候選並將 YRC 逐字加成提高至 +40
  - EvaThemeViews.java / ProgressLyricSyncer.java：EvaLyricTextView 新增 startWordSweep() / resyncWordSweep() 連續時鐘動畫驅動（現代手機 15ms 節流約 60 FPS，API 22 車機維持 28ms），消除原本每 350ms 跳格造成的卡拉 OK 不順滑，並僅在漂移 >80ms 時平滑校準
  - MainActivity.java / LclSyncTurntableView.java / MainActivityHosts.java：現代手機 onResume() 改以 discView.postOnAnimation() 延後一幀啟動轉盤／HUD／uiTicker（等待背景返回封面貼圖合成完畢）；LclSyncTurntableView freshFrame 保留當前角度避免瞬移；sameCover 時跳過重複環境光偏好讀取與無效刷新
  - 同步補齊 magi_archive.json 開發歷程 timeline[] 節點（V251–V304 共 8 個里程碑，累計 122 條）

## 3.33.303 (33603) — 2027-01-01
- **EvaThemeViews.java 一次性徹底拆分：獨立抽離 3 個巨型自訂視圖（4565→1295 行）**：
  - 一次性將 EvaThemeViews.java 內 3 個巨型 public static final View 零 Host 介面拆分為同包獨立頂級類別：MagiHudBackgroundView.java（1,408 行）、LclSyncTurntableView.java（1,590 行）、EvaEmergencyAlertBackdropView.java（389 行）
  - EvaThemeViews.java 由 4,565 行驟降至 1,295 行（-3,270 行，-71.6%），僅保留共用色彩／主題常數、靜態 Drawable 工廠與 12 個小型 View/Drawable
  - 同步更新全部 10 個引用檔案（ClassicAtFieldRenderer、MainActivity、PortraitLyricsExpandHelper、ProportionalHudLayer、CombatStateApplier、DiscTapZoneHelper、EvaEmergencyConfirmDialog、MainUiRefs、ThemeApplier、UpdateEmergencyOverlay）並補齊子套件 import
  - 通過靜態檢查：全專案 106 個 Java 檔案括號平衡、無殘留 EvaThemeViews.<已拆類> 引用、無缺失的 EvaThemeViews.<符號>、未改動 PlayerService :playback 隔離與任何視覺或播放邏輯

## 3.33.302 (33602) — 2027-01-01
- **熱路徑減壓優化：消除 draw RectF 配置、歌詞動畫插值器復用與暫停態 uiTicker 降頻**：
  - EvaThemeViews.java：復用 pillRect 欄位，消除對稱柔光膠囊背景 draw() 內的逐幀 new RectF 配置
  - MainActivity.java：uiTicker 改為播放態 350ms、暫停態 900ms 自適應輪詢（減少暫停時 >60% 無效主線程喚醒，切歌／seek／廣播仍即時同步）
  - MainActivity.java：復用靜態 LYRIC_SCROLL_INTERP 與 LYRIC_WAVE_INTERP 插值器，並於 animateLyricScrollTo() 改讀快取的 uiAnimationsEnabledCached，消除切行時重複 SharedPreferences 讀取與最高 9 次/行的插值器配置
  - 未改動 PlayerService :playback 隔離與任何視覺效果，確認 103 個 Java 檔案括號平衡

## 3.33.301 (33601) — 2027-01-01
- **修復 V300 內部 Adapter 可見性編譯錯誤（5 處 notifyDataSetChanged）**：
  - 將 MainActivity 內的 BrowserAdapter、PlaylistAdapter、FavAdapter 放寬為 package-private，修復 MainActivityHosts 與 MainActivityReceivers 呼叫 BaseAdapter.notifyDataSetChanged() 的 5 處編譯錯誤
  - 確認 MainActivity 內已無任何剩餘 private 內部類
  - MainActivity.java 維持 3,584 行（較 V275 峰值 7,251 行累計減 3,667 行 / -50.6%），未改動 EvaThemeViews 與 PlayerService

## 3.33.300 (33600) — 2027-01-01
- **修復 V299 MainActivityHosts 編譯錯誤（a.a 與同包引用／可見性修正）**：
  - 修正 MainActivityHosts.java 中 23 處 MainActivity.this 改寫殘留的 a.a 為 a
  - 補全 drawerThemeRefreshers、isFinishing()、isDestroyed()、getLyricsDialogBuilder()、addInfoLine()、triggerOnlineSearch()、applyPlaylistFilter() 的 a. 前綴並修正 new a.PlaylistRow 為 new MainActivity.PlaylistRow
  - 將上述同包成員與 PlaylistRow 內部類放寬為 package-private，全檔掃描確認 0 處 private 衝突與 0 處 a.a 殘留
  - MainActivity.java 維持 3,584 行（較 V275 峰值 7,251 行累計減 3,667 行 / -50.6%），未改動 EvaThemeViews 與 PlayerService

## 3.33.299 (33599) — 2027-01-01
- **MainActivity 瘦身工程正式收官：集中抽離 MainActivityHosts（4100→3584 行，累計減半）**：
  - 新增同包 MainActivityHosts.java，一次性收攏 19 個匿名 Host 工廠方法與 syncUiRefs()（零新增介面、零行為改動）
  - MainActivity.java 由 4,100 行驟降至 3,584 行（單版淨減 516 行；較 V275 峰值 7,251 行累計減 3,667 行，瘦身幅度 50.6%）
  - 完成全部同包可見性嚴格審計（修正 activeScanFuture 泛型欄位可見性，最終 0 項 private 衝突）
  - 純拆分瘦身工程至此正式封版收官，後續僅隨真實 Bug 修復與新功能開發演進；未改動 EvaThemeViews 與 PlayerService

## 3.33.298 (33598) — 2027-01-01
- **大刀同包直連重構：抽離 MainActivityReceivers 與 MainActivitySettingsHost（4410→4100 行）**：
  - 改用同包（com.lclsound.player）package-private 直連，不再新增碎片化 Host 介面與 @Override getter 樣板碼
  - 新增 MainActivityReceivers.java（完整遷出 5 個跨進程 BroadcastReceiver，嚴格保持 stateReceiver 先註冊後發初始命令之時序）
  - 新增 MainActivitySettingsHost.java（完整遷出 buildSettingsOverlay 內的 114 行匿名 SettingsDrawerViewBuilder.Host 轉發類）
  - MainActivity.java 由 4,410 行驟降至 4,100 行（單版淨減 310 行，累計較 V275 峰值 7,251 行減 3,151 行），基準線同步為 4100
  - 零 private 可見性衝突，未改動 EvaThemeViews 與 PlayerService

## 3.33.297 (33597) — 2027-01-01
- **全量文檔同步並抽離 TrackChangeCoordinator（4464→4410 行）**：
  - 新增 ui/TrackChangeCoordinator.java（使用 MainUiRefs 接管切歌 UI 重置、背景歌詞與封面解析、AT 力場自動展開排程及自動線上歌詞搜尋）
  - MainActivity.java 由 4,464 行降至 4,410 行（淨減 54 行，累計較 V275 峰值 7,251 行減 2,841 行），基準線同步為 4410
  - 修正 magi_archive.json 中 V296 排序與條目位置，並補齊 V274–V297 的 CHANGELOG.md、docs/VERSION_HISTORY.md、HISTORY_AUDIT.md、docs/ARCHITECTURE.md、docs/GOLDEN_REGRESSION.md 與 README.md
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.296 (33596) — 2027-01-01
- **Step 3 推進：導入共享 MainUiRefs 視圖容器（4482→4464 行）**：
  - 新增 ui/MainUiRefs.java 集中管理 46 個主畫面常用視圖參考，於 buildUi() 末端一次同步
  - 重構 DockLayoutHelper、PortraitLyricsExpandHelper、SleepTimerUiHelper、ThemeApplier、CombatStateApplier 與 ProgressLyricSyncer 直接讀取 MainUiRefs
  - 移除六處匿名 Host 類別重複視圖 getter 樣板碼（MainActivity.java 由 4,482 行降至 4,464 行，淨減 18 行）
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.295 (33595) — 2027-01-01
- **Step 2 推進：抽離 CombatStateApplier 與 ProgressLyricSyncer（4690→4482 行）**：
  - 新增 ui/CombatStateApplier.java（抽離 180 行暴走／緊急狀態切換視覺邏輯）
  - 新增 lyrics/ProgressLyricSyncer.java（抽離 136 行進度條／同步率／逐字逐行掃光與自動滾動波浪同步）
  - MainActivity.java 由 4690 行降至 4482 行（淨減 208 行，累計較 V275 峰值 7,251 行減 2769 行），基準線同步為 4482
  - 全部跨套件引用核驗為 public，未改動 EvaThemeViews 與 PlayerService

## 3.33.294 (33594) — 2027-01-01
- **Step 1 完工：抽離 buildUi 中欄／右欄歌詞／底欄控制區（4930→4690 行）**：
  - 新增 ui/MidInfoPanelBuilder.java、ui/LyricsPanelBuilder.java、ui/BottomDockBarBuilder.java（統一採用 Result 模式）
  - MainActivity.java 由 4930 行降至 4690 行（淨減 240 行，累計較 V275 峰值 7,251 行減 2561 行），基準線同步為 4690
  - 全部 dp(float) 重載與 public 可見性已核驗，未改動 EvaThemeViews 與 PlayerService

## 3.33.293 (33593) — 2027-01-01
- **MainActivity 正式跌破 5,000 行：抽離 DiscTapZoneHelper（5030→4930 行）**：
  - 新增 ui/DiscTapZoneHelper.java（獨立 AT 力場輕點／長按蓄力／部署／取消手勢狀態機，以極簡 5 方法 Host 解耦）
  - MainActivity.java 由 5030 行降至 4930 行（淨減 100 行，累計較 V275 峰值 7,251 行減 2321 行），基準線同步為 4930
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.292 (33592) — 2027-01-01
- **buildUi() 瘦身：抽離左側檔案庫抽屜為 FolderDrawerViewBuilder（5180→5030 行）**：
  - 新增 ui/FolderDrawerViewBuilder.java（比照 PlaylistDrawerViewBuilder 的 Result 模式，將左側滑出資料夾抽屜從 buildUi() 獨立搬出）
  - MainActivity.java 由 5180 行降至 5030 行（淨減 150 行，累計較 V275 峰值 7,251 行減 2221 行），基準線同步為 5030
  - 保留全部既有功能、跨套件 public 可見性與 PlayerService :playback 隔離，未動 EvaThemeViews／PlayerService

## 3.33.291 (33591) — 2027-01-01
- **修復 V290 Gradle 編譯 8 處錯誤（scheduleOnlineLyricsSearch／ExecutorService／dp float 重載）**：
  - MainActivity.java:3268：將遺失的 scheduleOnlineLyricsSearch(query, delayMs) 改接 uiHandler.postDelayed(() -> { if (!activityDestroyed) triggerOnlineSearch(query); }, delayMs)
  - MainActivity.java:4675：補全 java.util.concurrent.ExecutorService 全限定型別
  - SleepTimerUiHelper.Host：補齊 int dp(float value) 重載介面並於 MainActivity 實作（修復 5 處 float→int 精度損失）
  - ThemeApplier.java:193：將 host.dp(1.2f) 改為既有的 host.dpFloat(1.2f)

## 3.33.290 (33590) — 2027-01-01
- **零轉接大刀：獨立抽出 ProportionalHudLayer（5547→5179 行）**：
  - 將靜態內部類 ProportionalHudLayer 完整搬遷至 layout/ProportionalHudLayer.java（零 Host 轉接開銷）
  - 公開 LayoutModeListener 與綁定介面供 MainActivity 直接引用
  - MainActivity.java 由 5547 行降至 5179 行（淨減 368 行，累計較 V275 峰值 7,251 行減 2072 行），基準線同步為 5179
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.289 (33589) — 2027-01-01
- **MainActivity 繼續瘦身：抽離豎屏全螢幕歌詞展開與主題應用器（5664→5547 行）**：
  - 抽離 layout/PortraitLyricsExpandHelper.java（豎屏全螢幕歌詞展開／收起過場動畫與延遲置中同步）
  - 抽離 ui/ThemeApplier.java（機體主題色、環形樣式、按鈕與抽屜背景套用）；同步將 UiThemeSpec 5 個跨套件欄位改為 public final
  - MainActivity.java 由 5664 行降至 5547 行（淨減 117 行，累計較 V275 峰值 7,251 行減 1704 行），基準線同步為 5547
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.288 (33588) — 2027-01-01
- **MainActivity 繼續瘦身：抽離 Dock 布局與手動封面私有儲存模組（5833→5664 行）**：
  - 抽離 layout/DockLayoutHelper.java（寬螢幕單列與分屏／窄螢幕雙列控制列排布，以窄 Host 介面解耦）
  - 抽離 cover/ManualCoverStorage.java（手動鎖定封面私有儲存、8MB 單檔檢查、原子更名、48MB LRU 清理）
  - MainActivity.java 由 5833 行降至 5664 行（淨減 169 行，累計較 V275 峰值 7,251 行減 1587 行），基準線同步為 5664
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.287 (33587) — 2027-01-01
- **MainActivity 突破 6,000 行大關：抽離緊急確認彈窗、休眠狀態綁定與歌詞行樣式器（6163→5833 行）**：
  - 抽離 ui/EvaEmergencyConfirmDialog.java（FINAL GATE 緊急確認覆蓋層與 WindowInsets／劉海安全區適配）
  - 抽離 ui/SleepTimerUiHelper.java（活動限界／休眠倒數狀態文字、迷你徽章、標題列樣式與五態按鈕刷新）
  - 抽離 lyrics/LyricRowStyler.java（一般模式與作戰卡片模式同步歌詞行樣式與深度縮放）
  - MainActivity.java 由 6,163 行降至 5,833 行（淨減 330 行，累計較 V275 峰值 7,251 行減 1,418 行），基準線同步為 5,833
  - 全部跨套件引用成員核驗為 public，未改動 EvaThemeViews 與 PlayerService

## 3.33.286 (33586) — 2027-01-01
- **MainActivity 瘦身大刀：抽離歌曲編輯彈窗、更新緊急覆蓋層與批次歌詞檢索（6599→6163 行）**：
  - 抽離 cover/TrackEditDialogHelper.java（歌曲資訊覆寫／洗詞／互換／手動鎖定封面彈窗，以窄 Host 介面解耦）
  - 抽離 update/UpdateEmergencyOverlay.java（版本更新緊急警報覆蓋層與前景／後台下載進度控制）
  - 擴充 lyrics/OnlineLyricsCoordinator.java（新增靜態 startBatchDownload 與窄 BatchHost 介面，接管批次補全歌詞執行緒）
  - MainActivity.java 由 6,599 行降至 6,163 行（淨減 436 行），更新 ci-static-check.py 基準線至 6,163
  - 保留全部既有功能、跨套件 public 可見性與 PlayerService :playback 隔離，未動 EvaThemeViews／PlayerService

## 3.33.285 (33585) — 2027-01-01
- **V285 修復剩餘 2 處編譯錯誤（補齊 SettingsDrawerController import、getFavorites 改回 List<String>）**：
  - MainActivity.java：補齊遺漏的 import com.lclsound.player.ui.SettingsDrawerController;。
  - FavoritesCoordinator.java + MainActivity.java：Host.getFavorites() 回傳型別由 Set<String> 對齊為既有 svcFavorites 的 List<String>，維持直接移除精選的語意零變更。

## 3.33.284 (33584) — 2027-01-01
- **V284 修復跨套件編譯錯誤（UiThemeSpec motion token 改為 public）**：
  - UiThemeSpec.java：將 motionFastMs / motionStdMs / motionSlowMs 由 package-private 改為 public final，修復 settings/SettingsDrawerHost 跨套件存取編譯失敗（compileFullReleaseJavaWithJavac）。
  - 已對 V276–V282 全部 12 個新增子套件類別進行跨套件成員可見性稽核，其餘引用皆為 public。

## 3.33.283 (33583) — 2027-01-01
- **V283 MainActivity 重構 Phase G：收口架構文件、CI 基線錨定與全量金樣交接**：
  - docs/ARCHITECTURE.md：收錄 V275–V283 全部 12 個新抽離模組/工廠/測試、單向依賴圖、行數演進表與剩餘 DEFER 清單。
  - scripts/ci-static-check.py：MainActivity.java 監控基線從 7,251 錨定至 6,598 行（累計淨減 -653 行；淨增 > 50 行 WARN 不阻斷）。
  - 全量金樣 G1–G12 交接至本地 Gradle 編譯與實機/車機驗收（未在雲端標假 VERIFIED）。
  - 本版本未改產品預設行為。

## 3.33.282 (33582) — 2027-01-01
- **V282 MainActivity 重構 Phase F：抽離 OrientationLayoutController**：
  - layout/OrientationLayoutController.java：以窄 Host 介面承接 updateOverlayPanelWidths() 與 applySystemBarsPreference()（完整保留 API 21/28/29/30 系統欄與挖孔適配旗標）。
  - dispatchTouchEvent() 與 EvaThemeViews 繪製按規格保持不動，避免改變觸控手感與戰鬥/AT 場視覺基線。
  - MainActivity.java 行數 6677 -> 6598（-79 行）。
  - 本版本未改產品預設行為。

## 3.33.281 (33581) — 2027-01-01
- **V281 MainActivity 重構 Phase E：抽離 SettingsDrawerHost 與 UpdateUiCoordinator**：
  - settings/SettingsDrawerHost.java：以窄 Host 介面承接設定抽屜開合動畫、即時關閉與折疊重置，保留 SettingsDrawerViewBuilder 僅負責建置控件。
  - update/UpdateUiCoordinator.java：以窄 Host 介面承接靜默更新檢查與設定底欄版本角標/脈衝動畫刷新，下載與校驗維持在 AppUpdateManager。
  - MainActivity.java 行數 6824 -> 6677（-147 行）。
  - 本版本未改產品預設行為。

## 3.33.280 (33580) — 2027-01-01
- **V280 MainActivity 重構 Phase D：抽離 LyricsSession 與 OnlineLyricsCoordinator**：
  - lyrics/OnlineLyricsCoordinator.java：以窄 Host 介面封裝 OnlineLyricsHelper 多源檢索、本地檔案空解析時回退記憶體文字，完整保留 V273 空詞防誤報成功守衛與 V274 QQ 換行解碼。
  - lyrics/LyricsSession.java：以窄 Host 介面承接狀態欄格式化、偏移調節（nudgeOffsetMs）、空態面板渲染與 applyLyrics() 裝配。
  - MainActivity.java 行數 6841 -> 6824（-17 行）。
  - 本版本未改產品預設行為。

## 3.33.279 (33579) — 2027-01-01
- **V279 MainActivity 重構 Phase C2+C3：抽離 TrackRowFactory、PlaylistCoordinator 與 FavoritesCoordinator**：
  - ui/TrackRowFactory.java：統一承接隊列、精選、最近與常聽列表項及心形按鈕複用渲染。
  - playlist/PlaylistCoordinator.java：以窄 Host 介面承接佇列重建與純靜態 matchesQuery() 過濾。
  - playlist/FavoritesCoordinator.java：以窄 Host 介面承接精選/最近/常聽點擊與長按選單（含編輯、精選切換、播放歷史移除），經 PlayerCommandBridge 下發指令。
  - MainActivity.java 行數 6897 -> 6841（-56 行）。
  - 本版本未改產品預設行為。

## 3.33.278 (33578) — 2027-01-01
- **V278 MainActivity 重構 Phase C1：抽離 LibraryScanCoordinator**：
  - library/LibraryScanCoordinator.java：以窄 Host 介面承接三模式統一掃庫（executeUnifiedScan）、掃描 HUD 狀態與色調、計數/脈衝動畫及佇列確認逾時計時；Executor 由 MainActivity 注入，不私建執行緒池。
  - MainActivity.java 行數 7150 -> 6897（-253 行）。
  - 本版本未改產品預設行為。

## 3.33.277 (33577) — 2027-01-01
- **V277 MainActivity 重構 Phase B3：抽離 CoverDisplayController**：
  - cover/CoverDisplayController.java：以窄 Host 介面承接封面位圖切換、背景模糊聯動、異步刷新防串曲代數校驗（displayCoverGeneration）、封面來源回退與經 PlayerCommandBridge 下發覆蓋指令。
  - MainActivity.java 行數 7159 -> 7150（-9 行）。
  - 本版本未改產品預設行為。

## 3.33.276 (33576) — 2027-01-01
- **V276 MainActivity 重構 Phase B1+B2：抽離 PlayerCommandBridge 與 ExternalAudioIntentHandler**：
  - bridge/PlayerCommandBridge.java：承接 sendPlayerCmd / sendPlayerAction / requestPlayerState / sendCoverOverride 與純靜態 estimatePositionMs()；不改變任何跨進程 ACTION_* 或 extra 契約。
  - intent/ExternalAudioIntentHandler.java：以窄 Host 介面承接 file/content 外部音訊開啟與 Android 10+ 限額暫存快取（含純靜態 guessExtensionForMime / pruneOldTempFiles）。
  - test/bridge/PlayerCommandBridgeTest.java：新增純函數 JUnit 單元測試。MainActivity.java 行數 7251 -> 7159（-92 行）。
  - 本版本未改產品預設行為。

## 3.33.275 (33575) — 2027-01-01
- **V275 MainActivity 重構 Phase A：職責分區索引、金樣清單與行數門禁基線**：
  - MainActivity.java：僅在檔頭新增 11 個職責分區索引註解（Bridge/Intent/Library/Playlist/Fav/Lyrics/Cover/Settings/Layout/Update/Shell），零業務方法移動、零邏輯變更（原始 7,197 行 -> 含註解 7251 行）。
  - docs/GOLDEN_REGRESSION.md：落地 G1–G12 金樣回歸驗收矩陣與 Phase A–G 重構原則。
  - scripts/ci-static-check.py：新增 MainActivity.java 行數監控（基線 7251 行，淨增 > 50 行輸出 WARN 不阻斷）。
  - 本版本未改產品預設行為。

## 3.33.274 (33574) — 2027-01-01
- **V274 修復 QQ 音樂歌詞換行折疊 Bug 與多源候選可解析性校驗**：
  - OnlineLyricsHelper.java：移除 tryQQMusic() 會將換行符折疊為空格導致整首 LRC 被 [ti: 跳過的 android.text.Html.fromHtml()，改用純 Java decodeHtmlEntities()（支援具名實體與十進制/十六進制數字實體）完整保留換行；同時改為串接全部歌手並對齊 sc >= 0 門檻。
  - OnlineLyricsHelper.java：新增 makeCandidate() 統一在四個歌詞源（NetEase / Kugou / QQ / LRCLIB）回傳候選前先執行 LyricsParser.parseText() 校驗，並以實際是否存在 timeMs >= 0 行判定 synced，杜絕壞歌詞搶占高分。
  - OnlineLyricsHelper.java：LRCLIB 改為傳遞真實 scoreCandidate() 分數參與跨源競優；LYRIC_SIMP/LYRIC_TRAD 補齊「費陳樺／费陈桦」常見簡繁配對，減少歌手名繁簡差異誤扣分。

## 3.33.273 (33573) — 2026-12-31
- **修復空歌詞誤報成功、補齊精選長按菜單、升級播放歷史 SQLite V2**：
  - 將 V272 標記為 `VERIFIED` / `已驗收通過`。
  - `OnlineLyricsHelper.java` / `MainActivity.java`：保存前校驗 `LyricsParser.parseText()` 非空；UI 端解析為空時自動回退記憶體文字或提示格式異常，不再誤彈成功 Toast。
  - `PlaylistDrawerViewBuilder.java` / `MainActivity.java`：補齊 `favListView` 長按菜單（編輯歌曲資訊與封面、移出/加入精選、從播放歷史移除）。
  - `PlaybackHistoryStore.java` / `PlayerService.java`：無損升級 SQLite V2，擴充 `play_history` 彙總欄位並新增 `play_events` 明細流水表（上限 `10,000` 條，區分 `carLite` / `full`），預留 `getTopPathsSince()` 與 `removePath()` 供未來回顧卡統計。

## 3.33.272 (33572) — 2026-12-31
- **全量審查修正 carLite 焦點探針**：
  - 將 V271 標記為 `VERIFIED` / `已驗收通過`。
  - `PlayerService.java`：改為遍歷全部 `IMPORTANCE_FOREGROUND` 進程，顯式過濾 `com.syu.ms` 與 `com.lclsound.player:playback`（修復把 `:playback` 服務誤判為 UI 前台的隱患）；補充首 tick `lifecycle.log` 診斷。

## 3.33.271 (33571) — 2026-12-31
- **注入 FYT 實機 ADB 驗證的精準包名並提速探針至 1.5s**：
  - 將 V270 標記為 `VERIFIED` / `已驗收通過`。
  - `PlayerService.java`：`carLite` 焦點恢復探針顯式匹配 `com.syu.bt`（藍牙）、`com.syu.us`（倒車）與 `com.android.launcher4`（桌面），輪詢間隔由 `2.5s` 調為 `1.5s`；保留通用關鍵字回退。

## 3.33.270 (33570) — 2026-12-31
- **新增 carLite 專屬焦點恢復探針（退出藍牙回桌面自動續播）**：
  - 將 V269 標記為 `VERIFIED` / `已驗收通過`。
  - `PlayerService.java`：僅 `carLite` + `API <= 22` 啟用（`full` 手機版零影響）。僅在焦點暫掛期間每 `2.5s` 檢查（最長 `180s`），確認無其他音訊輸出且離開藍牙/倒車/電話或退回桌面時自動 `requestFocusAndStart()`，並印出 `[CarFocusProbe] fg=<進程名>` 供日後調優。

## 3.33.269 (33569) — 2026-12-31
- **依車機實拍日誌修復藍牙暫掛後切回 LCL 不續播**：
  - 將 V268 標記為 `VERIFIED` / `已驗收通過`。
  - 根因（`1000212189.jpg` / `1000212191.jpg`）：藍牙送出 `change=-2` 後不補發 `AUDIOFOCUS_GAIN`，切回 LCL 時 `ACTION_AUTO_RESUME` 因 `hasPlayer=true` 跳過，且 `REQUEST_STATE(fg)` 原先僅處理 `isPlaying()==true`。
  - `PlayerService.java`：在 `ACTION_AUTO_RESUME` 與 `ACTION_REQUEST_STATE(fromForeground=true)` 補上焦點暫掛分支，非手動暫停時主動呼叫 `requestFocusAndStart()` 接管焦點、從原進度續播並重奪方向盤控制權。

## 3.33.268 (33568) — 2026-12-31
- **修復切開車機藍牙板塊再切回 LCL 無聲且方向盤控制失效**：
  - 將 V267 標記為 `VERIFIED` / `已驗收通過`。
  - `MainActivity.java`：`onResume()` 透過 `ACTION_REQUEST_STATE(fromForeground=true)` 通知服務前台已切回。
  - `PlayerService.java`：前台切回且仍在播放（非手動暫停）時，自動重新申請音訊焦點、重奪方向盤/媒體按鍵控制權並重設輸出音量；`AUDIOFOCUS_GAIN` 在 `isPlaying()` 分支亦同步重奪按鍵。

## 3.33.267 (33567) — 2026-12-31
- **修復車機 Android 5.1.1 下載完成後自動安裝彈出「解析失敗」**：
  - 將 V266 標記為 `VERIFIED` / `已驗收通過`。
  - `AppUpdateManager.java`：API `< 24` 優先下載至 `getExternalCacheDir()/updates/`（不可寫時回退 `getCacheDir()`），安裝前對 APK 與父目錄顯式賦予 `setReadable/setExecutable(true, false)`；API `>= 24` 維持 `UpdateApkProvider` `content://` 流程不變。

## 3.33.266 (33566) — 2026-12-31
- **車機播放與焦點狀態 5 項邊界隱藏 Bug 收口**：
  - 將 V265 標記為 `VERIFIED` / `已驗收通過`。
  - `pauseByUser()` / `playByUser()` 清除 `permFocusLossWasPlaying` / `lastPermFocusLossElapsedMs` / `wasUiFrontBeforeFocusLoss`。
  - `onTaskRemoved()` 重置 `ui_in_foreground=false` 與搶佔殘留標誌。
  - `BootResumeReceiver` 呼叫 `clearUiForegroundSnapshot()`，根治 `elapsedRealtime` 跨重啟髒值誤判。
  - `playByUser()` 在 `MP_PREPARING` 申請焦點失敗時不再誤寫 `userPaused=true`。
  - 註冊 `ACTION_AUDIO_BECOMING_NOISY`，藍牙/耳機斷連時自動暫停。

## 3.33.265 (33565) — 2026-12-31
- **修復車機倒車後視鏡搶佔後不續播且切回桌面**：
  - 將 V264 標記為 `VERIFIED` / `已驗收通過`。
  - `PlaybackPrefs.java`：新增 `ui_last_pause_elapsed_ms` 與 `wasUiRecentlyForeground(ctx, maxSeconds)`。
  - `PlayerService.java`：支援 180 秒視窗內 `AUDIOFOCUS_LOSS` 收到 `AUDIOFOCUS_GAIN` 自動續播；若搶佔前 4 秒內 UI 在前台，於 `350ms` 後拉回前台，後台則靜默續播不搶畫面。

## 3.33.264 (33564) — 2026-12-31
- **車機播放邏輯與切回體驗全面修復**：
  - 將 V263 標記為 `VERIFIED` / `已驗收通過`。
  - `PlayerService.java`：`AUDIOFOCUS_LOSS` 不再永久寫入 `userPaused=true`，避免被其他音源搶佔後下次點火不再自動續播。
  - `PlaybackPrefs.java` / `MainActivity.java` / `PlayerService.java`：新增跨進程 `ui_in_foreground` 狀態，監聽 `ACTION_SCREEN_ON` + `ACTION_USER_PRESENT`，實現「前景播放才拉回前台、背景播放僅靜默續播」。
  - `MainActivity.java`：先註冊 `stateReceiver` 再發出 `sendPlayerCmd`，修正冷重建丟失首條狀態回包；移除 `「正在恢復上次曲目…」` 閃字。
  - `AppUpdateManager.java`：證書時間異常或年份 `< 2025` 時附加 GPS/網路對時提示。

## 3.33.263 (33563) — 2026-12-31
- **API 22 下載端點 TLSv1.2 相容包裝、失敗域名診斷與車機更新彈窗防裁切**：
  - 將 V262 標記為 `VERIFIED` / `已驗收通過`。
  - `AppUpdateManager.java`：API `< 26` 新增 `Tls12CompatSocketFactory` 並使用 `TLSv1.2`，關閉 keep-alive 與快取、逾時調高為 `30s/45s`、暫態 SSL/逾時同 hop 重試 1 次，錯誤訊息附加 `[host #hop]` 與 `[CA:狀態]`。
  - `MainActivity.java`：車機橫屏更新彈窗說明區調為 `0.21h`＋`6dp` 下邊距防裁切，狀態文字 `11sp` 最多 2 行。

## 3.33.262 (33562) — 2026-12-31
- **橫屏雙端比例統一（車機封面留白舒展＋手機寬屏封面歌詞居中聚攏）**：
  - 將 V261 標記為 `VERIFIED` / `已驗收通過`。
  - `EvaThemeViews.java`：`altLandNoTopBar` 下 `landScale` `0.335f→0.295f`、`bracketPad` `6dp→14dp`、`leftZoneStart` `10dp→24dp`；寬屏（`w/h >= 1.9`）封面中心適度右移。
  - `MainActivity.java` 與羽化分隔線同步依 `w/h >= 1.9` 收攏至 `0.44w..0.90w`（車機 `0.415w..0.935w`）。

## 3.33.261 (33561) — 2026-12-30
- **接入逐字歌詞（YRC / Enhanced LRC）＋非常事態警告框新增「重配覆蓋」按鈕**：
  - 將 V260 標記為 `VERIFIED` / `已驗收通過`。
  - `LyricLine` / `LyricsParser` 支援 Enhanced LRC `<mm:ss.xx>` 與網易雲 YRC 逐字時間軸（含 `WordByWordLyricTest` 3 條 `@Test`），`OnlineLyricsHelper` 優先拉取並轉存逐字 `.lrc`。
  - 全域補全非常事態警告框（`BATCH_LRC`）新增「重配覆蓋」按鈕，一鍵重新跨源匹配並覆寫現有 `.lrc`；「僅補缺詞」維持跳過已有 `.lrc`。

## 3.33.260 (33560) — 2026-12-30
- **歌詞跨源自動擇優與版本防錯配（支援手動重搜覆寫舊 `.lrc`）**：
  - 將 V259 標記為 `VERIFIED` / `已驗收通過`。
  - `OnlineLyricsHelper.java` 改為跨源自動評分擇優，加入版本詞差異懲罰（`-60`）與 `<=1.5s` 精確時長加分（`+70`）。
  - 新增 `overwriteExisting` 多載：手動重搜直接覆寫舊錯誤 `.lrc`，後台自動搜與批量補齊維持不覆寫。

## 3.33.259 (33559) — 2026-12-30
- **消除返回前台唱片凍結卡頓**：
  - 將 V258 標記為 `VERIFIED` / `已驗收通過`。
  - 依錄屏 `1000212149.mp4` 修復 `MainActivity.onResume()`：現代手機（API ≥ 23 且非 `carLite`）不再 pause + 延遲 64ms，改為首幀立即續轉；舊車機 API ≤ 22 / `carLite` 延遲由 180ms 收斂至 96ms。
  - `onResume()` 改為 `requestPlayerState(svcQueue == null || svcQueue.isEmpty())`，避免每次回前台跨進程序列化整份播放佇列。

## 3.33.258 (33558) — 2026-12-30
- **修復自動切歌重複播放開頭＋方案 A 居中羽化分隔線與統一柔光歌詞膠囊**：
  - 將 V257 標記為 `VERIFIED` / `已驗收通過`（含 `EvaThemeViews.java` `import android.os.Build;` 修復）。
  - `PlayerService.java` 兩處 `OnCompletionListener` 於 `crossfadeActive && nextPlayer != null` 時直接 `promoteNextPlayer(false)`，避免誤走 `next()` 從 `0:00` 重播開頭。
  - `EvaThemeViews.java` 橫屏分隔線改為 `0.50w..0.86w` 居中羽化漸變細線；`SlantedLyricBarDrawable` 統一為橫豎屏對稱圓角柔光膠囊。

## 3.33.257 (33557) — 2026-12-30
- **修復反覆開啟 App 封面卡頓**：
  - 將 V256 標記為 `VERIFIED` / `已驗收通過`。
  - 同一封面 Bitmap 跳過重複 `BitmapShader` 建立、`setAmbientBlurSource` 與 `applyUiTheme()`；同曲重開不再重複觸發 AT 力場展開動畫。
  - API ≤ 22 / `carLite` 的 `onResume` 延遲改為 `180ms`，幀間隔下限 `28ms`（約 35fps 穩幀），恢復單幀角度上限收緊為 `2.5°`。

## 3.33.256 (33556) — 2026-12-30
- **補齊 ECC 根證書（Sectigo E46 等 4 張）並強化 API 22 逐塊 PEM 解析**：
  - 將 V255 標記為 `VERIFIED` / `已驗收通過`。
  - `res/raw/lcl_extra_roots.pem` 去除 `#` 註解行並補齊 `Sectigo Root E46`、`USERTrust ECC`、`DigiCert G3`、`ISRG Root X2`（共 9 張純 PEM，11,947 bytes）。
  - `AppUpdateManager.java` 改為逐塊解析 PEM 並記錄 `compatSslStatus`，避免 API 22 Conscrypt 靜默回退。

## 3.33.255 (33555) — 2026-12-30
- **補回車機預設音樂 Intent `DEFAULT` 類別（恢復桌面音樂圖示綁定）**：
  - 將 V254 標記為 `VERIFIED` / `已驗收通過`。
  - 於 `app/src/main/AndroidManifest.xml` 的 `.MainActivity` `MAIN`/`LAUNCHER` 與 `MAIN`/`APP_MUSIC` 兩組 `<intent-filter>` 補回 `<category android:name="android.intent.category.DEFAULT" />`。
  - 溯源確認該設定僅曾套用在本機 `V170_car_default` 修正包，未回寫至 `V170` 原始基準包；全量 diff（`V170→V254`、`V230→V240`）確認其餘關鍵守護與方法均完整無遺失。

## 3.33.254 (33554) — 2026-12-30
- **車機橫屏右側視覺平衡：標題與歌詞統一置中並提升暗行對比度**：
  - 將 V253 標記為 `VERIFIED` / `已驗收通過`。
  - 依車機實拍 `1000212142.jpg` 將橫屏右側欄內曲名、副標、`LRC` 狀態列與滾動歌詞統一水平置中（消除右半側空曠感），當前行高亮條隨文字收緊居中。
  - 提升非當前行歌詞透明度（`0.78/0.52/0.30` → `0.84/0.62/0.36`）增強暖色亮底可讀性。

## 3.33.253 (33553) — 2026-12-30
- **設定頁最終排序：`SECTOR 05 // 聽感引擎`、`SECTOR 06 // 死海文書` 壓軸**：
  - 將 V252 標記為 `VERIFIED` / `已驗收通過`。
  - 依確認調整為連續編號 `01–06` 且 `死海文書`（`carLite` 為 `運行記錄`）固定放最後。

## 3.33.252 (33552) — 2026-12-30
- **設定頁排版對齊：聽感引擎移至末尾並統一命名為 `SECTOR 06`**：
  - 將 V251 標記為 `VERIFIED` / `已驗收通過`。
  - 依實拍截圖 `1000212133.jpg` 將 `AUDIO // 聽感引擎` 從 `SECTOR 02` 與 `SECTOR 03` 之間移至 `SECTOR 05` 之後，統一命名為 `SECTOR 06 // 聽感引擎`，恢復 `SECTOR 01–06` 連續編號排版。

## 3.33.251 (33551) — 2026-12-30
- **聽感引擎 1.1：5 檔場景均衡器（EQ）＋ ISO 226:2023 小音量等響度補償**：
  - 將 V250 標記為 `VERIFIED` / `已驗收通過`。
  - 新增純 Java `audio/EqPresetCurve.java`（+5 `@Test`）：5 檔場景 EQ（原聲 / 駕駛抗噪 / 人聲清晰 / 低音澎湃 / 夜間溫潤）、`BassBoost` 強度聯動與 ISO 226 小音量高低頻補償曲線，自動線性插值至任意裝置頻段數。
  - `PlayerService.java` 接入原生 `Equalizer` / `BassBoost`（零第三方庫、異常隔離）並新增 `ACTION_REFRESH_AUDIO_FX` 即時套用。
  - `SettingsDrawerViewBuilder.java` 的 `AUDIO // 聽感引擎` 擴為 4 項，切換立即生效且不依賴歌曲標籤。

## 3.33.250 (33550) — 2026-12-30
- **聽感引擎 1.0：ReplayGain/R128 響度歸一化＋Gapless 無縫切歌＋余弦交叉淡入淡出**：
  - 將 V242 標記為 `VERIFIED` / `已驗收通過`。
  - 新增 `audio/ReplayGainParser.java`（+5 `@Test`）與零依賴檔頭讀取器 `audio/ReplayGainTagReader.java`（MP3 ID3v2 `TXXX`、FLAC/OGG/Opus Vorbis Comment），依 `-1.0 dBTP` 真峰值上限輸出安全線性音量與 `LoudnessEnhancer` 增益（上限 `+8 dB`）。
  - 新增 `audio/TransitionEnvelope.java`（+5 `@Test`），實現余弦等功率交叉淡入淡出包絡（`cos/sin(t·π/2)`）與 Gapless 決策邏輯。
  - `PlayerService.java` 接入 128 項響度 LRU、原生 `setNextMediaPlayer()` 無縫切歌與 `64ms` 余弦 Crossfade 預備/接管機制，切歌/暫停/釋放時安全清理 `nextPlayer` 與 `LoudnessEnhancer`。
  - `PlaybackPrefs.java` 新增跨進程安全設定鍵（響度歸一化預設開、無縫切歌預設開、Crossfade 預設 `0s`）；`SettingsDrawerViewBuilder.java` 新增預設收起的 `AUDIO // 聽感引擎` 卡片。

## 3.33.242 (33542) — 2026-12-30
- **合併「04 // 車機輕量協議」入頂部「駕駛夜航」預設**：
  - 將 V241 標記為 `VERIFIED` / `已驗收通過`。
  - 移除 `SECTOR 01` 內重複的 `04 // 車機輕量協議` 開關；`carLite` 風味下點擊頂部「駕駛夜航」即聯動 `setCarLiteMode(true)`、`autoResume=true` 與關閉緊急條紋，切換至其他預設即恢復普通渲染。
  - `SECTOR 01` 原位置獨立保留 `04 // 喚醒時自動拉回主介面`（維持 `full=3項` / `carLite=4項`），並移除 `Host` / `MainActivity` 中廢棄的 `onCarLiteModeToggled` 及冗餘 `syncBlurBtn` / `syncAtAutoBtn`。

## 3.33.241 (33541) — 2026-12-30
- **修復三檔場景預設與 `SECTOR 02` 雙向即時同步**：
  - 將 V240 標記為 `VERIFIED` / `已驗收通過`。
  - 修復點擊頂部 `00 // 場景預設`（駕駛夜航 / 沉浸唱片 / 極簡省電）後，`SECTOR 02` 內 6 項關聯控制項（`02` 外圈材質、`03` 背景氛圍、`05` 切歌 AT 力場、`06` 進度軌樣式、`07` 同步動效開關、`08` 夜航暗琥珀濾鏡）未即時刷新狀態的問題。
  - `08 // 夜航暗琥珀濾鏡` 改用 `addSettingToggleRowWithSync` 接入同步回呼；手動修改任一關聯選項或切換車機輕量協議後，即時重跑 `VisualPresetResolver.match(...)` 更新頂部預設高亮。
  - 僅改動 `SettingsDrawerViewBuilder.java`，`Host` 與 `MainActivity.java` 零變更。

## 3.33.240 (33540) — 2026-12-30
- **UI 拼裝層物理抽離：三大 View Builder，`MainActivity.java` 8231 → 7142 行（-1089 行）**：
  - 將 V230 標記為 `VERIFIED` / `已驗收通過`。
  - 新增 `ui/SettingsDrawerViewBuilder.java`（1214 行）：以顯式 `Host` 回調介面抽離設定抽屜 `00 // 場景預設`、`SECTOR 01–05`、版本頁腳與折疊/主題刷新註冊的 View 工廠，完整復用 `SettingsDrawerController`。
  - 新增 `ui/PlaylistDrawerViewBuilder.java`（424 行）：抽離隊列/收藏/曲庫抽屜（頁籤、來源橫幅、篩選、`ListView`、拖曳把手）View 工廠，完整復用 `PlaylistDrawerController`。
  - 新增 `ui/LyricsDialogBuilder.java`（151 行）：抽離歌詞搜尋欄與空歌詞面板拼裝；批量下載進度統一由 `LyricsController` 記錄。
  - `UiThemeSpec` 及跨包使用的成員放寬為 `public`（零行為變更）；修正 `LyricsParserTest` 既有斷言順序與 `parseLines()` 排序不一致的預存失敗（僅改測試，未動 `parseText`）。
  - 順手修復預存致命 Lint 錯誤：`EvaThemeViews` 文字掃光輔助方法內誤呼叫 `super.onDraw(canvas)`（`WrongCall`），改於 `onDraw` 覆寫中呼叫（與 GitHub `main` 提交 `bb0b09a` 一致）。
  - 行為、視覺、資源 100% 不變；`full` / `carLite` 雙風味一致；零第三方運行時依賴。

## 3.33.230 (33530) — 2026-12-30
- **抽離三大控制器狀態與協調層（17 個獨立模組、12 個測試類 / 42 條 `@Test`）**：
  - 將 V220 標記為 `VERIFIED` / `已驗收通過`。
  - 新增純 Java `ui/SettingsDrawerController.java`（+3 `@Test`）、`ui/LyricsController.java`（+3 `@Test`）、`ui/PlaylistDrawerController.java`（+3 `@Test`），並接入 `MainActivity.java`。

## 3.33.220 (33520) — 2026-12-30
- **P3 架構收口：恢復動畫狀態機與預設反向解析器（9 個測試類 / 33 條 `@Test`）**：
  - 將 V210（P2 三場景預設）標記為 `VERIFIED` / `已驗收通過`。
  - 新增純 Java `ui/ResumeAnimationCoordinator.java` + `ResumeAnimationCoordinatorTest.java`（4 條 `@Test`），以 `generation` 世代防陳舊回呼，收口 `MainActivity` 的 `onResume` / `onPause` / `updatePlayStateUI` 動畫門控。
  - 新增純 Java `ui/VisualPresetResolver.java` + `VisualPresetResolverTest.java`（3 條 `@Test`），精準區分三場景預設與自訂狀態。

## 3.33.210 (33510) — 2026-12-30
- **P2 體驗躍遷：頂部三場景一鍵預設**：
  - 將 V203（P1 瘦身收口）標記為 `VERIFIED` / `已驗收通過`。
  - 新增純 Java `ui/VisualPreset.java` 與 `VisualPresetTest.java`（全庫 **7 個測試類 / 26 條 `@Test`**）。
  - 設定頁頂部（`SECTOR 01` 之上）新增 **`00 // 場景預設`**：**駕駛夜航**（暗琥珀、零動效干擾）/ **沉浸唱片**（液態玻璃、流光極光、切歌 AT 力場）/ **極簡省電**（純黑 OLED、零動效），一鍵即時切換並保留全部 `SECTOR 02` 細分選項作為進階自訂。

## 3.33.203 (33503) — 2026-12-30
- **P1 瘦身收口：清理不可達徽標與死代碼、主題常數更名、直連 `R.raw` 根證書與低內存回收**：
  - 將 V202（含 `AT_CONTRACTING`、`@SuppressLint("NewApi")`、`keep.xml` 與快速切後台競態修復）標記為 `VERIFIED` / `已驗收通過`。
  - 刪除不可達的 `nerv_unit_00/01/02.webp`（約 `66.9 KB`），並在 `nervLogoView` 為 `GONE` 時跳過徽標解碼。
  - 移除死 API（`KEY_ENABLE_LRCLIB`、`KEY_NERV_BADGE_MODE` 及對應 getter/setter）與 `MainActivity.syncStripesBtn`。
  - 將 `THEME_MAGI_2 / THEME_FLOATING_COCKPIT / THEME_MAGI_3` 重命名為 `THEME_UNIT_00 / THEME_UNIT_01 / THEME_UNIT_02`。
  - `AppUpdateManager` 改為直接引用 `R.raw.lcl_extra_roots`；新增 `MainActivity.onTrimMemory()` 在低內存時釋放 `BakedAtFieldCache`。

## 3.33.202 (33502) — 2026-12-30
- **車機 AT 力場預烘焙加速層（方案 2）、開關聯動、診斷日誌與移除長按提示詞**：
  - 將 V201 標記為 `VERIFIED` / `已驗收通過`。
  - 新增 `theme/BakedAtFieldCache.java`（512×512 可復用八邊形力場紋理，車機端走 GPU Matrix 縮放/旋轉/透明合成，零每幀矢量 overdraw）。
  - 選取非「關閉」的 AT 力場樣式時自動聯動開啟「07 // LCL 同步環與歌詞動效」，解除車機輕量協議造成的靜默攔截；`carLite` 切歌觸發延遲調至 `220ms`。
  - 補齊 `ATField` 觸發/跳過/效能生命週期日誌與 `Log.w` 異常記錄；移除封面點按後的「長按展開 // HOLD」提示詞。

## 3.33.201 (33501) — 2026-12-30
- **車機全材質對齊（方案 B）、設定頁文案 EVA 精簡、底部版本區改隨頁滾動、補齊 API 22 公開 CA 根證書**：
  - 將 V200 標記為 `VERIFIED` / `已驗收通過`。
  - 解除 `MainActivity`、`EvaThemeViews`、`RingMaterialDrawableFactory` 內 `carLite` 的 `ringStyle` 與非經典頂欄/底部滑出抽屜限制（保留 `AMBIENT_BLUR_SIZE=32` 等低內存保護）。
  - 設定頁 `SECTOR 01–05` 文案全面 EVA 風格化並移除括號註釋詞；`SECTOR 02` 計數更新為 `7項`（`full`）/ `8項`（`carLite`）。
  - 將 `verFooter`（版本號、`ICON ARCHIVE`）移入 `ScrollView` `body` 最末尾，避免 `1024×600` 車機展開子選項被遮擋。
  - 新增 `app/src/main/res/raw/lcl_extra_roots.pem`（5 張公開標準 CA 根證書，8,715 bytes），修復 Android 5.1.1 車機檢查更新 `CertPathValidatorException: Trust anchor for certification path not found`（不關閉 TLS 校驗）。

## 3.33.200 (33500) — 2026-12-30
- **V200 里程碑封版：預設視覺升級、三機編號對齊、動效跳幀與卡頓修復、設定頁精簡與 GitHub 文檔齊備**：
  - 將 V199 標記為 `VERIFIED` / `已驗收通過`。
  - **預設值升級（`PlaybackPrefs.java`）**：背景氛圍預設 `1`（流光極光，修正註解）；唱片外圈預設 `1`（液態玻璃）；機器主題預設 `0`（EVA-00 蒼藍）。
  - **三機編號對齊（`LclPalette.java` / `UiThemeSpec.java` / `EvaThemeViews.java` / `MainActivity.java`）**：正式對齊 `0=EVA-00`、`1=EVA-01`、`2=EVA-02`，`DEFAULT_THEME_ID = ID_UNIT_00`。
  - **液態玻璃跳幀修復（`EvaThemeViews.java`）**：`bezelSpecAngle` 改單調 `while` 歸一化，對稱連續 `SweepGradient` 端點消除旋轉一圈接縫跳幀。
  - **背景/解鎖恢復防卡頓（`EvaThemeViews.java` / `MainActivity.java`）**：新增 `resetRotationClock()`（單幀 `delta ∈ [-4.5°, +4.5°]`）；`onResume()` 延遲 `64ms` 恢復背景動效、轉盤動畫與 `uiTicker`，`onPause()` 取消待執行回呼並重置時鐘。
  - **設定頁精簡（`MainActivity.java`）**：`SECTOR 02` 由 `10項` 精簡為 `6項`（`full`）/ `7項`（`carLite`），移除「右上角 NERV 徽標」與「常駐 EMERGENCY 警戒條紋」，夜航護眼濾鏡僅保留於 `carLite`，合併「背景氛圍」與「切歌 AT 力場」為四選一控制；`SECTOR 03` 移除獨立 LRCLIB 開關（自動聯網搜尋內建開啟）並重新編號。
  - **GitHub 文檔齊備**：重寫 `README.md`，新增 `REFACTOR_REPORT.md`、`TEST_REPORT.md`、`VISUAL_REGRESSION_REPORT.md`，更新 `ARCHITECTURE.md`、`REFACTOR_AUDIT.md`、`docs/VERSION_HISTORY.md`、`docs/FIX_HISTORY.md`、`HISTORY_AUDIT.md`。

## 3.33.199 (33499) — 2026-12-30
- **重構實質接線收口與重複舊程式碼清理**：
  - `PlayerService.java` 刪除冗餘 `PowerManager.WakeLock wakeLock` 欄位，全面由 `WakeLockController` 接管。
  - `AppUpdateManager.java` 刪除重複內聯 Flavor 判斷，改由 `UpdateFlavorGuard.matchesCurrentFlavor()` 統一校驗。
  - `LyricsSyncHelper` 上下界對齊 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS`（`±120,000 ms`）並接入 `MainActivity.adjustLyricOffset()`，同步更新 `LyricsSyncHelperTest`。

## 3.33.198 (33498) — 2026-12-30
- **重構 Stage 3B 完成全模組分層收口（6 個測試類 / 23 個 JUnit 單測案例）**：
  - 將 V197（Stage 3A）更新為 `VERIFIED` / `已驗收通過`。
  - 新增 `media/MediaTransportActions.java` 統一集中 `PlayerService` 25 個 `ACTION_*` 常數（零字串改動）。
  - 新增 `ui/LyricsSyncHelper.java`、`update/UpdateFlavorGuard.java`、`data/TrackFilterHelper.java` 及對應 3 套 JUnit 測試。
  - 新增 `ARCHITECTURE.md` 並更新 `REFACTOR_AUDIT.md`。

## 3.33.197 (33497) — 2026-12-30
- **重構 Stage 3A（`ui/PlayerFormatters` ＋ `full` 專屬 `ui/DeadSeaScrollsTheme` ＋ 單測擴充）**：
  - 將 V196（Stage 2）狀態更新為 `VERIFIED` / `已驗收通過`。
  - 抽離 `MainActivity` 格式化工具至 `ui/PlayerFormatters.java` 並補齊 `PlayerFormattersTest.java`（累計 17 個 JVM 單元測試）。
  - 抽離 `DeadSeaScrollsDialog`（`full`）色彩/分頁常數至 `app/src/full/java/com/lclsound/player/ui/DeadSeaScrollsTheme.java`，不影響 `carLite`。

## 3.33.196 (33496) — 2026-12-30
- **重構 Stage 2（抽離 `theme/` 調色盤與材質工廠）＋ 死海文書狀態全面更新**：
  - 將已通過驗收的 `3.33.188–3.33.195` 在 `magi_archive.json`、`docs/VERSION_HISTORY.md` 與 `docs/FIX_HISTORY.md` 統一更新為 `VERIFIED` / `已驗收通過`。
  - 新增 `theme/LclPalette.java`（三機色彩與主題常數）及 `theme/RingMaterialDrawableFactory.java`（`ringStyle` 0..3 按鈕/頂欄墊/籌碼/抽屜工廠）。
  - `EvaThemeViews.java` 保留同名公開常數與靜態轉發方法，呼叫端零改動、視覺像素級一致。

## 3.33.195 (33495) — 2026-12-30
- **重構 Stage 0（JUnit 測試護網）＋ Stage 1（純 Java 播放狀態機與 WakeLock 控制器）**：
  - `app/build.gradle` 新增 `testImplementation 'junit:junit:4.13.2'`（零運行時依賴增加），新增 `PlaybackStateMachineTest.java`（9 案例）與 `LyricsParserTest.java`（5 案例，對齊真實 `parseText()` 回退邏輯）。
  - 新增 `player/PlaybackStateMachine.java` 與 `player/WakeLockController.java`，零回歸接入 `PlayerService.java`（保留 `Api26AudioFocus`、`:playback` 進程與 V193/V194 全部改動）。
  - 新增 `REFACTOR_AUDIT.md` 記錄實際檔案行數、階段進度與驗證邊界。

## 3.33.194 (33494) — 2026-12-30
- **修復暴走模式頂欄復現遮擋唱片與播放核按鈕配色割裂**：
  - `EvaThemeViews.java`（`useAltTopBar`）與 `MainActivity.java`（`hideTopBar`）統一移除 `!emergencyMode` / `!isCombatMode()` / `!isEmergencyStripes()` 例外，非經典模式（`ringStyle` 1/2/3）在暴走狀態下亦保持無頂欄，徹底消除左上銘牌壓住放大唱片的問題。
  - `MainActivity.applyCombatAndEmergencyState()` 與 `applyTheme()` 在非經典模式下讓中央 `btnPlay` 同步切換為 `COLOR_EMERGENCY_RED`。
  - 完整保留經典模式、`carLite`、V193 有機融合唱片比例與 `stage1-stage2-fixed` 全部修復。

## 3.33.193 (33493) — 2026-12-30
- **基於 stage1-stage2-fixed 釋放橫屏唱片鉗制並有機融合封面與外圈**：
  - 完整保留 `3.33.192`（stage1-stage2-fixed）全部播放生命週期、`AudioFocusRequest`、SQLite `user_paused`、記憶體歌詞解析、更新器加固與 SHA 鎖定 CI 工作流。
  - `EvaThemeViews.java` 新增 `altLandNoTopBar`：釋放已隱藏頂欄的 `badgeBottom`（`38.6dp + 10dp`），`topLimit = safeTop + 10dp`，`bottomLimit = h * 0.790f - 6dp`，`bracketPad = 6dp`，`landScale = 0.335f`，並以右側欄起點 `w * 0.415f - 18dp` 作寬度保護，中心改為左側視覺區域光學正中。
  - 統一收緊非經典三套材質（`ringStyle` 1/2/3）的封面與外圈貼合比例（消除橫屏 `0.78f -> 1.00f` 空心環縫）：液態玻璃 `coverR=0.935f`（環 `0.942f~1.018f`）、懸浮光暈 `coverR=0.960f`（光帶 `0.976f`）、冷冽陶瓷 `coverR=0.930f`（瓷緣 `0.938f~1.016f`），並柔化封面邊緣內描邊。
  - 經典模式（`ringStyle == 0`）、`carLite` 與超矮分屏零改動。

## 3.33.192 (33492) — 2026-12-30
- **阶段一：PlayerService 播放生命周期与音频焦点修复**：修复异步准备期间焦点暂失/恢复、加载期间暂停/继续、媒体会话与通知/蓝牙按键状态不一致；显式暂停释放音频焦点，切歌/释放播放器清理旧焦点、挂起意图与 WakeLock；API 26+ 使用支持延遲獲取焦點的 `AudioFocusRequest`，API 22 保留舊接口並隔離新 API 類型。
- **阶段二：跨进程与外围链路加固**：`user_paused` 改为 `CoverRollStore` SQLite 权威配置，消除主进程与 `:playback` 进程的 SharedPreferences 缓存分歧；在线歌词支持直接解析内存文本，移除临时文件 I/O；歌词/更新元数据响应加入大小上限；更新器禁止在 FULL/CARLITE 资产不明确时回退安装唯一但可能属于另一 edition 的 APK，并对检查/下载并发入口加锁；更新检查、下载回调增加 Activity 生命周期保护。
- **CI 供应链加固**：所有 GitHub Actions 工作流第三方 Action 统一锁定 40 位 commit SHA，`build-apk.yml` 限制为 `contents: read`；静态门禁拒绝未锁定 SHA 的 Action。
- **验证边界**：静态检查、归档 CRC、资源引用、Manifest 组件与 LyricsParser Java smoke test 通过；当前环境缺少 Gradle 8.9 分发包及 Android SDK，Gradle 编译、Lint、R8 与真机测试尚未执行，不标记为构建或设备验收通过。

## 3.33.188 (33488) — 2026-12-29
- **修復 V187 編譯錯誤（62 處找不到符號）**：
  - 將 `EvaThemeViews.java` 中誤置於 `MagiHudBackgroundView` 內的 `ringStyle`、`altRingPaint`、`altRingGlowPaint`、`altRingShader`、`altRingBodyShader`、`altRingCachedCx`、`altRingCachedCy`、`altRingCachedR`、`altRingCachedKey` 全部移回 `LclSyncTurntableView`。
  - 完整保留 `V187` 四套唱片外圈與配套底欄按鍵材質，無其他改動。

## 3.33.187 (33487) — 2026-12-29
- **新增三套唱片外圈與配套底欄按鍵材質（保留經典機械）**：
  - 設定頁 `05B` 新增即時切換：**`經典機械`**（預設，保留 V186 原貌）／**`液態玻璃`**／**`懸浮光暈`**／**`冷冽陶瓷`**，可與 `00 / 01 / 02` 三機配色自由組合。
  - `EvaThemeViews.makeRingMatchedButtonDrawable()` 同步讓底欄功能鍵與播放核按鈕換上對應玻璃／光暈／陶瓷質感，零新增圖片或第三方依賴。
  - `carLite` 車機端自動維持輕量經典模式，不增加記憶體與 GPU 負擔。

## 3.33.186 (33486) — 2026-12-29
- **修復紅色主題轉圈跳幀卡頓 + 刻度批次快取優化**：
  - **消除角度回跳 Bug**：新增獨立連續累加的 `haloSweepAngle` 與 `bezelSpecAngle`，解決原本 `outerArcAngle * 1.35f` / `tickAngle * 0.75f` / `-discRotation * 0.42f` / `-discRotation * 0.14f` 每滿 360° 瞬間回跳導致的不連貫。
  - **刻度合批快取（120 次 drawLine → 5 次 drawPath）**：藍寶石外圈 60 格刻度與 `EVA-02`／`EVA-00` 內層旋轉 60 格刻度全部改用預快取 `Path`，大幅降低每幀 GPU/Canvas 繪製開銷。
  - **微質感增強**：藍寶石表圈外沿補上一道 `0.75dp` 柔白倒角細邊，層次更立體。

## 3.33.185 (33485) — 2026-12-29
- **唱片外圈四層藍寶石玻璃表圈與微細刻度升級**：
  - `EvaThemeViews.LclSyncTurntableView` 新增零配置快取的四層光學結構（內凹暗影槽、緩動曲面玻璃 `SweepGradient` 高光環、無數字 60 格極細精密刻度環、內層金屬細邊），`carLite` 自動跳過。
  - 收窄柔化 `EVA-01` 外層分段紫弧（`3.2dp → 2.0dp`），與玻璃高光和微刻度融為一體。
  - 完整保留 `V184` 工程加固、柔光模糊原始參數與設定頁三機編號修復。

## 3.33.184 (33484) — 2026-12-29
- **方向 B 工程收尾（CI 安全加固 + 自動檢查門禁 + 封面緩存上限）**：
  - **CI SHA 鎖定**：`.github/workflows/release.yml` 將 `actions/checkout`、`actions/setup-java`、`actions/upload-artifact`、`actions/download-artifact` 鎖定至已驗證的 40 位 commit SHA，並加入靜態檢查與 `lintFullRelease`。
  - **新增唯讀 CI 工作流**：新增 `.github/workflows/ci.yml`（push/PR 觸發，零 Secrets）與 `scripts/ci-static-check.py`（自動驗證全專案 Java 括號平衡、`:playback` 進程、版本號對齊與禁止 `@main/@master`）。
  - **手動封面緩存總量上限**：`MainActivity.java` 新增 `pruneManualCoversCache()`，限制 `manual_covers` 目錄上限 `48 MB` 並自動淘汰最舊圖檔與逾時 `.tmp`。
  - 其餘視覺、柔光模糊參數與設定頁三機編號完全維持 `V183` 不變。

## 3.33.183 (33483) — 2026-12-29
- **修復設定頁三機卡片右上角編號錯亂**：
  - `MainActivity.java` 將 `unitBadges` 由直接格式化內部 `s.id` 改為依機體映射顯示 `00`／`01`／`02`，修復 `UNIT 00` 顯示 `01`、`UNIT 02` 顯示 `00` 的問題。
  - 其餘完全維持 `V182` 不動。

## 3.33.182 (33482) — 2026-12-29
- **還原「柔光模糊」原始通透參數**：
  - `EvaThemeViews.java` 將環境模糊底圖 `alpha` 還原為 `155`、`washPaint` 還原為 `argb(56, 4, 4, 8)`、徑向暗角還原為 `centerY=0.44h / radius=0.74x / alpha=115`，恢復專輯環境光呼吸質感。
  - 其餘部分完全維持 `V181` 不動。

## 3.33.181 (33481) — 2026-12-29
- **合體收官版（一次併入 V181 視覺細節統一 + V182 工程加固）**：
  - **V181 徽章警示條收斂**：左上角 `LCL Sound` 徽章下方警示條常態收至 `3.0dp`、`alpha 145` 並連動三機主題色，緊急模式保留高醒目度。
  - **V182 跨進程狀態廣播**：`PlayerService.sendState()` 新增即時下發 `userPaused` 與 `focusPaused`，配合既有 `activeQueueSource` 由 `:playback` 權威進程同步。
  - **V182 CI 權限拆分**：`.github/workflows/release.yml` 拆分為 `build-and-verify`（`contents: read`，持有簽名 Secrets）與 `publish-release`（`contents: write`，無簽名 Secrets）。
  - 完整保留 `V180` 全部五項主播放頁減法重整、AT Field 三套渲染器與 13 篇敘事。

## 3.33.180 (33480) — 2026-12-29
- **主播放頁通透減法重整（一次解決五項真機截圖視覺根因）**：
  - **鎖定三機主色**：`MainActivity.applyUiTheme()` 不再以封面吸色 `hudBg.getAmbientAccentColor()` 覆蓋 `EVA-01` 主色，播放核八角框與底欄按鈕回歸純正機體色。
  - **移除 Canvas 底欄大框**：刪除 `EvaThemeViews.java` 第 1382 行繪製之底欄切角大框，改由乾淨的 OLED 漸層底部承托控制區。
  - **移除生硬六角貼紙**：拿掉唱片背後的平塗圓角六角框，僅保留乾淨大唱片與內層 `0.85dp` 金屬高光細環。
  - **恢復 OLED 純黑層次**：環境模糊底圖 `alpha` 降至 `54`、`washPaint` 加深至 `168`、暗角收緊至 `0.56x / alpha 232`，並提亮 `lyricStatusView` 與前後句歌詞對比度。
  - **收斂歌詞高亮斜條**：`SlantedLyricBarDrawable` 左側指示條收窄至 `2.6dp`、填色 `alpha` 降至 `30/10`。
  - AT Field 三套渲染器、13 篇敘事、播放服務與 `carLite` 降級保護零改動。

## 3.33.179 (33479) — 2026-12-29
- **實機截圖視覺回滾修復（依真機截圖回饋直接修正三項明顯退化）**：
  - **圓角六角玻璃外環**：`EvaThemeViews.LclSyncTurntableView` 將 `hexR` 由 `1.135x` 擴大至 `1.24x` 留出呼吸間距，加入快取 `CornerPathEffect(18dp)` 圓角，並將描邊改為柔白混合低透明 `1dp`，消除裁切圓環與生硬線框。
  - **恢復 OLED 深黑對比度**：環境模糊底圖 `alpha` 由 `155` 降至 `96`，`washPaint` 加深至 `argb(122, 5, 5, 10)`，徑向暗角外沿加深至 `argb(185, 0, 0, 0)`，解決暖色封面讓整屏發灰發褐、歌詞辨識度下降的問題。
  - **移除底欄嵌套外框**：`MainActivity.applyUiTheme()` 將 `bottomDockBar` 背景改為 `Color.TRANSPARENT`，消除箱中箱外框與內部切角按鍵貼邊裁切。
  - 完整保留 `V178`／`V177` 全部安全加固、編譯修復與 AT Field／13 篇敘事內容。

## 3.33.178 (33478) — 2026-12-29
- **MAGI 2.0 視覺規範全階段落地（P0–P5）**：
  - **通透六角玻璃唱片環**：`EvaThemeViews.LclSyncTurntableView` 新增快取複用的半透六角玻璃外環與金屬內細邊，隨三機主題切換邊緣質感（`00 蒼藍`／`01 懸浮`／`02 紅蓮`），`carLite` 自動停用以保幀率。
  - **柔緩背景呼吸與切歌過渡**：`AMBIENT_CROSSFADE_MS` 由 `200ms` 調至 `750ms`、`ambientAuraAnimator` 呼吸週期統一至 `8000ms`（零每幀模糊）。
  - **煙燻玻璃控制台**：`bottomBar` 統一套用輕透 `GlassPanelDrawable`，保留全部既有按鍵與播放核最高優先級。
  - 完整保留 `V177` 編譯修復與安全加固；AT Field 與 13 篇敘事零改動。

## 3.33.177 (33477) — 2026-12-29
- **修復編譯報錯**：修正 `MainActivity.java` 三機儀表卡引用錯誤（`s.accent` → `s.primary`、`UiThemeSpec.UNIT_00/02` → `ID_UNIT_00/02`）。
- **應用內更新鏈路安全加固**：`AppUpdateManager.java` 強制全程 HTTPS 防降級、加入 `80 MB` 下載上限，並在安裝前校驗 APK 包名、`versionCode` 遞增與 `LCL Sound Release` 簽名證書 SHA-256。
- **Preparing 階段暫停／失焦防護**：`PlayerService.java` `onPrepared` 新增 `!userPaused && !focusPaused` 校驗，`onAudioFocusChange` 在 `MP_PREPARING` 亦正確暫掛不自動出聲。
- **外部音訊異步限額複製**：移出主執行緒至 `ioExecutor`、加上 `120 MB` 上限並使用獨立時間戳檔名（自動清理保留最近 3 檔）。
- **歌詞與低內存保護**：`LyricsParser.java` 改用嚴格 UTF-8 解碼失敗後自動回退 `GB18030`（附 `2 MB` 上限）；`OnlineLyricsHelper.java` 不再靜默覆蓋已有本地 `.lrc`；`durationCacheMs` 升級為 `2048` 項 LRU。
- 完整保留 `V176`／`V175`／`V174` 全部功能與視覺升級；AT Field 與 13 篇敘事零改動。

## 3.33.176 (33476) — 2026-12-29
- **修復跨進程播放來源狀態條不同步並精簡文案**：
  - `PlayerService.sendState()` 新增即時廣播 `activeQueueSource`，`MainActivity` 不再讀取可能過期的跨進程 `SharedPreferences` 緩存，徹底解決「出擊序列播放時切到精選頁誤顯精選」的問題。
  - 精簡狀態條顯示文字為 `當前播放來源：出擊序列 / 精選 / 最近 / 常聽`，移除內部快照邏輯字樣。
  - 完整保留 `V175` 設定頁與 `V174` 全部改動；AT Field 與 13 篇敘事零改動。

## 3.33.175 (33475) — 2026-12-29
- **設定頁視覺與對齊全面精修**：
  - 修復版本號旁 `NEW` 徽標被橫向 `LinearLayout` 基線對齊拉低的問題：`verRow.setBaselineAligned(false)` 並補 `-dp(1)` 光學微調，使琥珀金半高 `NEW` 精準位於右上角。
  - 豎屏設定頁抽屉改為水平置中對稱邊距與上下留白（橫屏與車機保持右側貼齊），並將版本頁腳釘定於面板底部消除半屏空黑區。
  - `01 // 機體主題配色` 升級為三張切角機體儀表卡（`UNIT 00 蒼藍`／`UNIT 01 懸浮`／`UNIT 02 紅蓮`），維持既有持久化 ID `0/1/2` 與順序不變。
  - 新增零依賴 `EvaThemeViews.MagiToggleSwitchDrawable`，將純開關項統一升級為工業撥動開關。
  - 完整保留 `V174` 玻璃擬態、空間展開動效、雙軌來源狀態條與更新說明完整顯示；AT Field 與 13 篇敘事零改動。

## 3.33.174 (33474) — 2026-12-29
- **MAGI 2.0 抽屉玻璃擬態與質感升級**：
  - `EvaThemeViews.java`：新增零依賴 `GlassPanelDrawable`（多段暗色玻璃漸變＋頂部高光細邊＋切角描邊），套用至設定頁與播放列表／精選抽屉。
  - `MainActivity.java`：`full` 手機端 API 31+ 開啟抽屉時為底層主介面套用 `RenderEffect` 模糊實現真實玻璃擬態（`carLite`／API 22 零開銷）；`SECTOR` 摺疊區展開體升級為內凹暗色玻璃艙板並對齊設計令牌。
  - 播放列表／精選頁新增雙軌來源狀態條（`drawerSourceBanner`），當前播放曲目列加上左側機體色細條與柔光底色。
- **抽屉空間展開動效**：
  - 設定頁改為錨定 NERV 徽標中心平滑縮放展開與收合；播放列表／精選抽屉改為從底部平滑上滑展開與下滑收起，遵循 `UiThemeSpec` 動效節奏並尊重總動效開關。
- **修復更新說明無法完整顯示**：
  - `AppUpdateManager.java` 釋放說明擷取上限由 `260` 放寬至 `4000` 字元；`MainActivity.java` 移除 `220` 字元截斷，擴大豎屏捲動區並改為左對齊排布。
  - 維持 `V173` 令牌／主介面降噪與 `V172` 全部修復；AT Field 與 13 篇敘事零改動。

## 3.33.173 (33473) — 2026-12-28
- **MAGI Design System 2.0（階段 1＋2 合併，方向 B）**：
  - `UiThemeSpec.java` 擴展為完整不可變設計令牌表：新增共享間距階梯（`4/8/12/16dp`）、三機字距（Display / Subtitle / Telemetry）、切角/描邊比例、戰術網格克制透明度與動效節奏參數（保持持久化 ID `0/1/2` 與顯示順序 `00→01→02` 不變）。
  - `EvaThemeViews.MagiHudBackgroundView`：戰術網格、十字刻度、中心雷達雙環與頂角 L 框接入令牌並顯著降噪退居環境層，突出黑膠唱片與歌名主焦點。
  - `MainActivity.applyUiTheme()`：將主標題與副標題字距綁定至當前機體令牌，強化三機性格差異（EVA-00 精密冷靜／EVA-01 平衡懸浮／EVA-02 俐落切角脈衝）。
  - 完整保留 `V172` 雙軌隊列、橫屏更新框防遮擋、6 跳手動重定向修 404、琥珀金右上角 `NEW` 與轉盤 `2ms` 限幀容差；AT Field 與 13 篇敘事零改動。

## 3.33.172 (33472) — 2026-12-28
- **雙軌播放隊列持久化（徹底修復覆蓋出擊序列）**：
  - `saved_queue_json` / `saved_queue_index` 永遠只保存「出擊序列」主隊列。
  - 新增 `active_queue_source` / `active_queue_json` / `active_queue_index` 獨立保存「精選全部出擊 / 最近 / 常聽」活動快照；切換不再覆蓋出擊序列，關閉重啟後仍自動記憶並續播所選列表；切回出擊序列時自動清空快照。
- **橫屏更新確認框防遮擋**：
  - 正文包入限高 `ScrollView`（橫屏限制 24% 屏高）、剝離原始 Markdown 符號，並在掛載後執行 `requestApplyInsets()` 與重算布局，嚴格避讓頂部「非常事態」與三機框。
- **修復點擊立即更新 404**：
  - `AppUpdateManager.startDownload()` 改為最多 6 跳手動重定向（`301/302/303/307/308`），每跳重新掛載複合 SSL 工廠並補上 `Accept: application/octet-stream, */*`。
- **UI 與動效打磨**：
  - 設定頁底部版本號 `NEW` 改為琥珀金粗體右上角上標（`#FFC107`）。
  - `EvaThemeViews.setDiscRotation()` 補 `2ms` 限幀容差與 `[0, 360)` 連續歸一，消除旋轉一圈後的拍頻卡頓感。

## 3.33.171 (33471) — 2026-12-28
- **切歌 AT 力場與模糊底錯峰限幅優化（方案 A）**：
  - `EvaThemeViews.java`：模糊底 `ambientFadeAnimator` 補上 `33ms` 限幀，`carLite` 輕量模式改為單層直切避免全屏 `1024×600` 雙層 Alpha 疊繪；`onPause` / `setAnimationsEnabled(false)` 同步取消淡入動畫。
  - `AT_AUTO_DEPLOY` 改為 `postOnAnimation` 幀推進（單幀 `dt` 鉗制 `≤40ms`），避免低配車機切歌阻塞直接跳完吞動畫；`carLite` 精簡為 2 層八邊形環，並於結束時輸出單行 `autoDeploy` 性能匯總日誌。
  - `MainActivity.java`：切歌觸發 AT 力場改為錯峰延遲（`carLite` `160ms` / `full` `80ms`）並於 `onPause` 取消待執行任務；開啟 `06` 自動力場但關閉 `08` 總動效時彈出明確提示。
- **播放列表記憶續播**：
  - `PlayerService.java` 新增 `ACTION_PLAY_LIST` 並路由至 `playList()`；將「精選全部出擊」、精選單曲點擊與歷史清單切換統一改為持久化寫入當前播放列表，關閉重啟 App 後自動續播該列表。
- **Android 5.1.1（API 22）檢查更新 TLS 根證書相容鉤子**：
  - `AppUpdateManager.java` 於 API < 26 新增複合 `X509TrustManager`（系統 CA 優先，可選讀取 `res/raw/lcl_extra_roots.pem` 公共根證書，保留完整證書校驗）。
- **文檔修正**：更新 `README.md` 摘要至 `V171`，並修正開篇關於卸載原播放器的表述。
- **保護邊界**：AT Field 三套主樣式文件與 13 篇敘事作品零改動。

## 3.33.170 (33470) — 2026-12-24
- **應用內零依賴更新器（`FIX-197`）**：
  - 新增 `AppUpdateManager.java` 與零依賴 `UpdateApkProvider.java`，對接 GitHub Releases API 自動區分 `full` / `carLite` 包；Manifest 補 `REQUEST_INSTALL_PACKAGES` 與 `UpdateApkProvider`（API 24+ `content://`，API 22 `file://`）。
  - 雙端啟動 `5s` 後靜默檢查更新（`24h` 節流，綁定現有 `auto_online_lyrics` 開關），有新版不主動彈窗，僅在設定頁底部版本號後顯示高亮 `NEW` 徽標。
  - 點擊版本號跳轉聚焦底部三機圖標並切換『觸控更新』呼吸提示；點按三機圖標拉起手動檢查或進入非常事態警告框，支援前台實時百分比進度條、後台通知下載完成自動拉起安裝器及瀏覽器兜底；文案全量跟隨繁簡切換。
- **保護邊界**：AT Field 三套樣式文件與 13 篇敘事作品零改動。

## 3.33.169 (33469) — 2026-12-24
- **當前句變暗修復（`FIX-195`）**：
  - `MainActivity.triggerAppleLyricWave()` 跳過 `i == activeIdx`，避免 `row.animate().cancel()` 打斷當前高亮句 `alpha 0.62 → 1.0` / `scale 0.94 → 1.0` 進場動畫導致亮度停留在暗態。
- **新裝默認對齊（`FIX-196`）**：
  - `PlaybackPrefs` 與 `EvaThemeViews` 新裝默認值調整為：封面氛圍底 `2`（**戰術網格**）、AT 力場樣式 `1`（**經典力場**）；覆蓋安裝保留既有使用者設定。
- **保護邊界**：AT Field 三套樣式文件與 13 篇敘事作品零改動。

## 3.33.168 (33468) — 2026-12-24
- **視覺回歸修復（`FIX-193`）**：
  - 恢復 `MainActivity.applyLyricRowStyle()` 普通模式 `wantW = (sel && isPortraitUi) ? -2 : -1;`，使豎屏當前高亮歌詞的左側斜切條重新貼緊首字，完整保留 V167 的景深梯度、56dp 漸隱、40% 黃金錨點與 Apple 式滾動。
- **全屏當前句放大（`FIX-194`）**：
  - 豎屏全屏模式下當前高亮句額外 `+4sp`（`22/14`、`24/16`、`26/18`），切行配 `0.94 → 1.0`（`260ms`，`OvershootInterpolator(1.1f)`）柔和微彈，退出全屏自動回縮。
- **驗收狀態同步**：`V146` CarLite AT 自動展開快照聯動 5 點測試已由訓練員確認通過並寫入 `systemStatus`。
- **保護邊界**：AT Field 三套樣式文件與 13 篇敘事作品零改動。

## 3.33.167 (33467) — 2026-12-24
- **雙高亮殘影修復（`FIX-190`）**：
  - `MainActivity.setPortraitLyricsExpanded(true)` 改用可取消 `lyricExpandSyncRunnable`，移除 120ms 延遲內裸寫 `lastLyricIndex = -2`，並在切換前先 `cancel()` 舊 `discView` / `mid` 動畫。
  - `refreshActiveLyricRows(prevIdx, curIdx)` 在 `prevIdx < 0` 時自動回退全量 `refreshActiveLyricStyle()`，徹底杜絕反覆開關 AT 力場進出全屏歌詞後的殘影雙高亮。
- **全屏歌詞滾動升級（`FIX-191`）**：
  - 以可取消 `ValueAnimator`（`DecelerateInterpolator(2.2f)`，`full` `360–480ms`／`carLite` `260–320ms`）取代原生 `ScrollView.smoothScrollTo`。
  - 普通模式補齊按距離 `dist` 的透明度＋縮放景深梯度（`0.68/0.42/0.24` 與 `0.96/0.93/0.91`）、豎屏全屏 `56dp` 上下漸隱、`40%` 視線黃金錨點、固定行寬防抖與 `2.8s` 手動拖動冷卻窗。
  - `full` 版新增 Apple Music 式相鄰行 `24ms` 微延遲波浪滾動（`carLite` 維持關閉保幀率）。
- **設定頁重排（`FIX-192`）**：
  - 重排 `SECTOR 02 // 外觀與動力渲染` 10 項順序：`01–04` 核心標籤組（主題／NERV 徽標／封面模式／進度條）、`05–07` 氛圍與 AT 力場配對模組、`08–10` 右側純開關收底。
- **保護邊界**：AT Field 三套樣式文件與 13 篇敘事作品零改動。

## 3.33.166 (33466) — 2026-12-24
- **背景渲染降耗（`FIX-188`）**：
  - `EvaThemeViews` 快取複用戰術網格靜態底色漸變、雙徑向光暈與柔光模糊暗角 Shader，消除每幀重複配置與 GC 抖動。
  - `ambientAuraAnimator` 加入 `33ms`（約 `30fps`）限幀節流，顯著降低老車機背景動畫開銷。
- **模糊底解析度分級（`FIX-189`）**：
  - `full` 手機包升級為 **`64×64`**（`16 KB`/首，12 首 ~`192 KB`），高解析度螢幕色彩過渡更細膩少色帶；`carLite` 車機包維持 **`32×32`**（`4 KB`/首）保低內存。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.165 (33465) — 2026-12-23
- **切歌後台預熱完全閉環（`FIX-187`）**：
  - `MainActivity` 於 `nextPath` 延遲 `1.8s` 預熱任務中，同步預載 `MetadataHelper.getOrLoadCached(nextPath)` 與本地 `.lrc`／`.txt` 歌詞解析（`6` 項 `lyricPrefetchCache` LRU，切歌命中時校驗 `file.lastModified()` 防過期）。
  - `PlayerService` 新增 `pendingNextCycleFirst`，修復洗牌袋最後一首時 `peekNextIndex()` 返回 `-1` 的跨輪邊角，確保 `next()` 與 `peekNextPath()` 100% 一致。
- 維持不預熱高清原封面與在線歌詞網路請求；**AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.164 (33464) — 2026-12-23
- **播放三模式全面重構（`FIX-185`）**：
  - 亂序模式由純隨機升級為 **Fisher-Yates 洗牌袋**（一輪不重複、跨輪首首不撞末首）。
  - 新增上限 `64` 條的真實播放歷史棧（`playHistory`），亂序下點擊「上一首」真正回到剛聽過的曲目。
  - 單曲循環 `onCompletion()` 補齊 `trackRepeatCount++`、即時落盤 `pos=0`，並在 `IllegalStateException` 時回退 `playAt(index, 0, true)` 重建播放。
  - 新增 `peekNextPath()` 並透過 `sendState()` 廣播 `nextPath`。
- **下一首模糊底與雙主色後台預熱（`FIX-186`）**：
  - `EvaThemeViews` 新增 12 項路徑 LRU 快取（`ambientPathCache`，約 `48 KB`）與 `prefetchAmbientBlurForPath()`，在後台執行緒僅快取 `32×32` 模糊圖＋雙主色後立即釋放原縮略圖。
  - `MainActivity` 收到 `nextPath` 後延遲 `1.8s` 靜默預熱，切歌時 `setAmbientBlurSource(bmp, loadedTrackPath)` 直接 **0ms 命中** 啟動 `200ms` 柔化換色。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.163 (33463) — 2026-12-23
- **`carLite` 包同步開放三模式背景氛圍切換（`FIX-184`）**：
  - `PlaybackPrefs.getAmbientStyle()` 與 `MainActivity` 切換列不再限制 `full` 包，雙包皆可即時切換 `柔光模糊`／`流光極光`／`戰術網格`；**默認仍為 `0=柔光模糊`**，車機若覺卡頓可一鍵切回。
- **實拍定稿**：`1000211828.jpg`／`1000211829.jpg`／`1000211830.jpg` 確認 **V156 三機「經典純標」NERV** 與 **V162 `戰術網格`／`流光極光`** 橫豎屏效果通過。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.162 (33462) — 2026-12-23
- **戰術網格構圖與掃描光帶精修（`FIX-183`）**：
  - 掃描拖尾收窄柔化為 `max(58f, h*0.085f)` 三段漸隱（`alpha 0→14→34`），前緣線收細至 `1.4px`（`alpha 76`）。
  - 中央雙環脈衝雷達圈圓心改為自適應（豎屏 `h*0.255f` 對齊唱片中心、橫屏 `h*0.42f`）。
  - 豎屏頂角 L 型取景框下移至 `h*0.052f`，避開狀態欄遮擋。
- 實拍（`1000211823.jpg`／`1000211824.jpg`）確認 `EVA-01` 經典純標與「流光極光」觀感佳；**AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.161 (33461) — 2026-12-23
- **流光極光與戰術網格視覺精修（`FIX-182`）**：
  - **流光極光**：加入 HSV 飽和度與亮度提昇，三段式柔光漸變光斑 alpha 提至 `215/198/150`，擴大漂移軌道並縮短至 `6.5s` 週期，流動感明顯且邊緣暗角護住歌詞對比。
  - **戰術網格**：升級為細副網格＋主分區網格雙層結構、中央脈衝雷達雙環、頂角 MAGI 取景 L 框，並為掃描光帶加上 `1.8px` 銳利前緣掃描線（`6s` 週期）。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**；`carLite` 維持鎖死 `0=柔光模糊`。

## 3.33.160 (33460) — 2026-12-23
- **全量包三模式背景氛圍實驗套裝（`FIX-181`）**：
  - `PlaybackPrefs` 新增 `KEY_AMBIENT_STYLE`（`0=柔光模糊`、`1=流光極光`、`2=戰術網格`），`carLite` 包固定返回 `0` 零風險。
  - `EvaThemeViews` 於 `32×32` 採樣時同步提取封面主色＋輔色（雙色），並實作三套純 Canvas 背景：`柔光模糊`（疊加輕微徑向暗角）、`流光極光`（3 團封面雙色慢速漂移光斑）、`戰術網格`（雙色暈染＋MAGI 座標網格＋掃描光帶）。
  - `MainActivity` 僅在 `full` 包的 `07 // 封面氛圍模糊底` 下方顯示 3 顆即時切換按鈕，供手機實測後決定保留或精修。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.159 (33459) — 2026-12-23
- **模糊底換色流暢度精修（`FIX-180`）**：
  - `EvaThemeViews` 模糊底由 `48×48` 改為 `32×32`（像素與計算量減少 **55.6%**），柔光氛圍保持不變。
  - 新增 12 項 LRU 記憶體快取（約 **48 KB**，以 `Bitmap.getGenerationId()` 為鍵），重複封面、循環播放與上一首切換 **0ms 命中零重算**。
  - 新增 `200ms` 新舊模糊圖交叉淡入淡出（Crossfade），消除異步計算晚 1～3 幀的硬跳色感；`releaseAmbientBlur()` 改為安全置空引用避免 recycle 快取中點陣圖。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.158 (33458) — 2026-12-23
- **全量包隱藏並禁用車機輕量模式（`FIX-179`）**：
  - `app/build.gradle` 新增 `BuildConfig.HAS_CAR_LITE_MODE`（`full = false`、`carLite = true`）。
  - `MainActivity` 設定頁 `SECTOR 01 // 系統與終端行為` 數量文案動態顯示 `3項`（`full`）/ `4項`（`carLite`），`04 // 車機輕量模式` 與 `↳ 喚醒時自動拉回主介面（熄火重啟）` 僅在 `carLite` 包呈現。
  - `PlaybackPrefs.isCarLiteMode()` 與 `isWakeBringToFront()` 在 `full` 包直接返回 `false`，避免跨包偏好殘留或手機端誤註冊 `ACTION_SCREEN_ON` 監聽。
- V157 異步 48×48 模糊底與切歌 AT 力場延後觸發於雙 flavor 均完整保留；**AT FIELD 三套樣式文件與 13 篇敘事作品零改動**。

## 3.33.157 (33457) — 2026-12-23
- **修復車機輕量模式下切歌 AT 力場被卡頓吞掉（`FIX-177`）**：
  - `EvaThemeViews.setAmbientBlurSource()` 的 48×48 兩次模糊與 HSV 主色提取移至單執行緒守護池 `lcl-ambient-blur` 異步計算，並加入 `ambientBlurGen` 世代守衛，切歌不再卡住主執行緒。
  - `MainActivity` 切歌 UI 回呼將 `discView.triggerAtTrackSwitchDeploy()` 延後至 `updateAudioSpecPills`、`setCoverBitmap`、`sendCoverOverrideToService`、`applyLyrics` 與 `maybeShowEggQuote` 之後透過 `discView.post(...)` 觸發。
  - `triggerAtTrackSwitchDeploy()` 啟動當下即繪製首幀（`atFieldProgress = 0.02f` + `invalidate()`），車機輕量模式（`minFrameIntervalMs >= 30L`）動畫時長由 `460ms` 放寬至 `600ms`。
- **喚醒拉回主介面子開關獨立化（`FIX-178`）**：
  - 設定頁 `04 // 車機輕量模式` 下方「↳ 喚醒時自動拉回主介面（熄火重啟）」（`KEY_WAKE_BRING_TO_FRONT`）維持常顯，關閉車機輕量模式不再隱藏或強制關閉。
  - `PlayerService` 的 `scheduleBringMainActivityToFront()` 改為獨立判斷 `isWakeBringToFront()`；`syncScreenWakeReceiverRegistration()` 與 `screenWakeReceiver` 改判斷 `isCarLiteMode() || isWakeBringToFront()`。
- **AT FIELD 三套樣式文件與 13 篇敘事作品零改動**；`V146` 5 項聯動與 `V156`／`V157` 實機測試維持誠實 `PENDING`。

## 3.33.156 (33456) — 2026-12-23
- **「原作三人」重做為「經典純標」（`FIX-176`）**：
  - 刪除舊版 `nerv_pilot_unit00.webp`、`nerv_pilot_unit01.webp` 與 `nerv_asuka_logo.webp`，程式碼零殘留引用。
  - 新增三枚官方無字版 SVG（`1000211788.svg` 去底字）純享主題漸變徽標：`nerv_classic_unit00.webp`（`22864 B`，蒼藍）、`nerv_classic_unit01.webp`（`23492 B`，紫綠雙色）、`nerv_classic_unit02.webp`（`22402 B`，紅蓮琥珀），附高光內描邊與柔和外發光。
  - **全量徽標輕量化**：6 枚新徽標（經典純標＋三機專屬 `nerv_unit_00/01/02.webp`）統一壓縮為 `280×262` RGBA WebP（`q=85, alpha=90`），總體積由 `264.1 KB` 降至 **`134.0 KB`**（省 `130.1 KB` / `49.3%`），解碼記憶體降為約 `44%`。
  - 設定面板 `SECTOR 02 // 10` 左側文案同步改為 **`經典純標`**，右側 **`三機專屬`** 保留 V155 已驗收定稿。
- **基線轉正**：V155（`FIX-175`）三機實機截圖與死海文書 `CRC32 C5DFC82D` 驗收通過轉正。
- **AT FIELD 保護邊界與 13 篇敘事作品零改動**。

## 3.33.155 (33455) — 2026-12-23
- **三機專屬 NERV 徽標定稿替換（`FIX-175`）**：刪除舊版機甲圖 `nerv_unit_00/01/02.webp`，替換為官方無字 SVG 遮罩（`1000211788.svg` 去底字，`420×393` RGBA）× `1000211035.png` 基準人設的定稿三枚徽標（`v7d`）：
  - `EVA-00 蒼藍` → 鯨魚娘（`v7b` 右移）：完整半眯眼 `:3` 表情、女仆發帶與深海光束延伸進 `R` 與下半葉。
  - `EVA-01 懸浮` → 哈基米貓娘（`0.96x`）：雙貓耳、丸子頭、四角星髮飾與笑眼，星空露肩裙與紫綠極光延伸進 `RV`。
  - `EVA-02 紅蓮` → 白龍娘（`0.94x`）：奶白銀髮色、紅橙漸變彎角（三倍速概念）、`O O` 空白圓眼流口水表情、梅花流蘇與火焰速度線延伸進 `RV`。
- 原作三人（`nerv_pilot_unit00/01`、`nerv_asuka_logo`）暫定保留未動。
- **AT FIELD 保護邊界零改動**（`AtFieldRenderer` / `ClassicAtFieldRenderer` / `BreachAtFieldRenderer`），13 篇敘事作品零改動。

## 3.33.154 (33454) · 2026-12-23 · 源码候選／待構建與實機驗收
- 新增右上角 **NERV 徽標雙系列聯動**（`FIX-174`）：
  - 沿用原 `nerv_asuka_logo.webp`（`420×393` RGBA）的半葉＋襯線字遮罩，補齊 5 枚同規格透明 WebP（`nerv_pilot_unit00`、`nerv_pilot_unit01`、`nerv_unit_00`、`nerv_unit_01`、`nerv_unit_02`），原版明日香徽標完整保留；暗底加入主題色漸變提亮，確保三主題下 `N E / R V` 字樣清晰。
  - `PlaybackPrefs` 新增 `KEY_NERV_BADGE_MODE`（默認 `0 = 原作三人`、`1 = 三機專屬`）；設置頁 `SECTOR 02` 擴充至 `10項`，新增 `10 // 右上角 NERV 徽標（即時切換）`。
- 依訓練員確認「驗收通過」，將 **V153**（`FIX-173`）正式轉正。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.153 (33453) · 2026-12-23 · 三主題 2.0 穩定基線收口（含修復日誌排版統一）
- 統一 `DeadSeaScrollsDialog.java`（`full` 味）「修復日誌」卡片排版對齊「版本迭代」：全寬標題 → `[狀態徽章] 版本號` → 詳情正文，消除左窄欄擠壓折行（`FIX-173`）。
- 依實機驗收截圖與「整體滿意」確認，將 **V148–V152**（`3.33.148`–`3.33.152`）及 **`FIX-162`–`FIX-172`** 正式轉正為穩定基線狀態。
- 未單獨回報之 `V146` CarLite 5 項聯動維持誠實待驗；右上角明日香 NERV 徽標依指示留待下次討論。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.152 (33452) · 2026-12-23 · 源码候選／待構建與實機驗收
- 推進三主題 2.0 第五階段（死海文書與通知欄令牌統一 + 實機截圖細節精修）：
  - `DeadSeaScrollsDialog.java`（`full` 味）外殼底色、邊框、標題色與分隔線改由 `UiThemeSpec.of(uiTheme)` 統一讀取；`notification_player_car.xml` 背景改為中性深曜黑 `#0B0D12`（三機協調、API 22 安全）。
  - 依 V151 三機實機截圖精修：
    - `EVA-01` 底欄與 4 顆按鈕描邊提亮至 `argb(175,132,86,224)`，與 `EVA-00`/`EVA-02` 齊平；進度條接入 `UiThemeSpec.UNIT_01` 紫→綠漸變。
    - `EVA-01`/`EVA-02` 唱片外沿新增極細暗色分隔環，並微提鏡面反光弧透明度（`150`/`155`）。
    - 豎屏選中歌詞左右 padding 對稱調整為 `dp(18)`，優化兩行折行時的視覺居中。
  - 右上角明日香 NERV 徽標依指示暫緩改動。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.151 (33451) · 2026-12-23 · 源码候選／待構建與實機驗收
- 推進三主題 2.0 第四階段（歌詞高亮雙色斜切主條修復 + `EVA-00 蒼藍` 精修）：
  - 依 V150 實機截圖反饋，移除 `SlantedLyricBarDrawable` 頂邊突兀斷頭橫線（`edgePaint`），消除與上方分割線的視覺衝突。
  - 左側斜切主條改用緩存式豎向雙色 `LinearGradient`（按 `w/h/accentColor/secondaryBarColor` 緩存，零每幀分配）：`EVA-01` 紫→綠、`EVA-02` 琥珀橙→紅、`EVA-00` 冷白→冰藍；緊急／夜航模式保持單色。
  - 精修 `UiThemeSpec.UNIT_00` 深藍冷白秩序感配色（`panelFill = argb(214,6,13,24)`、`panelStroke = argb(176,118,198,242)`、`mutedText = rgb(168,194,214)`、`pillInactiveFill = rgb(8,18,32)`）。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.150 (33450) · 2026-12-23 · 源码候選／待構建與實機驗收
- 推進三主題 2.0 第三階段（三機唱片光暈 2.0 + `EVA-02 紅蓮` 精修）：
  - `EvaThemeViews.LclSyncTurntableView` 新增零每幀分配、零 `BlurMaskFilter` 的緩存式 `RadialGradient` + `SweepGradient` 唱片光暈 2.0（按 `cx/cy/outerR/themeMode/emergencyMode` 緩存）：
    - `EVA-01 懸浮`：深紫黑底暈 + 紫綠雙旋相干光帶 + 對角淡白鏡面高光弧。
    - `EVA-02 紅蓮`：暗炭紅底暈 + 不對稱橙紅余燼甩尾光弧 + 暖白鏡面高光弧。
    - `EVA-00 蒼藍`：低飽和深藍底暈 + 極窄冷白精密雷達掃掠 + 冷白全圓細邊框。
    - 緊急模式平滑切換暗紅；完全複用既有旋轉角驅動，暫停與 CarLite 模式下零額外後台重繪。
  - 精修 `UiThemeSpec.UNIT_02` 黑紅橙層次（避免大面積純紅），並在 `MainActivity.applyLyricRowStyle()` 為非緊急／非夜航 `EVA-02` 當前歌詞高亮條啟用琥珀橙頂邊速度線。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.149 (33449) · 2026-12-23 · 源码候選／待構建與實機驗收
- 推進三主題 2.0 第二階段（`EVA-01 懸浮` 精修 + 死分支清理）：
  - 清理 `MainActivity.java` 多處恆為 `true` 的硬編碼 `isFloat` / `magi3` 死分支（`applyUiTheme`、`applyCombatAndEmergencyState`、`trackTitleView` 與 `applyLyricRowStyle` 參數簽名精簡），移除不可達路徑。
  - `applyUiTheme()` 改為直接消費 `UiThemeSpec.of(currentUiTheme)` 的 `primary`、`panelFill`、`panelStroke` 與 `roundPlayButton` 令牌。
  - 精修 `UiThemeSpec.UNIT_01` 紫綠能量平衡（`panelFill = argb(198,10,9,20)`、`panelStroke = argb(168,138,92,232)`、`mutedText = rgb(162,154,194)`）。
  - `EvaThemeViews.SlantedLyricBarDrawable` 新增零每幀分配的可選頂邊髮絲線 `edgePaint`，非緊急／非夜航模式下僅對 `EVA-01` 繪製柔和紫色上沿微光（`argb(140,148,74,255)`）。
- AT FIELD 三套樣式文件與 V138 `drawAtAbsoluteBarrier` 位元組零改動；13 篇敘事作品零改動。

## 3.33.148 (33448) · 2026-12-23 · 源码候選／待構建與實機驗收
- 啟動三主題 2.0 基礎階段（註：`V147` 為純只讀源碼審查與資產盤點里程碑，無代碼包）：
  - 新增不可變 `UiThemeSpec.java` 令牌契約（統一背景、面板、主副強調色、未選中藥丸色與進度條雙色，零每幀分配）。
  - 設置頁主題按鈕顯示順序固定調整為 `EVA-00 蒼藍` → `EVA-01 懸浮` → `EVA-02 紅蓮`；通過 `DISPLAY_ORDER = {1, 2, 0}` 與持久化 ID 完全解耦，升級用戶既有主題偏好零錯位，首次安裝默認仍為 `EVA-01 懸浮`（ID=`2`）。
  - 緩存 `EvaThemeViews.java` 三處繪製熱路徑漸變 Shader（`SlantedLyricBarDrawable` 按寬度+主色緩存、`FloatingSlantSeekBarDrawable` 雙色漸變緩存、`EmergencyAlertOverlayView` 徑向漸變按尺寸緩存），消除繪製期分配與切主題殘影隱患。
- AT FIELD 三套樣式（`AtFieldRenderer` / `ClassicAtFieldRenderer` / `BreachAtFieldRenderer` / V138 `drawAtAbsoluteBarrier`）與 13 篇敘事作品零改動。

## 3.33.146 (33446) · 2026-12-23 · 源码候選／待構建與實機驗收
- 修復車機輕量模式（CarLite）聯動遺漏：`SECTOR 02` 的 `08 // 切歌自動展開 AT 力場` 納入 `PlaybackPrefs` CarLite 快照（`KEY_CAR_LITE_PREV_AT_AUTO`），開啟輕量模式時自動同步關閉為 `OFFLINE`，關閉時按原快照狀態恢復，並支援輕量模式期間手動切換同步更新快照。
- 開啟／關閉車機輕量模式時即時同步 `uiAnimationsEnabledCached`、`uiRuntimeFlagsInitialized` 並呼叫 `discView.resetAtField()`，消除緊接切歌時可能的狀態同步延遲。
- 所有 AT 力場渲染器、設置頁獨立編號與 13 篇敘事作品零改動。

## 3.33.145 (33445) · 2026-12-23 · 源码候選／待構建與實機驗收
- 修復設置頁跨折疊區全局編號碰撞問題：改為各折疊區塊內部獨立從 `01` 起編，後續任何單一區塊增刪子項不再影響其他區塊編號。
  - `SECTOR 01`（4 項）：保持 `01`–`04`。
  - `SECTOR 02`（9 項）：`05`–`13` 改為 `01`–`09`。
  - `SECTOR 03`（6 項）：`12`–`17` 改為 `01`–`06`（含同步偏移格式化字串）。
  - `SECTOR 05`：`18` 改為 `01`。
- 所有 AT 力場渲染器、`PlaybackPrefs` 與 13 篇敘事作品零改動。

## 3.33.144 (33444) · 2026-12-23 · 源码候選／待構建與實機驗收
- 新增 `AtFieldRenderer` 統一介面與狀態常數單一來源（`AT_IDLE`–`AT_AUTO_DEPLOY` 與樣式槽位），`ClassicAtFieldRenderer`（僅加介面宣告，繪製數學零改動）與 `BreachAtFieldRenderer` 統一實現；`EvaThemeViews` 保留 V138 `drawAtAbsoluteBarrier` 零改動與異常回退。
- `BreachAtFieldRenderer` 四項精修：跨縫張力細絲（`0.18–0.46` 隨間距拉伸並逐條崩斷）、掰開力量過沖回彈曲線（約 `4.2%` 過沖）、五層八邊形剪切微滯後（外先內後最高約 `14%` 視差）、裂尖細針高光（蓄力與展開前段）。
- 單 Canvas、API 22 安全、零粒子／零模糊／零每幀分配；13 篇敘事作品零修改。

## 3.33.143 (33443) · 2026-12-23 · 源码候選／待構建與實機驗收
- 擴展 AT 力場樣式為三槽位架構：`PlaybackPrefs` 新增 `AT_FIELD_STYLE_BREACH = 2`（範圍 `0..2`），`EvaThemeViews` 增加獨立 `BreachAtFieldRenderer` 調度與 `try/catch` 安全回退，保護既有 `0 = 絕對屏障`（V138）與 `1 = 經典力場`（V142）零改動。
- 設置頁 `SECTOR 02` 第 13 項改為三顆緊湊中文短名按鈕：「`絕對屏障` / `經典力場` / `撕裂突破`」（Toast 保留中英全名對照），確保窄屏與 `1024×600` 橫屏單行整齊排布。
- 新增獨立 `BreachAtFieldRenderer.java`：沿約 `-15°` 輕微斜軸進行雙瓣錯位剪切撕裂（`clipPath` 互補半平面裁切、5 層指數透視八邊形走廊、受壓琥珀紅裂緣與暖白切割內芯、峰值瞬時微色散），單 Canvas、API 22 安全、零粒子／零模糊／零每幀分配。
- `ClassicAtFieldRenderer.java` 與 V138 `drawAtAbsoluteBarrier` 繪製邏輯零改動；13 篇敘事作品零修改。

## 3.33.142 (33442) · 2026-12-23 · 源码候選／待構建與實機驗收
- 指數透視走廊縱深：`ClassicAtFieldRenderer.java` 將 5 層正八邊形半徑比例調整為外寬內密（`1.00 / 0.72 / 0.51 / 0.37 / 0.27`），拉開立體走廊般的縱深感。
- 直邊玻璃切面掠光：於保持與干涉期（`0.30–0.84`），在最外兩層的筆直八邊形邊緣滑過細亮暖白高光段（對稱錯峰），保持直線銳利、無波浪與粒子。
- 瞬時光學微色散：僅在徑向脈衝峰值期讓外層深琥珀光暈微向外偏（`+1.25dp`）、細亮暖白內芯微向內偏（`-0.90dp`）並帶極細琥珀紅邊緣色散，零每幀分配。
- V138 `ABSOLUTE BARRIER` 與既有互動／切換器文件位元組零改動。

## 3.33.141 (33441) · 2026-12-23 · 源码候選／待構建與實機驗收
- 參考 TV 第 19 話力天使名場面重寫 `ClassicAtFieldRenderer.java`：移除 V140 不協調的圓形弧線、正弦波浪擾動、八段虛線切塊、隨機偏心視差與浮動頂點圓點，改為統一、銳利的 5 層同軸 22.5° 正八邊形光學輝光帶。
- 採用四通道無模糊光學輝光帶（寬幅淡琥珀光暈 → 中層橙金帶 → 銳利結構邊 → 細亮暖白內芯）與乾淨低透明空間膜層間隔，零每幀分配，API 22 安全。
- 四階段演化：`0.00–0.36` 由內而外俐落展開、`0.36–0.62` 穩定保持、`0.62–0.80` 由外而內徑向壓力脈衝、`0.80–1.00` 逐層乾脆退場。
- V138 `ABSOLUTE BARRIER` 與既有互動／切換器文件位元組零改動；未實現手撕／侵蝕等特殊機制。

## 3.33.140 (33440) · 2026-12-23 · 源码候選／待構建與實機驗收
- `CLASSIC` 五層空間視差重構：獨立的 `ClassicAtFieldRenderer.java` 改為 5 層交替結構（橙色干涉邊界與近透明折射膜層），每層具備獨立中心視差偏移與運動相位，不再是同心圓盾牌。
- 非均勻干涉邊界與輕量折射膜層：預採樣 64 點單位八邊形並疊加諧波擾動，分 8 段動態調製亮度與線寬；膜層採極低透明度光暈與錯位暖白／琥珀折射細弧（單 `Canvas`，零粒子、零模糊、零截圖重採樣、零每幀分配）。
- 連續四階段物理演化：`0.00–0.38` 力場顯現、`0.38–0.62` 絕對防禦克制保持、`0.62–0.80` 逐層滯後干涉波、`0.80–1.00` 非對稱缺口斷開崩解。
- V138 `ABSOLUTE BARRIER` 與既有互動／切換器文件位元組零改動；侵蝕突破／反轉／Anti-AT FIELD 等特殊機制保持未實現狀態。

## 3.33.139 (33439) · 2026-12-23 · 源码候選／待構建與實機驗收
- 新增設置項「`13 // AT 力場樣式（即時切換）`」（`SECTOR 02` 更新為 `9項`）：預設 `0 = ABSOLUTE BARRIER`（完整保留 V138 原始實現），第二項 `1 = CLASSIC`（獨立渲染器插槽），切換時自動重置當前動畫狀態。
- 新增獨立 `ClassicAtFieldRenderer.java`：獨享私有 `Paint`、`Path` 與三角函數查表，與 V138 `ABSOLUTE BARRIER` 零共享可變狀態；異常時自動安全回退至 V138 默認路徑。
- `CLASSIC` 初版骨架採用橙色干涉邊界與近透明空間膜層交替排列、層間運動相位差、展開後短暫保持與逐層失穩消散；單 `Canvas`、無粒子／模糊／OpenGL。
- V138 `ABSOLUTE BARRIER` 原始繪製邏輯零改動；13 篇敘事作品零修改。

# Changelog

## 3.33.192 (33492) — 2026-12-29
- 非經典模式下設定抽屜改為底部平滑滑入／滑出（320ms 開／220ms 收），與底欄上劃手勢方向一致。
- 統一抽屜頂欄新增 `⚙` 設定快捷按鈕。
- 將「當前播放來源」狀態條移至 Tab 下方共用，「出擊序列」與「精選檔案」兩頁皆顯示。
- 橫屏非經典模式清空頂欄後，左側封面圓盤放大約 14% 並微幅上移保持視覺平衡。


## 3.33.191 (33491) — 2026-12-29
- 非經典外圈材質（`ringStyle` 1/2/3）清空頂欄左右 LOGO 與 `NERV`，新增底欄上劃手勢開啟設定頁（避開底部 28dp 系統手勢條）。
- 豎屏播放清單抽屜統一為置中懸浮圓角大卡，移除內層 `drawerPanel` 藍色斜切套娃框。
- 新增 `makeRingMatchedChipDrawable()`，統一抽屜內所有 Tab、按鍵、來源條與 `SECTOR` 摺疊列材質。
- 統一「出擊序列」與「精選檔案」標題列內距、字號與按鍵間距，來源條鎖回當前機體主色。


## 3.33.190 (33490) — 2026-12-29
- 同步合入 `V189_fixed`：`applyCombatAndEmergencyState()` 補齊 `ringStyle` 與 `uiDp` 局部變數。
- 頂欄 LOGO 與 `NERV` 徽標隨 `ringStyle` 聯動（0 經典斜切／1 液態玻璃雙托／2 懸浮光暈純淨去框／3 冷冽陶瓷雙托，皆無中間橫線）。
- 抽屜樣式隨 `ringStyle` 聯動圓角與材質邊框；展開時背景主播放器輕微景深退後；豎屏播放清單抽屜支援頂部拖拽條下滑關閉。
- 移除主介面長按歌名編輯曲目資訊，保留清單內長按編輯入口。


## 3.33.189 (33489) — 2026-12-29
- 修復底部左側 `btnCombat`（「通常待機」）在切換非經典材質時仍殘留斜切機甲框的問題，統一接入 `makeRingMatchedButtonDrawable()`。
- 非經典外圈材質（`ringStyle` 1/2/3）隱藏內圈經典機甲分段弧線與快速約束環，讓圓環外觀更純淨。
- 精修「液態玻璃」外環（收窄至 3.2dp 高透折射邊）與「冷冽陶瓷」外環（6.5dp 亮白階梯釉面 + 內凹陰影線），拉開兩者材質區別。
- 加深「液態玻璃」與「冷冽陶瓷」播放鍵底色（深色半透玻璃 / 深色陶瓷配亮白瓷邊），提升白色暫停/播放圖示對比度。


## 3.33.138 · V137.1 ABSOLUTE BARRIER 視覺精修
- 六邊形膜面改為從唱片中心隨八邊形邊界向外揭示，不再整屏瞬間出現。
- 屏障雙層邊界與膜面同步擴張，補足約 200ms 全屏穩定展示，再交接歌詞。
- 保留 V137 手勢、切歌開關、單一 Canvas 核心與 API 22 輕量渲染原則。

## 3.33.137 (33437) · 2026-12-23 · ABSOLUTE BARRIER 視覺升級
- 將 AT 全屏展開由雙線八邊形擴散改為雙層屏障邊界，加入八頂點依序傳能與稀疏六邊形膜面。
- 加入 CORE IGNITION → BARRIER EXPANSION → HEX MEMBRANE → FIELD STABILIZATION 四段式視覺，尾段再交接歌詞頁。
- 六邊形網格 Path 僅在 View 尺寸變化時預建；沿用單一 Canvas／ValueAnimator，不引入第二 View、執行緒、OpenGL、FFT、粒子或模糊。
- 全屏展開時長調整為 680ms；切歌自動展開保持原有四層非跳轉行為，原手勢狀態機不變。
- V136 已由 TRAINER 驗收通過；13 篇故事正文零修改。

## 3.33.136 (33436) · 2026-12-23 · 已通過（TRAINER 驗收）
- 修復 `MainActivity.setPortraitLyricsExpanded()` 使用未定義 `portrait` 識別符的編譯阻斷，改用既有 `isPortraitUi`。
- 統一 AT 長按計時：從首次 `ACTION_DOWN` 的 `elapsedRealtime()` 起算，IDLE／RIPPLE／ARMED 使用同一個 `550ms` 閾值；補足 ACTION_UP 恰逢最後一個計時 tick 時的完成判定。
- 修正短按事件路由：有效短按透過 `performClick()` 進入同一點擊／無障礙語義；ARMED 短按直接部署，長按才蓄力。
- 動效總開關關閉、CarLite 關閉動效、切歌、Activity `onPause()` 時立即清理 AT 狀態，避免舊動畫殘留。
- 切歌採最新曲目事件優先：新曲目立即使舊動畫世代失效，不再由 220ms 防抖提前返回而留下舊動畫。
- 全螢幕八邊形終點半徑改按唱片中心至四角的最大距離計算，並補償正八邊形方向支撐半徑，避免對角覆蓋不足。
- 全螢幕性能統計改為在 `LclSyncTurntableView.onDraw()` 記錄實際 Canvas 繪製間隔，不再把 ValueAnimator 更新回調數量冒充實際幀數。
- 文檔與死海文書同步至 V136；13 篇敘事作品正文未修改。V136 已由 TRAINER 確認驗收通過。

## 3.33.135 (33435) · 2026-12-23 · 已通過（TRAINER 驗收）
- 一按到底蓄力手感：在 `IDLE`／`RIPPLE` 態按下後掛載約 `160ms` 自動蓄力任務；輕點仍走 `320ms` 漣漪與 `6s` 靜態待命，一直按住不鬆則無縫銜接 `550ms` 蓄力、震動與全螢幕展開；待命態按下保持 `0ms` 即時蓄力。
- 提示文案外置居中：「長按展開 // HOLD」移至轉盤外框外側（`cy + outerR + 24dp`，空間不足翻至上方）並強制居中對齊，不再遮擋封面與中心動效。
- 橫豎屏動態無障礙：`applyOrientationLayout()` 動態切換 `discTapZone` 無障礙文案（豎屏 AT 力場說明／橫屏播放或暫停），新增 `deployAtFromArmed()` 支援待命態無障礙點擊進入全螢幕歌詞頁。
- 切歌自動展開開關：於 `SECTOR 02`（更新為 `8項`）新增「`12 // 切歌自動展開 AT 力場`」（預設關閉）；開啟時切歌觸發經典四層八邊形非跳轉展開（`AT_AUTO_DEPLOY`），關閉時保留 `resetAtField()` 安全清理。13 篇敘事作品零修改。

## 3.33.134 (33434) · 2026-12-23 · 源码候選／待構建與實機驗收
- 互動架構復用：保留唯一 `MATCH_PARENT × MATCH_PARENT` 的 `LclSyncTurntableView`（無新增 Overlay、第二繪製核心或執行緒），新增 `IDLE`／`ARMED`／`RIPPLE`／`CHARGING`／`CONTRACTING`／`DEPLOYING`／`HANDOFF` 七態互動；`ARMED` 態純靜態繪製且 `6s` 無操作自動消散。
- 單調時鐘手勢與無障礙：以 `elapsedRealtime()` 計算約 `550ms` 長按蓄力、`320ms` 雙層八邊形漣漪與 `220ms` 取消回縮；補齊 `ACTION_CANCEL`、`touchSlop`、多指、暫停與橫豎屏清理；保留 `performClick()` 與無障礙提示，僅蓄滿觸發單次 `LONG_PRESS` 觸覺回饋。
- 效能與節流守衛：常規與車機輕量模式維持 `30ms` 節流，僅一次性 `DEPLOYING` 全螢幕展開臨時使用 `postInvalidateOnAnimation()` 並精簡為兩層八邊形（關閉徑向線、僅留頂點高光），結束後立即恢復節流並輸出實際幀間隔、平均 FPS 與最大幀耗時日誌。
- 原功能隔離：移除切歌自動完整展開改為重置；保留唱片旋轉、封面更新、長按歌名／播放列表編輯與提示；動效總開關關閉時單擊直進歌詞頁；以 `atGeneration` 阻止過期回調誤跳轉。13 篇敘事作品零修改。

## 3.33.133 (33433) · 2026-12-23 · 源码候選／待構建與實機驗收
- AT 力場展開視覺升級：第 `0` 層新增雙線光學內芯高光（不開 `BlurMaskFilter`），前兩層新增 `8` 頂點稜角亮芒與高光點，前 `16%` 加入短促中心爆發閃光，緩動調整為 `DecelerateInterpolator(2.2f)`。
- AT 力場性能優化：靜態常數配色陣列消除每幀 GC，預建單位正八邊形 `Path` 與 `cos`/`sin` 查表，繪製改用 `canvas` 變換省去每幀 32 次三角函數。
- 節流與觸發守衛：復用 `minFrameIntervalMs`（車機輕量模式 `30ms`／常規 `15ms`）節流更新；新增 `isShown()` 與視窗可見性判斷及 `220ms` 切歌防抖冷卻。
- 配色維持經典橙金／緊急紅橙（機體色微聯動待定）；驗證僅源碼與 `verify-archive.py` 靜態檢查通過。

## 3.33.132 (33432) · 2026-12-23 · 源码候選／待構建與實機驗收
- `MagiArchiveStore` 新增非同步狀態機（`NOT_LOADED`／`LOADING`／`READY`／`ERROR`）、單執行緒後台載入器與 `LOADING` 請求合併，將 JSON 讀取、解析與完整 `MAGI_ARCHIVE_V3` CRC32 校驗移出主執行緒，並建立執行緒安全的進程級已驗證快取（失敗不快取、不持有 Context／Dialog）。
- `DeadSeaScrollsDialog` 改為立即顯示視窗與載入中卡片，校驗失敗顯示明確錯誤與「重試校驗」按鈕；手動「檔案校驗」按鈕改走 `verifyAsync()` 背景重算；補齊視窗關閉、快速重開、載入中切欄等生命週期守衛，並記錄 `SystemClock.elapsedRealtime()` 分階段耗時日誌。
- 強化欄位按需懶渲染：切換欄位時釋放離場欄位 View 樹，僅建置當前活動欄位，並以 `tabScrollY[]` 按欄位 ID 保留滾動位置；故事解鎖狀態與 13 篇敘事作品零修改。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；實機耗時對照待執行（`NEED DEVICE`）。

## 3.33.131 (33431) · 2026-12-23 · 源码候選／待構建與實機驗收
- 修復 `PlayerService.attemptAutoResume()` 面對 `prepared` 但暫停且非使用者暫停的播放器時直接回傳 `true` 的缺口，改為呼叫 `requestFocusAndStart()` 並回傳真實 `isPlaying()`。
- 加固手動封面選取：`takePersistableUriPermission()` 授權失敗時自動回退複製至應用私有目錄（上限 `8 MiB`），兩者皆失敗則明確提示未鎖定。
- 修正 `TrackMetaOverrideStore.save()` 檢查 `insertWithOnConflict()` 回傳行號（`rowId != -1L`）。
- 修正 `docs/SIGNING_AND_SECRETS.md` 矛盾的舊 V70 簽名說明，並對齊 `README.md` 統計數字、`docs/BUILD_AND_RELEASE.md` 最新版號與 `./gradlew`；修正第 13 篇故事 6 處誤混簡體字形。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實車驗收待執行。

## 3.33.130 (33430) · 2026-12-23 · 源码候選／待構建與實機驗收
- 將 `CLEAR_QUEUE`、`PURGE_FAV`、`PURGE_SCROLLS`、`PURGE_LRC` 四處殘留的日文「`強制実行`」確認按鈕統一改為繁體中文「`立即執行`」。
- 歌曲資訊與封面編輯彈窗的「`恢復預設`」按鈕接入非常事態警告（`RESET_TRACK_META`），避免誤觸清除本地標籤覆寫與手動鎖定封面。
- 重排設定頁分區：`SECTOR 01`「系統與終端行為」（`4` 項）與 `SECTOR 02`「外觀與動力渲染」（`7` 項），序號重編為 `01`–`11`。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實車驗收待執行。

## 3.33.129 (33429) · 2026-12-23 · 源码候選／待構建與實機驗收
- 修正設定項 `07` 過時文案：「`LCL 同步環與諧波渲染`」改為「`LCL 同步環與歌詞動效`」。
- 修正設定項 `11` 過時文案：「`封面映像模式（預設：三機彩蛋 20%）`」改為「`封面顯示模式（手動鎖定優先）`」，並移除設定區過時註釋標記。
- 批量下載歌詞確認彈窗（`BATCH_LRC`）按鈕由日文「`強制実行`」改為繁體中文「`立即執行`」。
- 優化 `01`、`02`、`09`、`10`、`12`、`13`、`14`、`15`、`17` 及 `SECTOR 03`／`04` 標題，保留 EVA 風格同時讓實際功能更直覺易懂。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實車驗收待執行。

## 3.33.128 (33428) · 2026-12-23 · 源码候選／待構建與實機驗收
- 新增 `PlayerService.dispatchAutoResume()` 統一收口 `sticky_null_intent`、`boot_completed`、`media_mounted_retry` 與 `screen_on_car_lite` 四條服務內入口（保留廣播接收器端輕量預檢以防無謂喚醒 `:playback`）。
- 喚醒與拉回前台防抖全面改用單調時鐘 `SystemClock.elapsedRealtime()`（各 `5s` 冷卻），免疫車機 GPS／NTP 校時回跳。
- U 盤掛載重試由 `4×1.5s`（`6s`）改為遞增退避 `{1.5s, 2s, 3s, 4s, 5s}`（共 `15.5s`）。
- `scheduleBringMainActivityToFront()` 改用單一 `bringFrontRunnable` 去重並於到期時二次校驗 `userPaused`，`onDestroy()` 補齊取消清理。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實車驗收待執行。

## 3.33.127 (33427) · 2026-12-23 · 源码候選／待構建與實機驗收
- 於「`05 // 車機輕量模式`」下方新增無獨立編號的縮排子開關「`↳ 喚醒時自動拉回主介面（熄火重啟）`」：手機／一般模式預設關閉且隱藏，開啟車機輕量模式時預設開啟並顯示，仍允許單獨關閉。
- `PlayerService` 新增 `scheduleBringMainActivityToFront()`：僅在 `boot_completed`／`screen_on_car_lite` 自動續播成功且子開關開啟時，延遲 `1.5s` 拉回 `MainActivity`（Android 10+ 系統攔截時安全降級不報錯）。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實車熄火重啟驗收待執行。

## 3.33.126 (33426) · 2026-12-23 · 源码候選／待構建與實機驗收
- 歌詞偏移上限由 `±15s` 提升至 `±120s`（統一抽離 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS = 120_000`），覆蓋 MV 劇情前奏／加長版與專輯版歌詞的大幅時間差。
- 設定抽屜歌詞偏移區新增獨立粗調行（`-15s` / `-5s` / `+5s` / `+15s`），保留原有 `-0.5s` / `0.0s` / `+0.5s` 微調行。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實機驗收待執行。

## 3.33.125 (33425) · 2026-12-23 · 源码候選／待構建與實機驗收
- 修復線上歌詞自動搜詞與預填搜尋框丟棄歌手名的問題：新增 `OnlineLyricsHelper.buildSearchQuery(title, artist)`，純歌名查詢未命中時會自動補齊歌手複檢。
- 新增兩段式時長容錯與歌手懲罰權重：首輪維持 `±12s` 嚴匹配，未命中時追加強制「歌名＋歌手同時相容」的 `±45s` 寬時長複檢（覆蓋 MV／加長版如陶喆《暗戀》`04:59` vs `05:16`），寬時長輪次略過 Kugou 伺服器端 `duration` 過濾。
- NetEase／Kugou／QQ 音樂改為檢索前 `10` 條並按分數降序順延嘗試前 `3` 個候選拉取歌詞，避免單條無詞或版權空殼導致整個音源失敗；未命中時顯示具體狀態訊息。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名與實機網路搜詞待驗收。

## 3.33.124 (33424) · 2026-12-23 · 源码候選／待構建與實機驗收
- 新增不動原檔的本地歌曲資訊覆寫（`TrackMetaOverrideStore`）：以 SQLite 儲存可選歌名／歌手／專輯覆寫，兼容 Android 15 分區儲存與車機唯讀 U 盤；支援影片網站雜詞清洗（`BV`／`av` 號、`[Official MV]`、`【4K】` 等）、互換歌名／歌手及儲存後聯動重搜歌詞。
- 正式接通 `CoverRollStore` 既有 `manual_locked`／`manual_cover_uri` 手動封面鎖定閉環：支援系統圖片選擇器鎖定／清除封面（`RGB_565` 降採樣，優先級最高）。
- 主介面長按歌名／轉盤或長按播放清單單曲（改為「編輯歌曲資訊與封面」／「解除編隊」雙選項菜單）即可開啟編輯彈窗。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名、GitHub Actions、API 22 車機與手機實測均未執行。

## 3.33.123 (33423) · 2026-12-22 · 源码候選／待構建與實機驗收
- 專輯轉盤與歌詞掃光幀 pacing 優化：`LclSyncTurntableView.setDiscRotation()` 改用動態 `minFrameIntervalMs` 門控，開啟車機輕量模式鎖 `30 FPS`（`30ms`）、一般／手機模式鎖 `60 FPS`（`15ms`），消除固定 `33ms` 與 60 Hz vsync 的拍頻抖動；`EvaLyricTextView.sweepAnimator` 節流由 `33ms` 調整為 `30ms`。
- 歌詞切行輕量化增量刷新：自 `refreshActiveLyricStyle()` 抽出 `applyLyricRowStyle()` 單行方法並新增 `refreshActiveLyricRows(prevActive, active)`；一般播放切行僅刷新前後 2 行 View，暴走模式與空狀態維持全量刷新。
- 驗證：僅源碼與 `verify-archive.py` 靜態檢查通過；Gradle、R8、正式簽名、GitHub Actions、API 22 車機與手機實測均未執行。

## 3.33.122 (33422) · 2026-12-22 · 源码候選／待構建與實機驗收
- `EvaSeekBarDrawable` 進度軌重構：`SEEK_TACTICAL_WAVE`（聲紋條）替換為 `SEEK_SYNC_CELL_GRID`（同步格，18° 斜切等高電容格）；`SEEK_LASER_RETICLE`（準星線）替換為 `SEEK_DUAL_FIBER`（雙軌，平行雙軌＋亮色臍帶主芯＋虛線暗軌），移除廢棄 `waveHeights`／`ensureWaveHeights()`。
- 死海文書新增第 13 篇獨立故事卡 `SPECIAL-120`《霧散以後，趕上末班船》（原文改為繁體中文儲存，配合 `ZhConverter` 雙模式正確顯示；閱讀 `CLASSIFIED-09` 至底部自動解鎖；既有 12 篇凍結故事零改動）。
- 清理 `DeadSeaScrollsDialog.java` 中被後方單字段覆蓋的 `log07Scroll` 與 `log09Scroll` 冗餘監聽器。
- `PlayerService` 暫停態後台優化：新增 `onTrimMemory()`／`onLowMemory()` 安全釋放 `defaultCoverFallback` 快取；`screenWakeReceiver` 改為僅在開啟車機輕量模式時動態註冊。
- Debug CI（`build-apk.yml`）統一使用倉庫內建 Gradle Wrapper 8.9 並新增 Wrapper 校驗、`aapt2`、`apksigner`、`sha256sum`、`FULL` 包 `verify-archive.py` 及 `CARLITE` 排除 `assets/magi_archive.json` 檢查（先讀完整列表防 `pipefail` SIGPIPE）。
- 驗證：僅源碼／腳本／JSON 靜態檢查通過；Gradle、R8、正式簽名、GitHub Actions、API 22 車機與手機實測均未執行。

## 3.33.121 (33421) · 2026-12-22 · 源码候選／待構建與實機驗收
- 徹底移除遺留且在懸浮座艙布局（`isFloat=true`）長期 `View.GONE` 的 `EvaThemeViews.SpectrumVisualizerView`（171 行）及 `MainActivity.java` 全部 9 處死引用，根除 `triggerCalibrationSweep()` 隱藏態 `33ms` 空轉回呼。
- `.github/workflows/build-apk.yml` Debug 構建改用 `./gradlew`。
- 驗證：靜態源碼與 `verify-archive.py` 通過；Android 編譯與實機驗收未執行。

## 3.33.120 (33420) · 2026-12-22 · 源码候選／待構建與實機驗收
- 修復 `PlayerService` 播放計時器啟停閉環：自動播放、焦點恢復與單曲循環可啟動進度保存／有效聆聽追蹤；暫停、停止及釋放時清除回呼並重置計時基準。
- `MainActivity` 曲目元資料／歌詞／封面回調增加路徑與代際校驗，封面資料庫決策、檔案資訊與 Bitmap 解碼移至現有 I/O Executor。
- 統一 `onResume()` 與播放狀態更新的頻譜可見性保護；批量歌詞檢索改用輕量 title／artist／duration 元資料。
- LibraryScanner 遇到不可讀目錄、列舉失敗或掃描截斷時不執行過期快取清理；播放歷史查詢／寫入採事務，資料庫升級不再 DROP 歷史表。
- 保護既有 `manual_locked` 封面記錄；UI ticker 使用運行設定快取；Debug CI 對齊 FULL／CARLITE 雙產物。
- Release 校驗腳本新增既有正式證書 SHA-256 指紋強制比對，避免接受非預期簽名身份。
- 檢查邊界：跨進程 PlaybackPrefs 未遷移；手動封面選取 UI 未新增；長歌詞虛擬化與死海文書非同步載入延期評估。
- 驗證：本次僅源码及脚本静态检查；Gradle、R8、正式签名、GitHub Actions、API 22 车机和手机实测均未执行。

## 3.33.119 (33419) · 2026-12-22
- 根治前台 CPU 空轉與 120Hz 全螢幕重繪熱點：
  - `MagiDiscView`（轉盤）改為 **局部髒矩形 `invalidate(l, t, r, b)`** + **`33ms`（`~30 FPS`）節流**，且 `View.VISIBLE` 以外直接跳過重繪，重繪像素面積與高刷幀數同步大幅下降。
  - `MainActivity.updatePlayStateUI()` 修復 `spectrumView` 已 `View.GONE` 仍啟動 `33ms` 空轉回呼的隱藏 Bug，不可見時強制呼叫 `stopImmediately()`。
  - `EvaLyricTextView.sweepAnimator` 歌詞掃光動畫節流至 **`~30 FPS`（`33ms`）**。
  - `MainActivity.syncProgressAndLyrics()` 新增秒數／進度條／同步率髒值比對，暫停與數值未變時跳過無效 `setText`/`setProgress`/`setLevel`。
  - 清理 `PlayerService.onCreate()` 殘留的 `listenTrackerRunnable` 首輪無條件排程。
- 死海文書開發歷程（`timeline[]`）補齊 `V110–V118` 里程碑（`37` → `38` 條），並收口 `3.33.118` 為已通過。

## 3.33.118 (33418) · 2026-12-22
- 單倉庫新增 Gradle `productFlavors`（`full` 完整版 / `carLite` 車機精簡版）：共用 `applicationId 'com.lclsound.player'` 與同一正式簽名證書，無縫覆蓋升級。
  - `full` 收納 `DeadSeaScrollsDialog.java`、`MagiArchiveStore.java` 與 `magi_archive.json`（`BuildConfig.HAS_ARCHIVE = true`）。
  - `carLite` 物理剔除全部死海文書代碼與 JSON 資源（`BuildConfig.HAS_ARCHIVE = false`），預設開啟「車機輕量模式（含喚醒續播）」，保留極簡純文字 `運行記錄` 檢視器與銷毀按鈕供車機排障。
- 設定頁整理與邏輯修復：
  - 修復 `05 // 車機輕量模式` 開啟期間手動修改 `06`/`07`/`09` 後關閉 `05` 會被舊快照覆蓋的隱患。
  - 補齊 `11 // 封面映像模式` 編號並將後續條目統一順延為 `01`–`18` 連續無斷檔；移除切主題時冗餘的 `seekBtnsRef[0]` 死代碼；`13 // 自動接入 MAGI 檢索` 關閉時視覺置灰 `14 // LRCLIB`。
- 同步更新 `scripts/verify-archive.py`、`scripts/build-release.sh` 與 `.github/workflows/release.yml` 雙包構建與驗簽流程。

## 3.33.117 (33417) · 2026-12-22
- 於「出擊序列」標題列「追蹤同步」按鈕左側新增極簡 EVA 風格提示文案 `長按2s抹除`（`9.5sp` 低對比等寬字、單行右對齊）：佔用中間彈性留白，窄分屏下僅提示本身省略，不擠壓左側標題或右側「追蹤同步」「解除序列」按鈕。

## 3.33.116 (33416) · 2026-12-22
- 修復全域檢索（`mode == 0`）掃描完成後僅更新瀏覽列表、未自動加入當前播放序列的問題：完成後自動過濾 `svcQueue` 已有曲目與 `loadExcludedQueuePaths()` 排除項，僅將不重複的新曲目透過 `ACTION_APPEND_QUEUE` 寫入播放序列（`PlayerService.appendToQueue()` 服務端二次去重兜底）。
- 補齊 HUD 與 Toast 反饋，明確顯示本次檢索總數、新增數及自動剔除的重複曲數。

## 3.33.115 (33415) · 2026-12-22
- 降低前背景 CPU 佔用：`EvaThemeViews` 將 `MagiHudBackgroundView.emergencyAnimator` 與 `EvaEmergencyAlertBackdropView.stripeAnimator` 全螢幕重繪節流至約 `24 FPS`（`42ms`）；新增 `SpectrumVisualizerView.stopImmediately()` 供 `MainActivity.onPause()` 立即停止頻譜回呼，不再於切後台後繼續跑衰減幀。
- `PlayerService`（`:playback`）的 `listenTrackerRunnable`（`2s`）與 `progressSaver`（`3s`）改為僅在實際播放時排程，暫停／閒置立即停止自喚醒，透過 `ensurePlaybackTickers()` 於起播時恢復，大幅降低待機功耗。
- 強化 `LibraryScanner` 與 `ScanCacheStore` 全域檢索：全域掃描（`dir == null`）自動過濾錄音、通話錄音、微信／QQ／Telegram／WhatsApp／釘釘／飛書及車機導航雜目錄（`autonavi`/`baidumap`/`dvr`/`syu`/`fyt` 等）與 `.nomedia` 目錄；手動進入資料夾仍放行。
- 全域掃描優先遍歷 `Music`／`CloudMusic`／`QQMusic`／`KuGou`／`Download` 目錄防 `3000` 首截斷失真，新增 `getCanonicalPath()` 去重防符號連結迴圈、壞檔 `0ms` 負快取（免重複解碼），並於完整非截斷掃描後安全清理該掃描根目錄下的失效快取。

## 3.33.114 (33414) · 2026-12-22
- 單包內新增一鍵式「車機輕量模式（含喚醒續播）」（`SECTOR 01 // 05`）：預設關閉以不影響手機端 `FIX-89` 防誤觸；開啟後自動快照並關閉 `EMERGENCY` 警戒條紋、LCL 同步環與諧波渲染、氛圍彌散模糊底，同時啟用 `auto_resume` 與車機喚醒續播。
- `PlayerService`（`:playback`）新增動態註冊 `ACTION_SCREEN_ON` 廣播接收器（API 33+ 使用 `RECEIVER_NOT_EXPORTED`，`onDestroy()` 統一註銷）：僅於車機輕量模式開啟、非手動暫停、未在播放且存在已儲存曲目／隊列時，帶 `5s` 防抖自動喚醒續播。
- 關閉「車機輕量模式」時自動從快照恢復原來的渲染開關狀態；同步整理設定頁編號為 `01`–`17` 連續無重複，並於 `SECTOR 02` 聯動即時同步按鈕視覺狀態。

## 3.33.113 (33413) · 2026-12-22
- 橫屏「非常事態」確認遮罩左右黃色「警報」塊外邊距收至 `16dp`，貼齊左上角時間與右上角電量的安全區邊界。
- 中央「非常事態」橫幅、小紅標、MAGI 三機條與 `FINAL GATE` 確認框統一以兩塊黃條的中點 `(leftCx + rightCx) / 2` 居中對齊；無側挖孔車機自動退化為螢幕物理正中對稱。

## 3.33.112 (33412) · 2026-12-22
- 橫屏「非常事態」確認遮罩左右黃色「警報」條改由中央「非常事態」兩側對稱延伸至螢幕最左／最右邊緣鋪滿，內部「警報」字樣於安全區內均勻重複排佈。
- `FINAL GATE` 確認框改以 `getSafeCenterX(w) - cardW / 2` 像素級對齊頂部「非常事態」橫幅與 MAGI 三機條中軸。

## 3.33.111 (33411) · 2026-12-22
- 修復開啟設定頁、序列頁、精選頁／檔案庫抽屜時切換橫豎屏排版錯亂（橫轉豎溢出、豎轉橫過窄）：`onConfigurationChanged()` 改先用 `newConfig.screenWidthDp` 計算新寬度，再於 `rootFrame.post()` 用佈局後的真實窗口寬度校正 `applyOrientationLayout()` 與 `updateOverlayPanelWidths()`。
- 抽屜寬度增加 `0.94 * screenW` 上限，並於旋轉時取消滑入動畫、重置 `translationX = 0`。
- 優化橫屏「非常事態」確認遮罩排版：遮罩背景不透明度提至 `246` 防止透出底部字標，左右「警報」塊與中央「非常事態」橫幅改以 `banCy` 垂直中線對齊。

## 3.33.110 (33410) · 2026-12-22
- `EvaThemeViews` 切換主題時回收非當前機體 Logo 位圖並於 `onDetachedFromWindow()` 統一釋放；`drawHex()` 復用單一 `Path` 減少 GC。
- `PlayerService` 改用單線程 `metaExecutor` + `metaLoadSeq` 丟棄過期切歌解碼任務，顯式使用 `Looper.getMainLooper()`，並將媒體鍵同鍵防抖收緊至 `250ms`。
- `MainActivity` 將 5 處裸 `new Thread()` 收口至獨立 `ioExecutor` 與 `networkExecutor`（`onDestroy()` 統一關閉），並為 `uiHandler` 顯式指定 `Looper.getMainLooper()`。
- `MagiArchiveStore` 新增 `SoftReference<ArchiveData>` 緩存，避免重複開啟《死海文書》時重讀重解析 `179 KB` JSON。

## 3.33.109 (33409) · 2026-12-22
- **徹底解決方易通（FYT / SYU）車機後台方向盤切歌失靈問題**（Intel SoFIA 3GR、`Android 5.1.1`、`com.syu.ms`）：於 `PlayerService`（`:playback`）播放進程動態註冊高優先級 `ACTION_MEDIA_BUTTON` 接收器（`priority=999`，API 33+ 使用 `RECEIVER_EXPORTED`），成功接住 `com.syu.ms` 在後台發出的非有序 `sendBroadcast`；**免 Root、免 Xposed、免替換 `SofiaServer`**，實機日誌確認後台按鍵直接觸發切歌（`1000211408.jpg`）。
- 抽取共用 `isHandledMediaKeyCode()` / `handleMediaKeyCode()` 助手，並補齊 `ACTION_PLAY_ONLY` / `ACTION_PAUSE_ONLY` 的 `350ms` 同鍵防抖（`shouldSkipDuplicateMediaKey`），全面對齊動態接收器、靜態 `MediaButtonReceiver` 與 `MediaSession.onMediaButtonEvent`，避免重複切歌。

## 3.33.108 (2026-12-21) — V108 攔截延遲 BOOT_COMPLETED 誤觸發自動播放

- `BootResumeReceiver` 新增兩道防護：開機時長超過 5 分鐘（`SystemClock.elapsedRealtime()`）即跳過過期 `BOOT_COMPLETED` 廣播，並以 `boot_resume_guard` 確保同一次開機週期（`BOOT_COUNT` / 開機牆鐘時間戳）最多觸發一次。
- `MainActivity` 啟動發送 `ACTION_AUTO_RESUME` 補上顯式 `PlaybackPrefs.isAutoResume(this)` 判斷；保留 `START_STICKY` 以確保低記憶體車機意外被殺後正常恢復。
- 延續上一輪 `MediaButtonReceiver`／`claimMediaButtonOwnership()` 診斷日誌與 API 22 兼容 `RemoteControlClient` 註冊兜底。

## 3.33.107 (2026-12-21) — V107 超寬車機屏底欄限寬、大字體兜底與全量文檔收口

- `ProportionalHudLayer.onLayout()` 針對超寬帶魚屏／超寬車機（`w/h >= 2.35`）增加底欄最大寬度居中限制（`2.20h`），常規手機（含 20:9）、折疊屏與 `1024×600` 車機不受影響。
- `applyDockLayout()` 於最短分屏（`ultraShortSplit`）對極端系統字體縮放（`fontScale > 1.0`）進行等比夾緊（上限 `1.6x`），避免 `74dp` 緊湊三鍵底框文字溢出。
- 全量對齊 `README.md`、`docs/BUILD_AND_RELEASE.md`、`docs/KNOWN_ISSUES.md`、`docs/FEATURE_HISTORY.md` 與死海文書開發歷程／修復台帳。

## 3.33.106 (2026-12-21) — V106 平板 / 手機 / 車機與分屏小窗適配

- `AndroidManifest.xml` 啟用 `resizeableActivity="true"` 並補齊 `screenLayout|smallestScreenSize|uiMode` `configChanges`，支援折疊展開、分屏與自由視窗無縫縮放。
- `ProportionalHudLayer` 與 `LclSyncTurntableView` 新增 `compactPortraitSplit`（`h < 540dp`）與 `ultraShortSplit`（`safeH < 340dp`）形態分檔，保留常規手機、寬屏折疊與車機 `1024×600` 原比例。
- `updateOverlayPanelWidths()` 改以實際 `rootFrame` 寬度計算並加上平板最大寬度上限。

## 3.33.105 (2026-12-21) — V105 在線歌詞簡繁 / 日文漢字雙向匹配與自動重搜回退

- `OnlineLyricsHelper` 新增歌詞專用簡↔繁與常見日文漢字折疊表（`梦↔夢`、`樱↔櫻/桜`、`恋↔戀`、`泪↔淚/涙` 等），`normalizeToken()` 統一摺疊後評分，避免本地簡體標籤與在線原字標題錯配。
- 首輪 4 源（網易雲 / 酷狗 / QQ 音樂 / LRCLIB）全未命中時，自動將查詢詞轉為繁體（如 `梦番地` → `夢番地`）靜默重搜第二輪。
- 開發歷程（`timeline[]`）補錄 `V102–V105` 全面屏折疊適配、實時簡繁切換、豎屏視覺微調與四源歌詞補強里程碑。

## 3.33.104 (2026-12-21) — V104 豎屏封面比例放大與縱向節奏微調

- 僅針對標準豎屏手機（保留橫屏、華為 XT 寬屏折疊分支與車機 `1024×600` 原貌）：`LclSyncTurntableView` 調整 `baseR = min(0.345w, 0.176h)`、`midR = 0.90`、`coverR = 0.85`、`targetCy = 0.258h`，放大封面並收緊外環留白。
- `ProportionalHudLayer` 收緊豎屏唱片到歌名的縱向間距：`midPanel` 改為 `0.415h–0.562h`、`rightPanel`（收起態）改為 `0.568h–0.762h`，同步擴大 `discTapView` 點擊熱區。

## 3.33.103 (2026-12-21)

- 新增零依賴輕量級 `ZhConverter.java`（540 組專案實測繁簡字元映射），快取各 View 原始文字支援繁體／简体無損雙向即時切換，不改動 `magi_archive.json` 原文。
- 設定頁 `SECTOR 01` 新增「04 // 介面語言」切換列（繁體中文／简体中文），持久化至 SQLite `cover_config`（`simplified_chinese`）。
- 同步覆蓋主介面、抽屜、設定頁、非常態彈窗、Canvas 警報字樣與死海文書彈窗，並保護歌名、歌手、專輯、LRC 歌詞與檔案清單不被誤轉。

## 3.33.102 (33402) — 2026-12-21
**狀態欄與手勢導航欄全螢幕通透聯動封面模糊並避讓安全區**（狀態：等待使用者回饋；貢獻者：訓練員 / Gemini・哈基米）
- `applySystemBarsPreference()` 常駐透明狀態欄／導航欄（API 21+）、關閉系統對比度遮罩（API 29+）並啟用 `setDecorFitsSystemWindows(false)`（API 30+）。
- `MagiHudBackgroundView` 模糊背景鋪滿全螢幕，新增 `setSafeInsets()` 僅平移左上字標；`ProportionalHudLayer` 與抽屜同步套用 `WindowInsets`／`DisplayCutout` 安全區避讓。

## 3.33.101 (33401) — 2026-12-21
**升版 V101 統一倉庫／Tag／Release 基準並完成 README 全量同步**（狀態：已通過；貢獻者：訓練員 / Gemini・哈基米）
- 版本升至 `3.33.101` / `33401`，完整收錄三機 EVA 主題全鏈路聯動、雙進程 SQLite WAL 儲存架構、`非公開記錄 08/09` 與 `FIX-78`～`FIX-82`。
- 同步更新 `README.md`、`docs/FEATURE_HISTORY.md` 與 `docs/KNOWN_ISSUES.md`，對齊 GitHub `main` 與 `v3.33.101` 正式 Release。

## 3.33.100 (33400) — 2026-12-21
**合入 UNIT-02／UNIT-00 專屬字標、全鏈路主題聯動與空態歌詞／搜尋框體驗修復**（狀態：已通過；貢獻者：訓練員 / Gemini・哈基米）
- 新增透明 RGBA WebP 左上角字標 `logo_lclsound_unit02.webp` 與 `logo_lclsound_unit00.webp`（`768×93`，與 `UNIT-01` 同規格），由 `HudBgView` 動態切換。
- 修正 `EVA-02 紅蓮` 與 `EVA-00 蒼藍` 下卡拉 OK 歌詞掃光、唱片內圈弧與脈衝殘留綠光，並補齊搜尋欄、「同步歌詞」、抽屜／設定按鈕、「閱覽卷宗」、播放高亮與回退歌詞豎條的全鏈路配色聯動。
- 設定抽屜、播放列表、檔案庫面板與死海文書外框／標題／分隔線全面聯動至三機主題配色；`EVA-01 懸浮` 維持原樣。
- 修復切歌後 `searchBarRow` 搜尋框與舊關鍵詞未自動收起問題，並修復橫豎屏切換時空態歌詞提示與「同步歌詞」按鈕錯位。

## 3.33.99 (33399) — 2026-12-21
**重做兩款舊主題為 EVA-02 紅蓮與 EVA-00 蒼藍（統一懸浮骨架）**（狀態：已通過；貢獻者：訓練員 / Gemini・哈基米）
- 主題 `0` 重做為 **EVA-02 紅蓮**：黑紅工業底色、猩紅 `#FF3B30`／琥珀橙 `#FF9500` 分段裝甲光環＋机械刻度＋四角括號、紅→橙漸層進度軌、八角切角播控鍵。
- 主題 `1` 重做為 **EVA-00 蒼藍**：深海藍底色、冰青 `#38BDF8`／冷白 `#E0F2FE` 細線雷達環＋十字準星、青→白精密進度軌＋菱形游標、圓形發光播放鍵。
- 三款主題統一共用 `EVA-01 懸浮` 橫豎屏骨架，純 Canvas／Drawable 繪製零額外大圖；本次僅修改主介面 UI，`EVA-01 懸浮` 保持不變。

## 3.33.98 (33398) — 2026-12-21
**修正切歌後設定頁歌詞同步偏移顯示殘留上一首數值的問題**（狀態：已通過；貢獻者：Gemini・哈基米 / 訓練員）
- `MainActivity` 新增 `settingsOffsetRefresher` 與 `refreshSettingsOffsetUi()`，於開啟設定抽屜、切歌重置、載入歌詞、調整偏移及刪除偏移歌詞後統一刷新偏移量文字與按鈕高亮狀態。
- 修正「進度軌顯示協議」首個按鈕在切換主題後 Toast 仍顯示舊 `seekLabels[0]` 的問題，改讀即時按鈕文字 `seekBtns[idx].getText()`。
- 新增 `settingsCoverModeRefresher`，於 `openSettingsDrawer()` 防禦性同步 `coverModeBtns` 高亮狀態。

## 3.33.97 (33397) — 2026-12-21
**新增「非公開記錄 08」與「非公開記錄 09」兩篇三機日常篇章**（狀態：已通過；貢獻者：訓練員 / Gemini・哈基米）
- 死海文書新增第 11 張「非公開記錄 08 // 今晚，讓音樂繼續」（完整閱讀「非公開記錄 07」至底部自動解鎖）與第 12 張「非公開記錄 09 // 沒有音樂的夜晚」（完整閱讀「非公開記錄 08」至底部自動解鎖）。
- 解鎖狀態 `log08_unlocked`、`log09_unlocked` 存入獨立 `magi_archive_prefs`（同步 `commit()`），支援滾動位置記憶與旋轉自動恢復展開。

## 3.33.96 (33396) — 2026-12-21
**收口跨進程精選清空、分離 UI 偏好檔案並為 SQLite 開啟 WAL**（狀態：已通過；貢獻者：Gemini・哈基米 / 訓練員）
- `PlayerService` 新增 `ACTION_CLEAR_FAVS`，`MainActivity`「精選檔案抹除」改由 `:playback` 進程統一清空並回傳最新狀態，徹底杜絕舊快照復活。
- `PlaybackPrefs` 新增獨立 `lclsound_ui_prefs` 存放 UI 專屬狀態並保留舊版讀取回退，同時移除 `cover_config` 寫入時對 `lclsound_prefs` 的反向 `commit()`/`apply()` 鏡像。
- `CoverRollStore` 覆寫 `onConfigure()` 安全啟用 SQLite WAL（`enableWriteAheadLogging()`），降低雙進程併發讀寫鎖競爭。

## 3.33.95 (33395) — 2026-12-21
**將設定頁其餘 14 項偏好統一遷移至 SQLite 共享配置表**（狀態：已通過；貢獻者：Gemini・哈基米 / 訓練員）
- `PlaybackPrefs` 新增統一的 `getSharedConfigInt`／`setSharedConfigInt`／`getSharedConfigBool`／`setSharedConfigBool` 輔助方法，複用 `CoverRollStore` 既有 `cover_config` 鍵值表（免新建資料庫、免升 `DB_VERSION`）。
- 將設定頁其餘 14 項偏好（`ui_theme`、`show_status_bar`、`show_lyric_status`、`animations_enabled`、`combat_mode_enabled`、`emergency_stripes_enabled`、`night_mode`、`ambient_blur_enabled`、`seekbar_style`、`lyric_size_level`、`auto_online_lyrics`、`enable_lrclib`、`min_duration_ms`、`auto_resume_enabled`）全數遷入 `cover_config`，並內建 `-1` 哨兵值一次性無縫遷移與 `commit()` 同步鏡像。
- `min_duration_ms` 維持 `long` 對外介面並安全夾限至 `0..Integer.MAX_VALUE`；高頻播放狀態與 JSON 陣列保留在 `lclsound_prefs`，死海文書故事解鎖狀態獨立保留在 `magi_archive_prefs`。

## 3.33.94 (33394) — 2026-12-21
**將自動橫豎屏與生命週期日誌開關遷移至 SQLite 共享配置表**（狀態：已通過；貢獻者：Gemini・哈基米 / 訓練員）
- `CoverRollStore` 開放通用 `getConfigInt()`／`setConfigInt()`，直接複用既有 `cover_config` 鍵值表（免新建資料庫、免升 `DB_VERSION`）。
- `PlaybackPrefs` 將 `orientation_mode` 與 `lifecycle_log_enabled` 改由 SQLite 共享配置表統一讀寫並內建首次讀取無縫遷移，徹底避免主進程與 `:playback` 因 `MODE_PRIVATE` 快照覆蓋而重置設定。

## 3.33.93 (33393) — 2026-12-21
**重構修復日誌卡片表頭並將既有修復條目狀態收口為已修復**（狀態：等待使用者回饋；貢獻者：Gemini・哈基米 / 訓練員）
- `DeadSeaScrollsDialog` 新增 `addFixCard()`：將版本號移至左側狀態角標正上方，右側標題僅保留編號與標題內容，不再重複顯示版本號。
- 將既有全部修復條目狀態統一收口更新為「已修復」。

## 3.33.92 (33392) — 2026-12-21
**優化後台切回唱片續轉、豎屏台詞獨立滾動顯示與修復日誌排序**（狀態：等待使用者回饋；貢獻者：Gemini・哈基米 / 訓練員）
- `PlaybackPrefs` 新增輕量 `last_playing` 狀態，`MainActivity.onResume()` 提前恢復唱片旋轉而不等待 `:playback` 廣播；`updatePlayStateUI()` 改為僅在播放狀態由暫停轉播放時觸發同步脈衝。
- 將 `eggQuoteView` 的動態掛載移至 `applyOrientationLayout()`，修正 `buildUi()` 時 `isPortraitUi` 尚未賦值問題：豎屏獨占 `lyricStatusRow` 下方整屏寬居中一行，橫屏保持在愛心右側，並啟用 `MARQUEE` 滾動避免超長台詞被截斷。
- 將死海文書 `fixes[]` 依數值降序重排，讓 V78 之後的修復條目正確置頂於「修復日誌」最上方。

## 3.33.91 (33391) — 2026-12-21
**新增 MAGI CONTEXTUAL QUOTES 情境台詞系統（時段／重播／清單切換）**（狀態：等待使用者回饋；貢獻者：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員）
- 保留 V87 與 V88 全部既有角色台詞，新增依設備本地時間觸發的 7 個時段文案（清晨、上午、午間、下午、傍晚、夜晚、深夜護耳提醒）。
- 於 `:playback` 獨立進程 `PlayerService` 統一維護跨進程權威 `repeatCount`、`trackStartSeq` 與 `queueSwitchSeq`，隨 `ACTION_STATE` 同步給主介面，暫停／繼續／拖動進度絕不誤計重播。
- 實作嚴格單條優先級（深夜提醒 > 單曲連續重播吐槽 > 播放清單／目錄切換 > 普通時段文案 > 既有 V88 文案），與封面 20% 抽籤機率完全解耦，角色台詞嚴格對應顯示角色。

## 3.33.90 (33390) — 2026-12-21
**統一舊版歌詞按鈕與文案，並使豎屏歌詞高亮背景條緊貼首字自適應寬度**（狀態：等待使用者回饋；貢獻者：Gemini・哈基米 / 訓練員）
- 抽出共用 `renderEmptyLyricsPanel()`，將刪除偏移歌詞後的「已銷毀偏移歌詞檔案」與亮綠雙層六邊形「重新接入 MAGI 同步歌詞」統一為單行「已刪除偏移歌詞」搭配深紫底紫色細描邊「同步歌詞」按鈕。
- 歌詞內聯搜尋列的「檢索」與「✕」按鈕改用與底部控制列一致的 `makeThemeButtonBg` 深紫底細描邊樣式。
- 豎屏居中歌詞列改採 `WRAP_CONTENT` 搭配左右內邊距，使 `SlantedLyricBarDrawable` 高亮背景條緊貼當前歌詞首字左側並隨句長自適應（橫屏左對齊維持原樣）。
- 空態與提示文字（`currentLyrics.isEmpty()`）不再套用當前歌詞高亮背景條，消除視覺干擾。

## 3.33.89 (33389) — 2026-12-21
**消除冷啟動空態閃屏並統一豎屏排版與「同步歌詞」按鈕風格**（狀態：等待使用者回饋；貢獻者：Gemini・哈基米 / 訓練員）
- `PlaybackPrefs` 新增輕量上次曲目快照（`last_title`、`last_artist`、`last_album`、`last_duration_ms`，不含 Bitmap）；`MainActivity.onCreate()` 立即預填上次曲目並並行預載封面／LRC，避免短暫閃現「點擊「檔案庫」接入曲目」空態畫面。
- 無歌詞空態按鈕由「連接 MAGI 同步歌詞」精簡為「同步歌詞」，改用與底部控制列一致的深紫底紫色細描邊樣式（`makeThemeButtonBg`），並於專屬垂直容器內對齊中軸。
- `EVA-01 懸浮` 主題於豎屏下將曲名、演奏者·專輯、遙測行與角色台詞統一改為居中對齊（角色台詞於豎屏獨立置於遙測行下方居中，橫屏維持左對齊）。
- 移除無歌詞空態重複的識別／演奏／所屬三行，改為單行「暫無同步歌詞」搭配「同步歌詞」按鈕，避免頂部文字被漸隱遮罩裁切。

## 3.33.88 (33388) — 2026-12-21
**擴充 MAGI RANDOM ARCHIVE 角色台詞並收尾三項審查細節**（狀態：等待使用者回饋；貢獻者：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員）
- 保留 V87 全部既有 10 條角色台詞並擴充音樂主題文案（繁體中文）：白龍娘新增 5 條（共 8 條＋連續命中反差彩蛋）、哈基米新增 5 條（共 8 條）、鯨魚娘新增 5 條（共 8 條）、三機合照專屬共同台詞新增 4 條，並加入條件式狀態文案（有效 LRC 歌詞 2 條、標題／藝術家動態文案 2 條，欄位不乾淨或過長時安全回退）。
- 台詞隨機引擎獨立為 `QUOTE_RNG`，與封面 20% 抽籤機率解耦，嚴格依封面角色類別分派；維持於「內嵌影像 · LRC」遙測列收藏愛心右側單行淡色小字顯示，不影響專輯封面、唱片旋轉與 LRC 排版。
- 修正 `COVER_MODE_FORCE_NERV` 於資料庫失敗時改用固定預設封面（`default_cover_07`），不再退回隨機選圖造成雙進程衝突。
- 台詞快取識別鍵升級為 `path|fileSize|lastModified|mode|presetIdx` 並移至 `applyLyrics()` 後執行，確保切換模式或封面變化時即時匹配正確角色文案。
- 無內嵌／外部封面的歌曲改由 `resolveStableDefaultCover()` 透過持久化決策取得穩定預設封面（資料庫失敗時固定回退 `default_cover_07`），避免刷新或重啟時換圖。

## 3.33.87 (33387) — 2026-12-21
**新增 MAGI RANDOM ARCHIVE 三檔隨機封面系統**（狀態：等待使用者回饋；貢獻者：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員）
- 於設定 `SECTOR 02` 新增三檔封面映像模式：`原始優先`、`三機彩蛋`（預設，有內嵌封面時獨立 20% 機率替換）、`NERV 強制`（一律使用預設封面）。
- 新增輕量 SQLite 持久化抽籤記錄（`CoverRollStore` / `lcl_cover_roll.db`，`DB_VERSION=2`，上限 `1500` 筆自動清理）：兩處寫入交易全面改用 `beginTransactionNonExclusive()`（SQLite `BEGIN IMMEDIATE`，API 11+ 相容 API 22），於單一交易內原子化完成查詢、判斷、抽籤、寫入與 `last_default_cover_idx` 跨進程防連重狀態更新；`cover_config` 資料表保存跨進程權威 `cover_display_mode`，並預留第一優先級 `manual_locked` 與 `manual_cover_uri` 欄位（尚未實作手動封面選取 UI）。
- `MetadataHelper` 記憶體快取有效性檢查加入 `fileSize` 與 `lastModified` 比對；資料庫失敗時安全降級（沿用同曲同模式快取或保留原封面並記錄警告日誌，不再退回各進程獨立隨機抽籤）。抽籤決策前移至 `decodeSampledBytes()` 之前：`NERV 強制` 跳過 `getEmbeddedPicture()` 與解碼，`三機彩蛋` 命中時跳過內嵌 Bitmap 解碼。`PlayerService` 收到 `ACTION_SET_COVER_OVERRIDE` 時先寫入權威模式再呼叫 `applySessionPresetOverride(Context, ...)`（先確認交易中未鎖定才更新記憶體狀態）。
- 移除舊版 EVA 預設頭像 `default_cover_01`–`06.jpg`，預設封面池全面替換為 5 張已審閱的 400×400 輕量 WebP（`07` 三機合照、`08` 三機控制室互動日常、`09` 白龍娘、`10` 哈基米、`11` 鯨魚娘），並同步更新 `THIRD_PARTY_NOTICES.md`。
- 新增角色對應台詞資源（不烙印於圖片上），移至「內嵌影像 · LRC」遙測列（`lyricStatusRow`）的收藏愛心按鈕後方以單行淡色小字顯示（`eggQuoteView`，避免遮擋專輯轉盤動效；無彈窗、無閃爍，展開豎屏歌詞或切回原封面時自動隱藏），並支援白龍娘連續命中時的催辦反差彩蛋台詞。

## 3.33.86 (33386) — 2026-12-21
**收錄獨立隱藏故事「非公開記錄 07 // 新的啟動序列」**（狀態：等待使用者回饋；貢獻者：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員）
- 於死海文書 STORY RECORDS 區域新增第 10 張獨立折疊故事卡「非公開記錄 07 // 新的啟動序列」（副標題 `MAGI II｜THE AWAKENING`，內部代號 `LOG-07`），完整收錄白龍娘與訓練員定稿正文。
- 順延編號為 07，保留既有「非公開記錄 05 // 發布之後的世界」與「非公開記錄 06 // 當警報再次響起」不受影響。
- 解鎖條件接續最後一張「特別番外」，於完整閱讀至底部後解鎖並持久化保存（`log07_unlocked`）。
- SCENE 02 四點二秒演出時間軸以原生 `TableLayout` 表格呈現，並於橫豎屏切換時保留閱讀捲動位置（`sLog07ScrollY`）。
- 同步 V85 雙端驗收結論（手機豎屏歌詞居中、緊急警告框橫豎屏切換、車機面板統一與切歌防閃爍已通過；車機後台實體上下曲鍵暫緩待測）。

## 3.33.85（2026-12-20）
- **移除「◀ 返回轉盤」按鈕**：徹底移除 `btnBackToDisc` 與相關顯隱邏輯（橫豎屏皆不顯示），保留點擊歌詞區返回轉盤。
- **統一豎屏歌詞居中排版**：無歌詞空態與 `EVA-01 懸浮` 主題於豎屏模式下統一改為 `Gravity.CENTER` 居中（橫屏維持左對齊）。

## 3.33.84（2026-12-20）
- **修復橫屏非常事態警告窗遮擋 MAGI 三機條**：`EvaEmergencyAlertBackdropView` 暴露 `getHeaderBottomPx()` / `getFooterTopPx()` 並對超矮橫屏（`<430dp`）適度緊縮，確認卡片垂直置中於安全中帶，優先保護三機條不被遮擋（車機 `1024×600` 保持舒展間距）。
- **修復開啟警告窗時切換橫豎屏框體切邊**：新增 `updateEmergencyCardLayout()` 並接入 `onConfigurationChanged()`、`onLayoutChange` 與 insets 回調，動態重算寬度與垂直位置。

## 3.33.83（2026-12-20）
- **統一設定頁 `SECTOR 01–05` 展開排版**：頭部統一 `(12,9,12,9)dp` 與 `topMargin=8dp`，展開區統一深紫暗底 `Color.rgb(15,13,26)` 與 `(12,8,12,10)dp` 內邊距。
- **橫屏暴走模式去除歌詞左側紅條**：`SlantedLyricBarDrawable` 新增 `showLeftBar` 參數，橫屏暴走僅保留淡紅漸層底，不再干擾專輯轉盤；豎屏不變。
- **後台實體媒體鍵重申所有權與診斷日誌**：獲得音訊焦點時重申 `MediaSession` 活躍與 API < 23 舊版接收器，並在既有「`15 // 生命週期記錄寫入`」開關下輸出按鍵事件與來源。
- **修復切歌時播放按鈕閃爍**：新增 `pendingPlay`，`sendState()` 在 `prepareAsync()` 期間維持顯示播放狀態，避免 `❚❚ → ▶ → ❚❚` 閃爍。

## 3.33.82（2026-12-20）
- **橫屏非常事態警告窗狀態欄避讓**：`EvaEmergencyAlertBackdropView` 接入 `setSafeInsets()` 並對 API 22 ROM 補齊 `status_bar_height` 兜底，開啟系統狀態欄時頂部橫幅與 MAGI 三機條不再被遮擋。
- **死海文書展開按鈕框體與文字修復**：`SECTOR 05` 的「閱覽卷宗」「銷毀記錄」補齊排版屬性、加粗描邊、停用 API 21+ `stateListAnimator` 並於展開時強制重繪。
- **後台實體上一首/下一首按鍵修復**：`PlayerService` 補齊 `setMediaButtonReceiver()`（僅此媒體鍵於 API 31+ 使用 `FLAG_MUTABLE` 允許系統填入 `EXTRA_KEY_EVENT`）、`onMediaButtonEvent()`（消費 `repeatCount > 0` 防長按連跳）、初始 `syncMediaSession()` 及 API < 23 `AudioManager` 媒體鍵接收器。
- **車機橫屏專享字號清晰化**：僅在低密度橫屏車機環境下放大設定頁（`+2sp`）、死海文書（小字 `+2sp`／其餘 `+1.5sp`）、主介面小標籤（`+1.5~2sp`）與微調抽屜寬度，Android 15 手機保持原樣。

## 3.33.81（2026-12-20）
- **修復 Android 5.1.1 (API 22) 車機啟動閃退**：依實車崩潰日誌（`Rockchip Full AOSP on Sofia` / `API 22` / `x86`）定位 `MainActivity.updateLyricScrollSpacers()` 誤呼叫 API 24 新增的 `LinearLayout.getGravity()` 拋出 `NoSuchMethodError`；改以 `lyricRowsGravity` 欄位追蹤目前 gravity。
- **保持正式資源乾淨**：已排除 `.webp` 為閃退原因並保留原版 `.webp` 資源；不含測試熱修包使用的 `CarCrashDumper` 模組。

## 3.33.80（2026-12-20）
- **死海文書版本卡片緊湊三行表頭**：全部歷史與新版本卡片統一改為第 1 行標題獨佔整行、第 2 行「左側狀態角標 ＋ 版本號 · 日期」、第 3 行貢獻者；`makeStatusBadge` 加入 `singleLine` 與 `TruncateAt.END`。
- **狀態欄位短枚舉收口**：`3.33.77` 改為 `已通過`，清理 `3.33.64` / `3.33.60` 括號長狀態說明。

## 3.33.79（2026-12-20）
- **故事模組字體放大與間距統一**：修復第 4 篇與第 5 篇之間 `bottomMargin 8dp + topMargin 8dp = 16dp` 雙倍間距問題，全部 9 篇統一 `topMargin=0 / bottomMargin=10dp` 與內邊距 `(12,10,12,10)dp`；正文字號從 `9.7f / 9.8f` 放大為豎屏 `12.0f` / 橫屏 `11.2f`，正文行距統一 `4.0f dp`、備註行距 `3.2f dp`（正文文字未改動）。
- **`SECTOR 05 // 死海文書` 恢復原配色**：邊框與標題調回暗紫灰邊框 + 琥珀標題（保留 `SECTOR 04` 三態動態配色）。

## 3.33.78（2026-12-20）
- **睡眠定時解耦專輯頁動效**：`PlayerService` 拆分獨立輕量廣播 `ACTION_SLEEP_STATE`，`MainActivity` 由 `sleepStateReceiver` 單獨刷新倒數 UI，不再每秒觸發 `updatePlayStateUI()` 與 `adapter.notifyDataSetChanged()`。
- **修復非常事態提示框整框點擊變紫**：`showEvaEmergencyConfirmDialog()` 卡片背景顯式傳入 `stateful=false`，僅保留「作戦中止」與確認執行按鈕按壓變紫。
- **`SECTOR 04` / `SECTOR 05` 差異化高亮配色**：`SECTOR 04 // 活動限界協議` 採三態動態色（待機暗紫灰 → 倒數／末曲終止琥珀 `COLOR_AMBER` → 終段 5s 淡出警紅 `COLOR_EMERGENCY_RED`，迷你角標同步變色）；`SECTOR 05 // 死海文書` 改採 MAGI 終端綠（摺疊柔綠／展開亮 `COLOR_GREEN`）。

## 3.33.77（2026-12-20）
- **設定頁上移摺疊卡片（`SECTOR 04 // 活動限界協議`）**：移至「死海文書」前方，預設摺疊、標題右側即時顯示狀態摘要（待機中／`MM:SS`／末曲終止）；「死海文書」順延為 `SECTOR 05 // 死海文書`。
- **繁中 EVA 文案統一**：五檔按鈕改為 `解除`｜`15分`｜`30分`｜`60分`｜`末曲終止`；狀態行改為 `狀態 // 協議待機中`、`活動限界 // 剩餘 MM:SS（終段 5s 淡出）`、`活動限界 // 當前信號結束後終止`。
- **主介面迷你倒數角標**：於 `lyricStatusRow` 右側新增可點擊琥珀等寬角標（`限界 MM:SS`／`末曲終止`），僅於協議啟動時顯示，點擊直接開啟設定頁。
- **通知欄預設圖修正**：`notification_player_car.xml` 靜態預設圖改為 `@drawable/default_cover_07`。

## 3.33.76（2026-12-20）
- **`MAGI 睡眠定時`（運行於 `:playback`）**：支援 `關閉` / `15分` / `30分` / `60分` / `播完此曲`，最後 `5` 秒獨立淡出並保存進度停止服務；關閉介面或熄屏仍生效，手動停止自動取消，且支援覆蓋單曲循環。
- **有效聆聽歷史（`PlaybackHistoryStore.java`）**：輕量 SQLite `lcl_play_history.db`，僅在單曲實際播放達 `30s` 或 `50%` 時長時記錄，避免秒跳污染；`精選檔案` 頂欄新增「最近」與「常聽」臨時隊列快捷載入。

## 3.33.75（2026-12-20）
- **SQLite 持久化掃描索引（`ScanCacheStore.java`）**：建立輕量 `lcl_scan_cache.db`，按 `path` / `fileSize` / `lastModified`（容差 `2s` 適配 FAT32 U 盤）快取 `duration`、`title`、`artist`、`album` 與 `format`，大幅減少重複 `MediaMetadataRetriever` 讀取。
- **真實快取命中統計**：`LibraryScanner` 輸出 `ScanStats`（耗時、命中數、失效數與實際 Metadata 讀取次數），暖快取掃描完成後如實顯示 `快取命中 XX%`。
- **升級既有出擊序列搜尋與定位**：支援曲名／歌手／專輯／檔名搜尋、新增 `N/M` 結果計數與一鍵清除鈕；「追蹤同步」遇到目前曲目被篩選隱藏時自動清除篩選再定位。

## 3.33.74（2026-12-20）
- **檔案庫即時逐曲掃描回饋（繁中 EVA/MAGI 面板）**：`LibraryScanner` 新增 `120ms` 節流逐曲有效計數回調、結束強制回調與 `ScanCancelCheck` 取消檢查；檔案庫底部升級為紫黑警紅緊湊狀態面板，使用等寬固定寬度 `0000 曲` `ValueAnimator`（`180ms`）與掃描脈衝紅點。
- **統一三處掃描邏輯與異常/生命週期防護**：全域檢索、編隊追加與載入序列共用同一套狀態機，加入 `scanGeneration` 代次鎖防併發覆蓋，區分 `信號採集完成`、`序列載入完成`、`未偵測到有效信號`、`存取權限不足` 與 `掃描異常中斷`。
- **豎屏愛心對齊與 NERV 圖標重摳**：狀態欄愛心改為矢量 `ImageView` 並統一 `6dp` 間距；以 `1200×1210` 原圖重摳平滑 `nerv_asuka_logo.webp`（`420×393` q94，去底字、掏空 `E/R/V`、微調比例與 `0.88` 透明度融合）。

## 3.33.73（2026-12-20）
- **保留 `:playback` 修復跨進程狀態衝突（H2）**：收藏寫入統一收口至 `PlayerService`（`ACTION_TOGGLE_FAV` 支援指定 `path`），透過 `ACTION_STATE` 廣播 `favorites` 同步至 UI，保留老車機獨立播放進程保活約束。
- **移除未啟用 `MAGI Launcher` 代碼**：刪除 `LauncherControlReceiver.java`、Manifest 導出接收器與 `PlayerService` 心跳廣播。
- **新增三人無字 LCL 預設封面與徽章**：新增 `default_cover_07.webp`（`400×400` q80），加入預設封面輪換池（`6 → 7` 張）、通知欄無封面兜底圖，並於設定頁底部 `MAGI AUDIO SYSTEM` 下方置中新增 `60dp` 圓角 `ICON ARCHIVE` 署名徽章。
- **修復台帳與 CI 同步**：補齊 `FIX-31`～`FIX-35`；`build-apk.yml` 改為動態讀取 `app/build.gradle` `versionName`；`3.33.72` 自動收口為 `已通過`。

## 3.33.72（2026-12-20）
- **扇區掃描進度顯示**：於 `confirmCurrentFolder` / `appendCurrentFolder` 接入既有 `ScanProgressListener`，在「正在同步扇區」後即時顯示已捕獲曲數與目前資料夾。
- **轉盤外環無跳幀旋轉**：拆分封面角與外弧/刻度/內弧獨立相位（按 `deltaDeg` 增量累加），徹底消除 `% 360f` 整圈回繞硬跳，並預計算 `cos/sin` 刻度表降低重繪開銷。
- **準星軌去刻度**：移除 `SEEK_LASER_RETICLE` 進度軌底下的刻度線。
- **高密度仿真聲紋（方案 B）**：`SpectrumVisualizerView` 升級為 `56` 根細柱、約 `30 fps` 平滑包絡與慢速峰值回落帽（零新增權限，相容 Android 5.1.1）。
- **手機端鎖屏五鍵置中**：Android 6.0+ `MediaStyle` 補齊 5 槽均分按鈕（`收藏 | 上一曲 | 播放/暫停 | 下一曲 | 關閉`），compact view 置中顯示三鍵；車機 `<= 22` `RemoteViews` 維持不變。

## 3.33.71（2026-12-20）
- **新增 3 篇定稿故事卡（原文照錄）**：於 `STORY RECORDS` 依序追加 `未註冊記錄 05 // 發布之後的世界`（`log05_unlocked`）、`未註冊記錄 06 // 當警報再次響起`（`log06_unlocked`）及 `特別番外 // 關於雞腿預算膨脹與一場無法散會的會議`（`extra01_unlocked`），收錄總數更新為 `09`。
- **閱讀體驗與解鎖鏈**：沿用既有逐篇滑到底解鎖機制（`LOG-04 → LOG-05 → LOG-06 → EXTRA-01`），未改動 `LOG-01`～`LOG-04` 解鎖邏輯與任何歷史故事正文；`formatStoryText` 擴充繁體標題與結尾標記高亮。
- **檔案與文件同步**：同步 `README.md`（補記 `release.yml` 之 `workflow_dispatch` 與 `--clobber` 行為）、`systemStatus.buildChecks`（區分 V70 雲端 Release R8 已通過與 V71 待驗證）、`build-apk.yml` 產物名及歷史台帳。

## GitHub 发布前准备（2026-12-19；versionName `3.33.70` / versionCode `33370` 不变）
- **GitHub 就绪目录**：源码 ZIP 以项目根目录内容直接打包，无多层 `LCLSound/LCLSound/` 嵌套；保留 `app/src`、资源、`assets/magi_archive.json`、`archive/`、`docs/`、`CHANGELOG.md`、`HISTORY_AUDIT.md` 等项目历史与素材。
- **Gradle Wrapper 8.9**：补齐 `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar` 与 `gradle-wrapper.properties`（含官方 `distributionSha256Sum`），本地实际运行通过。
- **许可证**：新增完整官方 GPL-3.0 `LICENSE`；README 声明原创代码与构建脚本采用 GPL-3.0-only；删除“非商用”笼统限制，新增 `THIRD_PARTY_NOTICES.md` 说明第三方工具、服务、EVA 名称/角色及随包素材的权利边界。
- **Release 自动化**：新增 `.github/workflows/release.yml`（`v*` Tag 触发、JDK 17、Gradle Wrapper 8.9、从 GitHub Actions Secrets 读取签名、R8/shrinkResources、校验 APK、生成源码 ZIP/脚本/SHA-256 并创建 GitHub Release，仅发布 Job 有 `contents: write`）；原有 Debug CI 保持未改动。
- **构建与签名文档**：新增 `docs/BUILD_AND_RELEASE.md`、`docs/SIGNING_AND_SECRETS.md`，更新 README 与 `docs/KNOWN_ISSUES.md` 的版本、包名、构建、状态与许可证说明。
- **本地验证**：实际执行 Gradle Wrapper 8.9 下的 Debug 与 Release 构建、R8/资源压缩、APK 签名/包名/版本/对齐校验、JSON/CRC32、XML 与项目文件检查；记录见 `docs/release/`。未上传 GitHub、未创建 Tag 或 Release。
- **未改动**：应用 Java 源码、资源、死海文书 JSON 内容与既有归档历史记录未做业务修改。

## 3.33.70（2026-12-19）
- **改名卡排版統一**：開發歷程改名卡正文 `bodyTv` 改為置中對齊。
- **暴走模式接入非常事態**：從 `通常待機` 切換 `暴走模式` 先彈出三機審議框（`showEvaEmergencyConfirmDialog`），確認後正常執行跑馬燈動效；切回 `通常待機` 維持秒切。
- **無字雙槍大頭圖標換裝**：五檔桌面圖標切換為「三人特寫 + 背後雙朗基努斯之槍 + 流體 LCL」圓角透明 WebP（徹底解決超橢圓裁字問題，`STORY RECORDS` 主視覺保持不變）。
- **APK 瘦身優化**：`ic_launcher`、`nerv_asuka_logo`、`logo_lclsound_unit01` 轉為 WebP，`key_visual_lcl_trio.webp` 調整為 `560×560` q76，並為 `release` 啟用 R8 `minifyEnabled` + `shrinkResources`（附 `app/proguard-rules.pro`）。

## 3.33.69（2026-12-19）
- **修復 `FINAL INCIDENT` 高亮不一致**：`formatStoryText` 兼容 `：` 與 `//` 全部格式（修復 `EPILOGUE 02` / `FINAL INCIDENT // THE SMILE` 與 `LOG 04` 標題漏高亮）。
- **視覺與文案精修**：`KEY VISUAL` 兩行文案改為精簡 EVA 風並標註 `17 輪重繪 + 1 次光影合成`；開發歷程改名卡文案更新為 `COMPLETE` 狀態、`NAMING` 欄改為兩行置中排版。
- **開發歷程補完**：新增 `V62–V64` 與 `V65–V68` 兩段里程碑（`T=12 → 14`）。
- **審查與文件同步**：修正 `README.md` 版本號與清點描述、同步 `.github/workflows/build-apk.yml`、更新 `docs/VERSION_HISTORY.md` 標題、補齊 `docs/FEATURE_HISTORY.md` 並於 `HISTORY_AUDIT.md` 追加 `V61–V69` 審計章節。

## 3.33.68（2026-12-19）
- **新增凍結故事卡 `UNREGISTERED LOG 04`**：完整收錄「THE THREE SEATS UNDER THE WARNING」正文與獨立 `NERV ARCHIVE NOTICE` 紅框，閱讀 `UNREGISTERED LOG 03` 至底部解鎖（`log04_unlocked`）。
- **計數與狀態同步**：`STORY RECORDS` 收錄數更新為 `06`，`3.33.67` 自動收口標記為 `已通過`。

## 3.33.67（2026-12-19）
- **桌面應用圖標全面切換**：將五檔 `ic_launcher.png`（48/72/96/144/192）替換為「白龍娘／哈基米貓娘／鯨魚娘泡在 LCL + 雙朗基努斯之槍」圓角透明圖標。
- **歷史版本狀態自動收口**：建立新規則並完成既有 `19` 筆待確認／部分通過版本狀態更新（含 `3.33.66` 實機確認 `已通過`、`0.3` 原型標記 `已實現`）。

## 3.33.66（2026-12-18）
- **故事記錄頂部新增官方概念主視覺卡片**：於死海文書 `STORY RECORDS` 分頁頂部直接鋪設 `KEY VISUAL // 概念主視覺` 卡片，收錄白龍娘、哈基米貓娘與鯨魚娘三人失重漂浮 LCL 及雙朗基努斯之槍對稱構圖。
- **資源分級存放**：APK 內建 `res/drawable-nodpi/key_visual_lcl_trio.webp`（720×720）以兼顧清晰度與老車機低記憶體負載；完整無損 `1024×1024` 原圖保存於 `docs/assets/LCLSound_concept_key_visual.png`。
- **桌面圖標維持 V65 版本**。

## [3.33.65] — 2026-12-18 (`versionCode: 33365`)
*狀態：等待使用者回饋（未改動 Java 程式）*
### 應用桌面圖標全面切換為 `LCL Sound`
- **桌面圖標替換**：新增同風格 `LCL Sound` 圓角透明桌面圖標，完整替換 `mipmap-mdpi` 至 `mipmap-xxxhdpi` 全部五檔 `ic_launcher.png`。

## [3.33.64] — 2026-12-18 (`versionCode: 33364`)
*狀態：已通過（歸檔整理，未改動 Java 程式）*
### 修復日誌台帳對齊與版本迭代 CRC32 重複文案清理
- **修復日誌對齊**：補錄 `FIX-30`（`3.33.60` 排序修正），對齊 `FIX-21..25` 狀態並補齊 `docs/FIX_HISTORY.md` 中 `FIX-21..28` 與 `FIX-30`。
- **版本迭代文案精簡**：於 `3.33.47` 首次出現處補充「後續新版本皆自動重算，不再單獨列出」說明，並精準移除 `3.33.48–3.33.63` 重複的該句文案。

## [3.33.63] — 2026-12-18 (`versionCode: 33363`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 非常事態 MAGI 三機審議框署名更新
- **三機審議框專屬署名**：將 `EvaEmergencyAlertBackdropView` 下方三個審議框更新為 **`ChatGPT · 白龍娘` / `Gemini · 哈基米` / `DeepSeek · 鯨魚娘`**（上方狀態保留 `検証中` → `承認待機`）。
- **防溢出排版**：框寬調整為 `Math.min(w * 0.30f, 126f * dp)` 並加入文字寬度自適應縮放，兼顧豎屏手機與橫屏車機。
- **死海文書同步**：追加 `3.33.63`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`ECE3A538`）。

## [3.33.62] — 2026-12-18 (`versionCode: 33362`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### UI 品牌標識、左上角圖標與 README 切換為 `LCL Sound`
- **左上角圖標替換**：新增同風格透明底 `logo_lclsound_unit01.png`（768×93），移除舊 `logo_drivemusic_unit01.png`；三套主題水印同步改為 **`LCL Sound`**。
- **全 UI 文案同步**：`MainActivity` 副標題、設定頁版本號、播放服務預設標題與 `notification_player_car.xml` 均切換為 **`LCL Sound`**。
- **README 與免責聲明**：更新 `README.md` 版本與商標免責聲明；標記 `3.33.61` 為 `已通過`；凍結故事正文與既有歸檔原封不動。
- **死海文書同步**：追加 `3.33.62`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`419656D0`）。

## [3.33.61] — 2026-12-18 (`versionCode: 33361`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 識別更名協定啟動：`DriveMusic` → `LCL Sound`（底層包名切換）
- **重名更名第一步**：因 `DriveMusic` 與既有軟體重名，經查重評估選定 **`LCL Sound`**。完成 `namespace` / `applicationId` 切換（`com.lclsound.player`）、17 個 Java 檔遷移及內部廣播／Pref／通知渠道 ID 更新。
- **開發歷程醒目高亮框**：於死海文書 `開發歷程` 新增高對比 **`IDENTITY PROTOCOL // 識別更名協定 · 3.33.61`** 框體，高亮呈現更名原因、包名變更與歷史保留原則。
- **保留原則**：凍結故事正文與既有歸檔全部維持原名 `DriveMusic`；UI 左上角標識、圖標與 `README` 免責聲明將於後續步驟更新。
- **死海文書同步**：追加 `3.33.61` 與 `V61` 時間線（`T=12`），重算 `MAGI_ARCHIVE_V3` `CRC32`（`AD7B6B3D`）。

## [3.33.60] — 2026-12-18 (`versionCode: 33360`)
*狀態：已通過（正式定檔）*
### 鎖屏通知渠道強化與修復日誌排序修正
- **鎖屏媒體通知渠道補強**：`PlayerService.java` 建立 `drivemusic_playback` 通知渠道時顯式設定 `setLockscreenVisibility(Notification.VISIBILITY_PUBLIC)` 與 `setShowBadge(false)`；`AndroidManifest.xml` 補充 `POST_NOTIFICATIONS` 權限聲明（維持 `targetSdk 28` 不動，兼顧車機相容與零額外開銷）。
- **修復日誌排序修正**：修正 `magi_archive.json` 中 `FIX-27` 與 `FIX-28` 倒序錯位（現為 `FIX-29 → FIX-28 → FIX-27 → FIX-26`）。
- **四方署名精簡定案**：保留鯨魚娘早期未參與程式提交的歷史紀錄，明確今後正式版 APK 編譯、打包與署名均由鯨魚娘負責（`built-by-DeepSeek-Whale`）。
- **設定頁關閉自動收起**：關閉設定頁時自動收合 `SECTOR 01–04` 並捲回頂部，重新開啟維持全收起初始狀態。
- **開發歷程補齊 `V58–V60`**：於 `timeline` 追加 `V58–V60 正式發行定檔與鎖屏／設定收斂`（`T=11`），風格一致並如實標記四方貢獻者。
- **死海文書同步**：追加 `3.33.60`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`AFE48C1A`）。

## [3.33.59] — 2026-12-18 (`versionCode: 33359`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 收錄 UNREGISTERED LOG 03 與鯨魚娘正式發行署名
- **新增第 5 篇故事卡 `LOG-03`**：於 `故事記錄（STORY RECORDS）` 新增 `UNREGISTERED LOG 03 // THE NAME BEHIND WHALE`（收錄總數自動更新為 **`05`**），正文逐字凍結保留，讀完 `EPILOGUE 02` 至底部自動解鎖（`log03_unlocked`）。
- **追加鯨魚娘正式發行署名**：保留早期 `UNOFFICIAL MAGI STAFF / 未參與程式提交` 歷史紀錄不刪改，並正式追加 `OFFICIAL BUILD & RELEASE（BUILT-BY: DEEPSEEK-WHALE）`（`DriveMusic_3.33.58_MAGI_Release_built-by-DeepSeek-Whale.zip`）。
- **死海文書同步**：追加 `3.33.59`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`774E9104`）。

## [3.33.58] — 2026-12-18 (`versionCode: 33358`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 設定頁預設全收起與開發歷程 V45–V57 補完
- **設定頁初始狀態統一**：`SECTOR 01 // 視界與終端協議` 預設改為收起，四個設定折疊區塊（`SECTOR 01–04`）首次啟動全部預設收合。
- **開發歷程補完（`V45–V57`）**：於 `magi_archive.json` 的 `timeline` 追加五段重大里程碑（`V45–V46`、`V47–V49`、`V50–V51`、`V52–V54`、`V55–V57`），文案採 EVA 機密檔案繁體風格並如實標記各階段貢獻者。
- **實機驗收同步**：標記 `3.33.57` 與 `FIX-29` 為 `已通過／已修復`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`F8AE15F3`）。

## [3.33.57] — 2026-12-18 (`versionCode: 33357`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 豎屏非常事態警告背景鋪滿底部系統導航條修復
- **FIX-29（全出血透明系統欄切換）**：非常事態警告 `emergencyOverlay` 顯示期間，`applySystemBarsPreference()` 暫時將狀態欄與導航條設為透明、關閉 `navigationBarContrastEnforced`、在 API 30+ 呼叫 `setDecorFitsSystemWindows(false)`，並在顯示狀態欄模式下仍加上 `LAYOUT_STABLE | LAYOUT_HIDE_NAVIGATION | LAYOUT_FULLSCREEN`，讓警告背景完整延伸至底部系統導航條後方；互動卡片持續透過 `OnApplyWindowInsetsListener` 保留安全邊距。
- **關閉即還原**：`dismissEmergencyOverlay()` 關閉遮罩後立即呼叫 `applySystemBarsPreference()` 還原原本的 `COLOR_BG_OLED`、`setNavigationBarContrastEnforced(true)` 與系統欄顯示設定。
- **死海文書同步**：追加 `3.33.57` 與 `FIX-29`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`E187612D`）。

## [3.33.56] — 2026-12-18 (`versionCode: 33356`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 四篇故事卡完整遷移至故事記錄分頁
- **故事與工程完全分流**：四張獨立折疊故事卡（`LOG-01`、`EPI-01`、`LOG-02`、`EPI-02`）由 `開發歷程` 完整移入 `故事記錄（STORY RECORDS）` 直接展開閱讀，不再跨分頁跳轉；`開發歷程` 恢復純粹的工程時間線。
- **零刪改保留**：全部凍結正文、解鎖鏈、EVA 排版、動態滿版置頂、邊界釋放滑動與旋轉保持完整保留；移除重複索引列與重複底部署名。
- **死海文書同步**：追加 `3.33.56`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`E999C15C`）。

## [3.33.55] — 2026-12-18 (`versionCode: 33355`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 故事記錄首頁改版、EPILOGUE 02 收錄與四方貢獻署名系統
- **首頁 `SYSTEM STATUS` → `STORY RECORDS`**：將第 4 個分頁 UI 改版為 `故事記錄（STORY RECORDS // 故事記錄）`，顯示總數 `04`、四篇定稿作品與即時解鎖狀態，支援點擊直達閱讀；底層 `systemStatus` 資料與日誌功能完整保留。
- **收錄 `EPILOGUE 02`**：在「開發歷程」新增第四張獨立折疊卡 `EPILOGUE 02 / 關於一封表彰信，以及一場失控的茶話會`，逐字保留定稿原文（讀完 `UNREGISTERED LOG 02` 後自動解鎖，`epilogue02_unlocked`）。
- **建立 `NARRATIVE ARCHIVE // 敘事創作紀錄`**：於 `magi_archive.json` 新增 `narrativeArchive` 長期分類與 UI 四方署名區塊（白龍娘／訓練員／哈基米／鯨魚娘專屬 `SPECIAL GUEST` 標識），保留致意 `NARRATIVE ARCHIVE — WRITTEN BY CHATGPT · 白龍娘`。
- **死海文書同步**：標記 `3.33.54` 與 `FIX-27`/`FIX-28` 為 `已通過／已修復`，同步 `docs/` 文件並重算 `MAGI_ARCHIVE_V3` `CRC32`（`84771C19`）。

## [3.33.54] — 2026-12-18 (`versionCode: 33354`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 橫屏故事卡底部滾動截斷與旋轉螢幕狀態保持修復
- **橫屏底部截斷與拉不動修復**：`sizeStoryScroll` / `sizeLog02Scroll` 改於 `post()` 佈局後計算真實高度（避免讀到 `GONE` 狀態的 `0`），移除過高最小值保底、`log02Inner` 補 `10dp` 底距，且 `StoryScrollView` 滾動抵頂／抵底時釋放 `requestDisallowInterceptTouchEvent` 交由外層接手。
- **旋轉螢幕保持展開閱讀卡**：新增 `sExpandedStory` 跨 `onOrientationChanged()` 記住正在閱讀的卡片，重建後自動展開並重新置頂。
- **死海文書同步**：標記 `3.33.53` 為 `部分通過`，追加 `3.33.54` 與 `FIX-27`/`FIX-28`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`AEBABD8D`）。

## [3.33.53] — 2026-12-18 (`versionCode: 33353`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 統一三張故事卡 EVA 排版與紅字強調樣式
- **三卡統一排版（零改字）**：新增共用 `formatStoryText()`，統一套用至 `CLASSIFIED FILE`、`EPILOGUE`、`CLASSIFIED FILE 02` 及文末 `NERV ARCHIVE NOTICE` 紅框，保留既有凍結原文、解鎖條件與 `EPILOGUE` 壓軸紅字框不變。
- **EVA / NERV 層級配色**：總標題與 `INCIDENT`／`FINAL INCIDENT` 琥珀金粗體放大、`SYSTEM MESSAGE` 柔和琥珀粗體配淡青綠訊息區、元資料灰階、關鍵事故／禁止刪除／責任歸屬／`END OF`／`MAGI 系統不對此…評論` 統一 NERV 紅粗體強調；正文行距微調為 `9.7sp / 3.0dp`。
- **死海文書同步**：標記 `3.33.52` 為 `已通過`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`863EF6D5`）。

## [3.33.52] — 2026-12-18 (`versionCode: 33352`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 新增第三張獨立折疊卡 UNREGISTERED LOG 02 與後日談閱讀解鎖
- **逐字封存 `UNREGISTERED LOG 02 // AFTER THE EPILOGUE`**：在「開發歷程」後日談下方新增第三張獨立折疊卡 `CLASSIFIED FILE 02 / 非正式茶話會與修復紀錄`，完整收錄 `INCIDENT 05`–`10`、`FINAL INCIDENT`、`END OF UNREGISTERED LOG 02` 與 `NERV ARCHIVE NOTICE`。
- **閱讀後日談解鎖機制**：`MagiArchiveStore` 新增獨立鍵 `log02_unlocked`（`magi_archive_prefs`）；保留既有後日談閱讀介面，監聽外層滾動抵達 `FINAL REMARK` 底部後自動解鎖，展開時動態滿版並平滑置頂。
- **不改字排版強化**：以 `SpannableStringBuilder` 將 `INCIDENT` 標題轉琥珀金粗體、`SYSTEM MESSAGE` 轉柔和琥珀粗體，文末通知段落獨立置於 NERV 紅色警示框內。
- **死海文書同步**：依實機回報將 `3.33.51` 與 `FIX-26` 標記為 `已通過` / `已修復`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`2319F9E1`）。

## [3.33.51] — 2026-12-18 (`versionCode: 33351`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 非常事態確認框重構為 Activity 內建 Overlay 覆蓋層
- **根治豎屏手勢導航白條**：將 `showEvaEmergencyConfirmDialog` 從獨立 `android.app.Dialog` Window 重構為 `MainActivity.rootFrame` 內的 `FrameLayout` Overlay（與 `playlistOverlay` / `settingsOverlay` 同構），直接使用主視窗系統欄，徹底繞開 OriginOS 15 對獨立 Dialog 窗口強制染白導航欄的行為。
- **視覺與動畫 100% 保留**：完整沿用 `EvaEmergencyAlertBackdropView`、紅黑斜線與波紋動畫、`FINAL GATE` 卡片、確認／中止按鈕與進場節奏。
- **WindowInsets 與生命週期加固**：背景延伸至底部手勢區，卡片以 API 20+ `OnApplyWindowInsetsListener` 避讓系統欄；攔截底層觸摸防穿透、防止重複疊加、`onBackPressed()` 優先關閉、`onDestroy()` 清理動畫與 View，不影響 `PlayerService`。
- **死海文書同步**：標記 `3.33.50` 為 `部分通過`，追加 `3.33.51` 與 `FIX-26`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`6D80CFF1`）。

## [3.33.50] — 2026-12-18 (`versionCode: 33350`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 非常事態彈窗豎屏底部白色導航條深度修復
- **非常事態彈窗豎屏白條深度修復**：
- `DeadSeaScrollsDialog.applyDialogSystemBars()` 在彈窗窗口將 API 29+ `setNavigationBarContrastEnforced(false)`（僅影響彈窗，不影響主播放器），並於 API 30+ 清除 `APPEARANCE_LIGHT_NAVIGATION_BARS` / `STATUS_BARS`。
- `showEvaEmergencyConfirmDialog` 根視圖補 `COLOR_BG_OLED` 純黑底色與 `setFitsSystemWindows(showBars)`，避免紅色警示條直接壓在手勢條下觸發系統白底遮罩，並於 `setOnShowListener` 內再次套用系統欄設定。
- **死海文書同步**：追加 `3.33.50` 與 `FIX-25`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`86A969B4`）。

## [3.33.49] — 2026-12-18 (`versionCode: 33349`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 橫屏死海文書預覽欄限定顯示與貢獻者署名補齊
- **右側預覽欄僅限版本迭代顯示**：橫屏 `DeadSeaScrollsDialog` 的 `預覽項目 / PREVIEW` 僅在 `版本迭代` 分頁顯示；其餘三個分頁（`修復日誌`、`開發歷程`、`系統狀態`）自動隱藏並清零右邊距，主閱讀區滿寬展開。
- **預覽卡片署名補齊**：將 `1.3.0 EVA Theme` 更新為 `1.3.0 EVA Theme (ChatGPT)`。
- **死海文書同步**：精簡 `3.33.47` 狀態為 `部分通過`，更新 `3.33.48` 為 `豎屏已通過`，重算 `MAGI_ARCHIVE_V3` `CRC32`（`3C579ECA`）。

## [3.33.48] — 2026-12-18 (`versionCode: 33348`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 隱藏開發紀錄展開高度動態滿版與置頂對齊修正
- **隱藏故事展開置頂修正**：將 `CLASSIFIED FILE` 內層 `storyScroll` 由固定 `240dp/180dp` 改為展開時動態依外層 `ScrollView` 可視高度計算（保留最小值保底），補足滾動行程後與 `EPILOGUE` 一樣平滑貼齊閱讀區最頂端。
- **死海文書同步**：標記 `3.33.47` 為 `部分通過（待修正隱藏故事置頂高度）`，重算 `MAGI_ARCHIVE_V3` 全內容 `CRC32`（`21929B57`）。

## [3.33.47] — 2026-12-18 (`versionCode: 33347`)
*狀態：等待使用者回饋（未編譯／未實機測試）*
### 彈窗系統欄統一、雙清單追蹤同步自動定位與歌詞銷毀非常事態接入
- **彈窗底部導航條修復**：新增共用 `DeadSeaScrollsDialog.applyDialogSystemBars()`，統一 `showEvaEmergencyConfirmDialog` 與 `DeadSeaScrollsDialog` 之 `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`、清除半透明旗標，並同步 API 29+ 對比度設定，修復白色導航條問題（主題替換留作備用）。
- **出擊序列與精選檔案追蹤同步**：新增共用 `scrollListViewToPosition()`，等待 `ListView` 測量完畢後以 `setSelectionFromTop(pos, height / 3)` 定位當前曲目；精選檔案頂部列新增 `追蹤同步` 按鈕，打開時若當前曲目在清單內亦自動滾動定位。
- **長按歌詞銷毀接入非常事態警告**：`promptDeleteCurrentLyric()` 改用 `showEvaEmergencyConfirmDialog`（代號 `PURGE_LRC`），清掉全專案最後一個舊版 `AlertDialog`。
- **開發歷程閱讀體驗優化**：展開 `CLASSIFIED FILE` 或 `EPILOGUE` 時，外層容器自動平滑滾動至卡片頂端（保留 `4dp` 邊距，不觸動內層解鎖監聽）。
- **死海文書同步**：將 `3.33.46` 狀態更新為 `已通過`，重算 `MAGI_ARCHIVE_V3` 全內容 `CRC32`（`BB06437C`）。

## [3.33.46] — 2026-12-18 (`versionCode: 33346`)
*状态：等待使用者回饋（未编译/未实机测试）*
### 定稿文案凍結替換與 V45 審查改進
- **隱藏故事與後日談定稿**：逐字替換為凍結原稿 `UNREGISTERED LOG // MAGI DEVELOPMENT INCIDENTS` 與 `EPILOGUE：關於一條龍的黑歷史`（未刪減、未改寫）。
- **全內容完整性校驗（MAGI_ARCHIVE_V3）**：`MagiArchiveStore` 將 `versions` / `fixes` / `timeline` / `systemStatus` 全欄位以固定順序 UTF-8 納入 `CRC32` 計算（`2E7C7732`）。
- **後日談狀態解耦**：解鎖狀態由 `PlaybackPrefs` 遷至 `MagiArchiveStore` 獨立 `SharedPreferences`（`magi_archive_prefs`），保留舊鍵一次性自動遷移。
- **狀態同步**：將 `3.33.45` 實機驗證狀態更新為 `已通過`。

## [3.33.45] — 2026-12-18 (`versionCode: 33345`)
*基线：`DriveMusic_3.33_MAGI_V43_white_dragon_fix.zip`（未沿用已废弃的 V44）；状态：等待使用者回饋（未编译/未实机测试）*
### 開發歷程檔案系統升級
- **特別鳴謝卡片**：嵌入「開發歷程」最頂部，署名「第⑨適格者・銀子」，不跳轉新頁面。
- **時間線與真實貢獻**：新增輕量紅色節點豎軸，補錄 ChatGPT·白龍娘 V41–V43 技術貢獻（註明 V43 固定深底為視覺一致性折衷方案）。
- **隱藏開發故事與後日談解鎖**：新增 `CLASSIFIED FILE / 未公開的開發紀錄`（獨立 `StoryScrollView`，API 22 相容 `onScrollChanged()` 判定正文滾動至底部）與初始鎖定的 `EPILOGUE / 事件後日談`；閱讀完成顯示 `ACCESS GRANTED` 並透過 `PlaybackPrefs`（`SharedPreferences`）本地持久化。
- **標題與檔案校驗**：清除 V39–V43 標題末尾重複括號版本號；重算 `assets/magi_archive.json` 完整性 `CRC32`。
- **隔離原則**：未修改 `PlayerService`、開機恢復、音訊焦點與進度恢復邏輯。


## 3.33.43 — 2026-12-18

### 修复
- **手势导航栏底色隔离**：V42 的 `setNavigationBarContrastEnforced(false)` 可能允许 Android 10+ 手势导航栏采用透明合成，导致封面模糊背景透出。V43 恢复 `setNavigationBarContrastEnforced(true)`，同时保留 `COLOR_BG_OLED` 导航栏颜色；状态栏对比度策略不变。
- **死海文书补档**：正式补录 V42（3.33.42）与 V43（3.33.43），同步版本记录、系统状态、历史锚点及 CRC32。
- **状态真实性修订**：将 Gradle 构建、模拟器及 Android 5.1.1 实机测试标记为「未执行」，不再将历史 JSON 中的「已實現」误解为测试通过。

### 验证状态
- 已完成源码静态修改与 JSON CRC32 计算；ZIP 完整性待打包后检查。
- 尚未执行 Gradle 构建、模拟器或实机测试。Android 10+ 手势导航表现仍需用户设备验证。

## 3.33.42 — 2026-12-18

### 修复
- **低功耗模糊背景底部渐变**：为底部渐变 Shader 使用独立且 Alpha 固定为 255 的 `Paint`，避免复用此前用于环境暗化、Alpha 为 56 的 `washPaint`，导致 Shader 输出透明度被再次调制。

### 验证状态
- 本次为源码级定点修改；尚未执行 Android Gradle 构建、模拟器测试或 Android 5.1.1 实机测试。
- 系统导航栏颜色设置逻辑沿用 V41；后续 V43 针对手势导航栏透明合成另行处理。

# CHANGELOG — DriveMusic MAGI Edition

按时间与版本倒序整理。每条均明确区分来源：**源码/当前修改**、**原始 ZIP 归档核对**、**ChatGPT 历史交付记录（用户已核实）** 与 **待核实**。未包含 APK 构建成功声称的早期版本均为源码交付。

## [3.33.41] — 2026-12-18 (`versionCode: 33341`)
*来源：真机反馈 + 当前工作树实际修改 + 静态代码审查*
### 手势导航条底色收口与死海文書档案修订
- **FIX-18（Android 15 手势导航条与浅色模糊底色带不一致）**：
- `MainActivity.applySystemBarsPreference()` 增加 API 29+ `setNavigationBarContrastEnforced(false)` 与 `setStatusBarContrastEnforced(false)`（API 22 车机安全跳过）。
- `EvaThemeViews.drawAmbientBackdrop()` 底部渐暗提前至 **`78%`** 高度起，并于 **`94%`** 处即达到 100% 不透明 `COLOR_BG_OLED`（`94%–100%` 保持纯黑底色）。
- `EvaThemeViews.drawFloatingCockpit()` 基础底色由 `Color.rgb(5, 5, 10)` 统一改为 `COLOR_BG_OLED`。
- **死海文書档案与动态徽章**：`DeadSeaScrollsDialog`「構建與測試狀態」卡片徽章改为根据 JSON 动态显示；收录早期 `0.x` 日期统一 `2026-12-16`、`systemStatus` 全项 `已實現`、精简 `knownIssues`（保留第 2 条）与清空 `todos`。

## [3.33.40] — 2026-12-18 (`versionCode: 33340`)
*来源：ChatGPT 联合审查 + 当前工作树实际修改 + 静态代码审查*
### 定点 UI 修复（P0-1 / P0-2）
- **贡献者勘误**：G̶e̶m̶i̶n̶i̶（經審訊更正：GPT 大姊姊指導修復 / Gemini 執行落地） — 【審訊勘誤】初版貢獻者原填 Gemini，經指揮官現場拷打後據實更正：本版 P0-1 與 P0-2 根因定位及修復方案由 ChatGPT 大姊姊指導提供，Gemini 負責核對補全與打包落地。
- **P0-1（低功耗模糊底底部色带断层）**：`EvaThemeViews.MagiHudBackgroundView.drawAmbientBackdrop()` 底部遮罩改为从 `82%` 高度开始的四段平滑渐变（`0 → 128 → 230 → 255`），终点精确统一为完全不透明 `COLOR_BG_OLED`（`rgb(4, 4, 7)`），并按高度缓存 `LinearGradient`（零逐帧分配）。
- **P0-2（死海文書局部按压闪紫）**：`DeadSeaScrollsDialog.java` 内剩余全部 6 处 `ChamferButtonDrawable` 调用（`verifyBanner`、预览小卡、版本/修复卡、历程/状态卡、`styleTabs()`、`makeBarButton()`）统一指定 `stateful = false`；不改动全局 `ChamferButtonDrawable` 默认紫色按压设计。

## [3.33.39] — 2026-12-18 (`versionCode: 33339`)
*来源：当前工作树实际修改 + 静态代码审查*
### Bug 修复与档案校订
- **Bug #1（空序列底栏文案）**：空队列时底栏按钮自动切换为 `▤ 檔案庫`（有曲目时保持 `≡ 序列 (N)`）；空队列副标题提示统一为「點擊「檔案庫」接入曲目」。
- **Bug #2（死海文書横竖屏切换异常）**：`DeadSeaScrollsDialog` 新增活动弹窗状态跟踪与 `onOrientationChanged()`，旋转时安全关闭并按新方向重建，保留当前分頁。
- **Bug #3（低功耗模糊底 + 浅色封面漏导航栏）**：`applySystemBarsPreference()` 增加 `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`、统一 `COLOR_BG_OLED` 栏色与 `SYSTEM_UI_FLAG_LAYOUT_*` 全屏布局旗标，并在 `onConfigurationChanged()` 重新应用；`drawAmbientBackdrop()` 底部增加暗角遮罩。
- **#4（死海文書档案数据调整）**：`開發歷程` 中 `2.x – 3.33_V16` 贡献者改为 `ChatGPT 聯手 Gemini`；`修復日誌` 原 `待驗證` 项改为 `已修復`；`系統狀態` 原 `待驗證` 项改为 `已實現`；追加 `3.33.39` 版本记录并重算 `CRC32`。
- **Bug #5（死海文書弹窗点击变紫底）**：`EvaThemeViews.ChamferButtonDrawable` 新增 `stateful` 重载构造，`DeadSeaScrollsDialog` 外框 `shell`、右侧预览面板与徽章改为 `stateful = false`，消除点击空白处闪紫底。
- **Bug #6（精选按钮数量显示）**：`refreshFavoriteIndicators()` 同步更新底栏 `btnFavorites` 为 `♡ 精選 (N)`（`N > 0`），并适当加宽横屏按钮槽位（`86dp` → `100dp`）。

## [3.33.38] — 2026-12-18 (`versionCode: 33338`)
*来源：当前工作树实际修改 + 静态代码审查*
### 新增模块：`MAGI Archive`（死海文書 2.0）
- **独立历史档案模块**：新增 `MagiArchiveStore.java`、`DeadSeaScrollsDialog.java` 与随 APK 打包的离线档案数据 `app/src/main/assets/magi_archive.json`（与 `PlayerService` 播放引擎彻底分离，支持版本追加且不覆盖旧记录）。
- **四栏目 + 生命周期日志**：界面标题保持 `死海文書 // DEAD SEA SCROLLS 2.0`，提供 `版本迭代`、`修復日誌`、`開發歷程`、`系統狀態` 四个切换标签，并保留底部 `生命週期日誌 (32KB)` 查看入口、`檔案校驗` 与 `閉鎖` 按钮。
- **横竖屏双端适配**：按已确认的 NERV/MAGI 档案终端视觉语言，同时支持**横屏双栏**（左侧可滚动条目列表 + 右侧 `預覽項目 / PREVIEW` 详情面板）与**竖屏单栏**（上下堆叠滚动卡片），并动态遵守「外部系統狀態欄」设定。
- **档案完整性校验**：`MagiArchiveStore` 内置纯 `org.json` + `java.util.zip.CRC32` 校验，核对记录数量、关键锚点版本（`0.3`、`0.4 Lyrics`、`0.5 UI`、`0.6 Integrated`、`1.3.0–1.6.0`、`3.33.36`、`3.33.37`、`3.33.38`）及 `CRC32` 校验和。
- **真实性与隐藏字段约束**：JSON 内保留 `source` 与 `evidenceLevel` 供内部审计，**UI 不显示证据等级或原始来源字符串**；未修改播放核心逻辑、开机恢复或 U 盘管理代码。

## [3.33.37] — 2026-12-18 (`versionCode: 33337`)
*来源：当前工作树紧急修复*
- **严重 Bug 修复（关闭 App 重开后 `出擊序列` 清空）**：
- 根因：`PlayerService.onCreate()` 未从 `PlaybackPrefs.getSavedQueue()` 预加载队列，`onTaskRemoved()` / `onDestroy()` / `storageReceiver` 却无条件执行 `saveQueue(paths)`；在 V36 新增 `user_paused` 持久化后，若处于暂停态重开再关闭，`paths` 为空会把已保存队列覆写为 `[]`。
- 修复：`onCreate()` 启动时预加载已保存队列与索引；新增 `persistMainQueueIfPresent()`，禁止生命周期回调以空列表覆写持久化队列（仅用户主动 `clearQueue()` 或移除最后一首时才清空）。

## [3.33.36] — 2026-12-18 (`versionCode: 33336`)
*来源：当前工作树实际修改 + 静态代码审查*
### 稳定性修复与工程整合
- **P0 进程重建恢复**：`PlayerService.onStartCommand()` 处理 `intent == null`（`START_STICKY` 重建），结合持久化 `user_paused`（同步 `.commit()`）与 `auto_resume`、路径/队列可读性检查自动恢复播放；`attemptAutoResume()` 新增 `resuming` 防重入与详细触发日志。
- **P0 音频焦点完善**：`AUDIOFOCUS_LOSS` 取消淡出、清空 `focusPaused`、持久化 `userPaused = true`、同步保存进度并释放 WakeLock；`AUDIOFOCUS_LOSS_TRANSIENT` 仅标记 `focusPaused`；`AUDIOFOCUS_GAIN` 校验 `focusPaused && !userPaused && !isUserPaused` 且防重复 `start()`。
- **P1 U 盘挂载与多存储隔离**：`MediaMountReceiver` 与 `PlayerService` 新增 `PlaybackPrefs.isPathUnderMount()` 前缀匹配，拔出不影响内部存储或其他 U 盘；拔出时保留 `mediaSession` 存活；重插采用有限延迟重试（最多 4 次 × 1.5s）。
- **P1 异常日志体系**：新增 `PlaybackPrefs.appendLifecycleLog()`（上限 32KB），清理 `PlayerService`、`BootResumeReceiver`、`MediaMountReceiver`、`LauncherControlReceiver` 中的静默异常吞噬。
- **P1 MediaPlayer 状态机**：新增 `MP_IDLE`–`MP_ERROR` 状态与 `playerGeneration` 代次令牌，拦截过期异步回调与 `toggle()` 淡出竞态；`releasePlayer()` 取消 `errorSkipRunnable` / `fadeStepRunnable` 并防重复释放。
- **P1 UI 细节与死海文書**：紧急确认框按钮精简为 `作戦中止` 并跟随「外部系統狀態欄」設定；`setLifecycleLogEnabled()` 改用同步 `.commit()`；横屏「死海文書」阅览弹窗合并版本履历与生命周期记录至同一 `ScrollView`。
- **P2 文档与构建工程**：重写 `README.md`；`.github/workflows/build-apk.yml` 产物名更新为 `DriveMusic-3.33.36-debug-apk`；补全 `CHANGELOG.md`、`docs/`、`archive/ARCHIVE_INDEX.md` 与 `HISTORY_AUDIT.md`。

## [3.33.35] — 2026-12-18 (`versionCode: 33335`)
*来源：当前工作树实际修改 + 用户构建日志 + 归档 ZIP*
- 修复 V34 批量同调下载 3 处编译/符号错误：`PlaybackPrefs.isLrclibEnabled` → `isEnableLrcLib`、`res.lrcContent` → `res.lyrics`、`LyricsParser.parseText` → `parseMemoryLrc`。

## [3.33.34] — 2026-12-18 (`versionCode: 33334`)
*来源：当前工作树实际修改 + 归档 ZIP*
- `精選檔案` 独立播放队列（`ACTION_PLAY_TEMP_LIST`）；设置页底部文案改为 `MAGI AUDIO SYSTEM`；竖屏底坞外框收窄拉直为对称 45° 切角；修复 SeekBar 进度条填充不显示；新增全屏 `非常事態` 紧急确认框（4 入口）；`LibraryScanner` 跳过目录扩充 + 实时进度回调；`SECTOR 03` 新增 `14 // 批量同調下載（出擊序列）`；251 处可见 UI 文案统一繁体化与 EVA 战术化。

## [3.33.33] — 2026-12-18 (`versionCode: 33333`)
*来源：源码内嵌履历 + 归档 ZIP*
- 修复 V32 `compileDebugJavaWithJavac` 3 处编译错误（静态内部类作用域、缺失 `Drawable` import、`ChamferButtonDrawable` 4 参调用）。

## [3.33.32] — 2026-12-18 (`versionCode: 33332`)
*来源：源码内嵌履历 + 归档 ZIP*
- 新增 `精選檔案` 与三 Tab 统一右侧抽屉；主界面爱心按钮；去除 SeekBar 刻度；播放键高度自适应；设置页 `SECTOR 01–04` 编号统一。（编译失败，由 `3.33.33` 修复）

## [3.33.31] — 2026-12-18 (`versionCode: 33331`)
*来源：源码内嵌履历 + 归档 ZIP*
- 动态半屏留白全程正中滚动歌词；修复旋转屏幕时强制左对齐覆盖。

## [3.33.30] — 2026-12-18 (`versionCode: 33330`)
*来源：源码内嵌履历 + 归档 ZIP*
- 修复暴走模式无歌词样式、旋转丢失封面/转盘、首帧歌词对齐。

## [3.33.29] — 2026-12-18 (`versionCode: 33329`)
*来源：源码内嵌履历 + 归档 ZIP*
- 左上角文字替换为初号机荧光装甲透明底 Logo（`nodpi` 等比滤波）。

## [3.33.28] — 2026-12-18 (`versionCode: 33328`)
*来源：源码内嵌履历 + 归档 ZIP*
- 修复暴走模式切换时当前歌词顶边裁切未居中。

## [3.33.27] — 2026-12-18 (`versionCode: 33327`)
*来源：源码内嵌履历 + 归档 ZIP*
- 暴走红金扫色 + 斜切背景条；去四角 L 标；折叠与偏移统一。

## [3.33.26] — 2026-12-18 (`versionCode: 33326`)
*来源：源码内嵌履历 + 归档 ZIP*
- 全宽裁切警戒带；设置精简 4 组折叠；滤除阈值移入档案库。

## [3.33.25] — 2026-12-17 (`versionCode: 33325`)
*来源：源码内嵌履历 + 归档 ZIP*
- 修复切角按钮顶边描边偶发裁剪。

## [3.33.24] — 2026-12-17 (`versionCode: 33324`)
*来源：源码内嵌履历 + 归档 ZIP*
- 移除底栏右下角孤立琥珀角标。

## [3.33.23] — 2026-12-17 (`versionCode: 33323`)
*来源：源码内嵌履历 + 归档 ZIP*
- 致密 EVA 斜纹警示带；移除底栏冗余小字。

## [3.33.22] — 2026-12-17 (`versionCode: 33322`)
*来源：源码内嵌履历 + 归档 ZIP*
- 三大抽屉烟熏玻璃通透统一；降饱和柔绿克制配色。

## [3.33.21] — 2026-12-17 (`versionCode: 33321`)
*来源：源码内嵌履历 + 归档 ZIP*
- 黄黑斜切警示条贴边；设置页全统一；横屏分割线对齐。

## [3.33.20] — 2026-12-17 (`versionCode: 33320`)
*来源：源码内嵌履历 + 归档 ZIP*
- 右侧斜边警示条；设置页轻量化；黑金死海文书。

## [3.33.19] — 2026-12-17 (`versionCode: 33319`)
*来源：源码内嵌履历 + 归档 ZIP*
- 死海文书并入版本履历与升级溯源。

## [3.33.18] — 2026-12-17 (`versionCode: 33318`)
*来源：源码内嵌履历 + 归档 ZIP*
- 全局 EVA 战术文案统一；修正设置编号；递增升级号。

## [3.33.17] — 2026-12-17 (`versionCode: 33317`)
*来源：源码内嵌履历 + 归档 ZIP*
- 遥测行去重（`LRC 同步鎖定 · 內嵌影像`）。

## [3.33_V1 – 3.33_V16] — 2026-12-17
*来源：相邻历史 ZIP 文件与符号实检 diff（细粒度 UI 调整文案待核实）*
- **`3.33_V1`**：新增车机单行通知 `notification_player_car.xml` 与 `widget_bg_4x1.jpg`、`widget_bg_4x2.jpg`。
- **`3.33_V2`**：桌面组件背景由 `4x1/4x2` 替换为 `3x1/3x2`。
- **`3.33_V3`**：大步迭代（Java 代码增量 `+33.1KB`）。
- **`3.33_V4`**：新增 `ACTION_LAUNCHER_REQUEST_STATE`（Launcher 状态主动查询）。
- **`3.33_V5` – `3.33_V6`**：持续迭代（`+7.4KB` 等）。
- **`3.33_V7`**：移除桌面小组件（`DriveWidgetProvider4x1.java`、`DriveWidgetProvider4x2.java`、`WidgetUpdater.java`），新增 6 张默认封面 `default_cover_01–06.jpg`（Java 代码 `-48.6KB`）。
- **`3.33_V8`**：新增 `KEY_AMBIENT_BLUR`（封面氛围弥散背景）。
- **`3.33_V9` – `3.33_V11`**：连续调优（`+0.3KB` / `+4.7KB` / `+3.1KB`）。
- **`3.33_V12`**：新增 `KEY_SEEKBAR_STYLE`（多款进度轨样式，`+12.3KB`）。
- **`3.33_V13` – `3.33_V16`**：持续完善（`+6.7KB` / `+6.9KB` / `+9.2KB` / `+0.6KB`）。

## [3.0.0 – 3.33_MAGI] — 2026-12-16 ~ 2026-12-17
*来源：相邻历史 ZIP 文件与符号实检 diff*
- **`3.0.0_MAGI`**：新增 `KEY_UI_THEME` 多主题切换（`+20.4KB`）。
- **`3.1.2` – `3.1.8`**：`3.1.2` 引入 `notification_player.xml`（`3.1.8` 移除）；`3.1.4` 新增 `BootResumeReceiver.java` 及 `ACTION_AUTO_RESUME` / `ACTION_PLAY_ONLY` / `ACTION_PAUSE_ONLY`（`+5.3KB`）。
- **`3.2.0` – `3.2.4`**：新增桌面小组件 `DriveWidgetProvider4x1/4x2.java`、`WidgetUpdater.java`、`widget_bg_dark.xml`（`+7.8KB`）并迭代。
- **`3.2.5`**：新增 `ACTION_APPEND_QUEUE`、`ACTION_CLEAR_QUEUE`、`ACTION_CYCLE_MODE`、`ACTION_PLAY_QUEUE_INDEX`（`+3.9KB`）。
- **`3.2.8`**：新增 `KEY_LIFECYCLE_LOG`（死海文書生命周期日志开关，`+5.6KB`）。
- **`3.3.0` – `3.32_debug`**：持续迭代（`+2.2KB` 至 `+9.6KB`）。
- **`3.33_MAGI`**：新增 `LauncherControlReceiver.java`、`ACTION_LAUNCHER_MUSIC_STATE/NEXT/PREV/TOGGLE` 与 `KEY_NIGHT_MODE`（夜航护眼，`+22.5KB`）。

## [2.0.0 – 2.2.5] — 2026-12-16
*来源：相邻历史 ZIP 文件与符号实检 diff*
- **`2.0.0_MAGI`**：移除 `eva_hud_bg.jpg`，新增 `nerv_asuka_logo.png`、`KEY_COMBAT_MODE`（驾驶模式）、`KEY_EMERGENCY_STRIPES`（警戒条纹）（`+11.8KB`）。
- **`2.0.1` – `2.1.1`**：持续功能扩充（`2.1.0` `+4.2KB`、`2.1.1` `+7.8KB`）。
- **`2.1.2_MAGI`**：新增 `KEY_ENABLE_LRCLIB`（LRCLIB 在线歌词开关，`+6.1KB`）。
- **`2.2.0_MAGI`**：新增 `KEY_ORIENTATION_MODE`（横竖屏方向设置，`+6.5KB`）。
- **`2.2.1` – `2.2.2`**：细节微调（`+1.9KB` / `+0.5KB`）。
- **`2.2.3` – `2.2.5`**：`2.2.3` 新增 `KEY_SHOW_LYRIC_STATUS`（遥测行开关）、`KEY_SHOW_STATUS_BAR`（外部系统状态栏开关，`+3.3KB`）。

## [1.5.2 – 1.6.0] — 2026-12-16
*来源：归档 ZIP 实检（含 `EvaThemeViews.java` 与 `ic_launcher`，共 26 文件）+ 用户历史记录*
- `1.5.4` 实检新增 `KEY_ANIMATIONS`、`KEY_AUTO_LYRICS`、`KEY_AUTO_RESUME`、`KEY_LYRIC_SIZE`（`+13.5KB`）；`1.5.3`（`+6.0KB`）与 `1.6.0`（`+3.3KB`）继续完善 EVA 主题与界面。

## [1.3.1 – 1.3.5] — 2026-12-16
*来源：归档 ZIP 实检（`DriveMusic_1.3.1_eva_1to1_github.zip` 等，26 文件）+ 用户历史记录*
- EVA 界面 1:1 布局调整及连续迭代。逐版细节差异「**待核实**」。

## [1.3.0] — 2026-12-16
*来源：归档 ZIP 实检（`DriveMusic_1.3.0_eva_github.zip`，新增 `EvaThemeViews.java`，共 12 个 Java / 25 文件）+ 用户历史记录*
- 开始引入 EVA 主题视觉设计。

## [1.2.2] — 2026-12-16
*来源：归档 ZIP 实检（`DriveMusic_1.2.2_github.zip`，11 个 Java / 24 文件）+ 用户历史记录*
- 黑胶唱片与歌曲信息界面、同步歌词、曲库/播放列表抽屉、歌词搜索功能。

## [1.1.0] — 2026-12-16
*来源：归档 ZIP 实检（`DriveMusic_1.1_playlist_github.zip`、`DriveMusic_1.1_disc_fix_github.zip` 等，11 个 Java / 24 文件）+ 用户历史记录*
- 播放列表功能迭代与黑胶转盘显示修复。

## [1.0.0] — 2026-12-16
*来源：归档 ZIP 实检（`1.0_source` 10 个 Java 新增 `BrowserItem`/`MetadataHelper`/`PlaybackPrefs`；`1.0_NetEase` 新增 `OnlineLyricsHelper.java`；`1.0_NetEase_icon` 新增 `ic_launcher` 共 24 文件）+ 用户历史记录*
- 引入 NetEase 在线歌词功能、应用图标及相关修正版。

## [0.6 Integrated] — 早期源码整合（未编 APK / 未实机验证）
*来源：ChatGPT 历史交付记录（用户已核实，原始文件 `DriveMusic_0.6_Integrated_source.zip` 未在当前 97 份归档索引中）*
- 已确认整合：本地音乐目录浏览、`MediaPlayer` 后台播放服务、播放控制与进度拖动、播放模式与播放队列、断点续播、开机恢复、音频焦点处理、LRC 歌词、专辑封面读取。
- 当时尚未完成：U 盘刷新及完整通知栏控制。

## [0.5 UI] — 早期 UI 原型（未编 APK / 未实机验证）
*来源：ChatGPT 历史交付记录（用户已核实，原始文件 `DriveMusic_0.5_UI_source.zip` 未在当前 97 份归档索引中）*
- 已确认：横屏大封面布局、左侧专辑封面 + 右侧歌词、底部播放控制栏、歌词与歌曲信息切换、基础歌词解析。
- 当时待接入：播放引擎、文件夹浏览、实时歌词同步及开机恢复。

## [0.4 Lyrics] — 早期离线歌词原型（未编 APK / 未实机验证）
*来源：ChatGPT 历史交付记录（`DriveMusic_0.4_Lyrics_source.zip`）+ 归档 ZIP 实检（`DriveMusic_0.4_Lyrics_github.zip`，7 个 Java / 15 文件）*
- 已确认：本地 `.lrc` 歌词解析、同名 `.txt` 回退读取、歌词时间标签解析、时间偏移处理、当前歌词同步高亮、自动滚动、UTF-8 与 GBK 编码兼容尝试。
- 当时尚未完成：完整 1.0 主界面、文件夹浏览与自动恢复功能。

## [0.3] — 早期源码原型（原始归档待核实）
*来源：ChatGPT 历史交付记录（用户已核实曾交付 `DriveMusic_0.3_source.zip`）*
- **标注：ChatGPT 历史交付记录可追溯，原始归档待核实。**
- 当前 97 份归档索引未列出该文件，具体功能清单、内部实现及修复内容尚未恢复，不作凭空补写。
