- **V329 (`3.33.329` / `33629`, 2027-01-01)**: 優化車機橫屏暴走模式左右排版比例（對齊 `0.425f` 分界與 `0.145f–0.865f` 垂直框）並提升暴走標題／`SYNC RATIO` 日間強光可讀性（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V328 (`3.33.328` / `33628`, 2027-01-01)**: 優化豎屏暴走模式排版，上移暴走歌名狀態列與歌詞消除中間留空並補齊 `onLayout` 守衛（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V327 (`3.33.327` / `33627`, 2027-01-01)**: 修復豎屏暴走模式歌曲資訊欄與暴走特殊形態重複顯示（`CombatStateApplier` `hideMid`＋`applyRightPanelPage` 防復現）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V326 (`3.33.326` / `33626`, 2027-01-01)**: 定型列表「微彈＋橫掃」動效、修復短時間連續切歌不跟隨 Bug，並移除粒子消散升級為強化版「絲滑滾走」唱片轉場（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V325 (`3.33.325` / `33625`, 2027-01-01)**: 修復 `LclSyncTurntableView.java` `isUnit02`/`isUnit00` 作用域編譯錯誤，並依 `release.yml` 規範於 `CHANGELOG.md` 補齊 V273–V325 Release 頁面自動更新總結（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V324 (`3.33.324` / `33624`, 2027-01-01)**: 修復 `SettingsDrawerViewBuilder.java` `Toast` 導入編譯錯誤，並新增唱片上滑上一首／下滑下一首與雙模式方向轉場（粒子消散／絲滑滾走）及設定頁即時切換（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V323 (`3.33.323` / `33623`, 2027-01-01)**: 內嵌列表切歌置中平滑滾動與四態動態高亮切換（A 雷達鎖定／B 能量橫掃／C 終端微彈／A+B 雙重鎖定），含設定頁即時切換與 3.5s 手動瀏覽防搶焦保護（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V322 (`3.33.322` / `33622`, 2027-01-01)**: 修復 `MainActivity.inlinePlaylistAdapter` 可見性編譯錯誤（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V321 (`3.33.321` / `33621`, 2027-01-01)**: 修復 V320 `DiscTapZoneHelper.java` 區域變數宣告順序編譯錯誤（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V320 (`3.33.320` / `33620`, 2027-01-01)**: 全面體檢一次收口 6 項潛在漏洞（假高亮超時與錯誤清除、`onResume` 臨時佇列補拉、沉浸手勢競態、短篇自動解鎖、`playTempList` 即時廣播與死分支清理）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V319 (`3.33.319` / `33619`, 2027-01-01)**: 根治內嵌列表跨進程 SharedPreferences 緩存不同步（改讀即時廣播鏡像＋`refreshInlinePlaylistNow`）與 0ms 切歌即時高亮（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V318 (`3.33.318` / `33618`, 2027-01-01)**: 對齊死海文書開發歷程與版本迭代的貢獻者排版（獨立單行 muted monospace）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V317 (`3.33.317` / `33617`, 2027-01-01)**: 統一橫豎屏暴走／沉浸排版與旋轉狀態同步（豎屏暴走保留唱片與手勢、對齊 `onMeasure` 與沉浸高度、取消舊動畫並補齊旋轉同步）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V316 (`3.33.316` / `33616`, 2027-01-01)**: 修復內嵌滑動列表幽靈播放（`ACTION_PLAY_TEMP_LIST` 同源點擊）與幽靈高亮／紅心刷新，並補齊暴走模式 A+C 退出機制（點按狀態列＋進入提示）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V315 (`3.33.315` / `33615`, 2027-01-01)**: 死海文書大瘦身：13 篇故事零刪減外置至 `story_records.json`、統一渲染器精簡 Java -3,982 行（`DeadSeaScrollsDialog` 5,829→1,965 / `MagiArchiveStore` 809→691），並將 `timeline[]` 由 126 條重組為 20 個大框架階段節點（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V314 (`3.33.314` / `33614`, 2027-01-01)**: 實作方案 A 三態整合（通常 → 沉浸 ⇄ 暴走）、沉浸模式雙擊唱片切換暴走，並接入非阻塞首入全橫幅／複入閃光非常事態警告（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V313 (`3.33.313` / `33613`, 2027-01-01)**: 移除切歌自動 AT 力場、內嵌列表跟隨當前播放來源（精選自動切精選）、清除 Logo/NERV 死資源，並修復暴走模式長歌詞侵入唱片（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V312 (`3.33.312` / `33612`, 2027-01-01)**: 徹底清除已停用的環材質與進度軌死程式碼（僅留懸浮光暈與懸浮軌），並將開發歷程 `timeline[]` 補齊至 V312（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V311 (`3.33.311` / `33611`, 2027-01-01)**: 設定精簡首輪：鎖定懸浮光暈與懸浮軌、移除 4 項 UI 設定列，並將切歌 AT 力場綁定機體配色（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V310 (`3.33.310` / `33610`, 2027-01-01)**: 滑動列表綁定當前播放佇列並自動定位當前曲目，移除正則截斷並補齊 TrackMetaOverrideStore 優先順序（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V309 (`3.33.309` / `33609`, 2027-01-01)**: 修正橫屏列表分隔線殘留、豎屏列表遮擋唱片外圈、沉浸橫豎屏排版比例、使用者自訂效果開關記憶與切回歌詞即時置中（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V308 (`3.33.308` / `33608`, 2027-01-01)**: 收斂上滑手勢誤觸設定、精簡列表僅顯示歌名，並將沉浸音樂模式併入「沉浸唱片」預設（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V307 (`3.33.307` / `33607`, 2027-01-01)**: 修復滑切播放列表時歌名欄仍被強制顯示（ProportionalHudLayer onLayout 覆寫）與列表空白（補綁 adapter＋重建列）的兩個根因（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V306 (`3.33.306` / `33606`, 2027-01-01)**: 修復 V305 沉浸模式底部色差、手機封面滑動失效、移除 LRC·LIST 標籤並讓歌名區隨列表一併切換（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V305 (`3.33.305` / `33605`, 2027-01-01)**: 新增沉浸音樂模式（隱藏底欄／左滑上一首／右滑下一首／長按退出）與右側歌詞⇄播放列表手勢切換（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V304 (`3.33.304` / `33604`, 2027-01-01)**: 全域歌詞斷點續傳、逐字優先檢索、60 FPS 卡拉 OK 與背景返回穩幀（併補齊開發歷程 timeline[] V251–V304 共 8 節點）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V303 (`3.33.303` / `33603`, 2027-01-01)**: EvaThemeViews.java 一次性徹底拆分：獨立抽離 3 個巨型自訂視圖（4565→1295 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V302 (`3.33.302` / `33602`, 2027-01-01)**: 熱路徑減壓優化：消除 draw RectF 配置、歌詞動畫插值器復用與暫停態 uiTicker 降頻（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V301 (`3.33.301` / `33601`, 2027-01-01)**: 修復 V300 內部 Adapter 可見性編譯錯誤（5 處 notifyDataSetChanged）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V300 (`3.33.300` / `33600`, 2027-01-01)**: 修復 V299 MainActivityHosts 編譯錯誤（a.a 與同包引用／可見性修正）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V299 (`3.33.299` / `33599`, 2027-01-01)**: MainActivity 瘦身工程正式收官：集中抽離 MainActivityHosts（4100→3584 行，累計減半）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V298 (`3.33.298` / `33598`, 2027-01-01)**: 大刀同包直連重構：抽離 MainActivityReceivers 與 MainActivitySettingsHost（4410→4100 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V297 (`3.33.297` / `33597`, 2027-01-01)**: 全量文檔同步並抽離 TrackChangeCoordinator（4464→4410 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V296 (`3.33.296` / `33596`, 2027-01-01)**: Step 3 推進：導入共享 MainUiRefs 視圖容器（4482→4464 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V295 (`3.33.295` / `33595`, 2027-01-01)**: Step 2 推進：抽離 CombatStateApplier 與 ProgressLyricSyncer（4690→4482 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V294 (`3.33.294` / `33594`, 2027-01-01)**: Step 1 完工：抽離 buildUi 中欄／右欄歌詞／底欄控制區（4930→4690 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V293 (`3.33.293` / `33593`, 2027-01-01)**: MainActivity 正式跌破 5,000 行：抽離 DiscTapZoneHelper（5030→4930 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V292 (`3.33.292` / `33592`, 2027-01-01)**: buildUi() 瘦身：抽離左側檔案庫抽屜為 FolderDrawerViewBuilder（5180→5030 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V291 (`3.33.291` / `33591`, 2027-01-01)**: 修復 V290 Gradle 編譯 8 處錯誤（scheduleOnlineLyricsSearch／ExecutorService／dp float 重載）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V290 (`3.33.290` / `33590`, 2027-01-01)**: 零轉接大刀：獨立抽出 ProportionalHudLayer（5547→5179 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V289 (`3.33.289` / `33589`, 2027-01-01)**: MainActivity 繼續瘦身：抽離豎屏全螢幕歌詞展開與主題應用器（5664→5547 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V288 (`3.33.288` / `33588`, 2027-01-01)**: MainActivity 繼續瘦身：抽離 Dock 布局與手動封面私有儲存模組（5833→5664 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V287 (`3.33.287` / `33587`, 2027-01-01)**: MainActivity 突破 6,000 行大關：抽離緊急確認彈窗、休眠狀態綁定與歌詞行樣式器（6163→5833 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V286 (`3.33.286` / `33586`, 2027-01-01)**: MainActivity 瘦身大刀：抽離歌曲編輯彈窗、更新緊急覆蓋層與批次歌詞檢索（6599→6163 行）（狀態：`待驗證`；貢獻者：Gemini・哈基米貓娘）。
- **V285 (`3.33.285` / `33585`, 2027-01-01)**: V285 修復剩餘 2 處編譯錯誤（補齊 SettingsDrawerController import、getFavorites 改回 List<String>）（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V284 (`3.33.284` / `33584`, 2027-01-01)**: V284 修復跨套件編譯錯誤（UiThemeSpec motion token 改為 public）（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V283 (`3.33.283` / `33583`, 2027-01-01)**: V283 MainActivity 重構 Phase G：收口架構文件、CI 基線錨定與全量金樣交接（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V282 (`3.33.282` / `33582`, 2027-01-01)**: V282 MainActivity 重構 Phase F：抽離 OrientationLayoutController（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V281 (`3.33.281` / `33581`, 2027-01-01)**: V281 MainActivity 重構 Phase E：抽離 SettingsDrawerHost 與 UpdateUiCoordinator（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V280 (`3.33.280` / `33580`, 2027-01-01)**: V280 MainActivity 重構 Phase D：抽離 LyricsSession 與 OnlineLyricsCoordinator（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V279 (`3.33.279` / `33579`, 2027-01-01)**: V279 MainActivity 重構 Phase C2+C3：抽離 TrackRowFactory、PlaylistCoordinator 與 FavoritesCoordinator（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V278 (`3.33.278` / `33578`, 2027-01-01)**: V278 MainActivity 重構 Phase C1：抽離 LibraryScanCoordinator（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V277 (`3.33.277` / `33577`, 2027-01-01)**: V277 MainActivity 重構 Phase B3：抽離 CoverDisplayController（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V276 (`3.33.276` / `33576`, 2027-01-01)**: V276 MainActivity 重構 Phase B1+B2：抽離 PlayerCommandBridge 與 ExternalAudioIntentHandler（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V275 (`3.33.275` / `33575`, 2027-01-01)**: V275 MainActivity 重構 Phase A：職責分區索引、金樣清單與行數門禁基線（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V274 (`3.33.274` / `33574`, 2027-01-01)**: V274 修復 QQ 音樂歌詞換行折疊 Bug 與多源候選可解析性校驗（狀態：`RELEASED`；貢獻者：訓練員／Gemini・哈基米貓娘）。
- **V273 (`3.33.273` / `33573`, 2026-12-31)**: `FIX-V273-01` 修復空歌詞誤報成功（`1000212195.jpg`）、補齊精選長按菜單、`PlaybackHistoryStore` 無損升級 SQLite V2 新增 `play_events` 明細流水表；將 `V272` 標記為 `VERIFIED`；`CRC32=918F0340`。
- **V272 (`3.33.272` / `33572`, 2026-12-31)**: `FIX-V272-01` 全量審查修正 `carLite` 焦點探針（遍歷全部 `IMPORTANCE_FOREGROUND` 進程、排除 `com.syu.ms` 與 `:playback` 避免漏觸發與誤判、首 tick 寫入 `lifecycle.log`）；將 `V271` 標記為 `VERIFIED`；`CRC32=4851F63D`。
- **V271 (`3.33.271` / `33571`, 2026-12-31)**: `FIX-V271-01` 注入 FYT 實機 ADB 包名（`com.syu.bt` / `com.syu.us` / `com.android.launcher4`）並將 `carLite` 焦點恢復探針提速至 `1.5s`；將 `V270` 標記為 `VERIFIED`；`CRC32=C40D8D8C`。
- **V270 (`3.33.270` / `33570`, 2026-12-31)**: `FIX-V270-01` 新增 `carLite`（API<=22）專屬 2.5s 焦點恢復探針，退出藍牙/倒車/電話回桌面且無其他音訊輸出時自動 `requestFocusAndStart()`；將 `V269` 標記為 `VERIFIED`；`CRC32=63AA680E`。
- **V269 (`3.33.269` / `33569`, 2026-12-31)**: `FIX-V269-01` 依實拍日誌（`1000212189.jpg`/`1000212191.jpg`）修復藍牙 `change=-2` 後不補發 `GAIN`、切回 LCL 因 `hasPlayer=true` 跳過續播（`ACTION_AUTO_RESUME` 與 `REQUEST_STATE(fg)` 主動呼叫 `requestFocusAndStart()`）；將 `V268` 標記為 `VERIFIED`；`CRC32=7A231940`。
- **V268 (`3.33.268` / `33568`, 2026-12-31)**: `FIX-V268-01` 修復切開車機藍牙再切回 LCL 無聲與方向盤控制失效（`onResume` 帶 `fromForeground=true` 重申焦點＋重奪按鍵＋重設音量，`AUDIOFOCUS_GAIN` 在 `isPlaying` 分支補回 `claimMediaButtonOwnership`）；將 `V267` 標記為 `VERIFIED`；`CRC32=A15D93DA`。
- **V267 (`3.33.267` / `33567`, 2026-12-31)**: `FIX-V267-01` 修復車機 API 22 下載完成自動安裝彈出「解析失敗」（API `< 24` 優先使用 `externalCacheDir/updates` 並補齊 `setReadable/setExecutable(true, false)`）；將 `V266` 標記為 `VERIFIED`；`CRC32=7394ED2F`。
- **V266 (`3.33.266` / `33566`, 2026-12-31)**: `FIX-V266-01` 收口 5 項車機播放邊界隱藏 Bug（搶佔狀態清理、`onTaskRemoved` 重置前景標記、冷啟動清 `elapsedRealtime` 髒值、`MP_PREPARING` 焦點失敗不誤寫 `userPaused`、註冊 `ACTION_AUDIO_BECOMING_NOISY`）；將 `V265` 標記為 `VERIFIED`；`CRC32=973C9B91`。
- **V265 (`3.33.265` / `33565`, 2026-12-31)**: `FIX-V265-01` 修復車機倒車後視鏡搶佔後不續播且切回桌面（180s `AUDIOFOCUS_LOSS` 恢復視窗＋`wasUiRecentlyForeground` 350ms 拉回前台，後台靜默續播）；將 `V264` 標記為 `VERIFIED`；`CRC32=9BA8D760`。
- **V264 (`3.33.264` / `33564`, 2026-12-31)**: `FIX-V264-01` `AUDIOFOCUS_LOSS` 不再誤寫 `userPaused=true`、新增跨進程 `ui_in_foreground`＋`USER_PRESENT` 區分前背景喚醒、先註冊 `stateReceiver` 消滅冷重建丟首包與恢復閃字、更新證書時間異常附加 GPS 對時提示；將 `V263` 標記為 `VERIFIED`；`CRC32=5CF788F8`。
- **V263 (`3.33.263` / `33563`, 2026-12-31)**: `FIX-V263-01` API 22 下載端點 `Tls12CompatSocketFactory` 顯式啟用 TLSv1.2、逾時 `30s/45s`、`Connection: close`、同 hop 重試、`[host #hop]`/`[CA:狀態]` 診斷與 `1024×600` 更新彈窗防裁切；將 `V262` 標記為 `VERIFIED`；`CRC32=7D4651ED`。
- **V262 (`3.33.262` / `33562`, 2026-12-31)**: `FIX-V262-01` 橫屏雙端比例統一（車機封面留白舒展＋手機寬屏封面歌詞居中聚攏＋分隔線同步）；將 `V261` 標記為 `VERIFIED`；`CRC32=9B54105C`。
- **V261 (`3.33.261` / `33561`, 2026-12-30)**: `FIX-V261-01` 接入逐字歌詞（YRC / Enhanced LRC，新增 `WordByWordLyricTest` `+3 @Test`）並於非常事態警告框新增「重配覆蓋」按鈕；將 `V260` 標記為 `VERIFIED`；`CRC32=0EFDEFA3`。
- **V260 (`3.33.260` / `33560`, 2026-12-30)**: `FIX-V260-01` 歌詞跨源自動擇優＋版本詞懲罰（`-60`）＋精確時長加分＋手動重搜覆寫舊 `.lrc`；將 `V259` 標記為 `VERIFIED`；`CRC32=304D0DB2`。
- **V259 (`3.33.259` / `33559`, 2026-12-30)**: `FIX-V259-01` 依錄屏 `1000212149.mp4` 移除現代手機 `onResume` 64ms pause/延遲並按需拉取佇列；舊車機收斂為 96ms；將 `V258` 標記為 `VERIFIED`；`CRC32=8F9D0F65`。
- **V258 (`3.33.258` / `33558`, 2026-12-30)**: `FIX-V258-01` 修復 crossfade 中途完成誤走 `next()` 重播開頭問題；`FIX-V258-02` 方案 A 居中羽化分隔線＋統一橫豎屏柔光歌詞膠囊；保留 `import android.os.Build;`；將 `V257` 標記為 `VERIFIED`；`CRC32=6FEACBB6`。
- **V257 (`3.33.257` / `33557`, 2026-12-30)**: `FIX-V257-01` 修復反覆開啟 App 封面卡頓（同封面去重、同曲不重播 AT 力場、API 22/carLite `onResume` 180ms + 最小幀間隔 28ms + `2.5°` 鉗位）；將 `V256` 標記為 `VERIFIED`；`CRC32=8F59B432`。
- **V256 (`3.33.256` / `33556`, 2026-12-30)**: `FIX-V256-01` 依實拍 `1000212144.jpg` 補齊 `Sectigo E46` 等 4 張 ECC 根證書並去註解（共 9 張純 PEM），`AppUpdateManager` 改逐塊解析並附加 `[CA:狀態]`；將 `V255` 標記為 `VERIFIED`；`CRC32=08DA5FDB`。
- **V255 (`3.33.255` / `33555`, 2026-12-30)**: `FIX-V255-01` 補回 `.MainActivity` `MAIN`/`LAUNCHER` 與 `MAIN`/`APP_MUSIC` 的 `category.DEFAULT` 並完成 `V170→V254` 全量遺失檢查；將 `V254` 標記為 `VERIFIED`；`CRC32=94E2B104`。
- **V254 (`3.33.254` / `33554`, 2026-12-30)**: `FIX-V254-01` 依車機實拍 `1000212142.jpg` 將橫屏右側欄標題/副標/狀態列/歌詞統一水平置中並提升暗行對比度；將 `V253` 標記為 `VERIFIED`；`CRC32=217F07B0`。
- **V253 (`3.33.253` / `33553`, 2026-12-30)**: `FIX-V253-01` 調整為 `SECTOR 05 // 聽感引擎`、`SECTOR 06 // 死海文書`（`carLite`：運行記錄）壓軸；將 `V252` 標記為 `VERIFIED`；`CRC32=DBE209C5`。
- **V252 (`3.33.252` / `33552`, 2026-12-30)**: `FIX-V252-01` 依實拍 `1000212133.jpg` 將 `AUDIO // 聽感引擎` 移至 `SECTOR 05` 之後並統一命名為 `SECTOR 06 // 聽感引擎`；將 `V251` 標記為 `VERIFIED`；`CRC32=C2BEB6B1`。
- **V251 (`3.33.251` / `33551`, 2026-12-30)**: `FIX-V251-01` 聽感引擎 1.1（新增 `EqPresetCurve` 與 5 條 JVM 單測，`PlayerService` 接入原生 `Equalizer` / `BassBoost` 與 `ACTION_REFRESH_AUDIO_FX` 即時套用，設定頁 `AUDIO // 聽感引擎` 擴為 4 項）；將 `V250` 標記為 `VERIFIED`；`CRC32=86153161`。
- **V250 (`3.33.250` / `33550`, 2026-12-30)**: `FIX-V250-01` 聽感引擎 1.0（新增 `ReplayGainParser` / `ReplayGainTagReader` / `TransitionEnvelope` 與 10 條 JVM 單測，`PlayerService` 接入響度歸一化、Gapless 與余弦 Crossfade，設定頁新增 `AUDIO // 聽感引擎` 卡片）；將 `V242` 標記為 `VERIFIED`；`CRC32=DF1FA932`。
- **V242 (`3.33.242` / `33542`, 2026-12-30)**: `FIX-V242-01` 移除 `SECTOR 01` 重複的 `04 // 車機輕量協議` 開關，併入頂部「駕駛夜航」預設統一聯動 `carLite` 渲染與 `autoResume`；獨立保留 `04 // 喚醒時自動拉回主介面`；清理廢棄回調與冗餘 ref；將 `V241` 標記為 `VERIFIED`；`CRC32=28CFC655`（已補齊 `V180–V242` 開發歷程與 V240 鯨魚娘署名）。
- **V241 (`3.33.241` / `33541`, 2026-12-30)**: `FIX-V241-01` 修復點擊 `00 // 場景預設` 後 `SECTOR 02` 6 項關聯控制項未即時刷新狀態及手動微調未同步預設高亮問題（僅改 `SettingsDrawerViewBuilder.java`，`08 // 夜航暗琥珀濾鏡` 改用 `addSettingToggleRowWithSync`）；將 `V240` 標記為 `VERIFIED`；`CRC32=A07E7B33`。
- **V240 (`3.33.240` / `33540`, 2026-12-30)**: `FIX-V240-01` 物理抽離 `SettingsDrawerViewBuilder`（1214 行）、`PlaylistDrawerViewBuilder`（424 行）、`LyricsDialogBuilder`（151 行）三大 View Builder 並以顯式 `Host` 回調通信、復用既有控制器，`MainActivity.java` 8231→7142 行（-1089 行）；`UiThemeSpec` 放寬為 `public`；修正 `LyricsParserTest` 既有斷言順序預存失敗（未改 `parseText`）；修復 `EvaThemeViews` 預存 `WrongCall` 致命 Lint 錯誤（同 main `bb0b09a`）；將 `V230` 標記為 `VERIFIED`；`CRC32=38744FF7`。
- **V230 (`3.33.230` / `33530`, 2026-12-30)**: `FIX-V230-01` 抽離 `SettingsDrawerController`、`LyricsController`、`PlaylistDrawerController` 純 Java 狀態與協調層並接入 `MainActivity`（全庫 **17 個模組、12 個測試類 / 42 條 `@Test`**）；將 `V220` 標記為 `VERIFIED`；`CRC32=7B4E2AF6`。
- **V220 (`3.33.220` / `33520`, 2026-12-30)**: `FIX-V220-01` P3 架構收口：抽離純 Java `ResumeAnimationCoordinator`（+4 `@Test`）與 `VisualPresetResolver`（+3 `@Test`）並接入 `MainActivity`（全庫 **9 個測試類 / 33 條 `@Test`**）；將 `V210` 標記為 `VERIFIED`；`CRC32=93C324A6`。
- **V210 (`3.33.210` / `33510`, 2026-12-30)**: `FIX-V210-01` P2 體驗躍遷：新增 `ui/VisualPreset.java` + `VisualPresetTest.java` 與設定頁頂部「00 // 場景預設」一鍵切換列（駕駛夜航 / 沉浸唱片 / 極簡省電）；將 `V203` 標記為 `VERIFIED`；`CRC32=39B3AEE3`。
- **V203 (`3.33.203` / `33503`, 2026-12-30)**: `FIX-V203-01` P1 瘦身收口（刪 `nerv_unit_00/01/02.webp` 與死 Pref API/`syncStripesBtn`、常數更名 `THEME_UNIT_00/01/02`、直連 `R.raw.lcl_extra_roots`、補 `onTrimMemory()` 釋放 `BakedAtFieldCache`）；將 `V202` 標記為 `VERIFIED`；`CRC32=1EE4870F`。
- **V202 (`3.33.202` / `33502`, 2026-12-30)**: `FIX-V202-01` 新增 `theme/BakedAtFieldCache.java` 車機預烘焙 AT 力場紋理加速層、AT 樣式自動聯動開啟動效、`carLite` 220ms 錯峰、補齊 `ATField` 生命週期/異常日誌並移除「長按展開 // HOLD」提示詞；將 `V201` 標記為 `VERIFIED`；`CRC32=E4BC2631`。
- **V201 (`3.33.201` / `33501`, 2026-12-30)**: `FIX-V201-01` 方案 B 開放 `carLite` 全套外圈材質與非經典互動、設定頁去括號 EVA 風格化、`verFooter` 移入 `ScrollView` 末尾、補齊 `res/raw/lcl_extra_roots.pem`（5 張公開 CA 根證書）修復車機更新憑證失敗；將 `V200` 標記為 `VERIFIED`；`CRC32=DA0CFB48`。
- **V200 (`3.33.200` / `33500`, 2026-12-30)**: `FIX-V200-01` 封版：預設值升級（流光/液態玻璃/EVA-00）、三機 ID 對齊 `0/1/2`、液態玻璃跳幀與背景/解鎖卡頓修復（`resetRotationClock()` + `64ms`）、設定頁精簡（`SECTOR 02` 10→6/7 項、`SECTOR 03` 移除獨立 LRCLIB 開關）及 GitHub 全套文檔更新；將 `V199` 標記為 `VERIFIED`；`CRC32=9150050C`。
- **V199 (`3.33.199` / `33499`, 2026-12-30)**: `FIX-V199-01` 清理重複舊邏輯並實質接線（`WakeLockController`、`UpdateFlavorGuard`、`LyricsSyncHelper ±120s`），將 `V198` 標記為 `VERIFIED`；`CRC32=50B8612C`。
- **V198 (`3.33.198` / `33498`, 2026-12-30)**: `FIX-V198-01` 執行重構 **Stage 3B** 全模組分層收口（`media/MediaTransportActions`、`ui/LyricsSyncHelper`、`update/UpdateFlavorGuard`、`data/TrackFilterHelper` + 3 套單測 + `ARCHITECTURE.md`），並將 `V197` 標記為 `VERIFIED`；`CRC32=D3203CE8`。
- **V197 (`3.33.197` / `33497`, 2026-12-30)**: `FIX-V197-01` 執行重構 **Stage 3A**（`ui/PlayerFormatters.java` + `PlayerFormattersTest.java`、`full` 專屬 `ui/DeadSeaScrollsTheme.java`），並將 `V196` 標記為 `VERIFIED`；`CRC32=4467BFA6`。
- **V196 (`3.33.196` / `33496`, 2026-12-30)**: `FIX-V196-01` 執行重構 **Stage 2**（抽離 `theme/LclPalette.java` 與 `theme/RingMaterialDrawableFactory.java`，`EvaThemeViews` 保留相容轉發）並將 `V188–V195` 死海文書狀態更新為 `VERIFIED`；`CRC32=54873516`。
- **V195 (`3.33.195` / `33495`, 2026-12-30)**: `FIX-V195-01` 基於 V194 執行重構 **Stage 0 + Stage 1**：新增 `junit:junit:4.13.2`、`PlaybackStateMachineTest`、`LyricsParserTest`、`player/PlaybackStateMachine.java`、`player/WakeLockController.java` 與 `REFACTOR_AUDIT.md`；完整保留 V193/V194、`Api26AudioFocus` 與 GPT 階段一二修復；`CRC32=3FDC11B2`。
- **V194 (`3.33.194` / `33494`, 2026-12-30)**: `FIX-V194-01` 修復非經典模式暴走狀態頂欄復現壓住唱片與中央 `btnPlay` 未聯動緊急紅（`1000212123.jpg`）；經典模式、`carLite`、V193 有機融合比例與 GPT 階段一二修復零改動；`CRC32=3BBDBD68`。
- **V193 (`3.33.193` / `33493`, 2026-12-30)**: 基於 `stage1-stage2-fixed` 合併 `FIX-V193-01` 橫屏非經典模式釋放隱形頂欄 `maxR` 鉗制、左側光學居中，並有機收緊 `ringStyle` 1/2/3 `coverR` 與外圈半徑貼合度（`0.935f`/`0.960f`/`0.930f`）；經典模式、`carLite` 與 GPT 階段一二修復零改動；`CRC32=8C840EE2`。
- **V173 (`3.33.173` / `33473`, 2026-12-28)**: 合併方向 B 階段 1＋2（`FIX-206` `UiThemeSpec` 升級為 MAGI Design System 2.0 令牌表；`FIX-207` 戰術網格降噪並綁定三機字距與脈衝差異）；保留 V172 全部修復；`CRC32=D294C586`。
- **V172 (`3.33.172` / `33472`, 2026-12-28)**: `FIX-201` 雙軌持久化徹底分離出擊序列與精選/歷史活動快照；`FIX-202` 橫屏更新框限高滾動避讓三機框；`FIX-203` 手動重定向修復點擊立即更新 404；`FIX-204` 琥珀金右上角上標 `NEW`；`FIX-205` 轉盤旋轉補 `2ms` 容差防拍頻頓挫；`CRC32=1B446334`。
- **V171 (`3.33.171` / `33471`, 2026-12-28)**: `FIX-198` 方案 A 優化模糊底淡入與切歌 AT 力場（`33ms` 限幀／`carLite` 單層直切／`postOnAnimation` `dt≤40ms`／錯峰 `160ms/80ms`／2 環精簡／`autoDeploy` 日誌）；`FIX-199` 新增 `ACTION_PLAY_LIST` 持久化精選全部出擊與歷史清單切換；`FIX-200` `AppUpdateManager` 補 API < 26 複合 `X509TrustManager` 鉤子；更新 `README.md` 摘要並修正開篇表述；`CRC32=8D43C3B9`。
- **V166 (`3.33.170` / `33470`, 2026-12-24)**: `FIX-188` 背景靜態 Shader 快取複用＋`30fps` 限幀；`FIX-189` 模糊底依 flavor 分級（`full` 升級 `64×64`、`carLite` 維持 `32×32`）；AT FIELD 與 13 篇敘事零改動。
- **V165 (`3.33.165` / `33465`, 2026-12-23)**: `FIX-187` 補齊下一首 `TrackMeta` 元數據、本地歌詞預解析（6 項 LRU 含 `lastModified` 校驗）及洗牌袋跨輪銜接（`pendingNextCycleFirst`）；AT FIELD 與 13 篇敘事零改動。
- **V164 (`3.33.164` / `33464`, 2026-12-23)**: `FIX-185` 亂序 Fisher-Yates 洗牌袋＋64 條歷史棧＋單曲循環計數／兜底＋`nextPath` 廣播；`FIX-186` 後台靜默預熱下一首 `32×32` 模糊底與雙主色（0ms 命中 LRU）；AT FIELD 與 13 篇敘事零改動。
- **V163 (`3.33.163` / `33463`, 2026-12-23)**: `FIX-184` 向 `carLite` 包同步開放三模式背景氛圍切換（默認 `0=柔光模糊`）；記錄 V156 三機經典純標與 V162 橫豎屏實拍通過；AT FIELD 與 13 篇敘事零改動。
- **V162 (`3.33.162` / `33462`, 2026-12-23)**: `FIX-183` 收口戰術網格掃描拖尾、雷達雙環對齊與頂角取景框避讓狀態欄；記錄 `EVA-01` 經典純標與流光極光實拍驗證；AT FIELD 與 13 篇敘事零改動。
- **V161 (`3.33.161` / `33461`, 2026-12-23)**: `FIX-182` 強化「流光極光」飽和度／亮度／漂移軌道，升級「戰術網格」主副雙層線、脈衝雷達雙環、頂角取景框與銳利掃描前緣；AT FIELD 與 13 篇敘事零改動。
- **V160 (`3.33.160` / `33460`, 2026-12-23)**: `FIX-181` 於全量包新增三模式背景氛圍即時切換（`柔光模糊`＋暗角／`流光極光`／`戰術網格`），`carLite` 包強制鎖死 `0=柔光模糊`；AT FIELD 與 13 篇敘事零改動。
- **V159 (`3.33.159` / `33459`, 2026-12-23)**: `FIX-180` 模糊底升級為 `32×32`（省 55.6% 計算）＋ 12 項約 48 KB LRU 快取 ＋ `200ms` 交叉淡入淡出；雙 flavor 均生效；AT FIELD 與 13 篇敘事零改動。
- **V158 (`3.33.158` / `33458`, 2026-12-23)**: `FIX-179` 新增 `BuildConfig.HAS_CAR_LITE_MODE`（`full=false`、`carLite=true`），於全量包徹底隱藏並禁用車機輕量模式與喚醒拉回子開關；V157 異步模糊底與切歌 AT 力場優化於雙包均保留；AT FIELD 與 13 篇敘事零改動。
- **V157 (`3.33.157` / `33457`, 2026-12-23)**: `FIX-177` 異步化 `setAmbientBlurSource()`（`lcl-ambient-blur`＋世代守衛）、`MainActivity` 延後 `discView.post(...)` 觸發切歌 AT 力場、首幀即繪並於輕量模式放寬至 `600ms`；`FIX-178` 將「喚醒時自動拉回主介面」解耦為不依賴車機輕量模式總開關的獨立子開關；AT FIELD 與 13 篇敘事零改動。
- **V156 (`3.33.156` / `33456`, 2026-12-23)**: `FIX-176` — 刪除舊版 `nerv_pilot_unit00/01.webp` 與 `nerv_asuka_logo.webp`，重做為官方無字 SVG「經典純標」系列（`nerv_classic_unit00/01/02.webp`）；全量 6 枚新徽標統一壓縮為 `280×262` RGBA WebP（`q=85, alpha=90`，`134.0 KB`）；按鈕文案改為 `經典純標`；轉正 V155／`FIX-175`；AT FIELD 與 13 篇敘事零改動。
- **V155 (`3.33.155` / `33455`, 2026-12-23)**: `FIX-175` — 刪除舊版三機機甲 `nerv_unit_00/01/02.webp`，替換為定稿 `v7d` 官方無字 SVG 遮罩 × 三機吉祥物徽標（鯨魚娘 `v7b`、哈基米 `0.96x`、白龍娘 `0.94x` 奶白銀髮紅橙角 `O O` 流口水）；原作三人暫定保留；AT FIELD 與 13 篇敘事零改動。
# HISTORY_AUDIT — 历史版本与修复整合审计报告

