# DriveMusic 历史 Bug 修复台账

仅收录有源码、归档或日志证据支持的 Bug 修复；功能新增另行记录于 `docs/FEATURE_HISTORY.md`。

| 编号 | 问题现象 | 所属版本 | 修复方案 | 状态 | 证据来源 |
| --- | --- | --- | --- | --- | --- |
| `FIX-V273-01` | 空歌詞誤報接駁成功、精選無長按菜單、播放歷史缺明細表 | `3.33.273` | 保存前校驗 `parseText`＋UI 回退提示；補齊 `favListView` 長按菜單；SQLite V2 新增 `play_events`。 | 待本地 Gradle 驗收 | `1000212195.jpg` |
| `FIX-V272-01` | 探針僅取首個前景進程易漏判且未過濾 `:playback` 進程 | `3.33.272` | 遍歷全部 `IMPORTANCE_FOREGROUND`，排除 `com.syu.ms` 與 `:playback`，補充首 tick 日誌。 | 已驗收通過 | `code_audit_v271` |
| `FIX-V271-01` | `carLite` 焦點恢復探針改用實機驗證 FYT 包名並提速 | `3.33.271` | 顯式匹配 `com.syu.bt`、`com.syu.us`、`com.android.launcher4`，間隔 `1.5s`。 | 已驗收通過 | `adb_probe_fyt_v268` |
| `FIX-V270-01` | 車機退出藍牙回桌面後不補發 `AUDIOFOCUS_GAIN` 無法自動續播 | `3.33.270` | `carLite`（API<=22）暫掛期間每 `2.5s` 檢測前台進程與 `isMusicActive()`，退回桌面即主動 `requestFocusAndStart()`。 | 已驗收通過 | `user_request_carlite_bt_auto_resume` |
| `FIX-V269-01` | 藍牙暫掛 `change=-2` 後不補發 `GAIN`，切回 LCL 因 `hasPlayer=true` 跳過續播 | `3.33.269` | `ACTION_AUTO_RESUME` 與 `ACTION_REQUEST_STATE(fg)` 對焦點暫掛播放器主動 `requestFocusAndStart()`。 | 已驗收通過 | `1000212189.jpg`, `1000212191.jpg` |
| `FIX-V268-01` | 切開車機藍牙板塊再切回 LCL 無聲、方向盤按鍵失效 | `3.33.268` | 前台切回且在播時重申焦點、重奪方向盤控制權並恢復音量；`AUDIOFOCUS_GAIN` 同步重奪按鍵。 | 已驗收通過 | `user_report_bt_switch_silent` |
| `FIX-V267-01` | 車機 API 22 下載完成後自動安裝彈出「解析失敗」 | `3.33.267` | API `< 24` 優先寫入 `externalCacheDir/updates` 並對 APK 與父目錄設為可讀可執行；API `>= 24` 維持不變。 | 已驗收通過 | `user_report_api22_parse_error` |
| `FIX-V266-01` | 搶佔殘留、劃卡未重置前景標記、跨重啟髒值、`MP_PREPARING` 誤寫暫停、缺斷連暫停 | `3.33.266` | 5 項邊界 Bug 一次收口，含 `clearUiForegroundSnapshot` 與 `ACTION_AUDIO_BECOMING_NOISY`。 | 已驗收通過 | `code_audit_v265` |
| `FIX-V265-01` | 車機倒車後視鏡暫停後不續播且切回桌面 | `3.33.265` | 記錄 `wasUiRecentlyForeground` 與 180 秒 `AUDIOFOCUS_LOSS` 恢復視窗；`AUDIOFOCUS_GAIN` 自動續播並按原狀態拉回前台。 | 已驗收通過 | `user_report_reverse_camera` |
| `FIX-V264-01` | 車機 `AUDIOFOCUS_LOSS` 誤寫 `userPaused`、點火未區分前背景、切回丟首包閃字 | `3.33.264` | 搶佔不寫 `userPaused`；新增 `ui_in_foreground`＋`USER_PRESENT`；先註冊 `stateReceiver` 並移除閃字；附加 GPS 對時提示。 | 已驗收通過 | `code_audit_v263` |
| `FIX-V263-01` | 車機 API 22 檢測更新成功但下載反覆 `SSL handshake timed out` | `3.33.263` | 新增 `Tls12CompatSocketFactory`、逾時 `30s/45s`、`Connection: close`、同 hop 重試與 `[host #hop]` 診斷，彈窗說明區防裁切。 | 已驗收通過 | `1000212169.jpg` |
| `FIX-V262-01` | 車機橫屏封面左上貼邊，手機超寬屏封面與歌詞相距過遠 | `3.33.262` | 調整封面縮放與邊距（`0.295f`/`14dp`/`24dp`），寬屏封面右移＋右欄收攏 `0.44w..0.90w`，分隔線居中同步。 | 已驗收通過 | `1000212168.jpg`, `1000212160.jpg` |
| `FIX-V261-01` | 缺少逐字時間軸與全庫一鍵重配覆蓋入口 | `3.33.261` | 接入 YRC / Enhanced LRC 逐字解析與字級掃光（`+3 @Test`）；警告框新增「重配覆蓋」按鈕。 | 已驗收通過 | `user_feedback_v260` |
| `FIX-V260-01` | 自動下載歌詞容易錯配到異版本且手動重搜無法覆寫舊 `.lrc` | `3.33.260` | 跨源自動評分擇優＋版本詞差異扣分（`-60`）；手動重搜支援 `overwriteExisting=true` 覆寫舊檔。 | 已驗收通過 | `user_feedback_v259` |
| `FIX-V259-01` | 手機端反覆切換開啟 App 時唱片先定格再突然轉動 | `3.33.259` | 現代手機 `onResume` 立即續轉（取消 64ms pause），API 22/carLite 收斂為 96ms；僅 `svcQueue` 空時拉取完整佇列。 | 已驗收通過 | `1000212149.mp4` |
| `FIX-V258-02` | 橫屏左偏亮綠分隔線與斜切豎條破壞居中平衡 | `3.33.258` | 橫屏改為居中羽化細線（`0.50w..0.86w`）；`SlantedLyricBarDrawable` 統一為對稱圓角柔光膠囊。 | 已驗收通過 | `1000212146.jpg` |
| `FIX-V258-01` | 自動切歌時部分曲目會重複播放兩遍開頭幾秒 | `3.33.258` | `OnCompletionListener` 於 `crossfadeActive && nextPlayer != null` 時直接 `promoteNextPlayer(false)` 接管已開播音軌。 | 已驗收通過 | `user_car_test_v257` |
| `FIX-V257-01` | 反覆開啟 App 時車機封面出現明顯卡頓與跳幀 | `3.33.257` | 同封面跳過重複 Shader/主題刷新；同曲重開不重播 AT 力場；API 22/carLite `onResume` 180ms、最小幀間隔 28ms、鉗位 2.5°。 | 已驗收通過 | `user_car_test_v256` |
| `FIX-V256-01` | API 22 車機檢查更新仍報 `Trust anchor for certification path not found` | `3.33.256` | `lcl_extra_roots.pem` 去註解並補齊 4 張 ECC 根證書（共 9 張）；`AppUpdateManager` 逐塊解析並附加 `[CA:狀態]`。 | 已驗收通過 | `1000212144.jpg` |
| `FIX-V255-01` | 車機桌面音樂圖示隱式 Intent 缺 `category.DEFAULT` 導致誤選桌面「始終」後失效 | `3.33.255` | `.MainActivity` 的 `MAIN`/`LAUNCHER` 與 `MAIN`/`APP_MUSIC` 補回 `category.DEFAULT`（保留 `exported="true"`）。 | 已驗收通過 | `user_car_test_v254` |
| `FIX-V254-01` | 橫屏車機右側欄全部靠左導致右半側顯得空蕩失衡 | `3.33.254` | 右側欄曲名/副標/狀態列/歌詞統一水平置中並提升暗行對比度（`0.84/0.62/0.36`）。 | 已驗收通過 | `1000212142.jpg` |
| `FIX-V253-01` | 聽感引擎置於死海文書之後導致卷宗歸檔不在最末位 | `3.33.253` | 調整為 `SECTOR 05 // 聽感引擎`、`SECTOR 06 // 死海文書`（carLite：運行記錄）壓軸。 | 已驗收通過 | `user_feedback_sector_order` |
| `FIX-V252-01` | `AUDIO // 聽感引擎` 夾在 SECTOR 02/03 之間破壞連續編號排版 | `3.33.252` | 移至 SECTOR 05 之後並統一命名為 `SECTOR 06 // 聽感引擎`。 | 已驗收通過 | `1000212133.jpg` |
| `FIX-V251-01` | 缺少不依賴標籤即可即時聽出的頻響調節與小音量等響度補償 | `3.33.251` | 新增 EqPresetCurve（+5 `@Test`）、原生 Equalizer/BassBoost 與 ACTION_REFRESH_AUDIO_FX 即時刷新。 | 已驗收通過 | `v251_audio_engine_1_1` |
| `FIX-V250-01` | 播放層僅使用裸 MediaPlayer，缺少響度齊平、無縫連播與平滑過渡 | `3.33.250` | 落地聽感引擎 1.0：ReplayGain/R128 響度歸一化、原生 setNextMediaPlayer Gapless 與余弦等功率 Crossfade（+10 `@Test`）。 | 已驗收通過 | `v250_audio_engine_1_0` |
| `FIX-V242-01` | `SECTOR 01`「車機輕量協議」與頂部「駕駛夜航」預設職責重複 | `3.33.242` | 保留「駕駛夜航」統一聯動 carLite 渲染與 autoResume；SECTOR 01 移除重複開關並獨立保留「04 // 喚醒時自動拉回主介面」。 | 已驗收通過 | `v242_merge_carlite_into_night_drive` |
| `FIX-V241-01` | 點擊 00 // 場景預設後 SECTOR 02 內 6 項關聯控制項未即時刷新狀態 | `3.33.241` | 於 SettingsDrawerViewBuilder 補齊 syncSector2FromPrefs 與 syncPresetHighlight 雙向回呼，08 夜航暗琥珀濾鏡改用 addSettingToggleRowWithSync。 | 已驗收通過 | `v241_preset_sector2_sync` |
| `FIX-V240-01` | MainActivity 殘留大量 UI View 工廠拼裝代碼且存在預存 WrongCall Lint 錯誤 | `3.33.240` | 抽離 SettingsDrawerViewBuilder / PlaylistDrawerViewBuilder / LyricsDialogBuilder 並修復 EvaThemeViews super.onDraw 位置。 | 已驗收通過 | `v240_view_builders` |
| `FIX-V230-01` | 三大抽屜/歌詞狀態耦合在 MainActivity 內難以單測 | `3.33.230` | 抽離 SettingsDrawerController / LyricsController / PlaylistDrawerController（+9 `@Test`）並接入 MainActivity。 | 已驗收通過 | `v230_three_controllers` |
| `FIX-V220-01` | 恢復動畫門控難以單測且手動微調後預設高亮未同步 | `3.33.220` | 抽離純 Java ResumeAnimationCoordinator 與 VisualPresetResolver 並接入 MainActivity（+7 `@Test`）。 | 已驗收通過 | `v220_p3_coordinators` |
| `FIX-V210-01` | 外觀細分參數過多缺少一鍵場景預設 | `3.33.210` | 新增 VisualPreset 三場景預設列（駕駛夜航/沉浸唱片/極簡省電）並保留全部細分項。 | 已驗收通過 | `v210_p2_visual_presets` |
| `FIX-V203-01` | 不可達資源與死代碼殘留、主題常數錯位、動態 getIdentifier 與缺低內存回收 | `3.33.203` | 刪 nerv_unit_* 與死 API；常數更名 THEME_UNIT_00/01/02；直連 R.raw.lcl_extra_roots；補 onTrimMemory。 | 已驗收通過 | `v203_p1_cleanup` |
| `FIX-V202-01` | 車機切歌 AT 力場被動效開關攔死、矢量 overdraw 重且無日誌 | `3.33.202` | 新增 BakedAtFieldCache 預烘焙紋理加速；選樣式自動聯動開啟動效；補日誌；移除 HOLD 提示詞。 | 已驗收通過 | `v202_atfield_baked_log` |
| `FIX-V201-01` | 車機缺外圈材質選項、設定頁括號冗長、固定底部版本區遮擋與 API 22 更新憑證失敗 | `3.33.201` | 方案 B 開放 carLite 外圈材質與互動；去括號文案；verFooter 移入 ScrollView；補齊 `res/raw/lcl_extra_roots.pem`。 | 已驗收通過 | `v201_carlite_parity_tls` |
| `FIX-V200-01` | 液態玻璃一圈跳幀、背景/解鎖卡頓、三機編號錯位與設定頁冗餘項 | `3.33.200` | 對齊 0/1/2 與預設值；單調角度歸一化＋對稱 SweepGradient；resetRotationClock()＋64ms 延遲恢復；精簡 SECTOR 02/03。 | 已驗收通過 | `v200_final_release` |
| `FIX-V199-01` | 已抽離模組存在旁掛重複邏輯且 LyricsSyncHelper 上限不一致 | `3.33.199` | 清理 PlayerService 舊 wakeLock、接入 UpdateFlavorGuard 與 LyricsSyncHelper（對齊 ±120s），無重複實現。 | 已驗收通過 | `v199_live_wiring_cleanup` |
| `FIX-V198-01` | 廣播動作常數、歌詞同步鉗制、Flavor 校驗與曲目過濾缺少獨立模組與單測 | `3.33.198` | Stage 3B 新增 media/ui/update/data 四模組＋3 套 JUnit 單測與 ARCHITECTURE.md。 | 已驗收通過 | `v198_stage3b_complete` |
| `FIX-V197-01` | MainActivity 與 DeadSeaScrollsDialog 缺乏獨立 UI 格式化與主題常數層 | `3.33.197` | 抽離 ui/PlayerFormatters.java（+3 組 JUnit 單測）與 full 專屬 ui/DeadSeaScrollsTheme.java，更新 V196 狀態。 | 已驗收通過 | `v197_stage3a` |
| `FIX-V196-01` | EvaThemeViews 過度集中色彩常數與多材質 Drawable 工廠 | `3.33.196` | 抽離 theme/LclPalette.java 與 theme/RingMaterialDrawableFactory.java，EvaThemeViews 保留轉發相容並更新死海文書已驗收狀態。 | 已驗收通過 | `v196_stage2_theme` |
| `FIX-V195-01` | 專案缺乏 JVM 單元測試護網與獨立可測的純 Java 播放狀態機 | `3.33.195` | Stage 0 新增 JUnit 4.13.2 與 14 案例；Stage 1 新增 PlaybackStateMachine 與 WakeLockController 並寫入 REFACTOR_AUDIT.md。 | 已驗收通過 | `v195_stage0_stage1` |
| `FIX-V194-01` | 非經典模式暴走狀態頂欄復現重疊唱片且播放核按鈕未同步緊急紅 | `3.33.194` | 統一 useAltTopBar/hideTopBar 移除暴走例外並同步 btnPlay COLOR_EMERGENCY_RED。 | 已驗收通過 | `1000212123.jpg` |
| `FIX-V193-01` | 橫屏非經典模式唱片遭隱形頂欄鉗制且封面與外圈間距過寬顯得割裂 | `3.33.193` | 基於 stage1-stage2-fixed 新增 altLandNoTopBar 釋放頂欄空間與光學居中，並收緊 ringStyle 1/2/3 coverR 與外圈半徑有機貼合。 | 已驗收通過 | `v193_organic_disc_fusion` |
| `FIX-248` | V187 EvaThemeViews 環樣式 9 個欄位誤置於 MagiHudBackgroundView 導致編譯失敗 | `3.33.188` | 移回 LclSyncTurntableView 類別內。 | 已驗收通過 | `v188_fix_ringstyle_field_scope` |
| `FIX-247` | 唱片外圈與底欄按鍵缺少多材質主題自由切換能力 | `3.33.187` | 新增 PlaybackPrefs.KEY_RING_STYLE（0..3）、三套 Canvas 材質、配套按鍵繪製與設定頁 05B 切換列。 | 已驗收通過 | `v187_multi_ring_and_dock_materials` |
| `FIX-246` | EVA-02 紅色主題每幀執行 120 次 drawLine 造成轉圈掉幀 | `3.33.186` | 外圈與內層 60 格刻度全部合批快取為 Path（僅 5 次 drawPath）。 | 已驗收通過 | `v186_smooth_turntable_rotation` |
| `FIX-245` | 轉盤光暈與玻璃高光角度每轉一圈發生瞬間回跳 | `3.33.186` | 改用獨立 mod-360 累加 haloSweepAngle 與 bezelSpecAngle。 | 已驗收通過 | `v186_smooth_turntable_rotation` |
| `FIX-244` | 唱片外圈弧線偏粗平塗，缺少通透玻璃厚度與精密機械層次 | `3.33.185` | 新增快取藍寶石玻璃高光環、內凹暗影槽與 60 格極細刻度環並收窄紫弧。 | 已驗收通過 | `v185_sapphire_bezel_outer_ring` |
| `FIX-243` | manual_covers 目錄僅限制單檔 8 MB，缺乏總容量上限 | `3.33.184` | 新增 pruneManualCoversCache() 48 MB LRU 淘汰與逾時 .tmp 清理。 | 已驗收通過 | `v184_engineering_closeout` |
| `FIX-242` | CI 缺乏 PR/Push 自動化檢查與 lint 門禁 | `3.33.184` | 新增 ci.yml 與 ci-static-check.py，release.yml 加入靜態檢查與 lintFullRelease。 | 已驗收通過 | `v184_engineering_closeout` |
| `FIX-241` | release.yml 官方 Actions 仍使用可變 @v4 標籤 | `3.33.184` | 鎖定 checkout / setup-java / upload-artifact / download-artifact 至已驗證 SHA。 | 已驗收通過 | `v184_engineering_closeout` |
| `FIX-240` | 設定頁 UNIT 00／UNIT 02 卡片右上角顯示錯誤編號（01／00） | `3.33.183` | 改依 ID_UNIT_00/02 映射顯示 00/01/02。 | 已驗收通過 | `v183_fix_unit_card_badge_numbers` |
| `FIX-239` | V180 過度壓暗柔光模糊底圖導致專輯氛圍感喪失 | `3.33.182` | 還原 alpha=155、washPaint=argb(56,4,4,8)、暗角 0.44h/0.74x/115。 | 已驗收通過 | `v182_restore_soft_blur_ambient` |
| `FIX-238` | release.yml 構建簽名 Secrets 與 contents: write 寫權限共處同一 Job | `3.33.181` | 拆分為 build-and-verify（read）與 publish-release（write，零 Secrets）。 | 已驗收通過 | `v181_consolidated_polish_and_hardening` |
| `FIX-237` | 跨進程暫停／失焦權威狀態僅依賴本地狀態推斷 | `3.33.181` | PlayerService.sendState() 隨廣播下發 userPaused 與 focusPaused。 | 已驗收通過 | `v181_consolidated_polish_and_hardening` |
| `FIX-236` | 常態下左上角徽章警示條視覺過重、與深黑 OLED 背景略顯割裂 | `3.33.181` | 非緊急模式警示條 4.6dp→3.0dp、alpha 145 並連動三機主題色。 | 已驗收通過 | `v181_consolidated_polish_and_hardening` |
| `FIX-235` | SlantedLyricBarDrawable 螢光指示條過寬過亮干擾閱讀 | `3.33.180` | 左條 4.6dp→2.6dp，填色 alpha 62/20→30/10。 | 已驗收通過 | `v180_oled_subtractive_cleanup` |
| `FIX-234` | 暖色與街景封面模糊底圖整屏發渾，副標題與上下歌詞對比度偏低 | `3.33.180` | 環境模糊 alpha 96→54、washPaint 122→168、暗角 0.56x/232，並提亮非當前歌詞與副標題。 | 已驗收通過 | `v180_oled_subtractive_cleanup` |
| `FIX-233` | 唱片背後平塗六角外環視覺像貼紙，破壞唱片一體感 | `3.33.180` | 移除 hexRimPath 平塗六角框，僅保留 0.85dp 柔白金屬細邊。 | 已驗收通過 | `v180_oled_subtractive_cleanup` |
| `FIX-232` | EvaThemeViews Canvas 底欄切角大框導致雙層框體貼邊擁擠 | `3.33.180` | 移除 Canvas bottom dock frame，讓控制按鍵呼吸於 OLED 漸層底部之上。 | 已驗收通過 | `v180_oled_subtractive_cleanup` |
| `FIX-231` | EVA-01 玻璃模式下被封面吸色覆蓋，播放鍵與按鈕描邊染成泥褐色 | `3.33.180` | MainActivity.applyUiTheme() 鎖定 unitAccent，不再被封面主色覆蓋。 | 已驗收通過 | `v180_oled_subtractive_cleanup` |
| `FIX-230` | 底部控制台雙層嵌套外框貼邊裁切內部按鍵 | `3.33.179` | MainActivity.applyUiTheme() 將 bottomDockBar 背景改為 Color.TRANSPARENT，消除雙層框體。 | 已驗收通過 | `v179_real_device_visual_fix` |
| `FIX-229` | 暖色封面環境模糊底圖過亮導致全屏發灰、歌詞對比度下降 | `3.33.179` | EvaThemeViews 環境模糊 alpha 155→96，washPaint 56→122，暗角外沿 115→185。 | 已驗收通過 | `v179_real_device_visual_fix` |
| `FIX-228` | 唱片六角玻璃外環半徑過緊裁切圓環且線條尖銳刺眼 | `3.33.179` | hexR 1.135x→1.24x，新增快取 CornerPathEffect(18dp) 圓角，描邊改柔白低透明 1dp。 | 已驗收通過 | `v179_real_device_visual_fix` |
| `FIX-227` | 底部播放控制台缺少統一煙燻玻璃材質層次 | `3.33.178` | bottomDockBar 套用低透明度 GlassPanelDrawable 並隨三機主題令牌連動。 | 已驗收通過 | `v178_magi2_visual_spec_p0_p5` |
| `FIX-226` | 背景切歌過渡偏快（200ms）且呼吸週期未對齊規範 | `3.33.178` | AMBIENT_CROSSFADE_MS 調至 750ms，ambientAuraAnimator 統一為 8000ms 柔緩呼吸。 | 已驗收通過 | `v178_magi2_visual_spec_p0_p5` |
| `FIX-225` | 主播放頁黑胶外圍缺少通透六角玻璃與三機邊緣光韻層次 | `3.33.178` | LclSyncTurntableView 新增零配置快取 hexRimPath／金屬內細邊，full 端開啟、carLite 降級。 | 已驗收通過 | `v178_magi2_visual_spec_p0_p5` |
| `FIX-224` | durationCacheMs 無容量上限，低內存車機有增長風險 | `3.33.177` | 改為上限 2048 項的 LRU LinkedHashMap。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-223` | 在線歌詞會靜默覆蓋本地已有 .lrc 檔案 | `3.33.177` | saveLrcNextToAudio() 新增存在且非空判斷，保留既有本地 .lrc。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-222` | LyricsParser GBK 編碼回退實際無效且無檔案大小上限 | `3.33.177` | 改用嚴格 UTF-8 CharsetDecoder，解碼失敗自動回退 GB18030，並加入 2 MB 上限與 BOM 剝離。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-221` | 外部音訊 Intent 在主執行緒無上限複製並覆蓋同一緩存檔 | `3.33.177` | 移至 ioExecutor 異步執行、限制 120 MB 上限並使用獨立時間戳檔名（自動清理保留最近 3 檔）。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-220` | Preparing 階段暫停或失焦後準備完成仍會自動出聲 | `3.33.177` | onPrepared 增加 !userPaused && !focusPaused 保護，onAudioFocusChange 在 MP_PREPARING 亦正確標記 focusPaused。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-219` | APK 更新下載未校驗包名／versionCode／證書且可降級 HTTP | `3.33.177` | AppUpdateManager 強制 HTTPS、限制 80 MB，安裝前以 PackageManager 校驗包名、versionCode 與證書 SHA-256。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-218` | V175/V176 MainActivity 引用不存在的 UiThemeSpec 成員導致編譯失敗 | `3.33.177` | s.accent 修正為 s.primary，UiThemeSpec.UNIT_00/02 修正為 ID_UNIT_00/02。 | 已驗收通過 | `v177_compile_fix_and_muse_audit_hardening` |
| `FIX-217` | 出擊序列播放時切到精選頁誤顯示「當前播放來源：精選」且文案冗長 | `3.33.176` | 由 `PlayerService.sendState()` 即時廣播 `activeQueueSource` 並精簡狀態條文案 | 已驗收通過 | `v176_live_queue_source_banner_fix` |
| `FIX-216` | 設定頁純開關仍為文字按鈕，缺少統一工業撥動開關質感 | `3.33.175` | 新增 `EvaThemeViews.MagiToggleSwitchDrawable` 並套用至 `addSettingToggleRowWithSync()` | 已驗收通過 | `v175_settings_new_align_unit_cards_toggle` |
| `FIX-215` | 設定頁 `01` 機體主題仍為普通橫向文字按鈕 | `3.33.175` | 升級為三張切角機體儀表卡（`UNIT 00/01/02`），保留既有持久化 ID 與順序 | 已驗收通過 | `v175_settings_new_align_unit_cards_toggle` |
| `FIX-214` | 設定頁折疊態底部留白過大，版本區塊懸空 | `3.33.175` | 將 `verFooter` 移出可滾動 `body` 並釘定於 `settingsPanel` 底部 | 已驗收通過 | `v175_settings_new_align_unit_cards_toggle` |
| `FIX-213` | 豎屏設定頁抽屉貼右不對稱，左側露出一窄條暗縫 | `3.33.175` | 豎屏改用 `Gravity.CENTER_HORIZONTAL` 對稱邊距與上下留白，橫屏車機保持 `Gravity.RIGHT` | 已驗收通過 | `v175_settings_new_align_unit_cards_toggle` |
| `FIX-212` | 設定頁版本號旁 `NEW` 徽標字號已減半但仍被拉低至基線 | `3.33.175` | `verRow.setBaselineAligned(false)` 並補 `-dp(1)` 光學頂部微調 | 已驗收通過 | `v175_settings_new_align_unit_cards_toggle` |
| `FIX-211` | 更新確認框版本說明被雙重截斷（260/220 字元）無法完整閱讀 | `3.33.174` | `AppUpdateManager` 上限放寬至 `4000` 字元並移除 `MainActivity` `220` 字元截斷，擴大豎屏捲動區並左對齊 | 已驗收通過 | `v174_magi_drawers_glass_motion_update_notes` |
| `FIX-210` | 播放列表／精選抽屉缺少雙軌來源提示與當前曲目視覺錨點 | `3.33.174` | 新增 `drawerSourceBanner` 來源狀態條，當前曲目列新增左側機體色細條與半透底色 | 已驗收通過 | `v174_magi_drawers_glass_motion_update_notes` |
| `FIX-209` | 設定頁與播放列表彈出／關閉缺少方向感平滑過渡 | `3.33.174` | 設定頁從 NERV 徽標中心縮放展開／收合；播放列表從底部平滑上滑／下滑收起 | 已驗收通過 | `v174_magi_drawers_glass_motion_update_notes` |
| `FIX-208` | 設定頁與抽屉缺少統一玻璃擬態材質與 SECTOR 內凹艙板層級 | `3.33.174` | 新增 `GlassPanelDrawable` 並於 `full` 手機端 API 31+ 搭配底層 `RenderEffect` 模糊；`SECTOR` 展開體改為內凹暗色玻璃底板 | 已驗收通過 | `v174_magi_drawers_glass_motion_update_notes` |
| `FIX-207` | 戰術網格背景線條與光效偏搶，幹擾黑膠唱片與歌名焦點 | `3.33.173` | 戰術網格／十字／雷達／頂角框改由 `UiThemeSpec 2.0` 令牌驅動並整體降噪，同步綁定三機字距 | 已驗收通過 | `v173_magi_design_system_2_and_cockpit_denoising` |
| `FIX-206` | `UiThemeSpec` 僅統一顏色，缺少完整設計令牌 | `3.33.173` | 擴展為 MAGI Design System 2.0 不可變令牌表（間距、字距、切角、描邊、透明度與動效節奏） | 已驗收通過 | `v173_magi_design_system_2_and_cockpit_denoising` |
| `FIX-205` | 專輯封面旋轉一圈後出現週期性卡頓感 | `3.33.172` | `setDiscRotation()` 補 `2ms` 限幀容差並將副環角度歸一至 `[0,360)` | 已驗收通過 | `v172_dual_track_queue_update_ui_redirect_disc_smooth` |
| `FIX-204` | 設定頁底部版本號 `NEW` 徽標樣式與位置調整 | `3.33.172` | 改為琥珀金（`#FFC107`）粗體右上角上標（`SuperscriptSpan`） | 已驗收通過 | `v172_dual_track_queue_update_ui_redirect_disc_smooth` |
| `FIX-203` | 更新下載框點擊立即更新 404 但瀏覽器下載正常 | `3.33.172` | `startDownload()` 改為最多 6 跳手動重定向並攜帶 `Accept: application/octet-stream, */*` | 已驗收通過 | `v172_dual_track_queue_update_ui_redirect_disc_smooth` |
| `FIX-202` | 橫屏更新下載確認框遮擋頂部非常事態與三機框 | `3.33.172` | 正文限高 `ScrollView`、剝離 Markdown 符號並補掛載後重算安全區 | 已驗收通過 | `v172_dual_track_queue_update_ui_redirect_disc_smooth` |
| `FIX-201` | 點擊精選全部出擊會覆蓋原有出擊序列 | `3.33.172` | 雙軌持久化拆分 `saved_queue_json` 與 `active_queue_source/json/index` | 已驗收通過 | `v172_dual_track_queue_update_ui_redirect_disc_smooth` |
| `FIX-200` | Android 5.1.1 車機檢查更新報 `Trust anchor for certification path not found` | `3.33.171` | `AppUpdateManager` 於 API < 26 新增複合 `X509TrustManager` 鉤子（系統 CA 優先，可選讀取 `res/raw/lcl_extra_roots.pem`） | 已驗收通過 | `v171_at_field_option_a_playlist_persist_tls_hook` |
| `FIX-199` | 切換至精選全部出擊後關閉重啟會重置回出擊序列 | `3.33.171` | 新增 `PlayerService.ACTION_PLAY_LIST` 並改接精選全部出擊、單曲與歷史清單切換，持久化至 `PlaybackPrefs` 自動續播 | 已驗收通過 | `v171_at_field_option_a_playlist_persist_tls_hook` |
| `FIX-198` | 車機開啟模糊底＋切歌自動 AT 力場時切歌卡頓甚至完全無動效 | `3.33.171` | `ambientFadeAnimator` 限幀 `33ms`（`carLite` 單層直切）、`AT_AUTO_DEPLOY` 改 `postOnAnimation`（`dt≤40ms`）與 2 環精簡、錯峰啟動＋性能匯總日誌 | 已驗收通過 | `v171_at_field_option_a_playlist_persist_tls_hook` |
| `FIX-174` | 右上角固定紅色明日香 NERV 徽標，切換至 `EVA-00`/`EVA-01` 時串色 | `3.33.154` | 套用原遮罩補齊「原作三人」與「三機專屬」雙系列共 6 枚透明 WebP 徽標，新增 `KEY_NERV_BADGE_MODE` 與 `SECTOR 02` 第 10 項即時切換 | 待構建與實機驗收 | `v154_dual_series_nerv_badges` |
| `FIX-173` | 死海文書「修復日誌」卡片左窄欄擠壓標題，與「版本迭代」排版層級不一致 | `3.33.153` | `addFixCard()` 改為與 `addVersionCard()` 一致的全寬標題 → `[狀態徽章] 版本號` → 詳情正文垂直堆疊排版 | 已修復（實機驗收） | `v153_theme2_baseline_closure_and_fix_card_layout` |
| `FIX-172` | V151 三機截圖顯示 `EVA-01` 底欄偏暗、進度條缺紫綠呼應，`01/02` 反光弧偏弱且豎屏折行歌詞略偏右 | `3.33.152` | 提亮 `EVA-01` `strokeMuted` 至 `argb(175,132,86,224)` 並啟用紫→綠進度條；補 `01/02` 唱片暗色分隔環與微提反光弧；豎屏選中歌詞左右 padding 對稱 `dp(18)` | 已修復（實機驗收） | `v152_secondary_ui_and_screenshot_polish` |
| `FIX-171` | `DeadSeaScrollsDialog` 外殼硬編碼三元顏色未接入 `UiThemeSpec`，通知欄背景寫死 `#0D0B16` | `3.33.152` | 外殼改由 `UiThemeSpec.of(uiTheme)` 統一讀取；通知欄背景改為中性深曜黑 `#0B0D12` | 已修復（實機驗收） | `v152_secondary_ui_and_screenshot_polish` |
| `FIX-170` | `EVA-00 蒼藍` 面板與副文案冷白秩序感層次偏近通用藍 | `3.33.151` | 壓深 `UNIT_00` 深海軍藍玻璃底（`214/6,13,24`）、調整冷青白邊框與銀藍副文案，並啟用冷白→冰藍豎向漸變歌詞主條 | 已修復（實機驗收） | `v151_lyric_bar_gradient_and_eva00_polish` |
| `FIX-169` | V149/V150 歌詞高亮條頂邊橫線右端突兀斷頭，且與上方分割線產生重複線條干擾 | `3.33.151` | 移除頂邊 `drawLine` 與 `edgePaint`，改為緩存式雙色豎向 `LinearGradient` 斜切主條（`EVA-01` 紫→綠、`EVA-02` 橙→紅、`EVA-00` 冷白→冰藍） | 已修復（實機驗收） | `v151_lyric_bar_gradient_and_eva00_polish` |
| `FIX-168` | `EVA-02 紅蓮` 面板與歌詞高亮缺乏黑紅橙層次，易顯得純紅扁平 | `3.33.150` | 壓深 `UNIT_02` 炭紅玻璃底（`218/18,8,9`）、強化橙紅邊框（`188/255,86,48`）與暖灰玫副文案；為非緊急／非夜航 `EVA-02` 歌詞條啟用琥珀橙頂邊速度線 | 已修復（實機驗收） | `v150_disc_halo2_and_eva02_polish` |
| `FIX-167` | 唱片外圍僅為分段描邊弧，三機光暈氛圍與玻璃盤面質感不足 | `3.33.150` | `LclSyncTurntableView` 新增緩存式零每幀分配 `RadialGradient` + `SweepGradient` 三機差異化光暈與鏡面反光弧，暫停／CarLite 下零後台重繪 | 已修復（實機驗收） | `v150_disc_halo2_and_eva02_polish` |
| `FIX-166` | `EVA-01 懸浮` 缺乏紫綠雙能層次細節，面板與當前歌詞高亮仍沿用 1.0 配色 | `3.33.149` | 精修 `UiThemeSpec.UNIT_01` 紫黑玻璃面板與副文案對比度；為 `SlantedLyricBarDrawable` 新增預分配 `edgePaint` 頂邊髮絲線，僅對非緊急／非夜航 `EVA-01` 啟用柔和紫色上沿 | 已修復（實機驗收） | `v149_eva01_polish_and_dead_branch_cleanup` |
| `FIX-165` | `MainActivity` 多處保留恆為 `true` 的 `isFloat`/`magi3` 死分支且未消費 `UiThemeSpec` 令牌 | `3.33.149` | 移除不可達分支並精簡 `applyLyricRowStyle` 簽名，`applyUiTheme()` 改由 `UiThemeSpec.of(currentUiTheme)` 讀取 `primary`/`panelFill`/`panelStroke`/`roundPlayButton` | 已修復（實機驗收） | `v149_eva01_polish_and_dead_branch_cleanup` |
| `FIX-164` | `EvaThemeViews` 三處漸變 Shader 於繪製熱路徑反覆新建或未將 `accentColor` 納入緩存鍵 | `3.33.148` | `SlantedLyricBarDrawable` 按 `(w, accentColor)` 緩存、`FloatingSlantSeekBarDrawable` 按 `(left, right, start, end)` 緩存、`EmergencyAlertOverlayView` 徑向漸變按 `(w, h)` 緩存 | 已修復（實機驗收） | 源碼靜態核對 |
| `FIX-163` | 設置頁主題按鈕順序（`02/00/01`）未遵循固定規格（`00/01/02`）且直接重排會破壞老用戶存儲 ID | `3.33.148` | `MainActivity` 改用 `UiThemeSpec.DISPLAY_ORDER = {1, 2, 0}` 與 `displayIndexOf()` 解耦顯示順序與存儲 ID，升級零錯位、默認仍為初號機 `2` | 已修復（實機驗收） | 源碼靜態核對 |
| `FIX-162` | 缺乏統一的三主題 2.0 不可變令牌契約，不利於後續消除硬編碼顏色 | `3.33.148` | 新增 `UiThemeSpec.java` 統一收口三主題色彩、邊框、藥丸按鈕與進度條令牌（零每幀分配） | 已修復（實機驗收） | 源碼靜態核對 |
| `FIX-161` | 開啟車機輕量模式時，`08 // 切歌自動展開 AT 力場` 未聯動關閉仍顯示 `ACTIVE`，且 `uiAnimationsEnabledCached` 未即時同步 | `3.33.146` | `PlaybackPrefs` 擴增 `KEY_CAR_LITE_PREV_AT_AUTO`（兼容舊快照），`MainActivity` 綁定 `syncAtAutoBtn` 並即時同步動效緩存與 `discView.resetAtField()` | 已修復 | V147 審查確認靜態路徑完備 |
| `FIX-160` | 設置頁沿用全局連續編號，新增 AT 力場選項後 `SECTOR 02`（`12`/`13`）與 `SECTOR 03`（`12`/`13`）發生撞號 | `3.33.145` | 改為各折疊區塊內部獨立從 `01` 起編：`SECTOR 01`（`01`–`04`）、`SECTOR 02`（`01`–`09`）、`SECTOR 03`（`01`–`06`）、`SECTOR 05`（`01`） | 已修復 | 實機截圖確認編號正確 |
| `FIX-159` | 撕裂突破初版缺乏膜面拉斷張力、掰開過沖重量感、內外層撕裂視差與裂尖應力聚焦 | `3.33.144` | `BreachAtFieldRenderer.java` 新增跨縫張力細絲（逐條崩斷）、`easeBreachOpen`（`4.2%` 過沖）、五層剪切微滯後（最高 `14%`）與裂尖細針高光（零 GC、API 22 安全） | 已修復 | 靜態核對與預覽通過（未接獲異常） |
| `FIX-158` | 各 AT 力場渲染器重複定義 `AT_*` 狀態常數且缺乏統一介面契約 | `3.33.144` | 新增 `AtFieldRenderer.java` 單一來源介面，`ClassicAtFieldRenderer` 與 `BreachAtFieldRenderer` 實現該介面，`EvaThemeViews` 以介面持有並維持 V138 零改動回退 | 已修復 | 靜態核對通過（未接獲異常） |
| `FIX-157` | 缺乏獨立的第三槽位「撕裂突破」空間剪切力場渲染器 | `3.33.143` | 新增獨立 `BreachAtFieldRenderer.java`：沿約 `-15°` 輕微斜軸雙瓣錯位剪切撕裂、5 層透視八邊形與琥珀紅受壓裂緣（零 GC、零粒子、API 22 安全） | 已修復 | 訓練員實機驗收通過 |
| `FIX-156` | AT 力場切換器僅支援 2 槽位，且英文長標籤於窄屏／車機三鍵並排易擁擠 | `3.33.143` | 擴展 `PlaybackPrefs` 至 `0..2`、`EvaThemeViews` 隔離調度與 `try/catch` 回退 V138、`MainActivity` 第 13 項改為三顆單行緊湊中文短名按鈕（`絕對屏障` / `經典力場` / `撕裂突破`） | 已修復 | 訓練員實機驗收通過 |
| `FIX-155` | V141 CLASSIC 五層間距偏均勻，保持期缺少細微光學動態與受壓色散層次 | `3.33.142` | 指數透視間距、直邊玻璃切面掠光（`drawFacetSheen`）與脈衝峰值瞬時微色散（零 GC、V138 零改動） | 已修復 | 訓練員實機驗收通過 |
| `FIX-154` | V140 CLASSIC 混用圓弧與波浪八邊形且分塊斷開，偏離原作硬朗正八邊形氣質 | `3.33.141` | 參考 TV 第 19 話力天使名場面重寫為 5 層同軸銳利 22.5° 正八邊形四通道光學輝光帶與透明間隔（零 GC） | 已修復 | 源碼靜態核對 |
| `FIX-153` | CLASSIC 缺乏連續四階段物理演化（顯現／防禦保持／逐層滯後干涉／非對稱崩解） | `3.33.140` | 展開進度劃分為四階段：錯峰撐開、克制保持、逐層滯後干涉波、非對稱缺口斷開與內縮崩解 | 已修復 | 源碼靜態核對 |
| `FIX-152` | CLASSIC 初版邊界偏均勻同心八邊形，透明膜層缺乏空間折射與縱深視差 | `3.33.140` | 重構為 5 層獨立中心視差交替結構、64 點擾動八邊形分 8 段繪製及錯位光學折射細弧膜層（零 GC） | 待構建與實機驗收 | 源碼靜態核對 |
| `FIX-151` | 缺乏獨立於 V138 ABSOLUTE BARRIER 的第二 AT 力場渲染器插槽與異常回退保護 | `3.33.139` | 新增獨立類 `ClassicAtFieldRenderer` 實現多層干涉邊界與近透明膜層初版，並以 `try/catch` 安全回退至未改動的 V138 | 已修復 | 源碼靜態核對 |
| `FIX-150` | AT 力場樣式無法在設置頁切換，無法在不改動 V138 默認效果的前提下擴展新方案 | `3.33.139` | `PlaybackPrefs` 新增 `at_field_style`（默認 `0`），`SECTOR 02` 新增「`13 // AT 力場樣式（即時切換）`」並即時重置同步 | 待構建與實機驗收 | 源碼靜態核對 |
| `FIX-149` | AT 膜面網格全屏瞬間出現，缺少從唱片中心向外建立的生成過程 | `3.33.138` | 將六邊形膜面裁切於同步擴張的八邊形邊界內，使用預建網格 Path 與重用的八點裁切 Path，隨屏障半徑由中心向外揭示 | 源碼靜態檢查通過，待 TRAINER 驗收 | V137.1 源碼差異核對 |
| `FIX-148` | AT 屏障完成後立即交接，穩定展示時間不足 | `3.33.138` | 全屏展開調整為 `1180ms`，擴張完成後保留約 `200ms` FIELD STABILIZATION，再以短尾段淡出並沿用既有 HANDOFF | 源碼靜態檢查通過，待 TRAINER 驗收 | V137.1 源碼差異核對 |
| `FIX-147` | 屏障擴張與膜面顯示不同步，視覺像邊框與背景網格分別出現 | `3.33.138` | 將雙層八邊形邊界與膜面揭示綁定同一 eased radius，採平滑起步／收束曲線；不新增渲染元件 | 源碼靜態檢查通過，待 TRAINER 驗收 | V137.1 源碼差異核對 |
| `FIX-146` | 全屏 AT 展開缺少屏障穩定態與完整視覺交接節奏 | `3.33.137` | 展開動畫調整為 `680ms`，尾段形成短暫 FIELD STABILIZATION，再沿用既有 HANDOFF 回調進入歌詞頁；CarLite 復用既有節流策略 | 源碼靜態檢查通過，待 TRAINER 驗收 | V137 源碼差異核對 |
| `FIX-145` | AT 屏障缺少能量節點傳遞與膜面結構，視覺仍偏衝擊波 | `3.33.137` | 八頂點按展開進度依序點亮；加入低透明度稀疏六邊形能量膜，網格 Path 僅在 View 尺寸變化時預建 | 源碼靜態檢查通過，待 TRAINER 驗收 | V137 源碼差異核對 |
| `FIX-144` | AT 全屏展開仍呈現為普通八邊形擴散線，缺少屏障輪廓 | `3.33.137` | DEPLOYING 改為雙層平行八邊形屏障邊界，加入短促 CORE IGNITION 與邊界光學間距 | 源碼靜態檢查通過，待 TRAINER 驗收 | V137 源碼差異核對 |
| `FIX-143` | 全屏 AT 展開半徑以屏幕對角線估算，唱片偏心時可能無法覆蓋最遠角落；幀統計混用 Animator 回調 | `3.33.136` | 以唱片中心至四角最大距離及正八邊形方向支撐半徑計算終點；在 `onDraw()` 記錄實際 Canvas 幀間隔 | 已通過（TRAINER 驗收） | V136 驗收通過 |
| `FIX-142` | 220ms 切歌防抖提前返回，可能令上一首 AT 動畫殘留覆蓋新曲目 | `3.33.136` | 新曲目事件優先，先遞增 `atGeneration` 並取消舊動畫，再啟動當前曲目動畫 | 已通過（TRAINER 驗收） | V136 驗收通過 |
| `FIX-141` | 總動效關閉、CarLite 關閉動效或 Activity 暫停時未必清理 AT 狀態 | `3.33.136` | 動效關閉、切歌及 `onPause()` 統一呼叫 `resetAtField()`；自動展開受總動效開關約束 | 已通過（TRAINER 驗收） | V136 驗收通過 |
| `FIX-140` | AT 長按從延遲任務執行時才起算，IDLE／RIPPLE 與 ARMED 的實際長按時間不一致，短按未統一走 click 語義 | `3.33.136` | 從首次 `ACTION_DOWN` 保存單調時鐘起點；550ms 統一閾值；ACTION_UP 補判定；短按呼叫 `performClick()` | 已通過（TRAINER 驗收） | V136 驗收通過 |
| `FIX-139` | `setPortraitLyricsExpanded()` 引用未定義 `portrait`，造成 Java 編譯阻斷 | `3.33.136` | 改用既有 `isPortraitUi` 欄位生成方向文案 | 已通過（TRAINER 驗收） | V136 驗收通過 |
| `FIX-138` | 切歌 AT 力場自動展開缺少用戶開關，無法兼顧靜音互動與切歌常開 | `3.33.135` | 新增 `KEY_AT_AUTO_DEPLOY`（預設 `false`）、`SECTOR 02` 第 `12` 項開關及 `AT_AUTO_DEPLOY=7` 非跳轉四層展開，關閉時保留 `resetAtField()` | 已通過（TRAINER 驗收） | 源碼靜態核對 |
| `FIX-137` | AT 力場需二次按壓才能蓄力、提示遮擋封面，且橫屏無障礙文案與 TalkBack 進歌詞路徑未對齊 | `3.33.135` | 新增約 `160ms` `autoChargeTask`、動態 `contentDescription`、`deployAtFromArmed()` 及外置居中提示文案 | 已通過（TRAINER 驗收） | 源碼靜態核對 |
| `FIX-136` | 全螢幕 AT 展開與切歌自動觸發可能造成額外開銷或過期回調誤跳轉 | `3.33.134` | 移除切歌自動完整展開改為 `resetAtField()`；`DEPLOYING` 精簡為兩層八邊形並臨時用 `postInvalidateOnAnimation()` 後恢復 `30ms` 節流，補 `atGeneration`、幀間隔日誌及 `onPause`/`onConfigurationChanged` 清理 | 已修復 | 源碼靜態核對 |
| `FIX-135` | 唱片封面缺乏分階段 AT 力場互動入口，易與既有操作或無障礙語意衝突 | `3.33.134` | 在唯一 `LclSyncTurntableView` 實現七態互動與單調時鐘 `550ms` 蓄力；補齊 `touchSlop`／多指／`CANCEL` 清理、`performClick()` 與無障礙提示，動效關閉直進歌詞頁 | 已修復 | 源碼靜態核對 |
| `FIX-134` | AT 力場每幀分配陣列並計算 32 次三角函數，缺乏節流與不可見跳過 | `3.33.133` | 靜態配色常數、預建單位正八邊形 `Path` 與 `cos`/`sin` 查表，復用 `minFrameIntervalMs`（30ms/15ms）節流與可見性／220ms 防抖 | 已修復 | 源碼靜態核對 |
| `FIX-133` | AT 力場展開視覺層次較單薄，缺乏光學內芯、頂點亮芒與起手爆發感 | `3.33.133` | 新增雙線內芯、8 頂點稜角亮芒與高光點、前 16% 爆發閃光及 `DecelerateInterpolator(2.2f)` | 已修復 | 源碼靜態核對 |
| `FIX-132` | 死海文書切換欄位未保留滾動位置且手動校驗仍在主執行緒計算 CRC32 | `3.33.132` | 新增 `tabScrollY[5]` 按欄位 ID 保留滾動位置、離場釋放 View 樹，手動校驗改走 `verifyAsync()` | 已修復 | 任務書與靜態核對 |
| `FIX-131` | 死海文書首次開啟於主執行緒同步讀 JSON、解析與計算 CRC32 | `3.33.132` | `MagiArchiveStore` 新增 `LoadState` 狀態機、單執行緒背景載入、`LOADING` 合併與已驗證快取；視窗立即顯示載入／錯誤重試態（註：`FIX-130` 已於 V131 使用） | 已修復 | 任務書與靜態核對 |
| `FIX-130` | 簽名／構建／README 文檔存在舊版描述，第 13 篇故事混入 6 處簡體字形 | `3.33.131` | 修正 `SIGNING_AND_SECRETS.md`，對齊 `README.md`/`BUILD_AND_RELEASE.md` 至 V131/`./gradlew`，規範 `SPECIAL-120` 6 處字形 | 已修復 | 審查報告與靜態核對 |
| `FIX-129` | `TrackMetaOverrideStore.save()` 未檢查 `insertWithOnConflict()` 返回值 | `3.33.131` | 改回傳 `rowId != -1L` | 已修復 | 審查報告與靜態核對 |
| `FIX-128` | 手動封面 `takePersistableUriPermission()` 失敗後吞異常仍提示鎖定 | `3.33.131` | 校驗持久授權結果，失敗時回退複製至 `getFilesDir()/manual_covers/`（上限 8 MiB） | 已修復 | 審查報告與靜態核對 |
| `FIX-127` | `attemptAutoResume()` 面對 prepared 暫停態播放器直接回傳 `true` | `3.33.131` | 非 `userPaused` 時呼叫 `requestFocusAndStart()` 並回傳 `isPlaying()` | 已修復 | 審查報告與靜態核對 |
| `FIX-126` | 設定頁主題配色與終端行為混排，輕量模式與視覺分項跨區 | `3.33.130` | 重排 `SECTOR 01`（系統與終端行為 4 項）與 `SECTOR 02`（外觀與動力渲染 7 項），序號 `01`–`11` | 已修復 | 靜態排查與源碼核對 |
| `FIX-125` | 4 處警告按鈕殘留日文「強制実行」，且恢復預設缺乏二次確認 | `3.33.130` | 統一改繁中「立即執行」，並為 `showTrackEditDialog`「恢復預設」接入 `RESET_TRACK_META` 警告 | 已修復 | 靜態排查與源碼核對 |
| `FIX-124` | 設定項 `11` 未體現手動封面鎖定優先級，且多處設定標籤術語過重 | `3.33.129` | 更新為「封面顯示模式（手動鎖定優先）」、清理過時註釋並優化 `01/02/09/10/12/13/14/15/17` 與 `SECTOR 03/04` 標題 | 已修復 | 靜態排查與源碼核對 |
| `FIX-123` | 設定項 `07` 殘留「諧波渲染」過時描述且 `BATCH_LRC` 按鈕混用日文「強制実行」 | `3.33.129` | 改為「LCL 同步環與歌詞動效」與繁中「立即執行」 | 已修復 | 靜態排查與源碼核對 |
| `FIX-122` | 服務內四條續播入口重複判斷且拉回前台缺乏去重與二次守衛 | `3.33.128` | 新增 `dispatchAutoResume()` 統一收口；`scheduleBringMainActivityToFront()` 單一 `bringFrontRunnable` 去重＋到期二次校驗 `userPaused`＋`onDestroy()` 取消 | 已修復 | 靜態源碼修改與大括號配平檢查 |
| `FIX-121` | U 盤掛載重試總窗口僅 `6s`，老車機冷啟動易超時放棄續播 | `3.33.128` | 改為遞增退避 `{1.5s, 2s, 3s, 4s, 5s}`（總窗口 `15.5s`） | 已修復 | 靜態源碼修改與大括號配平檢查 |
| `FIX-120` | 亮屏續播防抖使用 `System.currentTimeMillis()`，校時跳變可能誤跳過 | `3.33.128` | 改用 `SystemClock.elapsedRealtime()` 單調時鐘冷卻 | 已修復 | 靜態源碼修改與大括號配平檢查 |
| `FIX-119` | 車機熄火 5 分鐘重啟後歌曲正常續播但 `MainActivity` 留在背景 | `3.33.127` | 於「`05 // 車機輕量模式`」下新增無編號縮排子開關「喚醒時自動拉回主介面」（預設隨輕量模式開啟）；`PlayerService` 於 `boot_completed`／`screen_on_car_lite` 續播成功後延遲 `1.5s` 拉回前台 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-118` | 歌詞偏移硬上限 `±15s` 不足以校準 MV／加長版與專輯版的大幅時間差 | `3.33.126` | 抽離 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS = 120_000` 並與 `MainActivity.adjustLyricOffset()` 共用；新增 `-15s`／`-5s`／`+5s`／`+15s` 粗調按鈕列 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-117` | 各音源僅取第 1 名候選拉詞，遇空殼／版權限制即放棄整個音源 | `3.33.125` | NetEase／Kugou／QQ 音樂檢索上限放寬至 `10` 條，依分數降序順延嘗試前 `3` 個候選拉取歌詞，並顯示明確未命中訊息 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-116` | 自動搜詞與搜尋欄丟棄歌手名，且 `12s` 時長硬閾值誤殺加長／MV 版（陶喆《暗戀》`05:16`） | `3.33.125` | `MainActivity` 改用 `buildSearchQuery(title, artist)`；`OnlineLyricsHelper` 補齊歌手複檢、加入歌手不匹配扣分並於首輪未命中後啟用強制雙匹配的 `±45s` 寬時長複檢 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-115` | `CoverRollStore` 僅預留 `manual_locked` 欄位但未接通手動封面選取與顯示鏈路 | `3.33.124` | 新增 `setManualCover()`／`clearManualCover()` 與 `MetadataHelper.decodeManualCoverUri()`（`RGB_565` 降採樣），接通 `ACTION_OPEN_DOCUMENT`／`ACTION_GET_CONTENT` 選圖並置為 Priority 1 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-114` | 影片網站下載音訊缺少或帶雜詞標籤，導致無法精準搜尋歌詞 | `3.33.124` | 新增 `TrackMetaOverrideStore` 本地 SQLite 覆寫層（不動原檔），支援雜詞清洗、互換歌名／歌手與聯動重搜歌詞；長按清單改為雙選項菜單 | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-113` | 歌詞切行時全量遍歷 200+ 行 View 造成主執行緒多餘開銷 | `3.33.123` | 抽出 `MainActivity.applyLyricRowStyle()`，新增 `refreshActiveLyricRows(prevIdx, curIdx)`；一般播放切行僅更新前後 2 行 View（暴走模式／空狀態維持全量刷新） | 待構建與實機驗收 | 靜態源碼修改與大括號配平檢查 |
| `FIX-112` | 專輯轉盤與歌詞掃光固定 `33ms` 節流與 60 Hz vsync 產生拍頻抖動 | `3.33.123` | `LclSyncTurntableView` 新增 `minFrameIntervalMs`／`setCarLiteMode(boolean)`（車機輕量模式 `30ms`、一般模式 `15ms`），並於 `refreshUiRuntimeFlags()` 與開關回呼即時同步；`EvaLyricTextView.sweepAnimator` 改為 `30ms` | 待構建與實機驗收 | 靜態源碼修改與呼叫點檢查 |
| `FIX-111` | Debug CI 仍覆寫全域 gradle 版本且缺乏雙包實質校驗 | `3.33.122` | `build-apk.yml` 移除 `gradle-version` 覆寫並對齊 `release.yml` Wrapper 校驗；新增 `aapt2`、`apksigner`、`sha256sum`、`FULL` 包 `verify-archive.py` 與 `CARLITE` 列表級隔離斷言 | 待 CI 執行 | Workflow 靜態修改；遠端 Actions 尚未執行 |
| `FIX-110` | 進度軌聲紋條與準星線視覺雜亂且遺留 `waveHeights` 死代碼 | `3.33.122` | `SEEK_TACTICAL_WAVE`（聲紋條）→ `SEEK_SYNC_CELL_GRID`（同步格），`SEEK_LASER_RETICLE`（準星線）→ `SEEK_DUAL_FIBER`（雙軌）；同步更新滑塊與標籤並刪除 `waveHeights`／`ensureWaveHeights()` | 待構建與實機驗收 | 靜態源碼修改與舊標識符零殘留檢查 |
| `FIX-109` | Debug CI 使用系統 `gradle` 而非倉庫內建 `./gradlew` | `3.33.121` | `build-apk.yml` 改用 `chmod +x gradlew && ./gradlew assembleFullDebug assembleCarLiteDebug --no-daemon` | 待 CI 執行 | Workflow 靜態修改 |
| `FIX-108` | 遺留 `SpectrumVisualizerView` 在 `isFloat=true` 下長期隱藏卻仍於切歌觸發 `33ms` 空轉 | `3.33.121` | 徹底刪除 `EvaThemeViews.SpectrumVisualizerView`（171 行）與 `MainActivity` 全部 9 處 `spectrumView` 死引用 | 待構建與實機驗收 | 靜態源碼修改與零殘留檢查 |
| `FIX-107` | `350ms` UI ticker 每輪重複查詢暴走／動畫 SQLite 配置 | `3.33.120` | 增加 Activity 內運行設定快取，於 `onResume()`、設定變更後刷新；Ticker 只讀快取值 | 待構建與實機驗收 | 源碼修改；需實機確認畫面模式即時同步 |
| `FIX-106` | Debug CI 仍上傳舊單 APK 路徑 | `3.33.120` | 改為分別構建並上傳 `app-full-debug.apk` 與 `app-carLite-debug.apk`；`verify-release.sh` 無參數時檢查兩個 Release APK，保留顯式路徑參數並強制比對既有正式證書 SHA-256 | 待 CI 執行 | Workflow／Shell 腳本靜態修改；遠端 Actions 與實際 APK 驗簽未執行 |
| `FIX-105` | 播放歷史查詢後加一可能形成競態，資料庫升級策略會 DROP 歷史表 | `3.33.120` | `recordListen()` 將查詢與 upsert 收入同一 SQLite 事務；`PlaybackHistoryStore` 與 `ScanCacheStore` 升級時不再 DROP 表，未來採增量遷移 | 待構建與實機驗收 | 源碼修改；未執行併發壓測／資料庫升級測試 |
| `FIX-104` | `manual_locked` 記錄先經檔案大小／時間／模式驗證，可能被自動失效 | `3.33.120` | `isRecordValidFor()` 優先保護已鎖定記錄；自動 `saveIfNotLocked()` 保留既有鎖定資料。手動封面選取 UI／URI 顯示鏈路尚未實作，本 FIX 只保護既存鎖定記錄 | 部分修復／待功能規格確認 | 源碼欄位與呼叫路徑靜態檢查；手動封面端到端流程未建立 |
| `FIX-103` | 批量歌詞檢索讀取完整 TrackMeta，額外探測封面與音訊規格 | `3.33.120` | 新增 `LyricsLookupMeta` 輕量入口，只讀標題、歌手與時長，不解碼封面、不建立 `MediaExtractor` | 待構建與實機驗收 | 源碼修改；需對 MP3／FLAC／無標籤檔案回歸 |
| `FIX-102` | 目錄不可讀或 `listFiles()` 失敗仍可能被視為完整掃描並清理快取 | `3.33.120` | 新增 `traversalComplete`；遇到不可讀目錄、列舉失敗、深度／曲目上限時禁止 `pruneStaleInRoots()` | 待構建與實機驗收 | 源碼修改；需 USB 拔插與權限異常實測 |
| `FIX-101` | Activity 恢復前台時仍可能啟動 `View.GONE` 頻譜的 33ms 回呼 | `3.33.120` | 抽取 `syncSpectrumPlayback()`，`updatePlayStateUI()` 與 `onResume()` 共用可見性與動畫開關判斷 | 待構建與實機驗收 | 源碼修改；需 API 22 前後台／顯示狀態測試 |
| `FIX-100` | 曲目顯示封面解析及 service 封面決策可能在主線程執行 SQLite／Bitmap 工作 | `3.33.120` | `onTrackChanged()` 與同曲刷新將封面解析、抽籤和檔案資訊放入既有 `ioExecutor`；Service override 寫入改走 `metaExecutor` | 待構建與實機驗收 | 源碼調用鏈靜態檢查；需切歌掉幀與通知封面回歸 |
| `FIX-99` | 快速切歌時較舊的異步元資料／歌詞結果可能覆蓋新曲目 | `3.33.120` | 捕獲不可變 `targetPath` 並使用 `trackGeneration`／`displayCoverGeneration` 驗證 UI 回調 | 待構建與實機驗收 | 源碼修改；需故意製造 A/B/C 異步完成亂序實測 |
| `FIX-98` | 播放計時器與有效聆聽統計 Runnable 缺少完整啟停閉環 | `3.33.120` | 新增 `startPlaybackTickers()`／`stopPlaybackTickers()`；串接自動播放、手動恢復、焦點恢復與單曲循環，暫停／停止／釋放時移除回呼並重置時間基準 | 待構建與實機驗收 | 源碼調用鏈檢查；需驗證 ≥30s／≥50% 門檻與暫停時間不累計 |
| `FIX-97` | 前台轉盤 `MagiDiscView` 全螢幕尺寸 120Hz 無節流重繪、歌詞掃光無節流與 `uiTicker` 暫停空刷 | `3.33.119` | 轉盤改為局部髒矩形 `invalidate()` + `33ms` 節流、`sweepAnimator` 加 `33ms` 節流、`syncProgressAndLyrics()` 補齊髒值比對，並移除 `PlayerService.onCreate()` 殘留排程 | 等待使用者回饋 | 全量源碼審查定位（`EvaThemeViews.java:1047/1929`、`MainActivity.java:5270`）；待實機 3C 複測 |
| `FIX-96` | `spectrumView` 已設 `View.GONE` 隱藏，播歌時仍持續空轉 `33ms` 刷幀 | `3.33.119` | `MainActivity.updatePlayStateUI()` 僅在 `spectrumView.getVisibility() == View.VISIBLE` 時呼叫 `setPlaying()`，否則立即 `stopImmediately()` | 等待使用者回饋 | 全量源碼審查定位（`MainActivity.java:2726/2754/4774`）；待實機複測 |
| `FIX-95` | 全域檢索完成後僅刷新瀏覽清單、未自動去重加入當前播放序列 | `3.33.116` | `MainActivity.executeUnifiedScan()`（`mode == 0`）完成後以 `svcQueue` 與排除集合先行去重，僅將新曲透過 `ACTION_APPEND_QUEUE` 追加至播放序列（服務端 `appendToQueue()` 二次兜底去重），並回報剔除重複數 | 已修復 | 實機回報與源碼定位（`MainActivity.java:4314-4337`）；待實機複測 |
| `FIX-94` | 橫屏暴走遮罩左右黃塊外沿與狀態欄時間／電量參考邊界未齊平 | `3.33.113` | 橫屏外邊距收至 `16dp` 對齊狀態欄安全區邊界，並顯式以 `(leftCx + rightCx) / 2` 居中所有中央元素 | 已修復 | 實機截圖定位（`1000211430.jpg`）；待實機複測 |
| `FIX-93` | 橫屏暴走確認遮罩中確認框與頂部「非常事態」未共軸且左右警報塊偏遠 | `3.33.112` | 新增 `getSafeCenterX()` 像素級鎖定確認框與橫幅中軸，並以 `drawWarningBandSpan()` 將左右黃色「警報」條對稱鋪滿至螢幕兩端 | 已修復 | 實機截圖定位（`1000211418.jpg`）；待實機複測 |
| `FIX-92` | 橫屏暴走確認遮罩底層透字且左右警報塊未與橫幅居中對齊 | `3.33.111` | `EvaEmergencyAlertBackdropView` 背景 alpha 提至 `246` 防透字，橫屏左右「警報」塊改與中央「非常事態」橫幅共用垂直中線 `banCy` 對齊 | 已修復 | 實機截圖定位（`1000211415.jpg`）；待實機複測 |
| `FIX-91` | 開啟設定頁、序列頁或精選頁時切換橫豎屏導致抽屜寬度錯亂 | `3.33.111` | `onConfigurationChanged()` 先以 `newConfig.screenWidthDp` 即時重算，再於 `rootFrame.post()` 用真實窗口寬度二次校正，加上 `0.94*screenW` 上限與動畫歸零 | 已修復 | 實機截圖定位（`1000211412.jpg`、`1000211413.jpg`）；待實機旋轉複測 |
| `FIX-90` | 方易通（FYT/SYU）車機後台方向盤切歌無反應（免 Root 原生修復） | `3.33.109` | 於 `PlayerService`（`:playback`）動態註冊 `ACTION_MEDIA_BUTTON` 接收器（`priority=999`，API 33+ 使用 `RECEIVER_EXPORTED`）接住 `com.syu.ms` 非有序廣播，抽取共用 `handleMediaKeyCode()` 並統一 `350ms` 同鍵防抖（含 `PLAY_ONLY`/`PAUSE_ONLY`） | 已修復 | 車機實機日誌驗收通過（`1000211408.jpg`：`[DynMBR] onReceive key=88 act=1 rep=0 ordered=false` 後 27ms 切歌輸出） |
| `FIX-89` | 手機播放狀態下關閉 App 後長按桌面圖示自動播放音樂 | `3.33.108` | `BootResumeReceiver` 新增 `elapsedRealtime() <= 5 分鐘` 與同次開機單次觸發防護（`BOOT_COUNT`/開機時間戳），攔截系統延遲補發的 `BOOT_COMPLETED` | 已修復 | 手機實機驗收通過（長按桌面圖示不再自動播放） |
| `FIX-88` | 分屏模式下底部紅色切角邊框停留在固定比例（`0.784h`/`0.758h`）導致進度條出框 | `3.33.106` | `MagiHudBackgroundView` 新增 `setDockBounds()` 隨 `bottomPanel` 動態跟隨居中，並收緊 `ultraShortSplit` 底框至 `74dp` | 已修復 | 實機截圖驗收通過（`1000211347.jpg`、`1000211350.jpg`、`1000211369.jpg`） |
| `FIX-87` | 分屏下 `midPanel` 撞頂徽標、`rightPanel` 歌詞壓到進度條且狀態欄被裁 | `3.33.106` | 嚴格夾緊 `rightPanel` 底界不超過 `pDockTop - 6dp`；`ultraShortSplit` 隱藏 `midPanel` 與背景中線並改為右側全高歌詞 | 已修復 | 實機截圖驗收通過（`1000211369.jpg`） |
| `FIX-86` | 分屏上半屏／窄橫屏誤用橫屏單行底欄導致按鈕重疊 | `3.33.106` | `ProportionalHudLayer` 新增 `LayoutModeListener` 依真實視窗寬高切換佈局，`compactSplit`/`ultraShortSplit` 優雅降級為三鍵精簡底欄 | 已修復 | 實機截圖驗收通過（`1000211350.jpg`、`1000211369.jpg`） |
| `FIX-85` | 狀態欄與手勢導航欄被黑底與系統遮罩裁切，無法聯動封面模糊 | `3.33.102` | `applySystemBarsPreference()` 常駐透明與 edge-to-edge，`hudBg`／`ProportionalHudLayer`／抽屜套用安全區避讓，並補齊 Mate XT 折疊分支與主題硬編碼清理 | 已修復 | 實機驗收通過（OriginOS 15 / Android 15） |
| `FIX-84` | 播放最近／常聽／精選臨時列表時覆寫磁碟持久化出擊序列 | `3.33.101` | `PlayerService.playAt()` 與 `removeFromQueue()` 加上 `!playingTempList` 防護，禁止臨時隊列覆蓋 `saved_queue_json` | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-83` | 精選檔案「最近」／「常聽」點擊直接切歌而未顯示歌曲列表 | `3.33.101` | 新增 `favViewMode`（`0/1/2`）於抽屜內切換檢視、支援搜尋／點選播放與廣播刷新，檢視歷史時隱藏「抹除」按鈕 | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-82` | 豎屏切回橫屏時歌詞行殘留置中與 `WRAP_CONTENT` 寬度 | `3.33.100` | `refreshActiveLyricStyle()` 統一於每次刷新重置非豎屏高亮行的 `width` 與 `gravity` | 已修復 | 實機驗收通過 |
| `FIX-81` | 橫屏切豎屏時空態歌詞提示與「同步歌詞」按鈕錯位 | `3.33.100` | `refreshActiveLyricStyle()` 支援 `empty_lyrics_wrap` 容器同步更新對齊，豎屏左右 padding 對稱化 | 已修復 | 實機驗收通過 |
| `FIX-80` | 搜尋欄、空態「同步歌詞」按鈕與抽屜高亮殘留硬編碼紫／綠色 | `3.33.100` | 新增 `getUnitAccentColor()` 等配色助手與 `applySearchBarTheme()` 統一聯動 | 已修復 | 實機驗收通過 |
| `FIX-79` | 無歌詞狀態開啟搜尋框後切歌仍殘留顯示與舊關鍵詞 | `3.33.100` | `onTrackChanged()` 收起 `searchBarRow`、清空失焦並收起軟鍵盤 | 已修復 | 實機驗收通過 |
| `FIX-78` | EVA-02 紅蓮與 EVA-00 蒼藍下歌詞卡拉 OK 掃光及唱片內圈弧殘留綠色 | `3.33.100` | 新增 `getUnitLyricSweepColor()` 並同步修正 `RotatingDiscView` 內圈弧、封面邊框與脈衝顏色 | 已修復 | 實機驗收通過 |
| `FIX-77` | 切換主題後進度軌首個按鈕點擊 Toast 仍顯示啟動時舊文案 | `3.33.98` | Toast 改讀即時按鈕文字 `seekBtns[idx].getText()` | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-76` | 設定頁歌詞同步偏移在切歌後仍顯示上一首數值與按鈕高亮 | `3.33.98` | 新增 `settingsOffsetRefresher` 並於開啟設定、切歌、載入歌詞、調整偏移與刪除偏移歌詞後統一刷新 UI | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-75` | `CoverRollStore` 未啟用 WAL 模式，雙進程併發寫入可能觸發鎖競爭 | `3.33.96` | `onConfigure()` 安全啟用 `enableWriteAheadLogging()` | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-74` | `cover_config` 反向鏡像 `.commit()` 及 UI 狀態混寫 `lclsound_prefs` 可能覆蓋 `:playback` 進度 | `3.33.96` | 分離 `lclsound_ui_prefs` 並移除反向鏡像寫入 | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-73` | 主進程直接 `clearFavorites()` 與 `:playback` 快照不一致存在復活風險 | `3.33.96` | 新增 `ACTION_CLEAR_FAVS` 交由 `:playback` 統一清空並廣播 | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-72` | 設定頁其餘 14 項偏好仍存於 `MODE_PRIVATE` SharedPreferences 存在雙進程覆蓋風險 | `3.33.95` | 統一遷入 `CoverRollStore` 既有 `cover_config` 鍵值表，`-1` 哨兵值一次性遷移並同步 `commit()` 鏡像 | 已修復 | 靜態檢查通過；待實機驗收 |
| `FIX-30` | 修復日誌 `FIX-28` / `FIX-27` 倒序錯位 | `3.33.60` | 調整 `magi_archive.json` `fixes` 陣列為嚴格倒序排列 | 已修復 | V60 歸檔審查 |
| `FIX-28` | 死海文書旋轉螢幕時自動收合閱讀卡 | `3.33.54` | 新增靜態 `sExpandedStory` 於 `onOrientationChanged()` 後自動恢復展開 | 已修復 | 用戶實機確認通過 |
| `FIX-27` | 橫屏 `CLASSIFIED FILE 02` 底部「特別備註」截斷無法下拉 | `3.33.54` | 修正 `chromeH` 計算誤差、補 `10dp` 底距並於抵邊時釋放觸摸給外層 `ScrollView` | 已修復 | 用戶實機確認通過 |
| `FIX-26` | 非常事態確認框豎屏底部白條（OriginOS 15） | `3.33.51` | 重構為 Activity 內建 `FrameLayout` Overlay 覆蓋層 | 已修復 | 用戶實機確認通過 |
| `FIX-25` | 非常事態彈窗豎屏底部白色導航條深度修復（Dialog 方案） | `3.33.50` | 調整視窗旗標與 `navigationBarContrastEnforced`，未根治後改由 `FIX-26` 解決 | 已由 FIX-26 取代 | 用戶實機截圖 |
| `FIX-24` | 隱藏故事展開高度動態滿版與頂端對齊 | `3.33.48` | 動態計算 `storyScroll` 滿版高度並延遲對齊置頂 | 已修復 | 用戶實機確認通過 |
| `FIX-23` | 長按歌詞兩秒銷毀確認接入非常事態警告 | `3.33.47` | 移除最後一處 `AlertDialog`，統一改用 `showEvaEmergencyConfirmDialog` | 已修復 | 用戶實機確認通過 |
| `FIX-22` | 出擊序列與精選檔案追蹤同步自動定位 | `3.33.47` | 新增 `scrollListViewToPosition()` 與精選檔案追蹤同步按鈕 | 已修復 | 用戶實機確認通過 |
| `FIX-21` | 非常事態與死海文書彈窗底部白色導航條 | `3.33.47` | 新增 `applyDialogSystemBars()`；非常事態白條後續由 `FIX-26` 根治 | 部分修復（白條後續由 FIX-26 根治） | 用戶實機反饋 |
| `FIX-29` | 豎屏非常事態警告未鋪滿底部系統導航條 | `3.33.57` | `emergencyOverlay` 顯示期間暫時切換透明系統欄、關閉對比度強制並啟用 `LAYOUT_HIDE_NAVIGATION` / `setDecorFitsSystemWindows(false)`，關閉時自動還原 | 已修復 | 用戶實機確認通過 + V57 源碼 |
| `FIX-20` | Android 10+ 手勢導航列透出封面模糊背景 | `3.33.43` | 恢復 `setNavigationBarContrastEnforced(true)`，保留 `COLOR_BG_OLED` 導航欄顏色；待目標設備實測 | 待構建/實測 | 用戶實機截圖 + V42 源碼審查 |
| `FIX-19` | 低功耗模糊背景底部漸變 Shader Alpha 被 washPaint 污染 | `3.33.42` | 新增獨立 `bottomScrimPaint` 並固定 Alpha=255，避免 washPaint Alpha=56 污染 Shader | 待構建/實測 | V42 源碼 ZIP |
| FIX-01 | `START_STICKY` 重建收到 `null Intent` 不恢复播放 | `3.33.36` | `onStartCommand()` 分支处理 `intent == null`，结合持久化 `user_paused` 与可读性检查恢复 | 已修复（待实测） | 当前源码 |
| FIX-02 | 永久失焦后可能误恢复 / 短暂失焦竞态 | `3.33.36` | `AUDIOFOCUS_LOSS` 持久化 `userPaused = true` 并清空 `focusPaused`；`GAIN` 防重复 `start()` | 已修复（待实测） | 当前源码 |
| FIX-03 | 拔出 U 盘销毁 `mediaSession` 且未按挂载前缀隔离 | `3.33.36` | `isPathUnderMount()` 隔离多存储，保留 `mediaSession`，重插有限重试（4×1.5s） | 已修复（待实测） | 当前源码 |
| FIX-04 | `MediaPlayer` 异步回调无代次校验、快速切歌竞态 | `3.33.36` | 增加 `MP_IDLE`–`MP_ERROR` 状态与 `playerGeneration` 代次令牌 | 已修复（待实测） | 当前源码 |
| FIX-05 | 关键 Receiver/Service 静默吞异常 | `3.33.36` | 统一接入 `PlaybackPrefs.appendLifecycleLog()`（32KB 上限） | 已修复（待实测） | 当前源码 |
| FIX-06 | 死海文書生命週期開關關閉 App 後自動關閉 | `3.33.36` | `setLifecycleLogEnabled()` 改用同步 `.commit()` | 已修复（待实测） | 当前源码 |
| FIX-07 | 橫屏死海文書閱覽彈窗被版本履歷卡死無法滾動 | `3.33.36` | 版本履歷與生命週期記錄合併至同一 `ScrollView` 並限高 | 已修复（待实测） | 当前源码 |
| FIX-08 | 緊急確認框不跟隨外部系統狀態欄設定 | `3.33.36` | `showEvaEmergencyConfirmDialog()` 動態套用 `isShowStatusBar()` | 已修复（待实测） | 当前源码 |
| FIX-09 | V34 批量同調下載 3 處符號錯誤 | `3.33.35` | 修正為 `isEnableLrcLib()`、`res.lyrics`、`parseMemoryLrc()` | 已修复（已被当前源码保留） | 用户构建日志 + 当前源码 |
| FIX-10 | V32 3 處 Java 編譯錯誤 | `3.33.33` | 修復靜態內部類作用域、補 `Drawable` import、`ChamferButtonDrawable` 4 參呼叫 | 已修复（已被当前源码保留） | 源码内嵌履历 + 当前源码 |
| FIX-11 | 豎屏底塢梯形過高 + SeekBar 填充不可見 | `3.33.34` | 收窄並拉直為對稱 45° 切角；`setLevel` 移至 `setProgressDrawable` 之後 | 已修复（已被当前源码保留） | 当前源码 |
| FIX-12 | 暴走模式無歌詞樣式 / 旋轉丟轉盤 / 歌詞對齊異常 | `3.33.30`–`3.33.31` | 修正高亮索引、取消轉盤動畫殘留、動態半屏留白居中滾動 | 已修复（已被当前源码保留） | 源码内嵌履历 + 当前源码 |
| FIX-13 | 黑胶转盘显示问题（`1.1_disc_fix`） | `1.1.0` | 对应 `DriveMusic_1.1_disc_fix_github.zip`，具体修复细节未恢复 | 待核实 / 已被后续实现替代 | 用户历史记录 + 归档 ZIP |
| FIX-14 | NetEase 在线歌词早期修正（`1.0_NetEase_fixed`） | `1.0.0` | 对应 `DriveMusic_1.0_NetEase_fixed_github.zip`，具体修复细节未恢复 | 待核实 / 已被后续实现替代 | 归档 ZIP |
| FIX-15 | 重开 App 暂停状态下关闭后 `出擊序列` 被空列表覆写清空 | `3.33.37` | `PlayerService.onCreate()` 预加载队列；新增 `persistMainQueueIfPresent()` 禁止生命周期回调写回空队列 | 已修复（待实测） | 用户实测反馈 + 当前源码 |

