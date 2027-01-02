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

## 3.33.308 (33608) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：收斂上滑手勢誤觸設定、精簡列表僅顯示歌名，並將沉浸音樂模式併入「沉浸唱片」預設
- 內容：
  - MainActivity.java：dispatchTouchEvent() 上滑開啟設定改為僅在 bottomDockBar 可見範圍內觸發（沉浸模式與歌詞／列表滾動區不再誤觸）
  - MainActivity.java：新增 cleanTrackDisplayTitle() 清理前導曲號、副檔名與重複「歌手 - 」前綴，播放列表與精選列表統一顯示乾淨歌名
  - MainActivity.java / SettingsDrawerViewBuilder.java / MainActivitySettingsHost.java：移除冗餘的獨立「沉浸音樂模式」開關，直接併入現有「沉浸唱片」預設按鈕（點選即開啟／切換其他預設即退出）

## 3.33.307 (33607) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：修復滑切播放列表時歌名欄仍被強制顯示與列表空白的兩個根因
- 內容：
  - ProportionalHudLayer.java：新增 rightPanelListMode 狀態旗標，修復 onLayout() 每幀將 midPanel 強制設回 VISIBLE 的 Bug；橫屏與豎屏切換至列表時皆正確隱藏歌名／狀態欄並將列表擴展至原本歌名區頂部
  - MainActivity.java：保存 inlinePlaylistView 欄位，於 applyRightPanelPage(1) 時保證動態補綁 playlistAdapter，且若 filteredPlaylistRows 為空而佇列非空則即時觸發 rebuildPlaylistRowsFromProxy() 刷新列表

## 3.33.306 (33606) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：修復 V305 沉浸模式底部色差、手機封面滑動失效、移除 LRC·LIST 標籤並讓歌名區隨列表一併切換
- 內容：
  - DiscTapZoneHelper.java：修復首幀 ACTION_MOVE 過 slop 即置位 cancelled 導致滑動永遠觸發不了的 Bug（拆分為 holdCancelled 與 swipeHandled），並將左滑上一首／右滑下一首放寬至全模式（手機豎屏與橫屏皆可用）
  - MagiHudBackgroundView.java：新增 setImmersiveMode(boolean)，沉浸模式隱藏底欄時跳過 78%–100% 不透明 OLED 黑 bottomScrim，消除原底欄區域與上方頁面的色差斷層
  - LyricsPanelBuilder.java：移除多餘的 LRC · LIST 標籤列，保留純淨左右手勢切換
  - ProportionalHudLayer.java / MainActivity.java：切至播放列表時同步隱藏上方歌曲名／狀態區（midCol），讓播放列表完整占據右側高度；midCol 同時支援左右滑動切換回來

## 3.33.305 (33605) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：新增沉浸音樂模式（隱藏底欄／封面左右滑切歌／長按退出）與右側歌詞⇄播放列表手勢切換
- 內容：
  - PlaybackPrefs.java / SettingsDrawerViewBuilder.java / MainActivitySettingsHost.java：新增「沉浸音樂模式」開關（full=04 / carLite=05）與右側面板頁面記憶（right_panel_page）
  - DiscTapZoneHelper.java：支援封面左滑上一首、右滑下一首、點擊播放／暫停，沉浸模式下長按封面（≥650ms）立即退出並恢復底欄；未開啟沉浸模式的豎屏仍保留完整 AT 力場交互
  - ProportionalHudLayer.java / MainActivity.java：底欄隱藏（GONE）時自動釋放底部空間並擴展右側內容區高度，同時清除底部背景遮罩邊界
  - LyricsPanelBuilder.java / MainActivity.java：右側資訊框新增極簡 LRC · LIST 標籤與水平左右滑動切換（不干擾上下滾動），直接復用現有 playlistAdapter 與 ACTION_PLAY_QUEUE_INDEX 播控

## 3.33.304 (33604) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 與背景返回穩幀（併補齊開發歷程 V251–V304）
- 內容：
  - OnlineLyricsCoordinator.java：新增 batch_lrc_checkpoint.txt 原子寫入斷點續傳（.tmp 覆寫），中斷／中止／進程被殺後下次點擊自動跳過已完成與已存在曲目並保留未命中曲目重試，全部完成後自動清除檢查點
  - OnlineLyricsHelper.java：LyricCandidate 新增 wordTimed 標記，pickBetterCandidate() 與 searchAcrossTiers() 改為優先匹配逐字歌詞（僅於強匹配逐字時提前短路）；tryNetEase() 內掃描前 3 候選並將 YRC 逐字加成提高至 +40
  - EvaThemeViews.java / ProgressLyricSyncer.java：EvaLyricTextView 新增 startWordSweep() / resyncWordSweep() 連續時鐘動畫驅動（現代手機 15ms 節流約 60 FPS，API 22 車機維持 28ms），消除原本每 350ms 跳格造成的卡拉 OK 不順滑，並僅在漂移 >80ms 時平滑校準
  - MainActivity.java / LclSyncTurntableView.java / MainActivityHosts.java：現代手機 onResume() 改以 discView.postOnAnimation() 延後一幀啟動轉盤／HUD／uiTicker（等待背景返回封面貼圖合成完畢）；LclSyncTurntableView freshFrame 保留當前角度避免瞬移；sameCover 時跳過重複環境光偏好讀取與無效刷新
  - 同步補齊 magi_archive.json 開發歷程 timeline[] 節點（V251–V304 共 8 個里程碑，累計 122 條）

## 3.33.303 (33603) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：EvaThemeViews.java 一次性徹底拆分：獨立抽離 3 個巨型自訂視圖（4565→1295 行）
- 內容：
  - 一次性將 EvaThemeViews.java 內 3 個巨型 public static final View 零 Host 介面拆分為同包獨立頂級類別：MagiHudBackgroundView.java（1,408 行）、LclSyncTurntableView.java（1,590 行）、EvaEmergencyAlertBackdropView.java（389 行）
  - EvaThemeViews.java 由 4,565 行驟降至 1,295 行（-3,270 行，-71.6%），僅保留共用色彩／主題常數、靜態 Drawable 工廠與 12 個小型 View/Drawable
  - 同步更新全部 10 個引用檔案（ClassicAtFieldRenderer、MainActivity、PortraitLyricsExpandHelper、ProportionalHudLayer、CombatStateApplier、DiscTapZoneHelper、EvaEmergencyConfirmDialog、MainUiRefs、ThemeApplier、UpdateEmergencyOverlay）並補齊子套件 import
  - 通過靜態檢查：全專案 106 個 Java 檔案括號平衡、無殘留 EvaThemeViews.<已拆類> 引用、無缺失的 EvaThemeViews.<符號>、未改動 PlayerService :playback 隔離與任何視覺或播放邏輯

## 3.33.302 (33602) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：熱路徑減壓優化：消除 draw RectF 配置、歌詞動畫插值器復用與暫停態 uiTicker 降頻
- 內容：
  - EvaThemeViews.java：復用 pillRect 欄位，消除對稱柔光膠囊背景 draw() 內的逐幀 new RectF 配置
  - MainActivity.java：uiTicker 改為播放態 350ms、暫停態 900ms 自適應輪詢（減少暫停時 >60% 無效主線程喚醒，切歌／seek／廣播仍即時同步）
  - MainActivity.java：復用靜態 LYRIC_SCROLL_INTERP 與 LYRIC_WAVE_INTERP 插值器，並於 animateLyricScrollTo() 改讀快取的 uiAnimationsEnabledCached，消除切行時重複 SharedPreferences 讀取與最高 9 次/行的插值器配置
  - 未改動 PlayerService :playback 隔離與任何視覺效果，確認 103 個 Java 檔案括號平衡

## 3.33.301 (33601) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：修復 V300 內部 Adapter 可見性編譯錯誤（5 處 notifyDataSetChanged）
- 內容：
  - 將 MainActivity 內的 BrowserAdapter、PlaylistAdapter、FavAdapter 放寬為 package-private，修復 MainActivityHosts 與 MainActivityReceivers 呼叫 BaseAdapter.notifyDataSetChanged() 的 5 處編譯錯誤
  - 確認 MainActivity 內已無任何剩餘 private 內部類
  - MainActivity.java 維持 3,584 行（較 V275 峰值 7,251 行累計減 3,667 行 / -50.6%），未改動 EvaThemeViews 與 PlayerService

## 3.33.300 (33600) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：修復 V299 MainActivityHosts 編譯錯誤（a.a 與同包引用／可見性修正）
- 內容：
  - 修正 MainActivityHosts.java 中 23 處 MainActivity.this 改寫殘留的 a.a 為 a
  - 補全 drawerThemeRefreshers、isFinishing()、isDestroyed()、getLyricsDialogBuilder()、addInfoLine()、triggerOnlineSearch()、applyPlaylistFilter() 的 a. 前綴並修正 new a.PlaylistRow 為 new MainActivity.PlaylistRow
  - 將上述同包成員與 PlaylistRow 內部類放寬為 package-private，全檔掃描確認 0 處 private 衝突與 0 處 a.a 殘留
  - MainActivity.java 維持 3,584 行（較 V275 峰值 7,251 行累計減 3,667 行 / -50.6%），未改動 EvaThemeViews 與 PlayerService

## 3.33.299 (33599) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 瘦身工程正式收官：集中抽離 MainActivityHosts（4100→3584 行，累計減半）
- 內容：
  - 新增同包 MainActivityHosts.java，一次性收攏 19 個匿名 Host 工廠方法與 syncUiRefs()（零新增介面、零行為改動）
  - MainActivity.java 由 4,100 行驟降至 3,584 行（單版淨減 516 行；較 V275 峰值 7,251 行累計減 3,667 行，瘦身幅度 50.6%）
  - 完成全部同包可見性嚴格審計（修正 activeScanFuture 泛型欄位可見性，最終 0 項 private 衝突）
  - 純拆分瘦身工程至此正式封版收官，後續僅隨真實 Bug 修復與新功能開發演進；未改動 EvaThemeViews 與 PlayerService

## 3.33.298 (33598) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：大刀同包直連重構：抽離 MainActivityReceivers 與 MainActivitySettingsHost（4410→4100 行）
- 內容：
  - 改用同包（com.lclsound.player）package-private 直連，不再新增碎片化 Host 介面與 @Override getter 樣板碼
  - 新增 MainActivityReceivers.java（完整遷出 5 個跨進程 BroadcastReceiver，嚴格保持 stateReceiver 先註冊後發初始命令之時序）
  - 新增 MainActivitySettingsHost.java（完整遷出 buildSettingsOverlay 內的 114 行匿名 SettingsDrawerViewBuilder.Host 轉發類）
  - MainActivity.java 由 4,410 行驟降至 4,100 行（單版淨減 310 行，累計較 V275 峰值 7,251 行減 3,151 行），基準線同步為 4100
  - 零 private 可見性衝突，未改動 EvaThemeViews 與 PlayerService

## 3.33.297 (33597) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：全量文檔同步並抽離 TrackChangeCoordinator（4464→4410 行）
- 內容：
  - 新增 ui/TrackChangeCoordinator.java（使用 MainUiRefs 接管切歌 UI 重置、背景歌詞與封面解析、AT 力場自動展開排程及自動線上歌詞搜尋）
  - MainActivity.java 由 4,464 行降至 4,410 行（淨減 54 行，累計較 V275 峰值 7,251 行減 2,841 行），基準線同步為 4410
  - 修正 magi_archive.json 中 V296 排序與條目位置，並補齊 V274–V297 的 CHANGELOG.md、docs/VERSION_HISTORY.md、HISTORY_AUDIT.md、docs/ARCHITECTURE.md、docs/GOLDEN_REGRESSION.md 與 README.md
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.296 (33596) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：Step 3 推進：導入共享 MainUiRefs 視圖容器（4482→4464 行）
- 內容：
  - 新增 ui/MainUiRefs.java 集中管理 46 個主畫面常用視圖參考，於 buildUi() 末端一次同步
  - 重構 DockLayoutHelper、PortraitLyricsExpandHelper、SleepTimerUiHelper、ThemeApplier、CombatStateApplier 與 ProgressLyricSyncer 直接讀取 MainUiRefs
  - 移除六處匿名 Host 類別重複視圖 getter 樣板碼（MainActivity.java 由 4,482 行降至 4,464 行，淨減 18 行）
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.295 (33595) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：Step 2 推進：抽離 CombatStateApplier 與 ProgressLyricSyncer（4690→4482 行）
- 內容：
  - 新增 ui/CombatStateApplier.java（抽離 180 行暴走／緊急狀態切換視覺邏輯）
  - 新增 lyrics/ProgressLyricSyncer.java（抽離 136 行進度條／同步率／逐字逐行掃光與自動滾動波浪同步）
  - MainActivity.java 由 4690 行降至 4482 行（淨減 208 行，累計較 V275 峰值 7,251 行減 2769 行），基準線同步為 4482
  - 全部跨套件引用核驗為 public，未改動 EvaThemeViews 與 PlayerService

## 3.33.294 (33594) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：Step 1 完工：抽離 buildUi 中欄／右欄歌詞／底欄控制區（4930→4690 行）
- 內容：
  - 新增 ui/MidInfoPanelBuilder.java、ui/LyricsPanelBuilder.java、ui/BottomDockBarBuilder.java（統一採用 Result 模式）
  - MainActivity.java 由 4930 行降至 4690 行（淨減 240 行，累計較 V275 峰值 7,251 行減 2561 行），基準線同步為 4690
  - 全部 dp(float) 重載與 public 可見性已核驗，未改動 EvaThemeViews 與 PlayerService

## 3.33.293 (33593) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 正式跌破 5,000 行：抽離 DiscTapZoneHelper（5030→4930 行）
- 內容：
  - 新增 ui/DiscTapZoneHelper.java（獨立 AT 力場輕點／長按蓄力／部署／取消手勢狀態機，以極簡 5 方法 Host 解耦）
  - MainActivity.java 由 5030 行降至 4930 行（淨減 100 行，累計較 V275 峰值 7,251 行減 2321 行），基準線同步為 4930
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.292 (33592) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：buildUi() 瘦身：抽離左側檔案庫抽屜為 FolderDrawerViewBuilder（5180→5030 行）
- 內容：
  - 新增 ui/FolderDrawerViewBuilder.java（比照 PlaylistDrawerViewBuilder 的 Result 模式，將左側滑出資料夾抽屜從 buildUi() 獨立搬出）
  - MainActivity.java 由 5180 行降至 5030 行（淨減 150 行，累計較 V275 峰值 7,251 行減 2221 行），基準線同步為 5030
  - 保留全部既有功能、跨套件 public 可見性與 PlayerService :playback 隔離，未動 EvaThemeViews／PlayerService

## 3.33.291 (33591) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：修復 V290 Gradle 編譯 8 處錯誤（scheduleOnlineLyricsSearch／ExecutorService／dp float 重載）
- 內容：
  - MainActivity.java:3268：將遺失的 scheduleOnlineLyricsSearch(query, delayMs) 改接 uiHandler.postDelayed(() -> { if (!activityDestroyed) triggerOnlineSearch(query); }, delayMs)
  - MainActivity.java:4675：補全 java.util.concurrent.ExecutorService 全限定型別
  - SleepTimerUiHelper.Host：補齊 int dp(float value) 重載介面並於 MainActivity 實作（修復 5 處 float→int 精度損失）
  - ThemeApplier.java:193：將 host.dp(1.2f) 改為既有的 host.dpFloat(1.2f)