## 资料来源
1. **本地已核实归档 ZIP（97 份）**：位于工作区 `output/` 目录，元数据索引见 `archive/ARCHIVE_INDEX.md`（未将 97 份原始 ZIP 嵌套打包进本源码包；原始文件未修改、未覆盖）。
2. **ChatGPT 历史交付记录（用户已核实）**：补充了 `0.3`、`0.4 Lyrics`、`0.5 UI`、`0.6 Integrated` 四个早期源码交付节点，以及 `1.0`–`1.6` 阶段的演进脉络。
3. **当前源码内嵌履历与构建日志**：涵盖 `3.33.17`–`3.33.38` 的详细变更与编译修复记录。

## 补充前后历史完整度对比
- **补充前（V36 初版文档）**：`0.4`–`3.33.16` 几乎合并为单一「待核实」区间，未记录 `0.3`、`0.5`、`0.6` 与 ChatGPT 早期协作历史。
- **补充后（本版 V36 文档）**：
  - **资料完整（明确功能/修复记录 + 可追溯证据）**：`0.4 Lyrics`、`0.5 UI`、`0.6 Integrated`（注：0.5/0.6 为对话记录完整、原 ZIP 缺失）、`3.33.17`–`3.33.38`。
  - **部分完整（有归档 ZIP 与阶段说明，逐小版本细节待核实）**：`1.0.0`、`1.1.0`、`1.2.2`、`1.3.0`、`1.3.1`–`1.3.5`、`1.5.2`–`1.6.0`。
  - **仅交付记录可追溯（原 ZIP 与内部功能均待核实）**：`0.3`。
  - **仅归档 ZIP 元数据（细粒度变更待核实）**：`2.0.0`–`2.2.5`、`3.0.0`–`3.33_V16`。

