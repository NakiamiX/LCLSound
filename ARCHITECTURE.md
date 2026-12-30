# ARCHITECTURE · LCL Sound MAGI Edition (V200)

## 1. 分层与包结构
- `app/src/main/java/com/lclsound/player/`
  - `MainActivity.java`（8,139 行）：主界面、精简后的设置抽屉（`SECTOR 02` 6/7 项）、歌词/封面/队列交互与 `64ms` 恢复缓冲
  - `EvaThemeViews.java`（4,536 行）：HUD 背景、唱片转盘、液態玻璃连续扫光与 3 种 AT 力场渲染器
  - `PlayerService.java`（2,302 行）：独立 `:playback` 进程后台播放服务（使用 `WakeLockController` 与 `MediaTransportActions`）
  - `PlaybackPrefs.java`：跨进程 SQLite 共享配置（`isUserPaused()` 等关键状态）与 V200 默认值
  - `UiThemeSpec.java`：三机主题 token 契约（对齐 `0=EVA-00, 1=EVA-01, 2=EVA-02`，默认 `ID_UNIT_00`）
- **V195–V199 拆出的 10 个独立模块（645 行）**
  - `player/PlaybackStateMachine.java`（230）
  - `player/WakeLockController.java`（64）
  - `theme/RingMaterialDrawableFactory.java`（123）
  - `theme/LclPalette.java`（36）
  - `media/MediaTransportActions.java`（37）
  - `update/UpdateFlavorGuard.java`（35）
  - `data/TrackFilterHelper.java`（30）
  - `ui/PlayerFormatters.java`（28）
  - `ui/LyricsSyncHelper.java`（28）
  - `full/ui/DeadSeaScrollsTheme.java`（34）
- **风味隔离**
  - `app/src/full/`：完整版（含 `DeadSeaScrollsDialog.java` 5,829 行及 `magi_archive.json`）
  - `app/src/carLite/`：车机精简版（55 行存根 + 夜航护眼滤镜）

## 2. 架构硬约束（CI 静态门禁守护）
- 零第三方运行时依赖（仅 `testImplementation 'junit:junit:4.13.2'`）。
- `PlayerService` 必须保持 `android:process=":playback"`、`private Object audioFocusRequest;` 与 `private static final class Api26AudioFocus`。
- `PlaybackPrefs.isUserPaused()` 必须通过 SQLite `getSharedConfigBool(ctx, KEY_USER_PAUSED, false)` 读取。
- `LyricsParser.parseText(String text)` 签名保持兼容。
- `minSdk 22`、`targetSdk 28`、`compileSdk 35`、Java 8。