## 3.33.290 (33590) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：零轉接大刀：獨立抽出 ProportionalHudLayer（5547→5179 行）
- 內容：
  - 將靜態內部類 ProportionalHudLayer 完整搬遷至 layout/ProportionalHudLayer.java（零 Host 轉接開銷）
  - 公開 LayoutModeListener 與綁定介面供 MainActivity 直接引用
  - MainActivity.java 由 5547 行降至 5179 行（淨減 368 行，累計較 V275 峰值 7,251 行減 2072 行），基準線同步為 5179
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.289 (33589) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 繼續瘦身：抽離豎屏全螢幕歌詞展開與主題應用器（5664→5547 行）
- 內容：
  - 抽離 layout/PortraitLyricsExpandHelper.java（豎屏全螢幕歌詞展開／收起過場動畫與延遲置中同步）
  - 抽離 ui/ThemeApplier.java（機體主題色、環形樣式、按鈕與抽屜背景套用）；同步將 UiThemeSpec 5 個跨套件欄位改為 public final
  - MainActivity.java 由 5664 行降至 5547 行（淨減 117 行，累計較 V275 峰值 7,251 行減 1704 行），基準線同步為 5547
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.288 (33588) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 繼續瘦身：抽離 Dock 布局與手動封面私有儲存模組（5833→5664 行）
- 內容：
  - 抽離 layout/DockLayoutHelper.java（寬螢幕單列與分屏／窄螢幕雙列控制列排布，以窄 Host 介面解耦）
  - 抽離 cover/ManualCoverStorage.java（手動鎖定封面私有儲存、8MB 單檔檢查、原子更名、48MB LRU 清理）
  - MainActivity.java 由 5833 行降至 5664 行（淨減 169 行，累計較 V275 峰值 7,251 行減 1587 行），基準線同步為 5664
  - 未改動 EvaThemeViews 與 PlayerService

## 3.33.287 (33587) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 突破 6,000 行大關：抽離緊急確認彈窗、休眠狀態綁定與歌詞行樣式器（6163→5833 行）
- 內容：
  - 抽離 ui/EvaEmergencyConfirmDialog.java（FINAL GATE 緊急確認覆蓋層與 WindowInsets／劉海安全區適配）
  - 抽離 ui/SleepTimerUiHelper.java（活動限界／休眠倒數狀態文字、迷你徽章、標題列樣式與五態按鈕刷新）
  - 抽離 lyrics/LyricRowStyler.java（一般模式與作戰卡片模式同步歌詞行樣式與深度縮放）
  - MainActivity.java 由 6,163 行降至 5,833 行（淨減 330 行，累計較 V275 峰值 7,251 行減 1,418 行），基準線同步為 5,833
  - 全部跨套件引用成員核驗為 public，未改動 EvaThemeViews 與 PlayerService

## 3.33.286 (33586) · 2027-01-01 · 待驗證
- 貢獻者：Gemini・哈基米貓娘
- 標題：MainActivity 瘦身大刀：抽離歌曲編輯彈窗、更新緊急覆蓋層與批次歌詞檢索（6599→6163 行）
- 內容：
  - 抽離 cover/TrackEditDialogHelper.java（歌曲資訊覆寫／洗詞／互換／手動鎖定封面彈窗，以窄 Host 介面解耦）
  - 抽離 update/UpdateEmergencyOverlay.java（版本更新緊急警報覆蓋層與前景／後台下載進度控制）
  - 擴充 lyrics/OnlineLyricsCoordinator.java（新增靜態 startBatchDownload 與窄 BatchHost 介面，接管批次補全歌詞執行緒）
  - MainActivity.java 由 6,599 行降至 6,163 行（淨減 436 行），更新 ci-static-check.py 基準線至 6,163
  - 保留全部既有功能、跨套件 public 可見性與 PlayerService :playback 隔離，未動 EvaThemeViews／PlayerService

## 3.33.285 (33585) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V285 修復剩餘 2 處編譯錯誤（補齊 SettingsDrawerController import、getFavorites 改回 List<String>）
- 內容：
  - MainActivity.java：補齊遺漏的 import com.lclsound.player.ui.SettingsDrawerController;。
  - FavoritesCoordinator.java + MainActivity.java：Host.getFavorites() 回傳型別由 Set<String> 對齊為既有 svcFavorites 的 List<String>，維持直接移除精選的語意零變更。

## 3.33.284 (33584) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V284 修復跨套件編譯錯誤（UiThemeSpec motion token 改為 public）
- 內容：
  - UiThemeSpec.java：將 motionFastMs / motionStdMs / motionSlowMs 由 package-private 改為 public final，修復 settings/SettingsDrawerHost 跨套件存取編譯失敗（compileFullReleaseJavaWithJavac）。
  - 已對 V276–V282 全部 12 個新增子套件類別進行跨套件成員可見性稽核，其餘引用皆為 public。

## 3.33.283 (33583) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V283 MainActivity 重構 Phase G：收口架構文件、CI 基線錨定與全量金樣交接
- 內容：
  - docs/ARCHITECTURE.md：收錄 V275–V283 全部 12 個新抽離模組/工廠/測試、單向依賴圖、行數演進表與剩餘 DEFER 清單。
  - scripts/ci-static-check.py：MainActivity.java 監控基線從 7,251 錨定至 6,598 行（累計淨減 -653 行；淨增 > 50 行 WARN 不阻斷）。
  - 全量金樣 G1–G12 交接至本地 Gradle 編譯與實機/車機驗收（未在雲端標假 VERIFIED）。
  - 本版本未改產品預設行為。

## 3.33.282 (33582) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V282 MainActivity 重構 Phase F：抽離 OrientationLayoutController
- 內容：
  - layout/OrientationLayoutController.java：以窄 Host 介面承接 updateOverlayPanelWidths() 與 applySystemBarsPreference()（完整保留 API 21/28/29/30 系統欄與挖孔適配旗標）。
  - dispatchTouchEvent() 與 EvaThemeViews 繪製按規格保持不動，避免改變觸控手感與戰鬥/AT 場視覺基線。
  - MainActivity.java 行數 6677 -> 6598（-79 行）。
  - 本版本未改產品預設行為。

## 3.33.281 (33581) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V281 MainActivity 重構 Phase E：抽離 SettingsDrawerHost 與 UpdateUiCoordinator
- 內容：
  - settings/SettingsDrawerHost.java：以窄 Host 介面承接設定抽屜開合動畫、即時關閉與折疊重置，保留 SettingsDrawerViewBuilder 僅負責建置控件。
  - update/UpdateUiCoordinator.java：以窄 Host 介面承接靜默更新檢查與設定底欄版本角標/脈衝動畫刷新，下載與校驗維持在 AppUpdateManager。
  - MainActivity.java 行數 6824 -> 6677（-147 行）。
  - 本版本未改產品預設行為。

## 3.33.280 (33580) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V280 MainActivity 重構 Phase D：抽離 LyricsSession 與 OnlineLyricsCoordinator
- 內容：
  - lyrics/OnlineLyricsCoordinator.java：以窄 Host 介面封裝 OnlineLyricsHelper 多源檢索、本地檔案空解析時回退記憶體文字，完整保留 V273 空詞防誤報成功守衛與 V274 QQ 換行解碼。
  - lyrics/LyricsSession.java：以窄 Host 介面承接狀態欄格式化、偏移調節（nudgeOffsetMs）、空態面板渲染與 applyLyrics() 裝配。
  - MainActivity.java 行數 6841 -> 6824（-17 行）。
  - 本版本未改產品預設行為。

## 3.33.279 (33579) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V279 MainActivity 重構 Phase C2+C3：抽離 TrackRowFactory、PlaylistCoordinator 與 FavoritesCoordinator
- 內容：
  - ui/TrackRowFactory.java：統一承接隊列、精選、最近與常聽列表項及心形按鈕複用渲染。
  - playlist/PlaylistCoordinator.java：以窄 Host 介面承接佇列重建與純靜態 matchesQuery() 過濾。
  - playlist/FavoritesCoordinator.java：以窄 Host 介面承接精選/最近/常聽點擊與長按選單（含編輯、精選切換、播放歷史移除），經 PlayerCommandBridge 下發指令。
  - MainActivity.java 行數 6897 -> 6841（-56 行）。
  - 本版本未改產品預設行為。

## 3.33.278 (33578) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V278 MainActivity 重構 Phase C1：抽離 LibraryScanCoordinator
- 內容：
  - library/LibraryScanCoordinator.java：以窄 Host 介面承接三模式統一掃庫（executeUnifiedScan）、掃描 HUD 狀態與色調、計數/脈衝動畫及佇列確認逾時計時；Executor 由 MainActivity 注入，不私建執行緒池。
  - MainActivity.java 行數 7150 -> 6897（-253 行）。
  - 本版本未改產品預設行為。

## 3.33.277 (33577) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V277 MainActivity 重構 Phase B3：抽離 CoverDisplayController
- 內容：
  - cover/CoverDisplayController.java：以窄 Host 介面承接封面位圖切換、背景模糊聯動、異步刷新防串曲代數校驗（displayCoverGeneration）、封面來源回退與經 PlayerCommandBridge 下發覆蓋指令。
  - MainActivity.java 行數 7159 -> 7150（-9 行）。
  - 本版本未改產品預設行為。

## 3.33.276 (33576) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V276 MainActivity 重構 Phase B1+B2：抽離 PlayerCommandBridge 與 ExternalAudioIntentHandler
- 內容：
  - bridge/PlayerCommandBridge.java：承接 sendPlayerCmd / sendPlayerAction / requestPlayerState / sendCoverOverride 與純靜態 estimatePositionMs()；不改變任何跨進程 ACTION_* 或 extra 契約。
  - intent/ExternalAudioIntentHandler.java：以窄 Host 介面承接 file/content 外部音訊開啟與 Android 10+ 限額暫存快取（含純靜態 guessExtensionForMime / pruneOldTempFiles）。
  - test/bridge/PlayerCommandBridgeTest.java：新增純函數 JUnit 單元測試。MainActivity.java 行數 7251 -> 7159（-92 行）。
  - 本版本未改產品預設行為。

## 3.33.275 (33575) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V275 MainActivity 重構 Phase A：職責分區索引、金樣清單與行數門禁基線
- 內容：
  - MainActivity.java：僅在檔頭新增 11 個職責分區索引註解（Bridge/Intent/Library/Playlist/Fav/Lyrics/Cover/Settings/Layout/Update/Shell），零業務方法移動、零邏輯變更（原始 7,197 行 -> 含註解 7251 行）。
  - docs/GOLDEN_REGRESSION.md：落地 G1–G12 金樣回歸驗收矩陣與 Phase A–G 重構原則。
  - scripts/ci-static-check.py：新增 MainActivity.java 行數監控（基線 7251 行，淨增 > 50 行輸出 WARN 不阻斷）。
  - 本版本未改產品預設行為。