## 证据分级说明
- **A 级（当前源码 / 实检 ZIP 内容）**：`0.4_Lyrics_github.zip` 与 `1.0`–`1.6` ZIP 文件结构、`3.33.17`–`3.33.38` 当前源码。
- **B 级（用户核实的 ChatGPT 历史交付记录）**：`0.3`（无原 ZIP）、`0.4`–`0.6`（其中 `0.5`/`0.6` 无原 ZIP）、早期 AI 协作归属。
- **C 级（待核实）**：`0.3` 具体功能、`1.0`–`1.6` 逐小版本 diff、`2.0.0`–`3.33_V16` 细粒度文字说明、`FIX-13` / `FIX-14` 具体代码改动。

## 真实性核查声明
- 未把任何源码 ZIP 交付写成 APK 构建成功。
- 未把静态代码检查写成 Gradle 编译通过。
- 未把模拟器测试写成 Android 5.1.1 实机测试。
- `archive/ARCHIVE_INDEX.md` 仅为索引，未声称 97 份原始 ZIP 已打包进本源码包。
- 本次补充**未修改**任何 Java/XML 源码、播放引擎或 UI。

## 归档与修复统计
- **已核实历史 ZIP**：97 份（索引于 `archive/ARCHIVE_INDEX.md`）。
- **已核实补充早期记录**：4 个（`0.3`、`0.4 Lyrics`、`0.5 UI`、`0.6 Integrated`）。
- **已整理修复台账**：15 项（`FIX-01`–`FIX-15`，其中 `FIX-01`–`FIX-12` 及 `FIX-15` 已确认在当前 `3.33.38` 源码中，`FIX-13`–`FIX-14` 标注待核实/已被后续实现替代）。
- **已整理功能演进**：22 项核心模块（含首次引入版本待核实标注）。