| `FIX-16` | `3.33.40` | 低功耗模糊底底部与导航栏存在色彩断层 | 改为 82%–100% 四段平滑渐变至完全不透明 `COLOR_BG_OLED` 并缓存 Shader | 待构建/实测 |
| `FIX-17` | `3.33.40` | 死海文書内部标签/卡片/底部按钮点击闪紫底 | 补全剩余 6 处 `ChamferButtonDrawable` 的 `stateful = false` | 待构建/实测 |
| `FIX-18` | `3.33.41` | Android 15 手势导航条与浅色模糊底色带不一致 | API 29+ 关闭系统对比度遮罩、`78%→94%` 收口至 `COLOR_BG_OLED`、统一悬浮主题底色 | 待构建/实测 |
| `FIX-28` | 死海文書旋轉螢幕時自動收合閱讀卡 | `3.33.54` | 新增靜態 `sExpandedStory` 跨 `onOrientationChanged()` 保持展開卡並置頂 | 已修復 | V54 實機測試通過 |
| `FIX-27` | 橫屏 `CLASSIFIED FILE 02` 底部截斷且拉不動 | `3.33.54` | `post()` 後計算真實 `chromeH`、補底距、抵邊釋放觸摸攔截交由外層滾動 | 已修復 | V54 實機測試通過 |
| `FIX-26` | OriginOS 15 豎屏非常事態彈窗底部白條 | `3.33.51` | 改為 `MainActivity.rootFrame` 內建 `FrameLayout` Overlay 並處理 `WindowInsets` | 已修復 | V51 實機測試通過 |
| `FIX-31` | `3.33.72` | 轉盤外環與內弧整圈回繞跳幀 | 拆分封面與外弧/刻度/內弧獨立相位並預計算 `cos/sin` 刻度表 | 已修復 | V72 驗證通過 |
| `FIX-32` | `3.33.72` | 第 7–9 張故事卡上鎖與解鎖樣式不一致 | 統一 `LOCK → 🔒`、背景色、邊框、圓角與箭頭色對齊 `LOG-04` | 已修復 | V72 驗證通過 |
| `FIX-33` | `3.33.72` | `DeadSeaScrollsDialog.java` 3 處缺失右括號編譯錯誤 | 修正第 3126 / 3284 / 3442 行 `false); → false));` | 已修復 | V72 編譯驗證通過 |
| `FIX-34` | `3.33.73` | 跨進程 `SharedPreferences` 收藏讀寫衝突（H2） | 保留 `:playback` 獨立進程，收藏寫入收口至 `PlayerService` 並透過 `ACTION_STATE` 同步 | 已修復 | 靜態審查 |
| `FIX-35` | `3.33.73` | 未啟用的 `MAGI Launcher` 導出接收器攻擊面 | 刪除 `LauncherControlReceiver`、Manifest 註冊與心跳廣播 | 已修復 | 靜態審查 |
| `FIX-36` | `3.33.74` | 檔案庫掃描缺乏真實逐曲進度、任務並發與隊列回執確認 | 單一 `scanExecutor` 保證掃描工作不並發＋`scanGeneration` 防過期 UI 回調＋`ACTION_QUEUE_RESULT`（`reqId`／實際 `addedCount`）回執 | 已修復 | 訓練員確認 V74 驗收通過 |
| `FIX-37` | `3.33.74` | 豎屏狀態欄「內嵌影像」右側愛心垂直基線錯位 | 關閉 `baselineAligned` 與 `includeFontPadding`，改用矢量 `ImageView` 與 `6dp` 統一間距 | 已修復 | V74 靜態源碼檢查 |
| `FIX-38` | `3.33.74` | 右上角 `nerv_asuka_logo` 邊緣鋸齒、白邊與底字未清除 | 由 `1200×1210` 原圖重摳、掏空 `E/R/V`、去底字平滑降採樣至 `420×393` q94 | 已修復 | V74 靜態對比預覽 |
| `FIX-39` | `3.33.75` | 出擊序列搜尋僅比對標題且目前曲目被隱藏時追蹤同步失效 | 整合 `ScanCacheStore` 支援曲名／歌手／專輯／檔名搜尋、補齊計數與清除鈕，隱藏時自動清篩選定位 | 已修復 | V76 迭代自動收口 |
| `FIX-40` | `3.33.78` | 開啟睡眠定時後每秒觸發專輯頁與播放列表無謂重繪 | 拆分獨立輕量廣播 ACTION_SLEEP_STATE 與 sleepStateReceiver，倒數期間僅更新活動限界面板與迷你角標，不觸發任何專輯頁動效或列表刷新。 | 已修復 | 訓練員實測確認 V78–V80 驗收通過 |
| `FIX-41` | `3.33.78` | 非常事態警告提示框整張卡片點擊變紫 | 卡片背景顯式傳入第 5 參數 stateful=false，保留攔截穿透點擊的同時僅允許「作戦中止」與確認執行兩個按鈕響應按壓變色。 | 已修復 | 訓練員實測確認 V78–V80 驗收通過 |
| `FIX-42` | `3.33.79` | 故事模組卡片間距不一（#4 與 #5 之間雙倍間距 16dp）且正文字號過小 | 全部 9 篇卡片統一 topMargin=0 / bottomMargin=10dp、內邊距 (12,10,12,10)dp、正文行距 4.0f dp、備註行距 3.2f dp，字號放大為豎屏 12.0f / 橫屏 11.2f。 | 已修復 | 訓練員實測確認 V78–V80 驗收通過 |
| `FIX-43` | `3.33.81` | Android 5.1.1 (API 22) 車機點擊圖示啟動即閃退（NoSuchMethodError: LinearLayout.getGravity()） | 新增欄位 lyricRowsGravity 記錄 lyricRows 當前 gravity（初始化為 Gravity.TOP \| Gravity.LEFT），於 updateLyricScrollSpacers() 改為比對快取欄位後再呼叫 setGravity(targetGrav)。 | 已修復 | 訓練員於 Android 5.1.1 (API 22) x86 實車複測確認已正常進入主介面，首屏不再閃退（白龍娘已蓋章關閉 FIX-43）。 |
| `FIX-44` | `3.33.82` | 橫屏非常事態警告窗開啟「顯示系統狀態欄」時頂部橫幅被狀態欄遮擋 | 為 EvaEmergencyAlertBackdropView 新增 setSafeInsets(top, bottom, left, right)，底色維持全屏鋪滿而前景警戒條、非常事態橫幅、MAGI 節點與底部蜂巢依 safe insets 排版；開啟狀態欄且 topInset 為 0 時以系統資源高度兜底。 | 已修復 | 訓練員實測確認通過。 |
| `FIX-45` | `3.33.82` | 設定頁 SECTOR 05 // 死海文書展開後「閱覽卷宗」「銷毀記錄」框體遺失與文字顯示異常 | 補齊統一排版屬性、加粗描邊至 dp(1.4f)、停用 API 21+ stateListAnimator，並於展開回調呼叫 requestLayout()/invalidate()；車機模式按鈕高度調至 dp(40)。 | 已修復 | 訓練員實測確認通過。 |
| `FIX-46` | `3.33.82` | 音樂後台播放時實體上一首/下一首物理按鍵不生效 | 補齊 setMediaButtonReceiver(PendingIntent)（僅此媒體鍵 PendingIntent 於 API 31+ 使用 FLAG_MUTABLE，API < 31 為 0，通知欄按鈕維持不變）、重寫 onMediaButtonEvent(Intent) 並在 repeatCount != 0 時直接 return true 防止交給 super 觸發長按連跳、初始化時同步 PlaybackState，並於 API < 23 註冊舊版 AudioManager 媒體鍵接收器（onDestroy 反註冊）。 | 已修復 | V82 實車後台實體按鍵仍無反應；V83 追加獲焦點時重申所有權與生命週期診斷日誌（FIX-50）。 |
| `FIX-47` | `3.33.82` | 車機橫屏（1024×600 低密度）設定頁、死海文書與主介面小字偏小發糊 | 新增 isLowResCarHeadUnit() 條件（僅橫屏且 API <= 22 或 density <= 1.25 && width <= 1280），設定頁統一 +2sp、死海文書小字 +2sp/其餘 +1.5sp、主介面小標籤 +1.5~2sp，並加寬車機抽屜；Android 15 手機維持原樣。 | 已修復 | 訓練員實測確認通過。 |
| `FIX-48` | `3.33.83` | 設定頁 SECTOR 01–05 展開後子選項排版與底色不統一 | 統一頭部 (12,9,12,9)dp / topMargin=8dp，展開容器統一 Color.rgb(15,13,26) 與 padding (12,8,12,10)dp。 | 已修復 | 靜態檢查通過；待雙端展開檢查視覺一致性。 |
| `FIX-49` | `3.33.83` | 橫屏暴走模式歌詞背景條左側紅線影響專輯封面轉盤 | 為 SlantedLyricBarDrawable 新增 showLeftBar 參數，橫屏暴走模式傳入 false 僅保留淡紅漸層底；豎屏保持不變。 | 已修復 | 靜態檢查通過；待橫屏暴走模式實車複測。 |
| `FIX-50` | `3.33.83` | V82 實車後台播放時實體媒體鍵仍無反應（重申所有權＋診斷追蹤） | 新增 claimMediaButtonOwnership() 於焦點授權成功時重申 MediaSession 活躍與 API < 23 舊接收器；並在既有生命週期日誌開關下記錄按鍵事件與來源。 | 已修復 | 靜態檢查通過；待開啟「15 // 生命週期記錄寫入」後實車按鍵複測。 |
| `FIX-51` | `3.33.83` | 切歌準備期間播放按鈕閃爍 ❚❚ → ▶ → ❚❚ | 新增 pendingPlay 標記並保留 isPlaying() 真實狀態，僅在 sendState() 廣播 playing 時於 pendingPlay && MP_PREPARING 期間維持 true。 | 已修復 | 靜態檢查通過；待雙端連切歌曲複測。 |
| `FIX-52` | `3.33.84` | 橫屏非常事態警告窗卡片遮擋 MAGI 三機驗證條 | 依據背景層 getHeaderBottomPx()/getFooterTopPx() 將卡片精準置中於安全中帶（超矮橫屏同步收緊橫幅/蜂巢高度與卡片垂直內邊距），優先保證三機條不被遮擋。 | 已修復 | 靜態檢查通過；待 Android 15 手機橫屏與 API 22 車機 1024×600 雙端複測。 |
| `FIX-53` | `3.33.84` | 不關閉警告窗直接切換橫豎屏時確認卡片寬度溢出切邊 | 新增 updateEmergencyCardLayout() 並於 onConfigurationChanged()、onLayoutChange 與 insets 回調中動態重算寬度（含左右 inset 限制）與垂直位置。 | 已修復 | 靜態檢查通過；待手機開啟警告窗雙向旋轉複測。 |
| `FIX-54` | `3.33.85` | 移除多餘的「◀ 返回轉盤」膠囊按鈕 | 完全移除 btnBackToDisc 建立與顯隱邏輯，保留點擊歌詞區返回轉盤。 | 已修復 | 靜態檢查通過，全倉已無 btnBackToDisc 殘留；待手機豎屏複測。 |
| `FIX-55` | `3.33.85` | 豎屏展開歌詞時無歌詞空態與懸浮主題文字偏左 | 在 isPortraitUi 為 true 時統一使用 Gravity.CENTER 居中，橫屏維持原有對齊方式。 | 已修復 | 靜態檢查通過；待豎屏展開歌詞複測。 |
| FIX-56 | 3.33.86 | 等待使用者回饋 | 修正設定抽屜同步偏移按鈕固定高亮 +0.5s 問題 | 移除 +0.5s 寫死高亮，改依 currentLyricOffsetMs 動態高亮（預設 0.0s） |
| FIX-57 | 3.33.86 | 等待使用者回饋 | 調整主介面信號來源遙測行順序為「影像來源 · LRC」 | 由「LRC · 影像來源」改為「影像來源 · LRC」，使偏移時間緊貼 LRC 後方顯示 |

