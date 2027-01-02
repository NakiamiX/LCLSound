# LCL Sound 架构与模块边界（V328 基线）

> 当前基线：**V328 (`3.33.328` / `33628`)** · `MainActivity.java`: **3,590 行**（较 V275 峰值 `7,251` 累计 **`-3,661`** 行）· `EvaThemeViews.java`: **1,295 行**（较 V302 `4,565` **`-3,270`** 行，已独立拆出 `MagiHudBackgroundView` / `LclSyncTurntableView` / `EvaEmergencyAlertBackdropView`）· Java 源码文件：**106 个**

## 依赖方向
```text
MainActivity (Shell / Lifecycle / 组装 / 极薄转发)
   ├── MainActivityHosts                 ──► 同包直连（19 个 Host 工厂 + syncUiRefs）
   ├── MainActivityReceivers             ──► 同包直连（5 个跨进程 BroadcastReceiver）
   ├── MainActivitySettingsHost          ──► 同包直连（SettingsDrawerViewBuilder.Host）
   ├── bridge/PlayerCommandBridge       ──► PlayerService (:playback, ACTION_* / extras)
   ├── intent/ExternalAudioIntentHandler ──► PlayerCommandBridge
   ├── cover/CoverDisplayController      ──► MetadataHelper + PlaybackPrefs + PlayerCommandBridge
   ├── cover/TrackEditDialogHelper       ──► TrackMetaOverrideStore + ManualCoverStorage
   ├── cover/ManualCoverStorage          ──► Context file I/O
   ├── lyrics/LyricsController           ──► LyricsParser + OnlineLyricsHelper + PlaybackPrefs
   ├── lyrics/OnlineLyricsCoordinator    ──► LyricsController + OnlineLyricsHelper
   ├── lyrics/LyricRowStyler             ──► EvaThemeViews + PlaybackPrefs
   ├── lyrics/ProgressLyricSyncer        ──► MainUiRefs + EvaThemeViews + LyricsParser
   ├── layout/ProportionalHudLayer       ──► ViewGroup (零 Host 独立布局层)
   ├── layout/DockLayoutHelper           ──► MainUiRefs + Dock widgets
   ├── layout/PortraitLyricsExpandHelper ──► MainUiRefs + PlaybackPrefs
   ├── layout/OrientationLayoutController ──► Window / DisplayMetrics
   ├── library/LibraryScanCoordinator    ──► LibraryScanner + ScanCacheStore
   ├── playlist/PlaylistCoordinator      ──► PlayerCommandBridge + PlaybackHistoryStore
   ├── settings/SettingsOverlayController ──► PlaybackPrefs + UiThemeSpec
   ├── update/UpdateEmergencyOverlay     ──► AppUpdateManager
   └── ui/
       ├── MainUiRefs                    ──► 共享 46 个常用主界面视图引用（buildUi 末端一次同步）
       ├── TrackChangeCoordinator        ──► MainUiRefs + MetadataHelper + LyricsParser + ATField
       ├── CombatStateApplier            ──► MainUiRefs + EvaThemeViews + PlaybackPrefs
       ├── ThemeApplier                  ──► MainUiRefs + UiThemeSpec + EvaThemeViews
       ├── SleepTimerUiHelper            ──► MainUiRefs + EvaThemeViews
       ├── EvaEmergencyConfirmDialog     ──► Dialog builder
       ├── DiscTapZoneHelper             ──► AT-Field 手势状态机
       ├── FolderDrawerViewBuilder       ──► Result 模式左侧文件夹抽屉
       ├── MidInfoPanelBuilder           ──► Result 模式中栏信息面板
       ├── LyricsPanelBuilder            ──► Result 模式右栏歌词面板
       └── BottomDockBarBuilder          ──► Result 模式底部控制栏
```

## 硬约束
- **零第三方运行时依赖**（仅 `junit:junit:4.13.2` 测试依赖）。
- 保留 `PlayerService` 的 `android:process=":playback"`、`ACTION_*` / `MediaTransportActions` 常量及 SQLite `user_paused` 状态路径。
- 不向任何 Coordinator/Controller/Helper 传递整个 `MainActivity`，统一使用窄 `Host` 接口与共享 `MainUiRefs` 纯视图容器。
- 重构期间不修改 `EvaThemeViews.java` 与 `PlayerService.java`。