## V42 / V43 补充审计（2026-12-18）
- 收到并检查 `DriveMusic_3.33_MAGI_V42_white_dragon_fix.zip`：ZIP 完整性通过；源码版本为 3.33.42 / 33342。
- 确认 V42 已修改 `EvaThemeViews.MagiHudBackgroundView`，新增独立 `bottomScrimPaint`，避免复用 Alpha=56 的 `washPaint`。
- 发现 V42 的 `app/src/main/assets/magi_archive.json` 仍停留在 3.33.41 / 33341，版本数、FIX 台账与 CRC32 均未包含 V42；这是 V42 归档遗漏，本次 V43 已补录。
- V43 针对用户四张实机截图呈现的手势导航栏透底现象，将 API 29+ `setNavigationBarContrastEnforced(false)` 改为 `true`。这是基于截图与 V42 源码的高概率修复假设，仍待 Android 10+ 目标设备验证。
- 同步将死海文书 Gradle / 模拟器 / Android 5.1.1 实机状态修正为「未执行」，避免把「已实现」误作「已测试通过」。
- V43 未执行 Gradle 构建、模拟器或实机测试；不得视为已构建或已验收。

## V61–V69 阶段审计（2026-12-19）
- **品牌更名边界审计**：活跃源码与清单已全面迁移至 `com.lclsound.player` / `LCL Sound`；仅凍結故事正文（`LOG-02`、`LOG-03`、`LOG-04`）与 `V61` 更名横幅、既有历史归档保留原名 `DriveMusic`。
- **源码与资源清点**：`17` 个 Java 文件、`2` 个核心 XML（`AndroidManifest.xml` 与 `notification_player_car.xml`）及 `15` 个 `res/` 资源均处于在用引用状态，旧版 `logo_drivemusic_unit01.png` 已于 `V62` 移除。
- **文件同步修复（`V69`）**：修正 `README.md` 版本号与源码文件清点描述、同步 `.github/workflows/build-apk.yml` 产物名称、更新 `docs/VERSION_HISTORY.md` 标题、补齐 `docs/FEATURE_HISTORY.md` 第 5/6 篇故事及视觉台账，并保留原有 `V36/V42/V43` 审计记录不覆盖。
- **验证边界声明**：本沙盒无 Android SDK / Gradle / `javac`，源码审查以文件清点、词法括号配对、JSON/CRC32 校验与 ZIP 解压校验为准；实际编译与真机验收需在本地 SDK 环境确认。