## 3.33.88 (`33388`) — 2026-12-21
- **FIX-58**（已修復）：移除 `FORCE_NERV` 資料庫失敗時的隨機封面降級，改用固定預設索引 0（`default_cover_07`）維持跨進程一致性。
- **FIX-59**（已修復）：台詞快取識別鍵升級為 `path|fileSize|lastModified|mode|presetIdx` 並移至 `applyLyrics()` 之後呼叫，避免同曲切換模式後文案錯配。
- **FIX-60**（已修復）：`resolveDisplayCover()` 對無封面歌曲改呼叫持久化 `resolveStableDefaultCover()`（失敗時固定回退 `default_cover_07`），避免刷新或重啟時換圖。

## 3.33.89 (`33389`) — 2026-12-21
- **FIX-61**（已修復）：`PlaybackPrefs` 新增輕量曲目快照並在 `MainActivity.onCreate()` 預填首幀與並行預載封面／LRC，消除重開 App 短暫閃現空態畫面。
- **FIX-62**（已修復）：無歌詞按鈕文案精簡為「同步歌詞」、配色統一為紫色細描邊並置入垂直容器居中；同步修正 `refreshActiveLyricStyle()` 豎屏左對齊覆寫問題。
- **FIX-63**（已修復）：`EVA-01 懸浮` 主題於豎屏統一居中（角色台詞獨立置於遙測行下方居中）；無歌詞空態移除重複三行資訊，改為單行「暫無同步歌詞」。

