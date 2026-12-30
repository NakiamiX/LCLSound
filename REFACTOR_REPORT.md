# REFACTOR_REPORT · LCL Sound V195–V200

本报告汇总 **V195–V200** 完成的增量重构、死代码清理与 V200 默认值/设置页收敛结果。全程遵守 **零第三方运行时依赖**、**`minSdk 22` / `targetSdk 28` / `compileSdk 35`**、**双风味（`full` / `carLite`）隔离** 与 **`ci-static-check.py` 硬约束**。

## 1. 原功能 → 新模块映射总表

| 阶段 | 原所在文件 / 功能 | 拆分后模块 | 行数 | 状态 |
|---|---|---|---:|---|
| Stage 1 (V195) | `PlayerService.java` 播放状态与模式流转 | `player/PlaybackStateMachine.java` | 230 | 已拆分 + 单测（9 `@Test`） |
| Stage 1 (V195) | `PlayerService.java` 原始 `PowerManager.WakeLock` 管理 | `player/WakeLockController.java` | 64 | 已拆分 + V199 替换并删死代码 |
| Stage 2 (V196) | `EvaThemeViews.java` 三机主题 ID 与 RGB 色板常量 | `theme/LclPalette.java` | 36 | 已拆分 + V200 对齐 `0/1/2` |
| Stage 2 (V196) | `EvaThemeViews.java` 唱片外圈与按键材质 Drawable 构造 | `theme/RingMaterialDrawableFactory.java` | 123 | 已拆分 + 委托调用 |
| Stage 3A (V197) | `MainActivity.java` 时长/信息格式化 | `ui/PlayerFormatters.java` | 28 | 已拆分 + 单测（3 `@Test`） |
| Stage 3A (V197) | `DeadSeaScrollsDialog.java`（`full`）档案视觉主题色 | `full/ui/DeadSeaScrollsTheme.java` | 34 | 已拆分（仅 `full` 风味） |
| Stage 3B (V198) | `PlayerService.java` 25 个 `ACTION_*` 字符串常量 | `media/MediaTransportActions.java` | 37 | 已拆分 + 全量接入 |
| Stage 3B (V198) | `MainActivity.java` 歌词偏移裁剪与同步辅助 | `ui/LyricsSyncHelper.java` | 28 | 已拆分 + V199 对齐 `±120,000 ms` + 单测（2 `@Test`） |
| Stage 3B (V198) | `AppUpdateManager.java` 发布包风味匹配校验 | `update/UpdateFlavorGuard.java` | 35 | 已拆分 + V199 替换接入 + 单测（2 `@Test`） |
| Stage 3B (V198) | `MainActivity.java` 曲库筛选条件判断 | `data/TrackFilterHelper.java` | 30 | 已拆分 + 单测（2 `@Test`） |

**合计**：拆分 **10 个独立模块 / 645 行代码**，新增/保留 **6 个 JUnit 4 测试类 / 23 条 `@Test` 用例（313 行）**。

## 2. 核心大文件现状（V200）

| 文件 | 行数 | 说明 |
|---|---:|---|
| `app/src/main/java/com/lclsound/player/MainActivity.java` | 8,139 | 主界面、设置抽屉（V200 精简）、歌词/封面/队列交互 |
| `app/src/full/java/com/lclsound/player/DeadSeaScrollsDialog.java` | 5,829 | 死海文書 13 篇叙事档案 UI（`carLite` 对应 55 行存根） |
| `app/src/main/java/com/lclsound/player/EvaThemeViews.java` | 4,536 | HUD 背景、唱片转盘与 3 种 AT 力场自定义 View |
| `app/src/main/java/com/lclsound/player/PlayerService.java` | 2,302 | `:playback` 独立播放进程服务 |

## 3. V199 死代码清理摘要
- 删除 `PlayerService.java` 中冗余的原始 `PowerManager.WakeLock wakeLock` 字段与重复获取/释放逻辑，统一走 `WakeLockController`。
- 将 `AppUpdateManager.java` 风味校验切换至 `UpdateFlavorGuard.matchesCurrentFlavor()`。
- 将 `LyricsSyncHelper` 偏移上限对齐 `PlaybackPrefs.MAX_LYRIC_OFFSET_MS`（`±120,000 ms`），并接入 `MainActivity.adjustLyricOffset()`。

## 4. V200 设置页精简与默认值对齐
- **默认值**：背景氛围 `1`（流光極光）、唱片外圈 `1`（液態玻璃）、机器主题 `0`（EVA-00 蒼藍）。
- **ID 对齐**：`LclPalette` 明确 `THEME_MAGI_2 = 0`（EVA-00）、`THEME_FLOATING_COCKPIT = 1`（EVA-01）、`THEME_MAGI_3 = 2`（EVA-02）；同步修正 `UiThemeSpec` 与 `MainActivity` 默认字段。
- **设置页合并/移除**：
  - `SECTOR 02` 从 `10項` 精简为 **`6項`（`full`）/ `7項`（`carLite`）**：移除冗余的「右上角 NERV 徽標」与「常駐 EMERGENCY 警戒條紋」；合并「背景氛圍」为单一 4 选 1（關閉/柔光/流光/網格）；合并「切歌 AT 力場」为单一 4 选 1（關閉/絕對屏障/經典力場/撕裂突破）；「夜航護眼濾鏡」仅保留在 `carLite`。
  - `SECTOR 03` 移除独立的「啟用 LRCLIB 備用詞庫」开关（自动联网搜索时内部默认开启），并重新编号 `03 // 來源狀態行`、`05 // 批量下載缺失歌詞`。