## V70 独立审查修正审计（2026-12-19）
- **审查来源**：ChatGPT・白龍娘对 `LCL Sound V70`（`3.33.70` / `33370`）完成独立静态源码审查，结论为核心代码与资源静态检查通过，无需回滚当前功能。
- **文档与归档一致性修正**：
  - 修正 `README.md` 中的错误 `applicationId`（`com.drivemusic.player` → `com.lclsound.player`）。
  - 同步 `magi_archive.json` 的 `systemStatus.currentVersion` / `versionCode` 由 `3.33.46` / `33346` 至 `3.33.70` / `33370`。
  - 依据训练员实机反馈将 `3.33.70` 状态更新为 `已通過`，同步 `docs/VERSION_HISTORY.md` 與 `docs/FEATURE_HISTORY.md`。
  - 追加 `V69–V70` 开发时间线节点（`T=14 → 15`），记录视觉精修、暴走模式三机审议、双枪图标、`KEY VISUAL` 壓縮（`720×720` → `560×560` q76）、`ic_launcher`/`logo` 由 PNG 轉 WebP 及 `release` R8 配置。
  - 重新按 `MAGI_ARCHIVE_V3` 完整规范化内容算法计算 `CRC32`：`7BCA0578` → `98336282`。
- **兼容与验证边界声明**：继续保留 `Android 5.1.1 (API 22) / Intel x86 / 768 MiB RAM / 1024×600` 兼容约束；不修改 `applicationId` 与包结构；不删除任何历史故事与历史版本记录；本沙盒无 Android SDK / Gradle / `javac`，不将静态审查或 Debug 测试误写成 Release R8 已验证。

## V70 GitHub 发布前准备（2026-12-19）
- **本地构建环境补齐**：加入可运行的 Gradle Wrapper 8.9（`gradlew` / `gradlew.bat` / `gradle-wrapper.jar` / `gradle-wrapper.properties`）；新增 `.gitignore` 忽略构建目录、`local.properties`、IDE 文件与 `*.jks` / `*.keystore` 等签名材料，未忽略源码、资源、死海文书与项目历史。
- **开源与发布文档**：加入官方 GPL-3.0 `LICENSE`，README 修正为 `applicationId com.lclsound.player`、当前仓库地址 `NakiamiX/LCLSound` 与 GPL-3.0 声明；移除“非商用”限制；新增第三方依赖/素材/商标说明、本地 keystore 与 GitHub Actions Secrets 配置说明。
- **Release 工作流**：新增 Tag `v*` 触发的 `.github/workflows/release.yml`，原 `.github/workflows/build-apk.yml` 保留；workflow 使用 JDK 17 与 Gradle Wrapper 8.9，签名材料仅从 Repository Secrets 读取，构建后校验签名/非 debuggable/包名/版本号，生成 SHA256、源码 ZIP 与构建脚本并创建 GitHub Release。
- **本地实际验证**：`./gradlew assembleDebug` 与带本地既有 release 密钥的 `./gradlew assembleRelease` 均实际构建成功，Release 的 `minifyReleaseWithR8` 与 `shrinkReleaseRes` 实际执行；完成 APK 签名、包名/版本、ZIP 对齐、JSON/CRC32 独立复算、XML 与项目文件检查。详细记录见 `docs/release/` 报告。
- **边界**：未向 GitHub 上传、未创建 Tag 或 Release，未在本阶段重新执行模拟器/Android 5.1.1 实机运行验收；GitHub Actions 的远端实际运行仍需训练员配置 Secrets 并批准触发。

## V71 基线接管与叙事档案扩充审计（2026-12-20）
- **开发基线**：以 GitHub `main` 最新源码包（`https://github.com/NakiamiX/LCLSound/archive/refs/heads/main.zip`，SHA-256 `67b2fc07f9b477e922701ec87a5d72f340ac327a1f7d2831e6be4e2b6e470572`）为唯一开发起点；未回滚 `.github/workflows/release.yml` 中的 `workflow_dispatch` 与 `gh release upload --clobber` 修复逻辑。
- **叙事档案新增**：经训练员提供完整定稿原文并确认，按原顺序追加 `LOG-05`（`未註冊記錄 05 // 發布之後的世界`）、`LOG-06`（`未註冊記錄 06 // 當警報再次響起`）及 `EXTRA-01`（`特別番外 // 關於雞腿預算膨脹與一場無法散會的會議`），`STORY RECORDS` 收录数 `6 → 9`。
- **档案校验**：`versions=50`、`fixes=30`、`timeline=16`、`narrative_works=9`、`MAGI_ARCHIVE_V3` `CRC32=3F0A6C9F`（已通过 `scripts/verify-archive.py` 源码模式校验）。
- **验证与安全边界**：未改动 `applicationId`、签名配置、Keystore、`release.yml`、R8 配置或历史故事正文；V70 云端 Release R8（Run `50501165978`）已如实区分记录；本轮 V71 未在沙盒内执行 Gradle 编译或实机回归。

## V72 体验精修与锁屏五键对齐（2026-12-20）
- **改动范围**：基于 `V71` 树完成 5 项体验修复/优化（扫描进度实时显示、转盘外环增量相位与 `cos/sin` 预计算、移除准星轨底刻度、零权限 56 柱高密度仿真声纹、Android 6.0+ 锁屏 `MediaStyle` 5 槽居中排列）。
- **档案校验**：`versions=51`、`fixes=30`、`timeline=17`、`narrative_works=9`、`MAGI_ARCHIVE_V3` `CRC32=4981F2F6`。
- **边界声明**：零新增权限（无 `RECORD_AUDIO`），未改动 Android 5.1.1 车机端 `RemoteViews`、`release.yml`、签名身份及全部 9 篇故事正文；本沙盒无 Android SDK，编译与真机回归待本地/CI 验证。

## V73 保活架构加固、Launcher 清理与三人封面徽章（2026-12-20）
- **核心架构守则**：严格保留 `PlayerService` 的 `android:process=":playback"`（768 MiB RAM 老车机后台保活硬约束），以单进程拥有写入解决跨进程收藏 `SharedPreferences` 冲突（`H2`）。
- **改动范围**：移除未启用的 `LauncherControlReceiver` 与联动广播；新增 `default_cover_07.webp`（`400×400` q80）用于默认封面轮换、通知栏无封面兜底与设置页 `MAGI AUDIO SYSTEM` 下方居中 `60dp` 圆角 `ICON ARCHIVE` 徽章；补齐 `FIX-31`～`FIX-35`；`build-apk.yml` 改为动态读取 `versionName`。
- **档案校验**：`versions=52`、`fixes=35`、`timeline=18`、`narrative_works=9`、`MAGI_ARCHIVE_V3` `CRC32=51E7192D`。
- **验证边界**：V72 已完成 `assembleDebug` + API 22/33 冒烟测试；本沙盒无 Android SDK，V73 待本地/CI 编译与实机回归确认。

### V74 增量变更记录（2026-12-20）
- **改动范围**：`LibraryScanner` 升级为 `120ms` 节流逐曲真实计数、强制终值回调与取消检查；`MainActivity` 升级繁中 EVA/MAGI 实时扫描面板、`ValueAnimator` 固定宽度数字滚动、扫描代次锁与生命周期防护；整合竖屏矢量爱心垂直居中与 `nerv_asuka_logo.webp`（`420×393` q94）高清重抠。
- **档案同步**：`3.33.73 → 已通過`，追加 `3.33.74`（含 `contributor`）与 `FIX-36`～`FIX-38`。
- **边界**：当前环境无 Android SDK / `javac`，已完成 Java 词法平衡、ZIP 完整性与 `verify-archive.py` 校验；`assembleDebug` 编译与 Android 5.1.1 / Android 15 真机回归待确认。

#### V74 独立审查修订（2026-12-20）
- **P0 修订**：`MainActivity` 扫描改用单一 `scanExecutor` 串行化工作线程（杜绝多 `MediaMetadataRetriever` 并发）并保留 `scanGeneration` 防过期 UI 回调；`onDestroy()` 非阻塞取消并 `shutdownNow()`；`PlayerService` 新增 `ACTION_QUEUE_RESULT`（`reqId`、`ok`、`addedCount`、`queueSize`），区分扫描完成、指令送出与实际队列确认。
- **P1 修订**：修正 `README.md` 过时 V70 提示、Launcher 版本号（`3.33.73`）与 V73/V74 标题；同步 `magi_archive.json` `systemStatus.buildChecks`、`FIX-36` 描述与 `MAGI_ARCHIVE_V3` CRC32。

### V75 增量变更记录（2026-12-20）
- **改动范围**：新增 `ScanCacheStore.java`（SQLite 持久化曲目索引）；`LibraryScanner.java` 接入缓存与真实 `ScanStats` 命中率统计；`MainActivity.java` 升级现有出击序列多栏搜索（曲名/歌手/专辑/文件名）、结果计数、一键清除及隐藏时自动清筛选定位。
- **档案同步**：`3.33.74 → 已通過`、`FIX-36 → 已修復`；追加 `3.33.75`（含 `contributor`）与 `FIX-39`。
- **边界**：沙盒无 Android SDK / `javac`，已完成 Java 词法平衡、XML 解析、ZIP 完整性与 `verify-archive.py` 校验；`assembleDebug` 编译与冷/暖缓存实机测速待验证。

### V76 增量变更记录（2026-12-20）
- **改动范围**：`PlayerService.java` 新增独立睡眠定时（`ACTION_SET_SLEEP_TIMER`、`15/30/60` 分钟 + 播完此曲 + 5 秒淡出）与有效聆听追踪（≥30s 或 ≥50%）；新增 `PlaybackHistoryStore.java`（SQLite）；`MainActivity.java` 设置页加入睡眠定时控制、精選檔案顶栏加入「最近 / 常聽」快捷入口。
- **档案同步**：`3.33.75 → 已通過`、`FIX-39 → 已修復`；追加 `3.33.76`（含 `contributor`）。
- **边界**：沙盒无 Android SDK / `javac`，已完成 Java 词法平衡、XML 解析、ZIP 完整性与 `verify-archive.py` 校验；`assembleDebug` 编译与熄屏定时淡出/最近常听实机验证待确认。

### V77–V80 阶段汇总与发布前全量审查（2026-12-20）
- **改动范围**：
  - `V77`：睡眠定时上移为默认折叠 `SECTOR 04 // 活動限界協議`，死海文書顺延 `SECTOR 05`，新增主界面迷你倒数角标，统一 `notification_player_car.xml` 默认封面与终段 5s 淡出每秒刷新。
  - `V78`：拆分轻量广播 `ACTION_SLEEP_STATE` 解耦专辑页动效（`FIX-40`），`SECTOR 04` 三态动态色（待机暗紫灰／倒数琥珀／终段警红），修复非常事态提示框整框变紫（`FIX-41`）。
  - `V79`：统一 9 篇故事卡片间距（消除 `#4`/`#5` 之间 `16dp` 叠加缝隙）与行距，放大正文字号（竖屏 `12.0f` / 横屏 `11.2f`，`FIX-42`），`SECTOR 05` 恢复原配色。
  - `V80`：死海文書版本卡片重构为左对齐紧凑三行表头，确立 `versions[].status` 短枚举规则（清理历史括号长说明）。