## 3.33.90 (`33390`) — 2026-12-21
- **FIX-64**（已修復）：抽出共用 `renderEmptyLyricsPanel()`，將「已銷毀偏移歌詞檔案」與亮綠六邊形「重新接入 MAGI 同步歌詞」統一為單行「已刪除偏移歌詞」與紫色細描邊「同步歌詞」按鈕。
- **FIX-65**（已修復）：歌詞內聯搜尋列「檢索」與「✕」按鈕改用 `makeThemeButtonBg` 深紫底細描邊樣式。
- **FIX-66**（已修復）：`currentLyrics.isEmpty()` 時 `effActive` 改為 `-1` 不繪製高亮條；豎屏居中歌詞列改採 `WRAP_CONTENT` 搭配內邊距，使 `SlantedLyricBarDrawable` 緊貼當前歌詞首字左側。

## 3.33.92 (`33392`) — 2026-12-21
- **FIX-67**（已修復）：`PlaybackPrefs` 新增 `last_playing`，`MainActivity.onResume()` 提前恢復 `discAnimator`，且 `triggerSyncPulse()` 僅在播放狀態由暫停轉播放時觸發。
- **FIX-68**（已修復）：將 `eggQuoteView` 動態掛載移至 `applyOrientationLayout()`，豎屏獨占 `lyricStatusRow` 下方整屏寬居中一行並啟用 `MARQUEE` 滾動。
- **FIX-69**（已修復）：將 `magi_archive.json` 的 `fixes[]` 依 `FIX-XX` 數值降序重排，使 `FIX-40` 至 `FIX-69` 正確置頂於修復日誌最上方。