## 3.33.274 (33574) · 2027-01-01 · RELEASED
- 貢獻者：訓練員／Gemini・哈基米貓娘
- 標題：V274 修復 QQ 音樂歌詞換行折疊 Bug 與多源候選可解析性校驗
- 內容：
  - OnlineLyricsHelper.java：移除 tryQQMusic() 會將換行符折疊為空格導致整首 LRC 被 [ti: 跳過的 android.text.Html.fromHtml()，改用純 Java decodeHtmlEntities()（支援具名實體與十進制/十六進制數字實體）完整保留換行；同時改為串接全部歌手並對齊 sc >= 0 門檻。
  - OnlineLyricsHelper.java：新增 makeCandidate() 統一在四個歌詞源（NetEase / Kugou / QQ / LRCLIB）回傳候選前先執行 LyricsParser.parseText() 校驗，並以實際是否存在 timeMs >= 0 行判定 synced，杜絕壞歌詞搶占高分。
  - OnlineLyricsHelper.java：LRCLIB 改為傳遞真實 scoreCandidate() 分數參與跨源競優；LYRIC_SIMP/LYRIC_TRAD 補齊「費陳樺／费陈桦」常見簡繁配對，減少歌手名繁簡差異誤扣分。

## 3.33.273 (33573) · 2026-12-31 · 待本地 Gradle 驗收
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復空歌詞誤報成功、補齊精選長按菜單、升級播放歷史 SQLite V2 明細表
- 內容：
  - 保存前校驗有效歌詞行並修正 UI 誤報；補齊 `favListView` 長按編輯/移出/刪歷史菜單；`PlaybackHistoryStore` 無損升級 V2 新增 `play_events` 流水表（最多 `10,000` 條）。

## 3.33.272 (33572) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / DeepSeek・鯨魚娘 / Gemini・哈基米貓娘
- 標題：全量審查修正 carLite 焦點探針（遍歷全部前景進程、過濾 :playback 與 com.syu.ms）
- 內容：
  - `getForegroundProcessesApi22()` 遍歷全部 `IMPORTANCE_FOREGROUND` 進程並排除 `com.syu.ms` 與 `:playback`，消除漏觸發與 `:playback` 誤判；首 tick 寫入 `lifecycle.log`。

## 3.33.271 (33571) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / DeepSeek・鯨魚娘 / Gemini・哈基米貓娘
- 標題：注入實機 ADB 驗證的 FYT 精準包名（com.syu.bt / com.syu.us / com.android.launcher4）並提速探針至 1.5s
- 內容：
  - 依實機 ADB 結果顯式匹配藍牙/倒車/桌面包名，探針間隔調整為 `1.5s`（`full` 手機版零影響）。

## 3.33.270 (33570) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：新增 carLite 專屬焦點恢復探針（退出藍牙回桌面自動續播）
- 內容：
  - 僅在 `carLite` + `API <= 22` 暫掛期間每 `2.5s` 檢查一次（最長 `180s`），退回桌面且無其他音訊輸出時自動 `requestFocusAndStart()`。

## 3.33.269 (33569) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：依車機實拍日誌修復切回 LCL 跳過焦點暫掛續播（藍牙不補發 AUDIOFOCUS_GAIN）
- 內容：
  - `ACTION_AUTO_RESUME` 與 `ACTION_REQUEST_STATE(fromForeground=true)` 在焦點暫掛且非手動暫停時主動 `requestFocusAndStart()` 恢復原進度與方向盤按鍵。

## 3.33.268 (33568) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復切開車機藍牙再切回 LCL 無聲且方向盤按鍵失效
- 內容：
  - `onResume` 切回前台且仍在播時主動重申音訊焦點、重奪方向盤控制權並恢復音量；`AUDIOFOCUS_GAIN` 在 `isPlaying` 分支補回 `claimMediaButtonOwnership`。

## 3.33.267 (33567) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復車機 API 22 下載完成後自動安裝彈出「解析失敗」
- 內容：
  - API `< 24` 更新 APK 改存 `externalCacheDir/updates` 並補齊可讀權限，解決系統安裝器跨 UID 讀取私有 `cacheDir` 報解析失敗問題。

## 3.33.266 (33566) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：收口車機播放邊界隱藏 Bug（搶佔狀態清理、劃卡重置、跨重啟髒值、焦點拒絕誤暫停與斷連暫停）
- 內容：
  - 清理 `pauseByUser/playByUser` 搶佔殘留、`onTaskRemoved` 重置 `ui_in_foreground`、冷啟動清理 `elapsedRealtime` 髒值、`MP_PREPARING` 焦點失敗不誤寫 `userPaused`、註冊 `ACTION_AUDIO_BECOMING_NOISY`。

## 3.33.265 (33565) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復車機倒車後視鏡搶佔焦點後不續播且切回桌面問題
- 內容：
  - 新增 `wasUiRecentlyForeground` 與 180 秒 `AUDIOFOCUS_LOSS` 恢復視窗，`AUDIOFOCUS_GAIN` 時自動續播並按原前背景狀態決定是否拉回前台（`350ms`）。

## 3.33.264 (33564) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復車機焦點搶佔誤寫手動暫停、區分前背景點火恢復、消滅切回閃字與時間未同步提示
- 內容：
  - `AUDIOFOCUS_LOSS` 不再永久寫入 `userPaused=true`；新增跨進程 `ui_in_foreground` 嚴格區分點火喚醒前背景；先註冊 `stateReceiver` 再發請求並移除恢復閃字；更新錯誤附加 GPS 對時提示。

## 3.33.263 (33563) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：API 22 下載端點 TLSv1.2 相容包裝、失敗域名診斷與車機更新彈窗防裁切
- 內容：
  - API `< 26` 顯式啟用 `TLSv1.2`（保留 SNI 與證書校驗），關閉 keep-alive/快取、調高逾時至 `30s/45s`、同 hop 自動重試 1 次，錯誤附加 `[host #hop]` 與 `[CA:狀態]`；更新彈窗 `1024×600` 說明區防裁切。

## 3.33.262 (33562) · 2026-12-31 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：橫屏雙端比例統一（車機封面留白舒展＋手機寬屏封面歌詞居中聚攏）
- 內容：
  - 車機左上留白加大（`0.295f` / `14dp` / `24dp`）；手機超寬屏封面與右欄（`0.44w..0.90w`）向中心聚攏，分隔線同步對齊。

## 3.33.261 (33561) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：接入逐字歌詞（YRC / Enhanced LRC）＋非常事態警告框新增「重配覆蓋」按鈕
- 內容：
  - 新增 Enhanced LRC / YRC 逐字解析與字級卡拉 OK 掃光（`+3 @Test`）；非常事態警告框新增「重配覆蓋」按鈕支援全庫重配覆寫 `.lrc`。

## 3.33.260 (33560) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：歌詞跨源自動擇優與版本防錯配（支援手動重搜覆寫舊 .lrc）
- 內容：
  - `OnlineLyricsHelper` 跨源自動擇優＋版本詞懲罰（`-60`）＋精確時長加分；手動重搜支援直接覆寫舊錯誤 `.lrc`。

## 3.33.259 (33559) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：消除返回前台唱片凍結卡頓（現代手機零延遲續轉＋減少跨進程佇列序列化）
- 內容：
  - `MainActivity.onResume()` 現代手機首幀立即續轉（移除 64ms 延遲），API ≤ 22 / `carLite` 收斂至 96ms；僅在 `svcQueue` 為空時拉取完整佇列。

## 3.33.258 (33558) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復自動切歌重複播放開頭＋方案 A 居中羽化分隔線與統一柔光歌詞膠囊
- 內容：
  - `PlayerService` crossfade 中途完成直接接管 `nextPlayer` 防止開頭重播；`EvaThemeViews` 採用方案 A 居中羽化細線並統一橫豎屏柔光歌詞膠囊（保留 `import android.os.Build;`）。

## 3.33.257 (33557) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復反覆開啟 App 封面卡頓（去重重繪／AT 力場同曲不重播／API 22 穩幀）
- 內容：
  - 同封面去重重繪、同曲重開不重播 AT 力場、`onResume` 延遲 `180ms`、API 22 / `carLite` 幀間隔下限 `28ms` 與 `2.5°` 單幀鉗位。

## 3.33.256 (33556) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：補齊 ECC 根證書（Sectigo E46 等 4 張）並強化 API 22 逐塊 PEM 解析
- 內容：
  - 補齊 `Sectigo Root E46`、`USERTrust ECC`、`DigiCert G3`、`ISRG Root X2` 四張 ECC 根證書並移除註解行；`AppUpdateManager` 改為逐塊解析並在 Trust anchor 錯誤時附加 `[CA:狀態]`。

## 3.33.255 (33555) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：補回車機預設音樂 Intent DEFAULT 類別（恢復桌面音樂圖示綁定）
- 內容：
  - 於 `AndroidManifest.xml` `.MainActivity` 的 `MAIN`/`LAUNCHER` 與 `MAIN`/`APP_MUSIC` 補回 `<category android:name="android.intent.category.DEFAULT" />`，並完成 `V170→V254` 與 `V230→V240` 全量遺失檢查。

## 3.33.254 (33554) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：車機橫屏右側視覺平衡：標題與歌詞統一置中並提升暗行對比度
- 內容：
  - 依 `1000212142.jpg` 將橫屏右側欄曲名、副標、狀態列與歌詞統一置中對齊，並提升暗行透明度至 `0.84/0.62/0.36`。

## 3.33.253 (33553) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：設定頁最終排序：SECTOR 05 聽感引擎 / SECTOR 06 死海文書壓軸
- 內容：
  - 調整為 `SECTOR 01` 系統、`02` 外觀、`03` 歌詞、`04` 休眠、`05` 聽感引擎、`06` 死海文書（`carLite`：運行記錄）。

## 3.33.252 (33552) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：設定頁排版對齊：聽感引擎移至末尾並統一命名為 SECTOR 06
- 內容：
  - 依截圖 `1000212133.jpg` 將 `AUDIO // 聽感引擎` 移至 `SECTOR 05` 之後，並統一命名為 `SECTOR 06 // 聽感引擎`。

## 3.33.251 (33551) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：聽感引擎 1.1：5 檔場景均衡器（EQ）＋ ISO 226 小音量等響度補償
- 內容：
  - 新增 `audio/EqPresetCurve.java`（+5 `@Test`），全庫單測達 **15 個測試類 / 57 條 `@Test`**。
  - `PlayerService` 接入原生 `Equalizer` + `BassBoost` 與 `ACTION_REFRESH_AUDIO_FX` 即時生效。
  - `AUDIO // 聽感引擎` 擴為 4 項（新增 `03 // 場景均衡器` 與 `04 // 夜間小音量等響度補償`）。

## 3.33.250 (33550) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：聽感引擎 1.0：ReplayGain/R128 響度歸一化＋Gapless 無縫切歌＋余弦交叉淡入淡出
- 內容：
  - 新增 `audio/ReplayGainParser.java`（+5 `@Test`）、`audio/ReplayGainTagReader.java`、`audio/TransitionEnvelope.java`（+5 `@Test`）；全庫單測達 **14 個測試類 / 52 條 `@Test`**。
  - `PlayerService` 接入 ReplayGain/R128 響度歸一化（含 `LoudnessEnhancer` 與 128 項 LRU）、原生 `setNextMediaPlayer()` 無縫切歌與雙實例余弦等功率 Crossfade。
  - 設定頁新增預設收起的 `AUDIO // 聽感引擎` 卡片（`01 // 響度歸一化`、`02 // 無縫切歌與交叉淡入淡出`：`關閉 / 無縫 / 3s / 5s`）。

## 3.33.242 (33542) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：合併「04 // 車機輕量協議」入頂部「駕駛夜航」預設
- 內容：
  - 移除 `SECTOR 01` 重複的 `04 // 車機輕量協議` 開關，改由頂部「駕駛夜航」統一聯動 `carLite` 輕量渲染與 `autoResume`。
  - `carLite` 風味下於 `SECTOR 01` 獨立保留 `04 // 喚醒時自動拉回主介面`（`full=3項` / `carLite=4項`）。
  - 清理 `onCarLiteModeToggled` 與冗餘 `syncBlurBtn` / `syncAtAutoBtn`。

## 3.33.241 (33541) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復三檔場景預設與 SECTOR 02 雙向即時同步
- 內容：
  - 於 `SettingsDrawerViewBuilder.java` 提升 `SECTOR 02` 6 項關聯控制項參照並將 `08 // 夜航暗琥珀濾鏡` 改用 `addSettingToggleRowWithSync`。
  - 點擊 `00 // 場景預設` 後即時呼叫 `syncSector2FromPrefs` 同步所有關聯按鈕與開關；手動變更任一選項或切換車機輕量協議後即時呼叫 `syncPresetHighlight` 更新頂部預設高亮。
  - `Host` 與 `MainActivity.java` 零改動。

## 3.33.240 (33540) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / DeepSeek・鯨魚娘 / Gemini・哈基米貓娘
- 標題：UI 拼裝層物理抽離：SettingsDrawerViewBuilder / PlaylistDrawerViewBuilder / LyricsDialogBuilder
- 內容：
  - 新增 `ui/SettingsDrawerViewBuilder.java`（1214 行）、`ui/PlaylistDrawerViewBuilder.java`（424 行）、`ui/LyricsDialogBuilder.java`（151 行），均以顯式 `Host` 回調與 `MainActivity` 通信，並復用既有三個控制器。
  - `MainActivity.java` 由 8231 行瘦身至 7142 行（-1089 行），行為、視覺、資源零變更。
  - `UiThemeSpec` 跨包可見性放寬為 `public`；修正 `LyricsParserTest` 既有斷言順序預存失敗（未改 `parseText`）。
  - 順手修復 `EvaThemeViews` 預存 `WrongCall` 致命 Lint 錯誤（`super.onDraw` 移入 `onDraw` 覆寫，同 main `bb0b09a`）。
  - 驗收：`testFullDebugUnitTest`（12 類 / 42 條 `@Test` 全綠）、`assembleFullDebug assembleCarLiteDebug lintFullDebug`、`verify-archive.py`、`ci-static-check.py`。

## 3.33.230 (33530) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：抽離三大控制器狀態層（SettingsDrawer / Lyrics / PlaylistDrawer）
- 內容：
  - 新增 `SettingsDrawerController`、`LyricsController`、`PlaylistDrawerController` 及對應 3 套 JUnit 4 單測（+9 `@Test`）。
  - 全庫獨立模組達 **17 個**，單元測試達 **12 個測試類 / 42 條 `@Test`**。

## 3.33.220 (33520) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：P3 架構收口：ResumeAnimationCoordinator 與 VisualPresetResolver
- 內容：
  - 新增純 Java `ResumeAnimationCoordinator`（+4 `@Test`）與 `VisualPresetResolver`（+3 `@Test`），全庫單測達 **9 個測試類 / 33 條 `@Test`**。
  - `MainActivity` 移除原始 `isResumedForAnim` 改走世代保護狀態機，預設按鈕高亮改為動態反向解析。

## 3.33.210 (33510) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：P2 體驗躍遷：三場景一鍵預設（駕駛夜航 / 沉浸唱片 / 極簡省電）
- 內容：
  - 新增 `ui/VisualPreset.java` + `VisualPresetTest.java`（3 `@Test`）。
  - `PlaybackPrefs` 新增 `KEY_VISUAL_PRESET`，`MainActivity` 設定頁頂部新增 `00 // 場景預設` 快速列。

## 3.33.203 (33503) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：P1 瘦身收口：清理不可達徽標與死代碼、主題常數更名、直連 R.raw 與低內存回收
- 內容：
  - 刪除 `nerv_unit_00/01/02.webp`、`KEY_ENABLE_LRCLIB`、`KEY_NERV_BADGE_MODE`、`syncStripesBtn`。
  - 常數重命名為 `THEME_UNIT_00 / THEME_UNIT_01 / THEME_UNIT_02`。
  - `AppUpdateManager` 直連 `R.raw.lcl_extra_roots`；補 `onTrimMemory()` 釋放預烘焙 AT 力場紋理。

## 3.33.202 (33502) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：車機 AT 力場預烘焙加速層、開關聯動、診斷日誌與移除長按提示詞
- 內容：
  - 新增 `theme/BakedAtFieldCache.java`，車機端走預烘焙紋理 GPU 合成。
  - AT 力場選樣式自動聯動開啟動效，`carLite` 切歌錯峰 `220ms`。
  - 補齊 `ATField` 觸發/跳過/異常日誌，移除「長按展開 // HOLD」提示詞。

## 3.33.201 (33501) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：車機全材質對齊（方案 B）、設定頁文案精簡、底部版本區改隨頁滾動與補齊公開 CA 根證書
- 內容：
  - 方案 B 開放 `carLite` 4 套外圈/按鍵材質與非經典互動。
  - 設定頁去括號 EVA 風格化，`SECTOR 02` 計數改 `7項`（`full`）/ `8項`（`carLite`）。
  - `verFooter` 移入 `ScrollView` `body` 末尾不再固定遮擋。
  - 新增 `app/src/main/res/raw/lcl_extra_roots.pem` 修復 API 22 車機更新 HTTPS 憑證鏈。

## 3.33.200 (33500) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：V200 封版：預設視覺升級、三機編號對齊、液態玻璃跳幀與恢復卡頓修復、設定頁精簡與 GitHub 文檔齊備
- 內容：
  - 預設背景氛圍改 `1`（流光極光）、唱片外圈改 `1`（液態玻璃）、機器主題改 `0`（EVA-00 蒼藍）。
  - 三機內部 ID 正式對齊 `0=EVA-00` / `1=EVA-01` / `2=EVA-02`。
  - 修復液態玻璃一圈線條跳幀與背景/解鎖恢復瞬間唱片卡頓（`resetRotationClock()` + `64ms` 延遲恢復）。
  - 精簡設定頁 `SECTOR 02`（`10→6/7項`）與 `SECTOR 03` 冗餘 LRCLIB 開關。
  - 同步 GitHub 展示版 `README.md`、`REFACTOR_REPORT.md`、`TEST_REPORT.md`、`VISUAL_REGRESSION_REPORT.md` 與全套歷史檔案。

## 3.33.199 (33499) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：重構實質接線收口與重複舊程式碼清理
- 內容：
  - 清理 `PlayerService` 冗餘舊 `wakeLock` 欄位，全面改走 `WakeLockController`。
  - `AppUpdateManager` 接入 `UpdateFlavorGuard.matchesCurrentFlavor()` 移除重複內聯判斷。
  - `LyricsSyncHelper` 對齊 ±120,000 ms 實際範圍並接入 `MainActivity.adjustLyricOffset()`。

## 3.33.198 (33498) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：重構 Stage 3B 完成全模組分層收口與 23 個 JVM 單測案例
- 內容：
  - V197（Stage 3A）更新為已驗收通過。
  - 新增 `media/MediaTransportActions`、`ui/LyricsSyncHelper`、`update/UpdateFlavorGuard`、`data/TrackFilterHelper` 與對應 JUnit 單測，輸出 `ARCHITECTURE.md`。

## 3.33.197 (33497) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：重構 Stage 3A（MainActivity 格式化層與死海文書主題常數抽離＋單測擴充）
- 內容：
  - V196（Stage 2）更新為已驗收通過。
  - 抽離 `ui/PlayerFormatters.java` + `PlayerFormattersTest.java` 與 `full` 專屬 `ui/DeadSeaScrollsTheme.java`，全量保留原有互動與視覺。

## 3.33.196 (33496) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：重構 Stage 2（抽離 theme 調色盤與材質工廠）並更新死海文書驗收狀態
- 內容：
  - 將 `3.33.188–3.33.195` 在死海文書與歷史台帳中的狀態全面更新為已驗收通過（`VERIFIED`）。
  - 抽離 `theme/LclPalette.java` 與 `theme/RingMaterialDrawableFactory.java`，`EvaThemeViews.java` 保留同名靜態轉發入口，視覺與介面零變化。

## 3.33.195 (33495) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：重構 Stage 0 + Stage 1（JUnit 測試護網＋純 Java 播放狀態機與 WakeLock 控制器）
- 內容：
  - 新增 JUnit 4.13.2 與 14 個核心單元測試（`PlaybackStateMachineTest` + `LyricsParserTest`）。
  - 新增 `player/PlaybackStateMachine.java` 與 `player/WakeLockController.java` 並安全接入 `PlayerService.java`。
  - 新增 `REFACTOR_AUDIT.md`，完整保留 V193/V194 與 `stage1-stage2-fixed` 全部改動。

## 3.33.194 (33494) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復暴走模式頂欄復現遮擋唱片與播放核按鈕未聯動緊急紅
- 內容：
  - 統一非經典模式暴走狀態頂欄隱藏條件，徹底解決銘牌壓住唱片。
  - 補齊中央播放核按鈕 `btnPlay` 在暴走模式下的緊急紅聯動。

## 3.33.193 (33493) · 2026-12-30 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：基於 stage1-stage2-fixed 釋放橫屏鉗制並有機融合封面與外圈
- 內容：
  - 完整保留 GPT `stage1-stage2-fixed` 全部修復與 CI 加固。
  - 釋放隱形頂欄對 `maxR` 的鉗制並將唱片光學居中於左側區域。
  - 收緊非經典三套材質（液態玻璃／懸浮光暈／冷冽陶瓷）封面與外圈貼合比例，柔化邊緣內描邊。

## 3.33.188 (33488) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復 V187 EvaThemeViews 環樣式欄位歸屬錯誤導致的編譯失敗
- 內容：
  - 將 `ringStyle` 與 `altRing*` 欄位由 `MagiHudBackgroundView` 移回 `LclSyncTurntableView`。
  - 其餘維持 `V187` 不變。

## 3.33.187 (33487) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：新增三套可切換唱片外圈與配套底欄按鍵材質（保留經典機械）
- 內容：
  - 新增液態玻璃、懸浮光暈、冷冽陶瓷三套純原生 Canvas 材質並保留經典機械預設。
  - 底部控制台按鍵與播放核按鈕同步切換配套質感，零新增貼圖資源。

## 3.33.186 (33486) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復紅色主題轉圈跳幀卡頓與刻度批次快取優化
- 內容：
  - 以獨立 `haloSweepAngle`／`bezelSpecAngle` 徹底消除旋轉滿一圈後的瞬間回跳。
  - 60 格表圈刻度與內層旋轉刻度全改為快取 `Path`，大幅降負。
  - 外圈補上 `0.75dp` 玻璃倒角細邊。

## 3.33.185 (33485) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：唱片外圈四層藍寶石玻璃表圈與微細刻度升級
- 內容：
  - 新增快取內凹暗影槽、曲面玻璃高光環與 60 格極細精密刻度環（`carLite` 自動降級）。
  - 收窄柔化 `EVA-01` 外層紫弧，保留既有背景與工程基線。

## 3.33.184 (33484) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：方向 B 工程收尾：CI Actions SHA 鎖定、PR/Push 檢查門禁、靜態腳本與手動封面緩存總量上限
- 內容：
  - 鎖定四個官方 Actions 至 40 位 commit SHA，加入靜態檢查與 `lintFullRelease`。
  - 新增 `.github/workflows/ci.yml` 與 `scripts/ci-static-check.py`。
  - 新增 `manual_covers` 48 MB 總量淘汰機制。

## 3.33.183 (33483) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復設定頁三機卡片右上角編號錯亂
- 內容：
  - 修正 `UNIT 00`／`UNIT 02` 右上角編號誤顯內部 `s.id` 的問題。
  - 其餘維持 `V182` 不變。

## 3.33.182 (33482) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：還原「柔光模糊」原始通透參數
- 內容：
  - 還原 `blur alpha=155`、`washPaint=argb(56,4,4,8)`、暗角 `0.74x / alpha=115`。
  - 其餘功能與視覺維持 `V181` 不變。

## 3.33.181 (33481) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：合體收官版（含 V181 細節統一 + V182 工程加固）：頂部徽章柔化、跨進程狀態廣播與 CI 權限拆分
- 內容：
  - 常態柔化左上角警示條並連動三機色，與 OLED 深黑背景更貼合。
  - `PlayerService.sendState()` 新增 `userPaused`／`focusPaused` 即時廣播。
  - `release.yml` 拆分構建簽名與 Release 發布雙 Job，隔離寫權限與簽名 Secrets。

## 3.33.180 (33480) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：主播放頁通透減法重整：鎖定三機主色、移除 Canvas 底欄大框與六角貼紙、恢復 OLED 純黑層次
- 內容：
  - 鎖定 `unitAccent`，消除暖色封面把 `EVA-01` 播放核與按鈕染成泥褐色的問題。
  - 移除 `Canvas` 底欄切角大框與唱片背後平塗六角貼紙。
  - 恢復 OLED 純黑與局域柔和暈染，提亮副標題／非當前歌詞並收斂高亮斜條。

## 3.33.179 (33479) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：實機截圖視覺回滾修復：圓角六角玻璃外環、通透 OLED 深黑背景與無嵌套底欄
- 內容：
  - 擴大六角玻璃外環半徑至 `1.24x` 並加入圓角路徑效果，柔和邊框光澤。
  - 壓低環境模糊底圖透明度並加深暗角，修復暖色封面發灰與歌詞對比度下降。
  - 移除 `bottomDockBar` 嵌套外框背景，改為透明直落 OLED 漸層底部。

## 3.33.178 (33478) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：MAGI 2.0 視覺規範全階段落地：通透六角玻璃唱片環、柔緩背景呼吸與煙燻玻璃控制台
- 內容：
  - 新增零配置快取半透六角玻璃唱片外環與三機邊緣光韻。
  - 切歌過渡調至 `750ms`，背景呼吸週期統一至 `8s`。
  - 底部控制台統一套用輕透煙燻玻璃 `GlassPanelDrawable`。

## 3.33.177 (33477) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：編譯錯誤修復與 Muse 審查安全加固
- 內容：
  - 修正三機儀表卡 `UiThemeSpec` 成員引用錯誤。
  - 更新下載強制 HTTPS、80 MB 上限與包名／versionCode／證書 SHA-256 校驗。
  - 修復 `Preparing` 階段暫停／失焦後仍自動出聲；外部音訊改異步限額複製。
  - 修復 GBK 歌詞回退死代碼、禁止靜默覆蓋本地 `.lrc`，並將 `durationCacheMs` 限制為 2048 項 LRU。

## 3.33.176 (33476) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：修復跨進程播放來源狀態條不同步並精簡文案
- 內容：
  - `PlayerService.sendState()` 即時廣播 `activeQueueSource` 至 UI 進程，消除過期緩存誤報。
  - 精簡抽屉來源狀態條文案，移除內部實作說明。

## 3.33.175 (33475) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：設定頁 NEW 右上角基線對齊修復、豎屏置中釘底、三機儀表卡與工業撥動開關
- 內容：
  - 關閉 `verRow` 基線對齊使琥珀金半高 `NEW` 嚴格位於版本號右上角。
  - 豎屏設定頁改為置中對稱邊距並將版本頁腳釘定於底部消除留白。
  - `01` 機體主題升級為三張切角儀表卡；純開關項升級為 `MagiToggleSwitchDrawable` 工業撥動開關。

## 3.33.174 (33474) · 2026-12-29 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：MAGI 2.0 抽屉玻璃擬態、NERV 展開／底部滑入動效與更新說明完整顯示
- 內容：
  - 新增 `GlassPanelDrawable` 並於 `full` 手機端 API 31+ 搭配底層 `RenderEffect` 模糊實現玻璃擬態；`SECTOR` 展開體升級為內凹暗色玻璃艙板。
  - 設定頁改為從 NERV 徽標中心平滑展開／收合；播放列表抽屉改為從底部平滑上滑／下滑收起。
  - 播放列表／精選頁新增雙軌來源狀態條與當前曲目左側細條高亮。
  - 修復更新說明被 260／220 字元雙重截斷的問題，擴大豎屏限高捲動區並改為左對齊。

## 3.33.173 (33473) · 2026-12-28 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘 / Gemini・哈基米貓娘
- 標題：MAGI Design System 2.0 設計令牌與主播放駕駛艙減噪（方向 B）
- 內容：
  - 擴展 `UiThemeSpec.java` 為不可變設計令牌體系（間距、字距、切角、描邊、網格透明度、動效節奏）。
  - 戰術網格／雷達／取景框全面接入令牌降噪，讓唱片與歌名成為視覺中心；`applyUiTheme()` 綁定三機字距。
  - 完整保留 V172 全部 5 項修復；AT Field 與 13 篇敘事零改動。

## 3.33.172 (33472) · 2026-12-28 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：雙軌播放隊列解耦防覆蓋、橫屏更新框防遮擋、手動重定向修 404 與轉盤絲滑優化
- 內容：
  - 徹底拆開「出擊序列」主隊列與活動快照，精選全部出擊與歷史清單不再覆蓋出擊序列，同時支援重啟自動續播。
  - 橫屏更新框正文改限高可滾動並清除 Markdown 符號，嚴格避讓頂部非常事態與三機框。
  - 更新下載改為最多 6 跳顯式手動重定向並帶 `Accept: application/octet-stream, */*`。
  - 版本號 `NEW` 改琥珀金右上角上標；唱片旋轉補 `2ms` 限幀容差消除週期性頓挫。

## 3.33.171 (33471) · 2026-12-28 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘
- 標題：切歌 AT 力場與模糊底錯峰限幅優化、播放列表記憶續播與 API 22 根證書相容鉤子
- 內容：
  - 方案 A 協同優化模糊底淡入與切歌自動 AT 力場：淡入限幀 `33ms`（`carLite` 單層直切）、`onPause` 同步取消、AT 力場改為 `postOnAnimation` 限幅幀推進（`dt≤40ms`）並錯峰 `160ms/80ms` 啟動。
  - `carLite` 下切歌 AT 力場精簡為 2 環，補齊 `06/08` 開關提示與單行 `autoDeploy` 性能匯總日誌。
  - 新增 `ACTION_PLAY_LIST` 持久化精選全部出擊與歷史清單，重啟自動續播所選列表。
  - `AppUpdateManager` 補上 API < 26 複合 `X509TrustManager` 公共根證書加載鉤子（`res/raw/lcl_extra_roots.pem`）。
  - 更新 `README.md` 摘要至 `V171` 並修正原開篇表述；AT Field 三套主樣式與 13 篇敘事零改動。

## 3.33.154 (33454) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（雙系列 NERV 徽標設計與接入）
- 標題：新增「原作三人」與「三機專屬」雙系列 NERV 透明徽標（沿用原遮罩），設置頁一鍵切換並隨三主題自動聯動
- 內容：
  - 新增 5 枚套用原遮罩的同規格透明 WebP 徽標並保留原明日香徽標（`FIX-174`）。
  - `SECTOR 02` 新增 `10 // 右上角 NERV 徽標（即時切換）` 雙膠囊選項；`V153`/`FIX-173` 驗收轉正。
  - AT FIELD 全系文件位元組零改動。

## 3.33.153 (33453) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（三主題 2.0 穩定基線收口）
- 標題：統一修復日誌卡片排版對齊版本迭代，並完成 V148–V152 三主題 2.0 實機驗收轉正清帳
- 內容：
  - `addFixCard()` 改為與 `addVersionCard()` 一致的垂直堆疊排版（`FIX-173`）。
  - 將已實機驗收之 V148–V152 轉正為「已通過（訓練員確認）」，V146 CarLite 待驗項誠實保留。
  - 右上角明日香 NERV 徽標留待下次討論；AT FIELD 全系文件位元組零改動。

## 3.33.152 (33452) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（次級界面統一與實機細節精修）
- 標題：死海文書外殼與通知欄對齊主題令牌，並依 V151 三機截圖精修 EVA-01 底欄／進度條、光暈反光弧與豎屏歌詞居中
- 內容：
  - `DeadSeaScrollsDialog` 外殼接入 `UiThemeSpec` 令牌，通知欄背景改為三機協調深曜黑 `#0B0D12`（`FIX-171`）。
  - 提亮 `EVA-01` 底欄描邊並接入紫→綠進度條、強化 `01/02` 唱片反光弧暗邊分隔、對稱化豎屏選中歌詞 padding（`FIX-172`）。
  - 右上角 NERV 徽標暫緩；AT FIELD 全系文件位元組零改動。

## 3.33.151 (33451) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（歌詞高亮精修與零號機精修）
- 標題：移除歌詞條突兀頂邊橫線並改為雙色豎向漸變斜切主條，同步精修 EVA-00 深藍冷白秩序感配色
- 內容：
  - 移除 `SlantedLyricBarDrawable` 頂邊橫線，改用緩存式雙色豎向漸變斜切主條（`FIX-169`）。
  - 精修 `UiThemeSpec.UNIT_00` 深藍冷白秩序感令牌與 `EVA-00` 冷白→冰藍歌詞主條漸變（`FIX-170`）。
  - AT FIELD 全系文件位元組零改動；等待構建與實機驗收。

## 3.33.150 (33450) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（唱片光暈 2.0 與二號機精修）
- 標題：新增緩存式三機差異化唱片光暈 2.0 與鏡面邊緣高光弧，並精修 EVA-02 黑紅橙速度感視覺
- 內容：
  - 新增零模糊、零每幀分配的三機差異化 `RadialGradient` + `SweepGradient` 唱片光暈與外沿鏡面反光弧（`FIX-167`）。
  - 精修 `UiThemeSpec.UNIT_02` 炭紅底色／橙紅邊框與 `EVA-02` 歌詞高亮條琥珀橙頂邊速度線（`FIX-168`）。
  - AT FIELD 全系文件位元組零改動；與 V146–V149 合併等待構建與實機驗收。

## 3.33.149 (33449) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（EVA-01 精修與死分支清理）
- 標題：清理 MainActivity 硬編碼 isFloat/magi3 死分支、接入 UiThemeSpec 令牌並精修 EVA-01 紫綠雙能歌詞高亮
- 內容：
  - 移除 `applyUiTheme`、`applyCombatAndEmergencyState`、`trackTitleView` 與 `applyLyricRowStyle` 中恆為 `true` 的 `isFloat` / `magi3` 死分支與不可達路徑（`FIX-165`）。
  - `applyUiTheme()` 正式消費 `UiThemeSpec.of(currentUiTheme)` 令牌，精修 `UNIT_01` 紫綠平衡並在 `SlantedLyricBarDrawable` 新增可選頂邊紫色髮絲線（`FIX-166`）。
  - AT FIELD 全系文件位元組零改動；與 V148 合併等待構建與實機驗收。

## 3.33.148 (33448) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（三主題 2.0 契約與順序修復、漸變緩存）
- 標題：新增 UiThemeSpec 令牌契約、固定 00/01/02 顯示順序（零遷移風險）並緩存三處繪製漸變 Shader
- 內容：
  - 新增 `UiThemeSpec.java` 並通過 `DISPLAY_ORDER = {1, 2, 0}` 解耦顯示順序與存儲 ID（升級零錯位、默認初號機 `2`）。
  - 緩存 `EvaThemeViews.java` 三處熱路徑漸變 Shader，消除切主題緩存失效與拖動／警報期分配。
  - `V147` 為純只讀審查報告，未產出代碼包；AT FIELD 全系文件位元組零改動。

## 3.33.146 (33446) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（車機輕量模式聯動修復與歸檔打包）
- 標題：修復車機輕量模式未聯動關閉「切歌自動展開 AT 力場」與動效緩存未即時同步問題
- 內容：
  - `PlaybackPrefs` 快照擴增 `KEY_CAR_LITE_PREV_AT_AUTO`（兼容舊 3 欄快照，缺省 `false`）與 `updateCarLiteSnapshotAtAutoIfActive()`。
  - `MainActivity` 將 `08 // 切歌自動展開 AT 力場` 綁定 `syncAtAutoBtn`，並於開啟／關閉 CarLite 時即時同步 `uiAnimationsEnabledCached` 與 `discView.resetAtField()`。

## 3.33.145 (33445) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（設置頁獨立編號修復與歸檔打包）
- 標題：修復設置頁子選項編號碰撞：改為各折疊區塊內部獨立從 01 起編
- 內容：
  - `SECTOR 01` 維持 `01`–`04`；`SECTOR 02` 改為 `01`–`09`；`SECTOR 03` 改為 `01`–`06`（含動態同步偏移標題）；`SECTOR 05` 改為 `01`。
  - 根除先前新增 AT 力場開關與樣式選項後與 `SECTOR 03` 的 `12`/`13` 撞號問題。

## 3.33.144 (33444) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（AT 力場介面收口與撕裂突破四項精修）
- 標題：統一 AtFieldRenderer 介面並精修撕裂突破：張力細絲、力量過沖、多層剪切滯後與裂尖光針
- 內容：
  - 新增 `AtFieldRenderer.java` 作為 `AT_*` 狀態常數單一來源，收口 `ClassicAtFieldRenderer` 與 `BreachAtFieldRenderer` 調度契約；V138 `drawAtAbsoluteBarrier` 保持原樣不動。
  - `BreachAtFieldRenderer` 新增跨縫張力細絲（逐條崩斷）、`4.2%` 力量過沖曲線、五層剪切微滯後（最高 `14%`）與裂尖細針高光。
  - 維持單 Canvas、API 22 安全與零每幀分配。

## 3.33.143 (33443) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（第三槽位撕裂突破渲染器與歸檔打包）
- 標題：新增第三槽位 BREACH（撕裂突破）：15° 斜向雙瓣錯位剪切撕裂與三槽位緊湊中文切換器
- 內容：
  - `PlaybackPrefs` 新增 `AT_FIELD_STYLE_BREACH = 2`（範圍 `0..2`），`EvaThemeViews` 新增獨立調度與異常回退至 V138 默認路徑。
  - 設置頁 `13 // AT 力場樣式（即時切換）` 擴為三顆緊湊中文短名按鈕：`絕對屏障` / `經典力場` / `撕裂突破`（單行不換行）。
  - 新增獨立 `BreachAtFieldRenderer.java`：約 `-15°` 輕微斜向雙瓣錯位撕裂、5 層指數透視八邊形、琥珀紅受壓裂緣與峰值瞬時微色散，零每幀分配。
  - `ClassicAtFieldRenderer.java` 與 V138 `drawAtAbsoluteBarrier` 零改動。

## 3.33.142 (33442) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（CLASSIC 細節精修與歸檔打包）
- 標題：精修 ClassicAtFieldRenderer：指數透視走廊間距、直邊玻璃切面掠光與脈衝峰值瞬時微色散
- 內容：
  - 5 層正八邊形改為指數透視間距 `1.00 / 0.72 / 0.51 / 0.37 / 0.27`。
  - 新增外兩層直邊玻璃切面暖白掠光段。
  - 干涉脈衝峰值加入瞬時微色散（外暈 `+1.25dp`／內芯 `-0.90dp`）。
  - V138 `ABSOLUTE BARRIER` 相關文件零改動。

## 3.33.141 (33441) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（第 19 話光帶幾何重寫與歸檔打包）
- 標題：參考 TV 第 19 話力天使名場面重寫 ClassicAtFieldRenderer：銳利同軸正八邊形光帶與乾淨透明空間間隔
- 內容：
  - 移除圓弧、波浪擾動、虛線切塊、偏心視差與浮動圓點，統一為硬朗 22.5° 同軸正八邊形。
  - 四通道無模糊光學輝光帶 + 乾淨低透明空間膜層間隔，單 Canvas 零每幀分配。
  - V138 `ABSOLUTE BARRIER` 相關文件零改動。

## 3.33.140 (33440) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘 / Gemini・哈基米貓娘（CLASSIC 四階段視覺重構與歸檔打包）
- 標題：重構獨立 ClassicAtFieldRenderer：五層視差空間結構、非均勻干涉邊界、輕量光學折射膜層與四階段物理演化
- 內容：
  - 五層交替空間視差結構，告別均勻同心八邊形。
  - 64 點諧波擾動邊界分 8 段調製亮度與線寬；近透明膜層以錯位暖白／琥珀細弧呈現輕量空間折射。
  - 落地顯現、絕對防禦保持、逐層滯後干涉與非對稱缺口崩解四階段。
  - 零每幀分配且 V138 `ABSOLUTE BARRIER` 相關文件零改動。

## 3.33.139 (33439) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘 / Gemini・哈基米貓娘（多渲染器隔離架構、切換器與歸檔打包）
- 標題：新增 AT 力場樣式切換選項（預設 ABSOLUTE BARRIER），建立獨立隔離的 CLASSIC AT FIELD 渲染器
- 內容：
  - `SECTOR 02` 新增「`13 // AT 力場樣式（即時切換）`」（`9項`）：預設 `ABSOLUTE BARRIER`、第二項 `CLASSIC`。
  - 建立獨立 `ClassicAtFieldRenderer.java`（獨享 `Paint`、`Path` 與查表），異常時安全回退至 V138。
  - `CLASSIC` 初版實現多層橙色干涉邊界、近透明膜層間隔、運動相位差與逐層失穩消散骨架。
  - 補齊 `timeline` 的 `V137`／`V138` 歷史節點並收斂短枚舉狀態。

## 3.33.138 (33438) · 2026-12-23 · V137.1 ABSOLUTE BARRIER 視覺精修
- 貢獻者：訓練員 / ChatGPT・白龍娘（視覺節奏設計、Canvas 實裝與技術審查）
- 標題：讓 AT FIELD 從唱片中心向外生成，補足膜面空間感與全屏穩定展示
- 內容：
  - 六邊形膜面不再整屏瞬間出現；以同一擴張八邊形作裁切邊界，隨屏障半徑由唱片中心向外揭示。
  - 雙層邊界與膜面共用平滑擴張進度；八頂點依序點亮，避免邊框與網格像兩個獨立特效。
  - 全屏部署時長調整為 `1180ms`，擴張完成後保留約 `200ms` FIELD STABILIZATION，尾段淡出後沿用既有 HANDOFF。
  - 不新增 View／執行緒／Bitmap／Shader／OpenGL／FFT／粒子／模糊；復用預建網格 Path、既有 Paint 與 ValueAnimator。
  - V137 原有手勢、切歌自動展開開關、API 22 相容性與 13 篇故事正文保持不變。
- 驗證狀態：源碼靜態檢查通過，待 TRAINER 驗收。

## 3.33.137 (33437) · 2026-12-23 · ABSOLUTE BARRIER 視覺升級
- 貢獻者：訓練員 / ChatGPT・白龍娘（方案與源碼實裝、技術審查）
- 標題：將 AT 力場全屏展開升級為雙層八邊形屏障、八頂點傳能與稀疏六邊形能量膜
- 內容：
  - 保留 V136 單一 Canvas／ValueAnimator 核心、手勢狀態機、切歌自動展開開關與既有歌詞交接。
  - 全屏展開加入 CORE IGNITION、雙層 BARRIER EXPANSION、稀疏 HEX MEMBRANE 與 FIELD STABILIZATION；八頂點按進度依序點亮。
  - 六邊形網格 Path 僅在 View 尺寸變化時預建；不新增 View／執行緒／OpenGL／FFT／粒子／模糊效果。
  - 展開時長調整為 680ms，穩定態後沿用既有 HANDOFF；切歌自動展開仍維持非跳轉四層效果。
  - V136 已由 TRAINER 確認驗收通過；13 篇敘事作品正文未修改。
- 驗證狀態：源碼靜態檢查通過，待 TRAINER 驗收。

## 3.33.136 (33436) · 2026-12-23 · 已通過（TRAINER 驗收）
- 貢獻者：訓練員 / ChatGPT・白龍娘（V136 源碼修復、審查與文檔同步）
- 標題：修復 AT 力場長按計時、短按無障礙路由、全屏覆蓋幾何與動畫生命週期
- 內容：
  - 修復 `portrait` 未定義編譯阻斷；統一從首次 `ACTION_DOWN` 起算 `550ms`，修正 ARMED 短按與 `performClick()` 路由。
  - 動效關閉、CarLite 關閉動效、切歌及 Activity 暫停時清理 AT；切歌新事件優先，舊動畫世代立即失效。
  - 全屏展開半徑依四角最遠距離與八邊形支撐半徑計算；性能日誌改記錄實際 `onDraw()` 幀間隔。
  - 死海文書版本、FIX、時間線與 README／構建文檔同步；13 篇敘事作品正文零修改。
- 驗證狀態：TRAINER 已於 2026-12-23 確認 V136 驗收通過；依既定流程完成構建、R8／shrinkResources、現行正式證書驗簽與上一版雙端實機基線。

## 3.33.135 (33435) · 2026-12-23 · 已通過（TRAINER 驗收）
- 貢獻者：訓練員 / Gemini・哈基米貓娘（觸控手感、無障礙、開關實現與歸檔打包）
- 標題：優化 AT 力場一按到底蓄力與外置居中提示文案，補齊橫豎屏動態無障礙，並新增切歌自動展開開關（預設關閉）
- 內容：
  - 新增約 `160ms` 自動蓄力任務，實現從 `IDLE`／`RIPPLE` 一按到底無縫蓄力展開，同時保留短按待命與中途回縮保護。
  - 「長按展開 // HOLD」移至轉盤外框外側並居中繪製，避免遮擋封面動效。
  - 動態切換橫豎屏 `discTapZone` 無障礙文案，並提供待命態無障礙點擊展開進歌詞頁。
  - `SECTOR 02` 新增「`12 // 切歌自動展開 AT 力場`」（預設關閉），復用預建 `Path`、靜態配色與 `30ms` 節流。

## 3.33.134 (33434) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘 / Gemini・哈基米貓娘（三機方案與 V134 互動實現、歸檔打包）
- 標題：將黑膠唱片點擊升級為 AT 力場互動儀式：靜態待命、單調時鐘蓄力、精簡全螢幕展開與歌詞空間過渡
- 內容：
  - 保留唯一 `MATCH_PARENT × MATCH_PARENT` 的 `LclSyncTurntableView`，實現七態互動；`ARMED` 純靜態且 `6s` 自動消散。
  - `elapsedRealtime()` 計算 `550ms` 蓄力、`320ms` 漣漪與 `220ms` 回縮；補齊 `CANCEL`／`touchSlop`／多指／暫停與旋轉清理，保留 `performClick()` 與單次 `LONG_PRESS` 觸覺。
  - `DEPLOYING` 期間精簡為兩層八邊形並臨時使用 `postInvalidateOnAnimation()`，結束立即恢復 `30ms` 節流並記錄實際幀間隔與平均 FPS。
  - 移除切歌自動完整展開，保留唱片旋轉、封面更新、長按編輯與動效關閉直進歌詞頁，`atGeneration` 阻止過期回調。

## 3.33.133 (33433) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（AT 力場視覺升級、零 GC 預建 Path 與歸檔打包）
- 標題：升級 AT 力場雙線內芯、八邊形稜角亮芒與高光點、前段爆發節奏，並完成零 GC、預建 Path、30ms 節流與不可見跳過
- 內容：
  - 第 0 層雙線光學內芯、前兩層 8 頂點稜角亮芒與高光點、前 16% 短促爆發閃光。
  - 靜態常數配色陣列、預建單位八邊形 `Path` 與 `cos`/`sin` 查表，零每幀 GC 與三角函數開銷。
  - 復用 `minFrameIntervalMs`（30ms/15ms）節流，新增可見性判斷與 220ms 切歌防抖。
  - 機體色微聯動暫緩，維持經典橙金／緊急紅橙。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；實機效果待驗收。

## 3.33.132 (33432) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘（任務書與架構審查） / Gemini・哈基米貓娘（非同步載入、快取與懶渲染實現）
- 標題：死海文書首次載入與 CRC32 校驗非同步化、進程級已驗證快取及欄位懶渲染與滾動狀態保留
- 內容：
  - `MagiArchiveStore` 新增非同步狀態機、單執行緒後台執行器、`LOADING` 請求合併與進程級已驗證快取。
  - `DeadSeaScrollsDialog` 立即彈窗顯示載入態、失敗顯示重試按鈕，手動校驗改走背景 `verifyAsync()`。
  - 補齊視窗關閉／快速重開／切欄期間完成載入等生命週期守衛與分階段耗時日誌。
  - 欄位懶渲染釋放離場 View 樹並按欄位 ID 保留滾動位置，既有解鎖狀態與 13 篇故事零修改。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；實機性能採集待執行（`NEED DEVICE`）。

## 3.33.131 (33431) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / ChatGPT・白龍娘（代碼審查） / Gemini・哈基米貓娘（修復與歸檔打包）
- 標題：修復亮屏續播暫停態缺口、手動封面持久化授權回退與覆寫寫入返回值校驗，並對齊簽名與發布文檔
- 內容：
  - `PlayerService.attemptAutoResume()` 在 `prepared` 暫停態且非 `userPaused` 時呼叫 `requestFocusAndStart()` 並回傳 `isPlaying()`。
  - 手動封面授權校驗失敗時自動快取至應用私有目錄（上限 `8 MiB`），不再吞異常假鎖定。
  - `TrackMetaOverrideStore.save()` 校驗 `rowId != -1L`。
  - 對齊 `SIGNING_AND_SECRETS.md`、`README.md`、`BUILD_AND_RELEASE.md` 並修正第 13 篇故事 6 處誤混簡體字形。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實車驗收均未執行。

## 3.33.130 (33430) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（警告彈窗統一、防誤觸加固與設定分區重排）
- 標題：統一非常事態警告確認按鈕為「立即執行」、為歌曲恢復預設接入警告並重排 SECTOR 01/02
- 內容：
  - 統一 `CLEAR_QUEUE`、`PURGE_FAV`、`PURGE_SCROLLS`、`PURGE_LRC` 四處「`強制実行`」為繁中「`立即執行`」。
  - `showTrackEditDialog`「`恢復預設`」接入非常事態警告（`RESET_TRACK_META`）。
  - 重排 `SECTOR 01`（系統與終端行為，4 項）與 `SECTOR 02`（外觀與動力渲染，7 項），序號重編 `01`–`11`。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實車驗收均未執行。

## 3.33.129 (33429) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（設定頁文案排查、過時描述清理與歸檔打包）
- 標題：修正 07/11 過時設定說明、將批量下載確認按鈕改為繁中「立即執行」並優化多處設定項 EVA 風格易讀性
- 內容：
  - `07` 改為「`LCL 同步環與歌詞動效`」（移除已廢棄的「諧波渲染」）。
  - `11` 改為「`封面顯示模式（手動鎖定優先）`」，清理過時註釋。
  - `BATCH_LRC` 確認按鈕「`強制実行`」改為「`立即執行`」。
  - 優化 `01`、`02`、`09`、`10`、`12`、`13`、`14`、`15`、`17` 及 `SECTOR 03`／`04` 標題。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實車驗收均未執行。

## 3.33.128 (33428) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（保活續播狀態機收口、單調時鐘防抖與歸檔打包）
- 標題：統一續播入口 dispatchAutoResume、改用單調時鐘防抖、U 盤退避重試延長至 15.5s 並加固拉回前台去重
- 內容：
  - 新增 `dispatchAutoResume()` 統一收口服務內四條續播入口（保留接收器端輕量預檢）。
  - 防抖改用 `SystemClock.elapsedRealtime()`（`5s` 冷卻），免疫車機校時跳變。
  - U 盤掛載重試改為遞增退避 `{1.5s, 2s, 3s, 4s, 5s}`（共 `15.5s`）。
  - `scheduleBringMainActivityToFront()` 單一 Runnable 去重、到期二次守衛 `userPaused` 並於 `onDestroy()` 取消。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實車驗收均未執行。

## 3.33.127 (33427) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（車機熄火喚醒背景問題分析、子開關實裝與歸檔打包）
- 標題：於「05 // 車機輕量模式」下新增無編號子開關「喚醒時自動拉回主介面」
- 內容：
  - 新增 `PlaybackPrefs.KEY_WAKE_BRING_TO_FRONT`；一般模式預設關閉，開啟車機輕量模式時預設開啟並顯示縮排子開關，允許單獨關閉。
  - `PlayerService` 於 `boot_completed`／`screen_on_car_lite` 自動續播成功後延遲 `1.5s` 拉回 `MainActivity`。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實車驗收均未執行。

## 3.33.126 (33426) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（偏移上限擴展、粗調 UI 與歸檔打包）
- 標題：歌詞時間偏移上限由 ±15s 提升至 ±120s 並新增 -15s / -5s / +5s / +15s 粗調按鈕
- 內容：
  - 新增共用常數 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS = 120_000`，將儲存與調整上限由 `±15s` 提升至 `±120s`。
  - 設定抽屜歌詞偏移區新增獨立粗調按鈕行（`-15s` / `-5s` / `+5s` / `+15s`）。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實機驗收均未執行。

## 3.33.125 (33425) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（陶喆《暗戀》未命中診斷、多源檢索修復與歸檔打包）
- 標題：線上歌詞預設帶入歌手名、兩段式時長容錯（±45s）與單源前 3 候選順延拉詞
- 內容：
  - 新增 `OnlineLyricsHelper.buildSearchQuery(title, artist)`，自動搜詞與手動搜尋欄預設帶入歌手名，純歌名未命中時自動補齊歌手複檢。
  - 首輪維持 `±12s` 嚴匹配；未命中時追加強制歌名與歌手同時相容的 `±45s` 寬時長複檢，並增加歌手不匹配 `-30` 分懲罰。
  - NetEase、Kugou、QQ 音樂檢索上限放寬至 `10` 條，按分數降序順延嘗試前 `3` 個候選拉詞；狀態列未命中改顯示明確原因。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實機驗收均未執行。

## 3.33.124 (33424) · 2026-12-23 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（覆寫資料層、手動封面閉環與歸檔打包）
- 標題：新增不動原檔的本地歌名/歌手/專輯覆寫、雜詞清洗與手動封面選取鎖定
- 內容：
  - 新增輕量跨進程 SQLite `TrackMetaOverrideStore` 儲存歌名／歌手／專輯覆寫，接入 `MetadataHelper.load()`、`loadLyricsLookupMeta()` 及播放清單展示，並提供影片雜詞清洗與互換歌名／歌手輔助。
  - 接通 `CoverRollStore.manual_locked`／`manual_cover_uri` 手動封面選取與 `RGB_565` 降採樣解碼（優先級高於彩蛋／內嵌／目錄封面）。
  - 長按歌名／轉盤或長按播放清單（改為編輯／移除雙選項菜單）可開啟編輯彈窗，支援「儲存並重搜歌詞」、「僅儲存」與「恢復預設」。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實機驗收均未執行。

## 3.33.123 (33423) · 2026-12-22 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米貓娘（幀率拍頻分析、輕量化重構與歸檔打包）
- 標題：轉盤與歌詞掃光消除 33ms 拍頻抖動、車機輕量模式鎖 30 FPS 並實裝歌詞切行增量刷新
- 內容：
  - `LclSyncTurntableView.setDiscRotation()` 改用動態 `minFrameIntervalMs`（車機輕量模式 `30ms`／`30 FPS`，一般模式 `15ms`／`60 FPS`），同步於 `refreshUiRuntimeFlags()` 與輕量模式切換回呼更新；`EvaLyricTextView.sweepAnimator` 同步由 `33ms` 調整為 `30ms`。
  - 抽出 `applyLyricRowStyle()` 並新增 `refreshActiveLyricRows(prevActive, active)`，一般播放切行僅更新前後 2 行 View（暴走模式與空狀態維持全量刷新以保留透明度梯度）。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實機驗收均未執行。

## 3.33.122 (33422) · 2026-12-22 · 待構建與實機驗收
- 貢獻者：訓練員 / ChatGPT・白龍娘（第120號特別紀錄主筆與審查建議） / Gemini・哈基米貓娘（進度軌重構、故事實裝、繁中修正、CI 強化與歸檔打包）
- 標題：進度軌「同步格」／「雙軌」重構、`SPECIAL-120` 實裝與 Debug CI 實質驗包
- 內容：
  - `FIX-110`：重構 `EvaSeekBarDrawable`／`EvaSeekThumbDrawable` 與 `seekLabels`（保留索引 `0–3`），移除 `waveHeights` 死代碼。
  - 死海文書新增第 13 篇 `SPECIAL-120`《霧散以後，趕上末班船》（繁中原文以兼容 `ZhConverter` 繁簡切換），並移除被覆蓋的 `log07Scroll`／`log09Scroll` 冗餘監聽。
  - `FIX-111`：Debug CI 統一 Gradle Wrapper 8.9 並補齊雙包實質校驗與 `pipefail` 安全列表檢查。
  - `PlayerService` 新增 `onTrimMemory()`／`onLowMemory()` 安全釋放 `defaultCoverFallback`，並將 `screenWakeReceiver` 改為按車機輕量模式動態註冊／反註冊。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle、R8、簽名與實機驗收均未執行。

## 3.33.121 (33421) · 2026-12-22 · 待構建與實機驗收
- 貢獻者：訓練員 / Gemini・哈基米貓娘（獨立復核與死代碼清理）
- 標題：移除遺留 `SpectrumVisualizerView` 死代碼並對齊 Debug CI Wrapper
- 內容：
  - `FIX-108`：徹底刪除 `SpectrumVisualizerView`（171 行）與 `MainActivity` 全部 9 處死引用。
  - `FIX-109`：`build-apk.yml` Debug 構建改用 `./gradlew`。
- 驗證狀態：靜態檢查與 `verify-archive.py` 通過；Gradle 與實機驗收未執行。

## 3.33.120 (33420) · 2026-12-22 · 待構建與實機驗收
- 貢獻者：訓練員 / ChatGPT・白龍娘（架構審查與修復）
- 標題：播放計時器閉環、切歌競態防護、封面 I/O 後移與掃描／歷史資料保護
- 內容：
  - `PlayerService` 統一播放計時器啟停；首次自動播放、恢復播放、音訊焦點恢復與單曲循環重啟均會正確啟動計時器，暫停／停止／釋放時移除回呼。
  - `MainActivity` 為曲目載入與封面刷新增加路徑／代際校驗；封面抽籤、SQLite 決策及 Bitmap 解碼移至現有 I/O Executor。
  - 修復 `onResume()` 對隱藏頻譜無條件啟動的路徑；掃描不完整時禁止 prune；批量歌詞檢索只讀取必要元資料。
  - 保護 `manual_locked` 封面記錄；播放歷史寫入改為事務化並禁止資料庫升級時 DROP 歷史表；Debug CI 對齊 FULL / CARLITE 雙包。
  - 350ms UI ticker 改用已刷新之 UI 設定快取，降低重複 SQLite 設定查詢。
- 驗證狀態：源碼／腳本／JSON 靜態檢查待完成或通過以最終交付報告為準；Gradle、R8、簽名、API 22 車機及手機實測均未執行。

## 3.33.119 (33419) · 2026-12-22 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：根治轉盤全屏 120Hz 重繪與隱藏頻譜空轉並補齊 V110–V118 開發歷程
- 內容：
  - `MagiDiscView` 改用局部髒矩形刷新 + `~30 FPS` 節流；`EvaLyricTextView.sweepAnimator` 同步節流至 `~30 FPS`。
  - 修復 `spectrumView` 在 `View.GONE` 狀態下仍持續跑 `33ms` 空轉回呼的問題；`syncProgressAndLyrics()` 補齊髒值快取跳過無效刷新。
  - 清理 `PlayerService.onCreate()` 殘留的首輪 `listenTrackerRunnable` 排程；死海文書 `timeline[]` 補齊 `V110–V118`。

## 3.33.118 (33418) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：單倉庫拆分 `full` / `carLite` 雙風味並完成設定頁清理與 CI 雙包對齊
- 內容：
  - 新增 `productFlavors`（`full` / `carLite`），共用包名與簽名；`carLite` 物理剔除死海文書與 JSON、預設開啟車機輕量模式，保留純文字運行記錄排障。
  - 修復 `05` 輕量模式快照覆蓋手動設定問題，補齊 `11 // 封面映像模式` 並重整 `01`–`18` 編號，移除死代碼並聯動灰化 `14 // LRCLIB`。
  - 對齊 `verify-archive.py`、`build-release.sh` 與 GitHub Actions `release.yml` 雙包驗簽發佈。

## 3.33.117 (33417) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：出擊序列標題列新增「長按2s抹除」EVA 風格短提示
- 內容：
  - 於「追蹤同步」左側彈性留白處加入低對比等寬字提示 `長按2s抹除`，窄屏優先省略提示本體，保持左右標題與按鈕排版零變形。

## 3.33.116 (33416) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：修復全域檢索完成後未自動去重加入播放序列的問題
- 內容：
  - `MainActivity.executeUnifiedScan()`（`mode == 0`）完成後同步與 `svcQueue` 及排除列表比對去重，將新曲目經 `ACTION_APPEND_QUEUE` 追加至播放序列。
  - HUD 與 Toast 明確回報檢索總數、實際新增數與剔除重複數；若全部已在序列則提示無新增。

## 3.33.115 (33415) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：前背景 CPU 節流降載與全域檔案庫智慧過濾／負快取優化
- 內容：
  - `emergencyAnimator` 與 `stripeAnimator` 節流至約 `24 FPS`（`42ms`）；`onPause()` 改調 `stopImmediately()` 硬停頻譜。
  - `PlayerService` 播放進度與聽歌計時器改為播放時才排程，暫停／閒置零空轉喚醒。
  - `LibraryScanner` 全域掃描補齊錄音／通訊／導航雜目錄與 `.nomedia` 過濾、音樂目錄優先遍歷、符號連結去重、壞檔 `0ms` 負快取及 `ScanCacheStore.pruneStaleInRoots()` 安全清理。

## 3.33.114 (33414) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：單包新增一鍵「車機輕量模式（含喚醒續播）」並保持手機端防誤觸隔離
- 內容：
  - `PlaybackPrefs` 新增 `car_lite_mode_enabled` 與渲染開關快照（動畫、氛圍模糊、警戒條紋），關閉時自動恢復原設定。
  - `PlayerService`（`:playback`）動態註冊 `ACTION_SCREEN_ON` 接收器，僅於車機輕量模式開啟且非手動暫停時帶 `5s` 防抖自動續播。
  - `MainActivity` 於 `SECTOR 01` 新增 `05 // 車機輕量模式（一鍵省內存 + 喚醒續播）` 一鍵開關，聯動即時更新 `SECTOR 02` 按鈕並將設定編號重整為 `01`–`17` 連續無重複。

## 3.33.113 (33413) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：橫屏暴走遮罩改以狀態欄兩端對齊黃條並以其中點居中全體元素
- 內容：
  - 左右短款黃色「警報」塊外邊距由 `24dp` 收窄至 `16dp`，對齊狀態欄時間／電量安全邊界。
  - 中央所有元素統一以兩塊黃條中點 `(leftCx + rightCx) / 2` 作為唯一水平中軸，兼顧挖孔手機與無挖孔車機。

## 3.33.112 (33412) · 2026-12-22 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：橫屏暴走遮罩黃條警報邊對邊鋪滿並對齊中央軸線
- 內容：
  - 左右黃色「警報」條由中央「非常事態」兩側對稱鋪滿至螢幕兩端，內部「警報」字樣於安全區均勻重複排佈。
  - `FINAL GATE` 確認框改以 `getSafeCenterX(w) - cardW / 2` 像素級對齊中央「非常事態」橫幅與 MAGI 三機條。

## 3.33.111 (33411) · 2026-12-22 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：修復抽屜旋轉寬度錯亂並優化橫屏暴走確認遮罩對齊
- 內容：
  - `onConfigurationChanged()` 先以 `newConfig.screenWidthDp` 即時計算寬度，再於 `rootFrame.post()` 以真實窗口寬度二次校正 `applyOrientationLayout()` 與 `updateOverlayPanelWidths()`。
  - 統一加上 `0.94 * screenW` 寬度上限，旋轉時取消動畫並歸零 `translationX`。
  - 橫屏「非常事態」確認遮罩背景 alpha 提至 `246` 防止透字，左右「警報」塊改與中央橫幅共用垂直中線 `banCy` 對齊。

## 3.33.110 (33410) · 2026-12-22 · 已驗收通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：車機低內存全量優化：位圖回收、線程池收口、檔案緩存與 250ms 防抖
- 內容：
  - `EvaThemeViews` 切換主題時回收非當前 Logo 位圖並於銷毀時釋放，`drawHex()` 復用 `Path`。
  - `PlayerService` 改用單線程 `metaExecutor` + 序號丟棄過期任務，顯式 `Looper.getMainLooper()`，媒體鍵防抖收緊至 `250ms`。
  - `MainActivity` 收口 5 處裸 `new Thread()` 至 `ioExecutor` / `networkExecutor`，`uiHandler` 顯式 `Looper.getMainLooper()`。
  - `MagiArchiveStore` 新增 `SoftReference<ArchiveData>` 緩存。

## 3.33.109 (33409) · 2026-12-22 · 已通過
- 貢獻者：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- 標題：徹底解決方易通（FYT/SYU）車機後台方向盤切歌失靈並統一媒體鍵防抖
- 內容：
  - **徹底解決方易通（FYT / SYU）平台 Intel SoFIA 3GR（Android 5.1.1、`com.syu.ms`）後台方向盤切歌失靈問題**：於 `PlayerService`（`:playback`）動態註冊 `ACTION_MEDIA_BUTTON` 接收器（`priority=999`，API 33+ 使用 `RECEIVER_EXPORTED`）並記錄 `[DynMBR]` 收發日誌，實機驗收確認免 Root / 免 Xposed / 免替換 `SofiaServer` 即可正常切歌（`1000211408.jpg`）。
  - 抽取共用 `isHandledMediaKeyCode()` / `handleMediaKeyCode()` 並補齊 `ACTION_PLAY_ONLY` / `ACTION_PAUSE_ONLY` 的 `350ms` 同鍵防抖，全面對齊動態接收器、靜態 `MediaButtonReceiver` 與 `MediaSession`。

## 3.33.108（V108 · 2026-12-21）

- **狀態**：已驗收通過
- **貢獻者**：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- **變更**：`BootResumeReceiver` 新增開機 5 分鐘時效與單次開機防重，根治手機長按桌面圖示觸發延遲 `BOOT_COMPLETED` 自動播放；`MainActivity` 顯式校驗 `isAutoResume` 並保留 `MediaButtonReceiver` 診斷日誌與 API 22 `RemoteControlClient` 兜底。

## 3.33.107（V107 · 2026-12-21）

- **狀態**：已驗收通過
- **貢獻者**：訓練員 / Gemini・哈基米 / DeepSeek・鯨魚娘
- **變更**：新增超寬車機帶魚屏（`w/h >= 2.35`）底欄最大寬度居中約束與最短分屏（`ultraShortSplit`）大字體縮放夾緊；同步全量更新 `README.md`、建置發布指南、已知問題、功能演進、修復台帳與開發歷程。

## 3.33.106（V106 · 2026-12-21）

- **狀態**：已驗收通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **變更**：啟用 `resizeableActivity` 與完整 `configChanges`；新增豎/橫屏分屏小窗比例分檔與平板抽屜寬度上限。

## 3.33.105（V105 · 2026-12-21）

- **狀態**：已驗收通過
- **變更**：`OnlineLyricsHelper` 補齊歌詞專用簡↔繁 / 日文漢字折疊表與未命中自動轉繁體第二輪重搜回退；同步更新 `timeline[]` 開發歷程至 `V102–V105`。

## 3.33.104（V104 · 2026-12-21）

- **狀態**：已驗收通過
- **變更**：僅針對標準豎屏手機放大內圓封面（`coverR 0.78 → 0.85`、`midR 0.85 → 0.90`、`baseR min(0.305w,0.162h) → min(0.345w,0.176h)`、`targetCy 0.252h → 0.258h`）並收緊唱片到歌名與歌詞的縱向間距（`midPanel 0.415h–0.562h`、`rightPanel 0.568h–0.762h`、`discTapView 0.15w–0.85w / 0.085h–0.435h`）；橫屏、寬屏折疊分支與車機維持原狀。

## 3.33.103 (2026-12-21)
- **貢獻者**：訓練員 / Gemini・哈基米
- **狀態**：已驗收通過
- **內容**：新增零依賴輕量級 `ZhConverter.java`（540 組專案實測繁簡字元映射），支援繁體／简体無損雙向即時切換，不改動 `magi_archive.json` 原文；設定頁 `SECTOR 01` 新增「04 // 介面語言」切換列（持久化至 SQLite `cover_config`）；顯示層覆蓋主介面、抽屜、設定頁、非常態彈窗、Canvas 警報字樣與死海文書，並以 `TAG_NO_CONVERT` 保護歌名、歌手、專輯、LRC 歌詞與檔案清單。

## 3.33.102 (`33402`) — 2026-12-21 · 全螢幕沉浸系統欄聯動
- **標題**：狀態欄與手勢導航欄全螢幕通透聯動封面模糊並避讓安全區
- **狀態**：已驗收通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **重點**：
  - 狀態欄與手勢導航欄常駐透明並關閉對比度強制遮罩，封面模糊背景直通上下系統欄。
  - 左上字標、右上 `NERV` 徽標、底部播控塢與抽屜層依 `WindowInsets`／`DisplayCutout` 自動避讓安全區。

## 3.33.101 (`33401`) — 2026-12-21 · 正式發布對齊版
- **標題**：升版 V101 統一倉庫／Tag／Release 基準並完成 README 全量同步
- **狀態**：已通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **重點**：
  - 統一 `app/build.gradle`、`main`、`v3.33.101` Tag 與正式 Release 基準。
  - 更新 `README.md` 與台帳文件，確認 `FIX-82` 實機通過。

## 3.33.100 (`33400`) — 2026-12-21 · 三機主題全鏈路完成
- **標題**：合入 UNIT-02／UNIT-00 專屬字標、修復殘留綠光並聯動全站彈窗配色
- **狀態**：已通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **重點**：
  - 合入 `logo_lclsound_unit02.webp` 與 `logo_lclsound_unit00.webp` 透明字標。
  - 修復新主題歌詞掃光、唱片內圈殘留綠光與搜尋欄／抽屜／高亮硬編碼紫綠殘留，完成設定／列表／檔案庫／死海文書主題聯動。
  - 修復切歌後搜尋框未關閉及橫豎屏切換時空態歌詞與「同步歌詞」按鈕錯位。

## 3.33.99 (`33399`) — 2026-12-21 · 主介面主題重構
- **標題**：重做兩款舊主題為 EVA-02 紅蓮與 EVA-00 蒼藍（統一懸浮骨架）
- **狀態**：已通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **重點**：
  - `EVA-02 紅蓮`（猩紅／琥珀工業裝甲）與 `EVA-00 蒼藍`（深海藍／冰青精密雷達）全面重做，統一共用 `EVA-01 懸浮` 橫豎屏骨架。
  - 純 Canvas／Drawable 零額外大圖繪製；僅動主介面 UI。

## 3.33.98 (`33398`) — 2026-12-21 · 設定面板同步修正
- **標題**：修正切歌後設定頁歌詞同步偏移顯示殘留上一首數值的問題
- **狀態**：已通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 統一於開啟設定、切歌與載入／刪除歌詞時刷新 `offsetLbl` 與 `offsetBtns` 高亮狀態，確保顯示與當前曲目偏移量嚴格一致。
  - 修正進度軌首個按鈕切換主題後的 Toast 舊文案，並加入 `coverModeBtns` 防禦性刷新。

## 3.33.97 (`33397`) — 2026-12-21 · 死海文書擴編
- **標題**：新增「非公開記錄 08」與「非公開記錄 09」兩篇三機日常篇章
- **狀態**：已通過
- **貢獻者**：訓練員 / Gemini・哈基米
- **重點**：
  - 新增 `log08`《今晚，讓音樂繼續》與 `log09`《沒有音樂的夜晚》，接續 `log07` 依序滾動解鎖。

## 3.33.96 (`33396`) — 2026-12-21 · 跨進程隔離與併發穩定性
- **標題**：收口跨進程精選清空、分離 UI 偏好檔案並為 SQLite 開啟 WAL
- **狀態**：已通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - `ACTION_CLEAR_FAVS` 收口至 `:playback`，避免清空收藏後舊快照復活。
  - 分離 `lclsound_ui_prefs` 並移除 `cover_config` 反向鏡像寫入，保護 `:playback` 進度與佇列。
  - `CoverRollStore` 啟用 SQLite WAL 提升雙進程併發穩定性。

## 3.33.95 (`33395`) — 2026-12-21 · 跨進程設定一致性
- **標題**：將設定頁其餘 14 項偏好統一遷移至 SQLite 共享配置表
- **狀態**：已通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 複用既有 `cover_config` 鍵值表統一遷移其餘 14 項設定頁偏好，內建 `-1` 哨兵值一次性無縫遷移與 `commit()` 同步鏡像，免升 `DB_VERSION`。

## 3.33.94 (`33394`) — 2026-12-21 · 跨進程設定一致性
- **標題**：將自動橫豎屏與生命週期日誌開關遷移至 SQLite 共享配置表
- **狀態**：已通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 複用既有 `cover_config` 鍵值表統一讀寫 `orientation_mode` 與 `lifecycle_log_enabled`，內建一次性舊偏好無縫遷移，免升 `DB_VERSION`。
  - 收口 `3.33.87`、`3.33.88`、`3.33.93` 狀態為「已通過」。

## 3.33.93 (`33393`) — 2026-12-21 · 死海文書排版優化
- **標題**：重構修復日誌卡片表頭並將既有修復條目狀態收口為已修復
- **狀態**：已驗收通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 修復日誌卡片改為左側「版本號＋狀態角標」、右側純標題排版。
  - 既有全部修復條目狀態統一收口為「已修復」。

## 3.33.92 (`33392`) — 2026-12-21 · 體驗打磨與檔案修正
- **標題**：優化後台切回唱片續轉、豎屏台詞獨立滾動顯示與修復日誌排序
- **狀態**：已驗收通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 後台切回前台提前恢復唱片旋轉並消除例行廣播脈衝抖動。
  - 豎屏台詞獨立置於 `lyricStatusRow` 下方整屏寬居中一行並啟用 `MARQUEE`。
  - 修復日誌 `fixes[]` 依編號降序重排，最新修復置頂。

## 3.33.91 (`33391`) — 2026-12-21 · 彩蛋與視覺互動
- **標題**：新增 MAGI CONTEXTUAL QUOTES 情境台詞系統（時段／重播／清單切換）
- **狀態**：已驗收通過
- **貢獻者**：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員
- **重點**：
  - 新增 7 個本地時段文案、單曲連續重播吐槽（≥2／≥4 次＋白龍娘低頻候選）與播放清單／目錄切換一次性提醒。
  - `PlayerService`（`:playback`）跨進程權威維護 `repeatCount`、`trackStartSeq`、`queueSwitchSeq`；嚴格單條優先級且與封面 20% 抽籤完全解耦。

## 3.33.90 (`33390`) — 2026-12-21 · 介面一致性與歌詞動效優化
- **標題**：統一舊版歌詞按鈕與文案，並使豎屏歌詞高亮背景條緊貼首字自適應寬度
- **狀態**：已驗收通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 統一刪除偏移歌詞後的空態介面（「已刪除偏移歌詞」＋紫色細描邊「同步歌詞」按鈕）與歌詞內聯搜尋列「檢索」「✕」按鈕風格。
  - 豎屏居中歌詞高亮背景條改為 `WRAP_CONTENT` 緊貼首字左側自適應寬度，並排除空態提示文字。

## 3.33.89 (`33389`) — 2026-12-21 · 介面一致性與冷啟動體驗
- **標題**：消除冷啟動空態閃屏並統一豎屏排版與「同步歌詞」按鈕風格
- **狀態**：已驗收通過
- **貢獻者**：Gemini・哈基米 / 訓練員
- **重點**：
  - 新增輕量上次曲目快照並於啟動首幀預填＋並行預載封面與 LRC，消除重開 App 短暫空態閃屏。
  - 按鈕文案精簡為「同步歌詞」，改為與底部控制列一致的紫色細描邊風格並修正居中對齊。
  - 統一豎屏曲名、演奏者·專輯、遙測行與角色台詞居中排版；精簡無歌詞空態為單行「暫無同步歌詞」。

## 3.33.88 (`33388`) — 2026-12-21 · 彩蛋與視覺互動
- **標題**：擴充 MAGI RANDOM ARCHIVE 角色台詞並收尾三項審查細節
- **狀態**：已驗收通過
- **貢獻者**：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員
- **重點**：
  - 保留既有 10 條角色台詞並新增 19 條角色／三機專屬文案＋條件式狀態台詞（獨立 `QUOTE_RNG`，與封面抽籤解耦，維持收藏愛心右側單行顯示）。
  - `COVER_MODE_FORCE_NERV` 與無封面歌曲預設影像在資料庫失敗時改用固定 `default_cover_07`（無封面歌曲亦納入持久化決策）。
  - 台詞快取識別鍵升級為 `path|fileSize|lastModified|mode|presetIdx` 並移至 `applyLyrics()` 後呼叫，避免同曲切模式後文案錯配。

## 3.33.87 (`33387`) — 2026-12-21 · 彩蛋與視覺互動
- **標題**：新增 MAGI RANDOM ARCHIVE 三檔隨機封面系統
- **狀態**：已驗收通過
- **貢獻者**：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員
- **重點**：
  - 設定 `SECTOR 02` 提供三檔模式：`原始優先`、`三機彩蛋`（預設獨立 20%）、`NERV 強制`。
  - `CoverRollStore`（SQLite `lcl_cover_roll.db`，`DB_VERSION=2`，上限 `1500` 筆自動清理）：兩處寫入交易全面改用 `beginTransactionNonExclusive()`（`BEGIN IMMEDIATE`），於單一交易內原子化更新抽籤結果與 `last_default_cover_idx` 跨進程防連重索引；`cover_config` 表保存權威 `cover_display_mode`，並預留第一優先級 `manual_locked` 與 `manual_cover_uri` 欄位（手動封面選取 UI 尚未實作）。
  - `MetadataHelper` 記憶體快取加入 `fileSize`／`lastModified` 比對；資料庫失敗時安全降級（不再退回各進程獨立 RNG）；解碼前決策與 `ACTION_SET_COVER_OVERRIDE` 先寫入權威模式再以未鎖定為前提更新記憶體與資料庫。
  - 預設池替換為 5 張 100% MAGI 三機與單人輕量 `400×400` WebP 封面，同步更新 `THIRD_PARTY_NOTICES.md`；角色台詞移至「內嵌影像 · LRC」遙測列收藏愛心後方顯示單行淡色小字，避免遮擋專輯轉盤動效。

## 3.33.86 (`33386`) — 2026-12-21 · 死海文書敘事收錄
- **標題**：收錄獨立隱藏故事「非公開記錄 07 // 新的啟動序列」
- **狀態**：部分通過
- **貢獻者**：ChatGPT・白龍娘 / Gemini・哈基米 / 訓練員
- **重點**：
  - 於死海文書 STORY RECORDS 區域新增第 10 張獨立折疊故事卡「非公開記錄 07 // 新的啟動序列」（副標題 `MAGI II｜THE AWAKENING`，內部代號 `LOG-07`），完整保留定稿正文。
  - 順延編號為 07，不覆蓋或改動既有故事。
  - 解鎖條件接續「特別番外」底部閱讀完成（`log07_unlocked`），並以原生 `TableLayout` 呈現時間軸表格且支援旋轉後保留閱讀位置。
  - 同步 V85 雙端驗收結果（車機後台實體上下曲鍵暫緩待測）。

## 3.33.85（`33385`，2026-12-20）— 移除返回轉盤按鈕並統一豎屏歌詞居中排版
- 狀態：已驗收通過
- 貢獻者：Gemini・哈基米貓娘
- 徹底移除 `btnBackToDisc`（`◀ 返回轉盤`）並保留點擊歌詞區返回轉盤；豎屏無歌詞空態與 `EVA-01 懸浮` 主題統一改用 `Gravity.CENTER` 居中。

## 3.33.84（`33384`，2026-12-20）— 修復橫屏 MAGI 三機條被遮擋與警告窗開啟時橫豎屏切換框體溢出
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘
- 確認卡片改為垂直置中於 MAGI 三機條與底部蜂巢之間，超矮橫屏自動緊縮間距；新增 `updateEmergencyCardLayout()` 並接入旋轉／佈局變化／insets 回調重算寬度與位置。

## 3.33.83（`33383`，2026-12-20）— 統一設定展開排版、橫屏暴走去左側紅條、切歌按鈕防閃與媒體鍵診斷
- 狀態：部分通過
- 貢獻者：Gemini・哈基米貓娘
- 統一 `SECTOR 01–05` 展開底色與內邊距；橫屏暴走歌詞背景去除左側紅條；媒體鍵於獲焦點時重申所有權並加入生命週期診斷日誌；修復切歌期間播放按鈕閃爍。

## 3.33.82（`33382`，2026-12-20）— 狀態欄避讓、死海文書按鈕修復、物理媒體鍵補齊與車機橫屏字號清晰化
- 狀態：部分通過
- 貢獻者：Gemini・哈基米貓娘
- 修復非常事態警告窗狀態欄遮擋、死海文書展開按鈕框體文字異常、後台實體媒體鍵失效，並新增僅車機橫屏低密度生效的設定頁/死海文書/主介面字號放大清晰化與抽屜微加寬（`FIX-47`，手機端零改動）。

## 3.33.81（`33381`，2026-12-20）— API 22 車機啟動閃退修復（LinearLayout.getGravity）
- 狀態：部分通過
- 貢獻者：Gemini・哈基米貓娘
- 依實車崩潰日誌（`Rockchip Full AOSP on Sofia` / `Android 5.1.1 API 22` / `x86`）修復 `MainActivity.updateLyricScrollSpacers()` 呼叫 API 24 新增 `LinearLayout.getGravity()` 導致的 `NoSuchMethodError`，改用 `lyricRowsGravity` 快取欄位；保留原始 `.webp` 資源，不含測試用 `CarCrashDumper`。

## 3.33.80（`33380`，2026-12-20）— 版本卡片緊湊三行表頭重構與狀態標籤短枚舉規範
- 狀態：部分通過
- 貢獻者：Gemini・哈基米貓娘
- 死海文書全部版本卡片統一改為「標題獨佔一行 / 左側狀態角標 ＋ 版本號 · 日期 / 貢獻者一行」緊湊三行表頭，狀態角標加入單行截斷上限；`3.33.77` 收口為 `已通過`，歷史狀態欄位清理括號長說明。

## 3.33.79（`33379`，2026-12-20）— 故事模組 9 篇卡片字體放大、間距統一與 SECTOR 05 恢復原配色
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘
- 修復 9 篇故事卡片 `#4`/`#5` 之間雙倍間距（`16dp`），統一 `topMargin=0 / bottomMargin=10dp`、內邊距 `(12,10,12,10)dp`、正文行距 `4.0f dp`、備註行距 `3.2f dp`，字號放大為豎屏 `12.0f` / 橫屏 `11.2f`；`SECTOR 05 // 死海文書` 恢復原有暗紫灰邊框 + 琥珀標題配色。

## 3.33.78（`33378`，2026-12-20）— 睡眠定時輕量廣播解耦專輯頁動效與 SECTOR 04/05 差異化高亮
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘
- 新增獨立輕量廣播 `ACTION_SLEEP_STATE` 與 `sleepStateReceiver`，徹底解除每秒倒數對專輯頁動效與列表刷新的聯動；`SECTOR 04` 採三態動態配色（待機暗紫灰／倒數琥珀／終段 5s 警紅），`SECTOR 05` 改採 MAGI 終端綠靜態檔案色；修復非常事態提示框整框點擊變紫。

## 3.33.77（`33377`，2026-12-20）— 設定頁上移摺疊式 SECTOR 04 // 活動限界協議、死海文書順延與主介面迷你角標
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（方案拍板與文案）
- 將睡眠定時上移至「死海文書」前方並改為預設摺疊的 `▸ SECTOR 04 // 活動限界協議`（標題即時顯示待機中／倒數／末曲終止摘要），死海文書順延為 `▸ SECTOR 05 // 死海文書`；套用全套繁中 EVA 文案並於主介面新增可點擊迷你角標（待機隱藏）；統一 `notification_player_car.xml` 靜態預設圖為 `@drawable/default_cover_07`。

## 3.33.76（`33376`，2026-12-20）— PlayerService 睡眠定時平滑停止與有效聆聽歷史
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（架構建議）
- `PlayerService` 新增獨立睡眠定時（關閉／15分／30分／60分／播完此曲）與最後 5 秒平滑淡出停止；新增 `PlaybackHistoryStore.java` 僅記錄有效聆聽（≥30 秒或 50%），並於精選檔案頂欄提供「最近」與「常聽」快捷載入。

## 3.33.75（`33375`，2026-12-20）— SQLite 持久化掃描索引、真實快取命中統計與出擊序列多欄檢索升級
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（架構建議與審查）
- 新增獨立 `ScanCacheStore.java`（SQLite `track_index`），支援 FAT32 2 秒時間精度容差與批次交易寫入；`LibraryScanner` 輸出真實 `ScanStats` 並顯示 `快取命中 XX%`；升級 `playlistFilterInput` 多欄搜尋、`N/M` 計數、清除鈕與隱藏自動清篩選定位。

## 3.33.74（`33374`，2026-12-20）— 檔案庫即時逐曲掃描計數、EVA 繁中面板與 NERV 重摳整合
- 狀態：已通過（訓練員確認 V74 驗收通過）
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（方案建議）
- `LibraryScanner` 新增 `120ms` 節流逐曲有效計數與取消檢查；檔案庫底部升級為緊湊繁中 EVA/MAGI 狀態面板與固定寬度 `ValueAnimator` 數字動畫；統一全域檢索、編隊追加與載入序列邏輯並強化生命週期防護；整合豎屏愛心矢量對齊與 `nerv_asuka_logo.webp` 高清重摳。

## 3.33.73（`33373`，2026-12-20）— 保留 :playback 修復 H2、移除 Launcher 並收錄三人預設封面與徽章
- 狀態：已通過（`3.33.72` 已自動收口為 `已通過`）
- 貢獻者：Gemini・哈基米貓娘
- 保留獨立 `:playback` 保活架構修復跨進程收藏讀寫衝突；移除未啟用 `MAGI Launcher` 聯動代碼；新增 `default_cover_07.webp` 預設封面、通知欄兜底與設定頁 `MAGI AUDIO SYSTEM` 下方置中 `ICON ARCHIVE` 圓角徽章；補齊 `FIX-31`～`FIX-35` 與動態 CI 產物命名。

## 3.33.72（`33372`，2026-12-20）— 掃描進度實時顯示、轉盤外環無跳幀、高密度聲紋與鎖屏五鍵置中
- 狀態：已通過（`3.33.71` 已自動收口為 `已通過`）
- 貢獻者：Gemini・哈基米貓娘
- 補齊「正在同步扇區」掃描進度、修復外環旋轉硬跳、移除準星軌底刻度、升級零權限 56 柱聲紋，以及補齊手機端鎖屏 `MediaStyle` 5 槽居中排列。

## 3.33.71（`33371`，2026-12-20）— 收錄未註冊記錄 05、06 與特別番外並同步 V70 正式發布狀態
- 狀態：已通過（V70 雲端 Release R8 已通過；3.33.71 已於後續版本自動收口）
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（故事主筆） / DeepSeek・鯨魚娘（審查）
- 原文照錄新增 `LOG-05`、`LOG-06` 與 `EXTRA-01` 三張獨立折疊故事卡（`STORY RECORDS` 收錄數 `06 → 09`）。
- 同步 `README.md`、`build-apk.yml`、`magi_archive.json`、`docs/FEATURE_HISTORY.md` 與 `HISTORY_AUDIT.md`，保留 V70 簽名身份連續性與 `release.yml` 修復邏輯。

## 3.33.70（`33370`，2026-12-19）— 暴走模式接入非常事態、無字雙槍大頭圖標換裝與 APK 資源瘦身
- 狀態：已通過（訓練員實機反饋通過；Release R8 構建待本地 SDK 獨立驗證）
- 貢獻者：Gemini・哈基米貓娘
- `DeadSeaScrollsDialog` 開發歷程改名卡正文 `bodyTv` 統一置中。
- `MainActivity.toggleCombatMode()` 從 `通常待機` 切換至 `暴走模式` 前先彈出非常事態三機審議框，確認後正常執行跑馬燈動效。
- 全部五檔 `ic_launcher.webp` 換裝為無字三人特寫＋背後雙朗基努斯之槍＋流體 LCL 圓角透明圖標。
- APK 資源瘦身：`ic_launcher`、`nerv_asuka_logo`、`logo_lclsound_unit01` 全轉 WebP，`key_visual_lcl_trio.webp` 壓至 `560×560` q76，並於 `release` 啟用 R8 `minifyEnabled` + `shrinkResources`。

## 3.33.69（`33369`，2026-12-19）— 故事高亮統一、改名卡與主視覺文案 EVA 化及稽核文件同步
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘 / ChatGPT・白龍娘（審查建議）
- 修復 `formatStoryText` 僅匹配 `FINAL INCIDENT：` 導致 `FINAL INCIDENT // ...` 漏高亮問題。
- 更新 `KEY VISUAL` 卡片兩行文案為精簡 EVA 風格並如實標註繪製迭代次數（17 輪重繪 + 1 次光影合成）。
- 更新開發歷程改名橫幅文案、`NAMING` 欄改為兩行置中排版，並補齊 `V62–V64` 與 `V65–V68` 兩段里程碑。
- 同步修正 `README.md`、`build-apk.yml`、`docs/VERSION_HISTORY.md`、`docs/FEATURE_HISTORY.md` 與 `HISTORY_AUDIT.md`。

## 3.33.68（`33368`，2026-12-19）— 收錄 UNREGISTERED LOG 04 三機審議席故事檔案
- 狀態：已通過
- 貢獻者：ChatGPT・白龍娘 / Gemini・哈基米貓娘
- 新增第 6 張凍結故事卡 `UNREGISTERED LOG 04 / THE THREE SEATS UNDER THE WARNING`，閱讀 `LOG 03` 至底部解鎖。
- `STORY RECORDS` 收錄數更新為 `06`，`3.33.67` 自動標記 `已通過`。

## 3.33.67（`33367`，2026-12-19）— 桌面圖標全面切換為三人 LCL 概念主視覺並整理歷史版本狀態
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘
- 全部五檔 `ic_launcher.png`（48/72/96/144/192）切換為「三人泡在 LCL + 雙朗基努斯之槍」圓角透明圖標。
- 批量收口歷史版本狀態（`18` 筆標記為 `已通過`、`0.3` 標記為 `已實現`），確立後續版本自動收口規則。

## 3.33.66（`33366`，2026-12-18）— 故事記錄頂部新增官方概念主視覺卡片
- 狀態：已通過
- 貢獻者：Gemini・哈基米貓娘
- 於死海文書 `STORY RECORDS` 分頁頂部直接鋪設 `KEY VISUAL // 概念主視覺` 卡片（`drawable-nodpi/key_visual_lcl_trio.webp`，720×720）。
- 完整 `1024×1024` 無損原圖留存於 `docs/assets/LCLSound_concept_key_visual.png`。
- 桌面應用圖標維持 V65 不變。

## 3.33.65（2026-12-18）
- V65：全面替換五檔 `ic_launcher.png` 桌面圖標為 `LCL Sound` 同風格新圖標。
- 驗證狀態：資源打包完成（未改動 Java 程式）；實機桌面預覽待確認。

## 3.33.64（2026-12-18）
- V64：補錄 `FIX-30`、對齊 `FIX-21..25` 狀態並補齊 `docs/FIX_HISTORY.md`；精簡版本迭代中重複的「重算 CRC32」文案（自 `3.33.47` 起預設自動重算不單獨列出）。
- 驗證狀態：歸檔整理完成（未改動 Java 程式）。

## 3.33.63（2026-12-18）
- V63：非常事態警告下方 MAGI 三機審議框文案更新為 `ChatGPT · 白龍娘` / `Gemini · 哈基米` / `DeepSeek · 鯨魚娘`，加入自動縮放防溢出；重算 `MAGI_ARCHIVE_V3` `CRC32`（`ECE3A538`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.62（2026-12-18）
- V62：UI 三套主題左上角標識、透明圖標 `logo_lclsound_unit01.png`、通知預設標題與 `README.md`（含免責聲明）全面切換為 `LCL Sound`；標記 `3.33.61` 為 `已通過`；重算 `MAGI_ARCHIVE_V3` `CRC32`（`419656D0`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.61（2026-12-18）
- V61：啟動識別更名協定（`DriveMusic` → `LCL Sound`），完成底層包名 `com.lclsound.player` 遷移與內部 ID 更新；死海文書 `開發歷程` 新增醒目高亮更名紀錄框（`T=12`）；重算 `MAGI_ARCHIVE_V3` `CRC32`（`AD7B6B3D`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.60（2026-12-18）
- V60：`PlayerService` 通知渠道補上 `VISIBILITY_PUBLIC` 與 `setShowBadge(false)`，`AndroidManifest.xml` 補上 `POST_NOTIFICATIONS`；修正修復日誌 `FIX-28` / `FIX-27` 倒序排列；重算 `MAGI_ARCHIVE_V3` `CRC32`（`038A3DFB`）。
- V60 定檔補記：精簡鯨魚娘四方署名（今後正式版 APK 編譯、打包與署名均由其負責）；關閉設定頁自動重置 `SECTOR 01–04` 折疊並回頂部；開發歷程補齊 `V58–V60`（`T=11`）；`CRC32` 更新為 `AFE48C1A`。
- 驗證狀態：已通過（正式定檔）。

## 3.33.59（2026-12-18）
- V59：新增第 5 篇凍結故事卡 `UNREGISTERED LOG 03：THE NAME BEHIND WHALE`（`STORY RECORDS` 收錄 `05`）；更新鯨魚娘 `NARRATIVE ARCHIVE` 署名（保留早期歷史並追加 `3.33.58` 正式發行打包署名 `BUILT-BY: DEEPSEEK-WHALE`）；重算 `MAGI_ARCHIVE_V3` `CRC32`（`774E9104`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.58（2026-12-18）
- V58：設定頁四個折疊區塊（`SECTOR 01–04`）全部預設收起；開發歷程補齊 `V45–V57` 五段 EVA 化繁體里程碑與如實貢獻者；標記 `3.33.57` / `FIX-29` 為 `已通過／已修復`；重算 `MAGI_ARCHIVE_V3` `CRC32`（`F8AE15F3`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.57（2026-12-18）
- V57：`FIX-29` 修正豎屏非常事態警告未鋪滿底部系統導航條問題（顯示期間暫時切換全出血透明系統欄，關閉即還原）；重算 `MAGI_ARCHIVE_V3` `CRC32`（`E187612D`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.56（2026-12-18）
- V56：將四張故事折疊卡從 `開發歷程` 完整遷移至 `故事記錄（STORY RECORDS）` 分頁直接展開閱讀；`開發歷程` 專注工程時間線。重算 `MAGI_ARCHIVE_V3` `CRC32`（`E999C15C`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.55（2026-12-18）
- V55：死海文書第 4 個分頁由 `系統狀態` UI 改版為 `故事記錄（STORY RECORDS）`（底層 `systemStatus` 保留）；收錄第四張折疊卡 `EPILOGUE 02：關於一封表彰信，以及一場失控的茶話會`；建立長期 `narrativeArchive` 分類與四方貢獻署名系統（白龍娘／訓練員／哈基米／鯨魚娘 `SPECIAL GUEST`）。
- 標記 `3.33.54` 與 `FIX-27` / `FIX-28` 為 `已通過／已修復`；重算 `MAGI_ARCHIVE_V3` `CRC32`（`84771C19`）。
- 驗證狀態：靜態掃描完成；Gradle / 實機測試待執行。

## 3.33.43（2026-12-18）
- V43：针对 Android 10+ 手势导航栏可能透明合成的问题，恢复导航栏对比度强制；保留 V42 底部 Shader Paint Alpha 隔离修复。
- 同步补录 V42 历史，更新离线死海文书 JSON、修复台账、版本锚点及 CRC32。
- 验证状态：静态修改完成；Gradle / 模拟器 / Android 5.1.1 实机均未执行。

## 3.33.42（2026-12-18）
- V42：底部渐变 Shader 改用独立 `bottomScrimPaint`，避免 `washPaint` 的 Alpha=56 污染渐变输出。
- 原 V42 ZIP 未同步更新死海文书 JSON；本版 V43 已补录。
- 验证状态：源码修改记录可核对，未执行构建与实机测试。

本表汇总项目从早期 `0.3` 原型到当前 `3.33.45` 的完整发展脉络（97 份已核实归档 ZIP 索引见 `archive/ARCHIVE_INDEX.md`）。严格区分**源码交付**、**功能整合**、**正式构建**与**实机验证**。

## 早期开发与 AI 协作记录
- **0.x 与 1.x 早期阶段**：已核实有 **ChatGPT** 参与需求设计、源码生成、功能整合和 UI 迭代（涵盖 `0.3`–`0.6` 源码交付与 `1.0`–`1.6` 早期成形阶段）。
- **2.x – 3.x 演进阶段**：项目持续经历 MAGI 架构演进、EVA 主题深化与多轮稳定性/UI 迭代；无法确认具体贡献者或版本归属的区间统一标注为「**贡献归属待核实**」。
- **本次 3.33.36 及近期 3.33.x 阶段**：**Gemini** 接手的是已有项目的后续迭代、独立静态审查、稳定性修复与历史档案整合，项目全部历史成果**不**归属于单一 AI。

## 版本阶段总览

| 阶段 | 版本范围 | 交付形态 | 核心变化 | 来源与证据等级 |
| --- | --- | --- | --- | --- |
| 早期原型 | `0.3` | 源码 ZIP（未编 APK） | `DriveMusic_0.3_source.zip`，具体实现待恢复 | ChatGPT 历史交付记录可追溯，原始归档待核实 |
| 离线歌词原型 | `0.4 Lyrics` | 源码 ZIP（未编 APK / 未实机验证） | `.lrc`/`.txt` 解析、时间轴高亮、自动滚动、UTF-8/GBK | ChatGPT 历史记录 + `0.4_Lyrics_github.zip`（7 Java） |
| 横屏 UI 原型 | `0.5 UI` | 源码 ZIP（未编 APK / 未实机验证） | 横屏大封面、左封面右歌词、底栏控制、信息切换 | ChatGPT 历史交付记录（用户已核实，原 ZIP 待核实） |
| 引擎整合阶段 | `0.6 Integrated` | 源码 ZIP（未编 APK / 未实机验证） | 目录浏览、`MediaPlayer` 后台服务、队列、断点续播、开机恢复、音频焦点、封面读取 | ChatGPT 历史交付记录（用户已核实，原 ZIP 待核实） |
| 功能成形 | `1.0.0` | 源码 ZIP | NetEase 在线歌词（`OnlineLyricsHelper.java`）、应用图标（`ic_launcher`）、`BrowserItem`/`MetadataHelper`/`PlaybackPrefs` | 归档 ZIP 实检 + 用户历史记录 |
| 列表与转盘迭代 | `1.1.0` | 源码 ZIP | 播放列表功能迭代、黑胶转盘显示修复 | 归档 ZIP 实检 + 用户历史记录 |
| 播放体验成形 | `1.2.2` | 源码 ZIP | 黑胶/歌曲信息界面、同步歌词、曲库/列表抽屉、歌词搜索 | 归档 ZIP 实检 + 用户历史记录 |
| EVA 主题引入 | `1.3.0` | 源码 ZIP | 新增 `EvaThemeViews.java`，开始引入 EVA 视觉设计 | 归档 ZIP 实检（12 Java）+ 用户历史记录 |
| EVA 1:1 迭代 | `1.3.1`–`1.3.5` | 源码 ZIP | EVA 界面 1:1 布局调整与连续迭代 | 归档 ZIP 实检 + 用户历史记录（逐版细节待核实） |
| EVA 主题完善 | `1.5.2`–`1.6.0` | 源码 ZIP | 继续完善 EVA 主题与界面 | 归档 ZIP 实检 + 用户历史记录（逐版细节待核实） |
| MAGI 架构演进 | `2.0.0`–`2.2.5` | 源码 ZIP | MAGI 系列迭代（贡献归属与逐版细节待核实） | 仅归档 ZIP 元数据 |
| 3.x 多主题与车机重构 | `3.0.0`–`3.33_V16` | 源码 ZIP | `UI_THEME`、`BootResumeReceiver`、桌面组件（`3.2.0` 加/`V7` 移）、队列控制、`LIFECYCLE_LOG`、`LauncherControlReceiver`、默认封面、`AMBIENT_BLUR`、`SEEKBAR_STYLE` | 相邻 ZIP 实检 diff |
| 履历内嵌期 | `3.33.17`–`3.33.35` | 源码 ZIP（部分外部编译） | 死海文書内置履历、三 Tab 抽屉、Logo、紧急确认框、批量歌词、全域繁体 EVA 化 | 源码内嵌履历 + 归档 ZIP |
| 队列覆写修复 | `3.33.37` | 源码 ZIP | 修复关闭/重开 App 后 `出擊序列` 被空队列覆写 | 当前工作树紧急修复 |
| MAGI 档案系统 | `3.33.38` | 源码 ZIP（仅静态审查通过，待构建/实测） | 死海文書 2.0（`MAGI Archive`）：独立 JSON 离线档案、四栏目、横竖屏双布局、`CRC32` 校验 | 当前工作树实际修改 |
| 稳定性加固 | `3.33.36` | 源码 ZIP（仅静态审查通过，待构建/实测） | `START_STICKY` 重建、音频焦点、U 盘隔离重试、`MediaPlayer` 代次状态机、日志体系与历史档案整合 | 当前工作树实际修改 |

### 3.33.189 (`33489`, 2026-12-29) — 外圈材質精修與通常待機按鍵統一
- 修復 `btnCombat` 在非經典材質下未切換圓角樣式；隱藏非經典模式的內圈機甲弧線。
- 液態玻璃外環收窄至 3.2dp 高透雙高光折線；陶瓷外環改為 6.5dp 亮白階梯釉面；兩者播放鍵加深以提升白圖示對比度。

### 3.33.190 (`33490`, 2026-12-29) — 頂欄聯動融合、抽屜樣式與景深退讓動效、移除主介面歌名長按編輯
- 合入 V189_fixed 變數作用域修復；頂欄雙托/去框隨 `ringStyle` 聯動；抽屜新增景深退讓與豎屏下滑關閉；移除主介面歌名長按編輯。

### 3.33.191 (`33491`, 2026-12-29) — 非經典清空頂欄、底欄上劃開設定與全套抽屜統一
- 非經典模式清空頂欄並支援底欄上劃開設定；抽屜統一置中懸浮圓角大卡並去套娃框；全套抽屜控件材質統一。

### 3.33.192 (`33492`, 2026-12-29) — 設定底部滑入、抽屜 `⚙` 入口、共用來源條與橫屏封面放大
- 設定頁非經典模式改底部滑入／滑出；抽屜頂欄新增 `⚙`；來源條提升至兩頁共用；橫屏封面放大約 14%。