- **验证与状态**：训练员已确认 `V74`–`V80` 全部通过测试；`magi_archive.json` 已同步更新 `timeline` 节点（`18 → 21`），`V=59 / F=42 / T=21 / WORKS=9`。
- **发布边界**：当前沙盒无 Android SDK / Gradle / 签名证书，本地正式 `Release R8` 构建将在推送 GitHub 后由 GitHub Actions 使用既有 V70 证书签名完成。

### V81 API 22 车机启动闪退热修（2026-12-20）
- **根因定位（`FIX-43`）**：通过测试用诊断包在实车（`Rockchip Full AOSP on Sofia` / `Android 5.1.1 (API 22)` / `x86`）抓取到 `LCLSound_crash.log`，明确异常为 `java.lang.NoSuchMethodError: No virtual method getGravity()I in class Landroid/widget/LinearLayout;`，调用栈位于 `MainActivity.updateLyricScrollSpacers()`（`LinearLayout.getGravity()` 为 API 24 新增方法）。
- **修复与排除项**：以 `lyricRowsGravity` 缓存字段替换 `getGravity()` 调用；静态扫描确认全仓 18 个 Java 文件无其余 `getGravity()` 调用。已实测排除 `.webp` 为闪退原因，故 `V81` 保留原始 `.webp` 资源，且**不包含**测试专用的 `CarCrashDumper.java`。
- **验证边界**：沙盒无 Android SDK / Gradle / 车机硬件；已完成静态检查与档案一致性校验，待训练员在 Android 5.1.1 实车复测通过后推送 GitHub 触发 Release R8 构建。

### V82 实车细节修复与车机横屏可读性优化（2026-12-20）
- **`FIX-43` 正式关闭**：训练员已于 Android 5.1.1 (API 22) x86 实车复测确认不再启动闪退；按独立审查建议，`3.33.81` 整体验收记为 `部分通過`。
- **本次 4 项修复**：`FIX-44`（横屏非常事态警告窗开启状态栏时背景层接入 safe insets）、`FIX-45`（`SECTOR 05` 展开按钮框体与文字异常修复）、`FIX-46`（后台实体上一首/下一首物理按键三层注册补齐）、`FIX-47`（仅车机横屏低密度生效的设置页/死海文書/主界面小字清晰化，Android 15 手机零改动）。
- **验证边界**：沙盒无 Android SDK / 车机硬件；已完成静态检查与档案一致性校验，待实车与手机回归。

### V83 设定排版统一、暴走视觉精修与播放体验修复（2026-12-20）
- **V82 复测结果**：`FIX-44`（状态栏避让）、`FIX-45`（死海文書按钮）、`FIX-47`（车机字体与抽屉布局）实测通过；`FIX-46` 后台物理媒体键仍无反应，故 `3.33.82` 收口为 `部分通過`。
- **本次 4 项改动**：`FIX-48`（统一 `SECTOR 01–05` 展开样式）、`FIX-49`（横屏暴走模式隐藏歌词左侧红条）、`FIX-50`（获焦点时重申媒体键所有权并复用既有生命周期日志追踪按键来源）、`FIX-51`（切歌准备期间播放按钮防闪烁）。
- **验证边界**：沙盒无 Android SDK / 车机硬件；已完成静态检查与档案一致性校验。


## V120 獨立源碼修復審計（2026-12-22）
- **基線與版本**：以使用者提供的 `LCLSound_3.33.119_MAGI_V119.zip` 為唯一輸入，升版為 `3.33.120` / `33420`；未修改 `applicationId`、minSdk／targetSdk／compileSdk、AGP／Gradle／Java 配置及簽名身份。
- **播放與 UI**：統一 `PlayerService` 兩類播放期計時任務啟停；補齊自動播放、手動／焦點恢復與單曲循環啟動；為曲目／封面異步結果增加 path/generation 防護；封面解析與 Service override 寫入分別移至現有 `ioExecutor`／`metaExecutor`；`onResume()` 與一般播放更新共用頻譜可見性保護。
- **資料與掃描**：不完整掃描不執行 stale-cache prune；批量歌詞檢索只讀 title／artist／duration；播放歷史查詢與 upsert 收入 SQLite 事務；`PlaybackHistoryStore`、`ScanCacheStore` 不再以 DROP TABLE 方式升級；既有 `manual_locked` 記錄在自動失效判斷中優先保護。
- **CI／腳本**：Debug CI 改為分別構建及上傳 FULL／CARLITE；Release 校驗腳本預設檢查兩個 flavor，保留 workflow 顯式傳入 APK 路徑，並強制比對既有正式證書 SHA-256 指紋（未接觸 keystore）。
- **保留與延期**：未遷移跨進程 `PlaybackPrefs`（需雙進程運行證據與狀態權威方案）；未新增手動封面選取 UI（現有僅有保留欄位，缺少產品交互規格）；長歌詞虛擬化、死海文書異步首次載入延期，避免無測試的高風險 UI 行為變更。
- **死海文書**：追加 V120 版本、FIX 與時間線資料，修正 V119 `stage` 錯標；12 篇故事正文逐字保留。最終版本數、FIX 數、timeline 數與 CRC32 以獨立校驗器實跑結果為準。
- **驗證邊界**：本工作環境未安裝可用 Android SDK／Gradle 發行包且無既有 keystore；因此不宣稱 Gradle Debug／Release、R8、簽名、Actions、模擬器或實機通過。這些項目均保持 `NOT TESTED` / `NEED DEVICE`。

## V121（3.33.121 / 33421）增量审计（2026-12-22）
- **范围**：承接 V120 独立工程复核，彻底删除 `EvaThemeViews.SpectrumVisualizerView`（171 行）与 `MainActivity` 全部 9 处死引用（`FIX-108`），并将 `.github/workflows/build-apk.yml:36` 统一为 `./gradlew`（`FIX-109`）。
- **状态**：源码与死海文书已完成静态校验（`versions=100` / `fixes=109` / `timeline=40` / `12` 篇冻结故事零修改）；Android Gradle 双包编译、R8、正式签名与实车验收仍待执行。

## V122（3.33.122 / 33422）增量审计（2026-12-22）
- **范围**：进度轨重构为「同步格」（`SEEK_SYNC_CELL_GRID`）与「雙軌」（`SEEK_DUAL_FIBER`）（`FIX-110`）；死海文书逐字新增第 13 篇《雾散以后，赶上末班船》（`SPECIAL-120`）；Debug CI 统一 Gradle Wrapper 8.9 并补齐双包实质校验（`FIX-111`）。
- **状态**：源码与死海文书已完成静态校验（`versions=101` / `fixes=111` / `timeline=41` / `narrative_works=13`，原有 12 篇冻结故事零修改）；Android 双包编译、R8、正式签名与实车验收仍待执行。

## V123（3.33.123 / 33423）增量审计（2026-12-22）
- **范围**：专辑转盘与歌词扫光消除 `33ms` 拍频抖动，车机轻量模式锁 `30 FPS`（`30ms`）、一般模式锁 `60 FPS`（`15ms`）（`FIX-112`）；歌词切行改为轻量级增量刷新，仅更新前后 2 行 View（`FIX-113`）。
- **状态**：源码与死海文书已完成静态校验（`versions=102` / `fixes=113` / `timeline=42` / `narrative_works=13` / `CRC32=DABCAA7A`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与实机验收仍待执行。

## V124（3.33.124 / 33424）增量审计（2026-12-23）
- **范围**：新增不动原档的本地 SQLite 曲目覆写表 `TrackMetaOverrideStore` 并支持影片杂词清洗、互换歌名/歌手与联动重搜歌词（`FIX-114`）；正式接通 `CoverRollStore` 既有的 `manual_locked` / `manual_cover_uri` 手动封面选取与 `RGB_565` 降采样显示闭环（`FIX-115`）。
- **状态**：源码与死海文书已完成静态校验（`versions=103` / `fixes=115` / `timeline=43` / `narrative_works=13` / `CRC32=48397676`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与实机验收仍待执行。

## V125（3.33.125 / 33425）增量审计（2026-12-23）
- **范围**：修复在线歌词自动搜索与预填搜索框丢弃歌手名问题、引入强制歌名+歌手双匹配的 `±45s` 两段式宽时长复检（`FIX-116`），并将 NetEase/Kugou/QQ 音乐改为按分数降序顺延尝试前 3 个候选拉词（`FIX-117`）。
- **状态**：源码与死海文书已完成静态校验（`versions=104` / `fixes=117` / `timeline=44` / `narrative_works=13` / `CRC32=B890061E`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与陶喆《暗恋》实机搜词验收仍待执行。

## V126（3.33.126 / 33426）增量审计（2026-12-23）
- **范围**：歌词偏移上限由 `±15s` 提升至 `±120s`（抽离 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS`），并在设置抽屉新增 `-15s/-5s/+5s/+15s` 粗调快捷按钮行（`FIX-118`）。
- **状态**：源码与死海文书已完成静态校验（`versions=105` / `fixes=118` / `timeline=45` / `narrative_works=13` / `CRC32=5CD3BD8C`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与实机验收仍待执行。

## V127（3.33.127 / 33427）增量审计（2026-12-23）
- **范围**：于「`05 // 車機輕量模式`」下新增无独立编号的缩排子开关「`↳ 喚醒時自動拉回主介面（熄火重啟）`」（默认随轻量模式开启并允许单独关闭），并在 `PlayerService` 中于 `boot_completed`/`screen_on_car_lite` 自动续播成功后延迟 `1.5s` 拉回 `MainActivity`（`FIX-119`）。
- **状态**：源码与死海文书已完成静态校验（`versions=106` / `fixes=119` / `timeline=46` / `narrative_works=13` / `CRC32=3924DFB5`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与实车熄火重启验收仍待执行。

## V128（3.33.128 / 33428）增量审计（2026-12-23）
- **范围**：新增 `PlayerService.dispatchAutoResume()` 统一收口四条服务内续播入口（保留接收器端轻量预检）、全面改用 `SystemClock.elapsedRealtime()` 单调时钟防抖（`FIX-120`）、U 盘挂载重试改为 `{1.5s, 2s, 3s, 4s, 5s}` 共 `15.5s` 递增退避（`FIX-121`），以及拉回前台单一 `bringFrontRunnable` 去重与到期二次守卫（`FIX-122`）。
- **状态**：源码与死海文书已完成静态校验（`versions=107` / `fixes=122` / `timeline=47` / `narrative_works=13` / `CRC32=E4018238`，13 篇叙事作品零修改）；Android 双包编译、R8、正式签名与实车验收仍待执行。