## 3.33.93 (`33393`) — 2026-12-21
- **FIX-70**（已修復）：`DeadSeaScrollsDialog.java` 新增 `addFixCard()`，左側縱向顯示版本號＋狀態角標，右側標題移除重複版本號。

## 3.33.94 (`33394`) — 2026-12-21
- **FIX-71**（等待使用者回饋）：將 `orientation_mode` 與 `lifecycle_log_enabled` 遷移至 `CoverRollStore` 既有 SQLite `cover_config` 共享鍵值表並內建首次無縫遷移，消除覆蓋安裝後雙進程快照覆蓋重置問題。

### FIX-249 (3.33.189) — `btnCombat` 樣式不一致 & 液態玻璃/陶瓷偏厚偏灰
- `MainActivity.applyUiTheme()` 的 `btnCombat` 補接 `makeRingMatchedButtonDrawable()`；`EvaThemeViews` 重調 `ringStyle` 1/3 外環與播放鍵透明度及對比度，並於非經典材質下隱藏內圈經典弧線。

### FIX-250 (3.33.190) — 同步 V189 `applyCombatAndEmergencyState()` 變數作用域修復
- 補齊 `ringStyle` 與 `uiDp` 局部變數宣告，修復 V189 原始包編譯錯誤。

### FIX-251 (3.33.191) — 播放清單抽屜雙層異形套娃框與內外部控件風格分裂
- 移除內層 `drawerPanel` 重疊斜切描邊，統一置中懸浮圓角大卡並以 `makeRingMatchedChipDrawable()` 統一內部控件。

### FIX-252 (3.33.192) — 設定頁上劃方向不一致與出擊序列缺少來源條
- 非經典模式設定頁改為底部滑入／滑出，並將 `drawerSourceBanner` 移至 `plPanel` 供出擊序列與精選檔案共用。