### V129 (`3.33.129` / `33429`) · 2026-12-23
- 歸檔統計：`versions=108`、`fixes=124`、`timeline=48`、`narrative_works=13`、`canonicalBytes=159259`、`CRC32=CBCF0AD9`。
- 變更摘要：修正 `07` 過時「諧波渲染」與 `11` 手動封面優先說明、`BATCH_LRC` 按鈕改繁中「立即執行」、清理過時註釋，並優化多處設定標籤易讀性（純文案更新）。

### V130 (`3.33.130` / `33430`) · 2026-12-23
- 歸檔統計：`versions=109`、`fixes=126`、`timeline=49`、`narrative_works=13`、`canonicalBytes=161606`、`CRC32=FE929BF7`。
- 變更摘要：統一 4 處「強制実行」為「立即執行」、歌曲「恢復預設」接入 `RESET_TRACK_META` 警告、重排 `SECTOR 01`（4 項）與 `SECTOR 02`（7 項）；不新增全域重置按鈕。

### V131 (`3.33.131` / `33431`) · 2026-12-23
- 歸檔統計：`versions=110`、`fixes=130`、`timeline=50`、`narrative_works=13`、`canonicalBytes=164646`、`CRC32=3D026F9F`。
- 變更摘要：依白龍娘審查報告完成 3 項 P1 修復、簽名與構建文檔對齊及第 13 篇故事 6 處簡繁字形規範。

### V132 (`3.33.132` / `33432`) · 2026-12-23
- 歸檔統計：`versions=111`、`fixes=132`、`timeline=51`、`narrative_works=13`、`canonicalBytes=167982`、`CRC32=05C1F309`。
- 變更摘要：死海文書非同步載入／完整 CRC32 背景校驗／進程級已驗證快取（`FIX-131`），欄位懶渲染與滾動狀態保留（`FIX-132`）；13 篇敘事作品零修改。

### V133 (`3.33.133` / `33433`) · 2026-12-23
- 歸檔統計：`versions=112`、`fixes=134`、`timeline=52`、`narrative_works=13`、`canonicalBytes=170427`、`CRC32=CA58FDFA`。
- 變更摘要：AT 力場雙線內芯、稜角亮芒與高光點、爆發閃光、零 GC、預建 Path、30ms 節流與不可見／220ms 防抖。

## V134（3.33.134 / 33434）階段審計（2026-12-23）
- 歸檔統計：`versions=113`、`fixes=136`、`timeline=53`、`narrative_works=13`、`CRC32=88CFFEB7`、`canonicalBytes=173816`。
- 變更範圍：在唯一 `MATCH_PARENT × MATCH_PARENT` 的 `LclSyncTurntableView` 上實現從唱片到絕對領域的七態互動、單調時鐘 `550ms` 蓄力、精簡兩層全螢幕展開與 `atGeneration` 防護，移除切歌自動完整展開，於 `onPause()` 與 `onConfigurationChanged()` 清理狀態。
- 驗證口徑：靜態源碼、括號平衡、`verify-archive.py` 通過；API 22 老車機、CarLite 實測幀間隔／平均 FPS 與無障礙操作待實機驗收。

## V135（3.33.135 / 33435）階段審計（2026-12-23）
- 歸檔統計：`versions=114`、`fixes=138`、`timeline=54`、`narrative_works=13`、`CRC32=84B90B71`、`canonicalBytes=176842`。
- 變更範圍：優化 AT 力場一按到底蓄力、提示文案外置居中、橫豎屏動態無障礙與 TalkBack 展開，並新增「12 // 切歌自動展開 AT 力場」開關（預設關閉）。
- 打包修復：統一使用 `relative_to()` 保留 `.github`／`.gitignore`／`.gitattributes` 前導點。

## V139（3.33.139 / 33439）階段審計（2026-12-23）
- 歸檔統計：`versions=118`、`fixes=151`、`timeline=59`、`narrative_works=13`、`CRC32=C7C3C155`、`canonicalBytes=186859`。
- 變更範圍：新增 `at_field_style` 切換器（默認 `ABSOLUTE BARRIER`、第二項 `CLASSIC`）及獨立 `ClassicAtFieldRenderer.java`（含異常安全回退）；V138 `ABSOLUTE BARRIER` 原始實現零改動。
- 歸檔衛生：收斂 V135–V138 `versions[].status` 為短枚舉、補齊 `V137`/`V138` `timeline` 節點、打包排除 `scripts/__pycache__/`。

## V140（3.33.140 / 33440）階段審計（2026-12-23）
- 歸檔統計：`versions=119`、`fixes=153`、`timeline=60`、`narrative_works=13`、`CRC32=37FABA39`、`canonicalBytes=189789`。
- 保護驗證：`EvaThemeViews.java`、`MainActivity.java`、`PlaybackPrefs.java` 與 V139 位元組完全一致；V138 `ABSOLUTE BARRIER` 零改動。
- 變更範圍：僅重構 `ClassicAtFieldRenderer.java`，未實現特殊機制（侵蝕、反轉、異常空間、Anti-AT FIELD、精神攻擊）。

## V141（3.33.141 / 33441）階段審計（2026-12-23）
- 歸檔統計：`versions=120`、`fixes=154`、`timeline=61`、`narrative_works=13`、`CRC32=2DF5FD27`、`canonicalBytes=191767`。
- 保護驗證：`EvaThemeViews.java`、`MainActivity.java`、`PlaybackPrefs.java` 與 V140／V139 位元組完全一致。

## V142（3.33.142 / 33442）階段審計（2026-12-23）
- 歸檔統計：`versions=121`、`fixes=155`、`timeline=62`、`narrative_works=13`、`CRC32=2EEE5ED7`、`canonicalBytes=193746`。
- 保護驗證：`EvaThemeViews.java`、`MainActivity.java`、`PlaybackPrefs.java` 與 V141 位元組完全一致。


## V143（3.33.143 / 33443）階段審計（2026-12-23）
- 新增第三槽位 `AT_FIELD_STYLE_BREACH = 2`（`撕裂突破`）：`PlaybackPrefs` 範圍擴至 `0..2`，`EvaThemeViews` 增加獨立 `BreachAtFieldRenderer` 分發與 `try/catch` 回退至 V138，`MainActivity` 第 13 項改為三顆緊湊中文短名按鈕（`絕對屏障` / `經典力場` / `撕裂突破`）。
- 新增獨立 `BreachAtFieldRenderer.java`：約 `-15°` 輕微斜向雙瓣錯位剪切撕裂、5 層指數透視八邊形、琥珀紅受壓裂緣與峰值瞬時微色散；零粒子、零模糊、零每幀分配，API 22 安全。
- 保護核對：`ClassicAtFieldRenderer.java` 與 V142 位元組完全一致；V138 `drawAtAbsoluteBarrier` 繪製邏輯零改動；13 篇敘事作品零修改。
- 文檔同步：`CHANGELOG.md`、`docs/VERSION_HISTORY.md`、`docs/FIX_HISTORY.md`、`docs/FEATURE_HISTORY.md`、`README.md`、`HISTORY_AUDIT.md` 與 `app/src/full/assets/magi_archive.json` 同步完成；`docs/BUILD_AND_RELEASE.md` 構建命令與 APK 命名規則無變更，未做無意義修改。


## V144（3.33.144 / 33444）階段審計（2026-12-23）
- 架構收口（Phase A）：新增 `AtFieldRenderer.java` 統一介面與 `AT_*` 單一來源常數，`ClassicAtFieldRenderer`（零數學改動）與 `BreachAtFieldRenderer` 共同實現；`EvaThemeViews` 保持 V138 `drawAtAbsoluteBarrier` 零改動與異常回退。
- 撕裂突破四項精修：`BreachAtFieldRenderer.java` 補齊跨縫張力細絲（`0.18–0.46` 逐條崩斷）、`easeBreachOpen`（`4.2%` 過沖回彈）、五層剪切微滯後（最高 `14%`）、裂尖細針高光；維持單 Canvas、API 22 安全與零每幀分配。
- 文檔同步：`CHANGELOG.md`、`docs/VERSION_HISTORY.md`、`docs/FIX_HISTORY.md`、`docs/FEATURE_HISTORY.md`、`README.md`、`HISTORY_AUDIT.md` 與 `magi_archive.json` 同步完成；`docs/BUILD_AND_RELEASE.md` 無構建流程變更，未做修改。


## V145（3.33.145 / 33445）階段審計（2026-12-23）
- 修復設置頁子選項編號碰撞：改為各折疊區塊內部獨立從 `01` 起編（`SECTOR 01`: `01`–`04`；`SECTOR 02`: `01`–`09`；`SECTOR 03`: `01`–`06`；`SECTOR 05`: `01`），僅改動 `MainActivity.java` 16 處標籤字串與 `app/build.gradle`。
- 所有 AT 力場渲染器、`PlaybackPrefs`、`docs/BUILD_AND_RELEASE.md` 與 13 篇敘事作品均無改動。


## V146（3.33.146 / 33446）階段審計（2026-12-23）
- 修復實機截圖發現的 CarLite 聯動遺漏：`08 // 切歌自動展開 AT 力場` 納入快照保存／恢復與 `syncAtAutoBtn` 同步；開啟／關閉 CarLite 時即時更新 `uiAnimationsEnabledCached` 與 `discView.resetAtField()`。
- `PlaybackPrefs` 兼容舊快照（缺省 `false`），僅改動 `PlaybackPrefs.java`、`MainActivity.java` 與 `app/build.gradle`。


## V147（純只讀審查）→ V148（3.33.148 / 33448）階段審計（2026-12-23）
- `V147` 完成全量只讀源碼審查與視覺資產盤點，無代碼修改、無 ZIP 打包。
- `V148` 落地三主題 2.0 基礎階段：新增 `UiThemeSpec.java`、通過 `DISPLAY_ORDER = {1, 2, 0}` 修復設置頁主題按鈕順序（保留存儲 ID `0/1/2` 零遷移風險），並緩存 `EvaThemeViews.java` 三處繪製熱路徑漸變 Shader。
- 保護核對：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146 位元組完全一致；V138 `drawAtAbsoluteBarrier` 與 13 篇敘事作品零改動。

## V149 追加審計（2026-12-23）
- **版本**：`3.33.149` / `33449`（`versions = 127`、`fixes = 166`、`timeline = 68`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 207674`、`CRC32 = AD08E29F`。
- **變更核對**：清理 `MainActivity.java` 恆為 `true` 的 `isFloat` / `magi3` 死分支並接入 `UiThemeSpec` 令牌；精修 `UNIT_01` 面板色彩並在 `SlantedLyricBarDrawable` 新增零每幀分配可選頂邊髮絲線。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146/V148 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

## V150 追加審計（2026-12-23）
- **版本**：`3.33.150` / `33450`（`versions = 128`、`fixes = 168`、`timeline = 69`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 210085`、`CRC32 = 43557704`。
- **變更核對**：`LclSyncTurntableView` 新增三機差異化緩存光暈 2.0 與外沿鏡面反光弧；精修 `UiThemeSpec.UNIT_02` 炭紅底色與 `EVA-02` 歌詞高亮條琥珀橙速度線。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146/V148/V149 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

## V151 追加審計（2026-12-23）
- **版本**：`3.33.151` / `33451`（`versions = 129`、`fixes = 170`、`timeline = 70`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 212194`、`CRC32 = 6653500E`。
- **變更核對**：依 V150 實機截圖移除歌詞條突兀頂邊橫線並改用緩存式雙色豎向漸變斜切主條；精修 `UiThemeSpec.UNIT_00` 深藍冷白秩序感。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146–V150 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

## V152 追加審計（2026-12-23）
- **版本**：`3.33.152` / `33452`（`versions = 130`、`fixes = 172`、`timeline = 71`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 214697`、`CRC32 = 6CAC587D`。
- **變更核對**：死海文書外殼接入 `UiThemeSpec`，通知欄背景調整為 `#0B0D12`；完成 V151 截圖識別之 3 處微精修（`EVA-01` 底欄描邊與紫→綠進度條、`01/02` 唱片暗邊分隔與反光弧、豎屏選中歌詞對稱 padding）。右上角 NERV 徽標暫緩。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146–V151 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

## V153 追加審計（2026-12-23）
- **版本**：`3.33.153` / `33453`（`versions = 131`、`fixes = 173`、`timeline = 72`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 216320`、`CRC32 = C42ADF96`。
- **清帳結論**：V148–V152（`FIX-162`–`FIX-172`）經訓練員實機截圖驗收「整體滿意」正式轉正；`FIX-173` 統一修復日誌卡片排版對齊版本迭代；V146 CarLite 5 項聯動未單獨回報，維持待驗誠實標註；右上角 NERV 徽標留待下次討論。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146–V152 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

## V154 追加審計（2026-12-23）
- **版本**：`3.33.154` / `33454`（`versions = 132`、`fixes = 174`、`timeline = 73`、`narrative_works = 13`）。
- **死海文書規範 JSON**：`canonicalBytes = 218165`、`CRC32 = 734CC50F`。
- **變更核對**：新增 5 枚套用原遮罩的透明 WebP 徽標（保留原 `nerv_asuka_logo.webp`），設置頁 `SECTOR 02` 新增第 10 項「原作三人／三機專屬」即時切換；`V153`/`FIX-173` 驗收轉正。
- **保護邊界確認**：`AtFieldRenderer.java`、`ClassicAtFieldRenderer.java`、`BreachAtFieldRenderer.java` 與 V146–V153 位元組完全一致；V138 `drawAtAbsoluteBarrier` 未觸碰。

- **V167 (`3.33.170` / `33470`, `CRC32=3039F06D`)**: `FIX-190`（AT 力場進出全屏歌詞雙高亮殘影修復）、`FIX-191`（全屏歌詞緩動滾動＋景深梯度＋Apple 式微延遲波浪）、`FIX-192`（SECTOR 02 十項重排）。

- **V168 (`3.33.170` / `33470`, `CRC32=3039F06D`)**: `FIX-193`（恢復豎屏高亮歌詞斜切條貼緊首字）＋同步 `V146` 聯動測試為已通過；原地納入 `FIX-194`（全屏當前句真字號 +4sp 與微彈）。

- **V169 (`3.33.170` / `33470`, `CRC32=3039F06D`)**: `FIX-195`（修復全屏歌詞當前句變暗）、`FIX-196`（新裝默認改為戰術網格與經典力場）。

- **V170 (`3.33.170` / `33470`, `CRC32=3039F06D`)**: `FIX-197`（零依賴應用內更新器：雙端靜默 24h 檢查、版本號 NEW 徽標、三機圖標觸控更新與非常事態警告框實時百分比進度）。

## V174 (3.33.174 / 33474) — 2026-12-29
- Archive counts: versions=152, fixes=211, timeline=91
- Canonical bytes: 261504, `MAGI_ARCHIVE_V3` CRC32: `6A2F4CB1`
- Protected boundaries: AT Field renderers (3) and narrative works (13) unchanged.

## V175 (3.33.175 / 33475) — 2026-12-29
- Archive counts: versions=153, fixes=216, timeline=92
- Canonical bytes: 263924, `MAGI_ARCHIVE_V3` CRC32: `CD235D42`
- Protected boundaries: AT Field renderers (3) and narrative works (13) unchanged.

## V176 (3.33.176 / 33476) — 2026-12-29
- Archive counts: versions=154, fixes=217, timeline=93
- Canonical bytes: 265125, `MAGI_ARCHIVE_V3` CRC32: `0DC274CC`

## V177 (3.33.177 / 33477) — 2026-12-29
- Archive counts: versions=155, fixes=224, timeline=94
- Canonical bytes: 268162, `MAGI_ARCHIVE_V3` CRC32: `1F7E11E1`

## V178 (3.33.178 / 33478) — 2026-12-29
- Archive counts: versions=156, fixes=227, timeline=95
- Canonical bytes: 270070, `MAGI_ARCHIVE_V3` CRC32: `DC856BF8`

## V179 (3.33.179 / 33479) — 2026-12-29
- 實機截圖視覺回滾修復：`EvaThemeViews.java` 六角玻璃外環擴至 `1.24x` 並加 `CornerPathEffect(18dp)` 柔化邊框；環境模糊 alpha `155→96`、遮罩與暗角加深恢復 OLED 對比；`MainActivity.java` 移除 `bottomDockBar` 嵌套外框改為透明。
- `magi_archive.json`: `versions=157`, `fixes=230`, `timeline=96`, `CRC32=11DBDB31`。

## V180 (3.33.180 / 33480) — 2026-12-29
- 主播放頁通透減法重整：鎖定 `unitAccent` 不被封面吸色覆蓋；移除 `Canvas` 底欄切角大框與平塗六角貼紙；環境模糊壓至 `alpha=54` 局域暈染恢復 OLED 純黑並提亮副標題／非當前歌詞；收斂 `SlantedLyricBarDrawable`（`2.6dp` / `alpha 30/10`）。
- `magi_archive.json`: `versions=158`, `fixes=235`, `timeline=97`, `CRC32=3BD221F3`。

## V181 (3.33.181 / 33481) — 2026-12-29
- 合體收官版（併入 V181 視覺細節 + V182 工程加固）：左上角警示條常態收至 `3.0dp / alpha 145` 並連動三機色；`PlayerService.sendState()` 廣播 `userPaused`/`focusPaused`；`release.yml` 拆分為 `build-and-verify`（`contents: read`）與 `publish-release`（`contents: write`，零 Secrets）。
- `magi_archive.json`: `versions=159`, `fixes=238`, `timeline=98`, `CRC32=844EE701`。

## V182 (3.33.182 / 33482) — 2026-12-29
- 還原「柔光模糊」原始通透參數：`alpha=155`、`washPaint=argb(56,4,4,8)`、暗角 `0.44h / 0.74x / alpha=115`，其餘維持 `V181` 不動。
- `magi_archive.json`: `versions=160`, `fixes=239`, `timeline=99`, `CRC32=A3386E38`。

## V183 (3.33.183 / 33483) — 2026-12-29
- 修復設定頁三機卡片右上角編號錯亂（`UNIT 00→00`、`UNIT 01→01`、`UNIT 02→02`）；其餘完全維持 `V182` 不動。
- `magi_archive.json`: `versions=161`, `fixes=240`, `timeline=100`, `CRC32=4A59923A`。

## V184 (3.33.184 / 33484) — 2026-12-29
- 方向 B 工程收尾：`release.yml` 四個官方 Actions 鎖定 40 位 SHA 並加 `ci-static-check.py` / `lintFullRelease`；新增唯讀 `ci.yml` 與 `scripts/ci-static-check.py`；`manual_covers` 新增 `48 MB` 總量淘汰上限。
- `magi_archive.json`: `versions=162`, `fixes=243`, `timeline=101`, `CRC32=28C3C030`。

## V185 (3.33.185 / 33485) — 2026-12-29
- 唱片外圈四層藍寶石玻璃表圈與 60 格微細刻度升級（零配置快取、`carLite` 降級），收窄柔化 `EVA-01` 外弧；其餘完全維持 `V184` 不動。
- `magi_archive.json`: `versions=163`, `fixes=244`, `timeline=102`, `CRC32=725EFEAB`。

## V186 (3.33.186 / 33486) — 2026-12-29
- 修復紅色主題轉圈跳幀卡頓：新增獨立 `haloSweepAngle` / `bezelSpecAngle` 消除角度回跳；120 次每幀 `drawLine` 刻度合批為 5 次 `drawPath`；補上 `0.75dp` 玻璃倒角細邊。
- `magi_archive.json`: `versions=164`, `fixes=246`, `timeline=103`, `CRC32=C06C8640`。

## V187 (3.33.187 / 33487) — 2026-12-29
- 保留原有「經典機械」，新增「液態玻璃」「懸浮光暈」「冷冽陶瓷」三套純原生 Canvas 外圈與配套底欄按鍵材質，設定頁 `05B` 即時 4 選 1 切換（`carLite` 維持輕量經典）。
- `magi_archive.json`: `versions=165`, `fixes=247`, `timeline=104`, `CRC32=C9CC9FED`。

## V188 (3.33.192 / 33492) — 2026-12-29
- 修復 V187 編譯錯誤：將 `ringStyle` 與 `altRing*` 共 9 個欄位由 `MagiHudBackgroundView` 移回 `LclSyncTurntableView`；其餘維持 `V187` 不動。
- `magi_archive.json`: `versions=166`, `fixes=248`, `timeline=105`, `CRC32=1B5A1C2A`。
