# LCL Sound · MAGI Edition

[![Version](https://img.shields.io/badge/version-3.33.230%20(V230)-38bdf8?style=flat-square)](#版本与构建信息)
[![Android](https://img.shields.io/badge/Android-5.1%2B%20(API%2022–35)-39ff14?style=flat-square)](#环境与兼容性)
[![Dependencies](https://img.shields.io/badge/runtime%20deps-ZERO-944aff?style=flat-square)](#技术架构)
[![Unit Tests](https://img.shields.io/badge/JUnit%204-23%20tests-f5a623?style=flat-square)](#测试与校验)
[![License](https://img.shields.io/badge/license-GPLv3-ec3038?style=flat-square)](LICENSE)

> **一款零第三方运行时依赖、兼容 Android 5.1 车机到 Android 15+ 旗舰机的 EVA / MAGI 战术美学本地音乐播放器。**

**LCL Sound MAGI Edition** 从最初的车机本地音频播放器一路演进至 **V230 (`3.33.230` / `33530`)**，坚持用纯原生 Android SDK 与 Java 8 打造高帧率、低内存、可离线长期服役的沉浸式播放体验。无论是 **768 MB RAM / Android 5.1.1 的老车机**，还是高刷 AMOLED 旗舰手机，都能稳定获得统一的唱片视觉、精准歌词同调与可靠后台播放。

---

## 核心亮点

### 视觉与交互体验
- **三机主题编号正式对齐（V230 默认 EVA-00）**
  - `0` · **EVA-00 蒼藍**（默认）：冷冽蓝白战术 HUD
  - `1` · **EVA-01 懸浮**：经典初号机紫绿配色
  - `2` · **EVA-02 紅蓮**：炽热二号机红橙配色
- **四种唱片外圈与按键材质**（V230 默认 **液態玻璃**）
  - 經典機械 / **液態玻璃**（对称连续 `SweepGradient` 扫光，V230 修复旋转一圈跳帧问题）/ 懸浮光暈 / 冷冽陶瓷
- **四种背景氛围**（V230 默认 **流光極光**，合并为单一四选一控制）
  - 關閉 / 柔光模糊 / **流光極光** / 戰術網格
- **三种 AT 力场切歌展开特效**（合并为单一四选一控制）
  - 關閉 / 絕對屏障 / 經典力場 / 撕裂突破
- **横屏有机融合与暴走模式**
  - 横屏自动释放唱片直径限制并实现光学居中；封面与外圈紧致融合（`ringStyle` 1/2/3：`0.935f` / `0.960f` / `0.930f`）；暴走模式统一保持无顶栏干扰与紧急红中控按钮。
- **后台/解锁恢复防卡顿（V230）**
  - `onResume()` 重置唱片旋转时钟并延迟 `64ms` 恢复背景动效、旋转动画与 UI 轮询，单帧旋转增量限制在 `[-4.5°, +4.5°]`，消除锁屏恢复瞬间的跳帧与抢帧顿挫。

### 音频播放与可靠性
- **独立 `:playback` 播放进程**：`PlayerService` 运行在独立后台进程，与 UI 隔离，配合 `WakeLockController` 与 `PlaybackStateMachine` 保障熄屏切歌与后台存活。
- **跨进程一致的状态持久化**：`PlaybackPrefs.isUserPaused()` 基于 SQLite 共享配置读取，避免多进程 `SharedPreferences` 缓存陈旧导致的状态不同步。
- **全格式本地扫描与播放控制**：支持蓝牙/线控/通知栏媒体键（`MediaTransportActions` 统一管理 25 个 `ACTION_*` 指令）、音频焦点（API 22–35 兼容）、播放队列筛选（`TrackFilterHelper`）。
- **歌词同调与自动补全**：内置 `LyricsParser` 解析 LRC/时间戳，支持逐行同步与 `±120,000 ms` 偏移微调；开启自动联网搜索时默认启用 **LRCLIB** 备用词库（V230 移除冗余独立开关）。

### 双构建风味（Flavors）
| 风味 | 定位 | 特色 |
|---|---|---|
| **`full`** | 手机 / 平板完整版 | 完整唱片材质（含液態玻璃/懸浮光暈/冷冽陶瓷）、AT 力场、在线歌词与 **Dead Sea Scrolls（死海文書）** 13 篇叙事档案 |
| **`carLite`** | 车机精简版（低内存优先） | 针对老车机裁剪重型视图与死海文書，保留核心播放、流光/柔光氛围、夜航护眼滤镜（暗琥珀）与稳定后台保活 |

---

## 技术架构

经历 **V195–V199** 的多阶段增量重构，核心业务逻辑已从单文件上帝类中拆分为 **10 个职责单一、零/低耦合模块（645 行）**，同时保持**零第三方运行时依赖**：

| 模块 | 行数 | 职责 |
|---|---:|---|
| `player/PlaybackStateMachine.java` | 230 | 播放状态机与模式流转（纯 Java，可直接单测） |
| `player/WakeLockController.java` | 64 | WakeLock 安全持有与释放（已替换 `PlayerService` 原始字段） |
| `theme/RingMaterialDrawableFactory.java` | 123 | 唱片外圈与底部按键材质 Drawable 工厂 |
| `theme/LclPalette.java` | 36 | 三机主题常量与色板唯一来源（V230 对齐 `0/1/2`） |
| `media/MediaTransportActions.java` | 37 | 25 个媒体控制 `ACTION_*` 常量统一契约 |
| `update/UpdateFlavorGuard.java` | 35 | GitHub Release 更新包与 `full`/`carLite` 风味匹配校验 |
| `data/TrackFilterHelper.java` | 30 | 曲库搜索与筛选辅助逻辑 |
| `ui/PlayerFormatters.java` | 28 | 时间与播放信息格式化工具 |
| `ui/LyricsSyncHelper.java` | 28 | 歌词偏移裁剪（对齐 `±120,000 ms`）与索引查找 |
| `full/ui/DeadSeaScrollsTheme.java` | 34 | 死海文書专属视觉主题辅助（仅 `full`） |

更多架构细节请参阅 [ARCHITECTURE.md](ARCHITECTURE.md) 与 [REFACTOR_REPORT.md](REFACTOR_REPORT.md)。

---

## 版本与构建信息

| 项目 | 值 |
|---|---|
| 当前版本 | `3.33.230`（`versionCode 33530` / **V230**） |
| 包名 | `com.lclsound.player` |
| SDK 范围 | `minSdk 22` · `targetSdk 28` · `compileSdk 35` |
| 语言与编译 | Java 8（纯 Android SDK，零第三方运行时依赖） |
| 单元测试依赖 | `junit:junit:4.13.2`（仅 `testImplementation`） |
| 仓库地址 | [NakiamiX/LCLSound](https://github.com/NakiamiX/LCLSound) |

### 默认配置（V230）
| 配置项 | V230 默认值 |
|---|---|
| 机器主题 | **EVA-00 蒼藍**（ID `0`） |
| 唱片外圈与按键材质 | **液態玻璃**（`RING_STYLE_LIQUID_GLASS = 1`） |
| 背景氛围 | **流光極光**（style `1`） |
| 自动在线歌词 | 开启，内置 **LRCLIB** 备用词库 |

### 本地构建与测试
```bash
# 运行纯 Java 单元测试（12 个测试类 / 42 条 @Test）
./gradlew testFullDebugUnitTest

# 构建完整版与车机精简版 Debug APK
./gradlew assembleFullDebug assembleCarLiteDebug

# 静态门禁与档案一致性校验
python3 scripts/verify-archive.py
python3 scripts/ci-static-check.py
```

### 发布签名信息
Release APK 使用环境变量注入签名参数（`LCLSOUND_KEYSTORE_FILE` / `LCLSOUND_KEYSTORE_PASSWORD` / `LCLSOUND_KEY_ALIAS` / `LCLSOUND_KEY_PASSWORD`），详见 [docs/SIGNING_AND_SECRETS.md](docs/SIGNING_AND_SECRETS.md)。

- Active Certificate: `CN=LCL Sound Release, O=LCL Sound, C=CN`
- SHA-256: `C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B`

---

## 测试与校验

- **单元测试**：12 个测试类，共 **42 条 JUnit 4 用例**（313 行），覆盖 `PlaybackStateMachine`、`LyricsParser`、`PlayerFormatters`、`LyricsSyncHelper`、`UpdateFlavorGuard`、`TrackFilterHelper`。
- **静态校验**：`scripts/verify-archive.py`、`scripts/ci-static-check.py` 与全量 44 个 Java 文件括号平衡检查。
- 详细记录见 [TEST_REPORT.md](TEST_REPORT.md) 与 [VISUAL_REGRESSION_REPORT.md](VISUAL_REGRESSION_REPORT.md)。

---

## 文档导航

- [ARCHITECTURE.md](ARCHITECTURE.md) — 分层架构与核心约束
- [REFACTOR_REPORT.md](REFACTOR_REPORT.md) — V195–V230 模块拆分与原功能映射总表
- [REFACTOR_AUDIT.md](REFACTOR_AUDIT.md) — 重构审计日志
- [TEST_REPORT.md](TEST_REPORT.md) — 单元测试与静态门禁说明
- [VISUAL_REGRESSION_REPORT.md](VISUAL_REGRESSION_REPORT.md) — 真机视觉回归与动效修复记录
- [CHANGELOG.md](CHANGELOG.md) — 完整版本变更记录
- [docs/VERSION_HISTORY.md](docs/VERSION_HISTORY.md) / [docs/FIX_HISTORY.md](docs/FIX_HISTORY.md) — 详细版本与修复档案

---

## 致谢与共同制作

- **訓練員（Owner）**：需求定义、真机验收、车机实测与方向决策
- **ChatGPT・白龍娘**：早期架构、MAGI 视觉体系与迭代推进
- **Gemini・哈基米貓娘**：V193–V230 视觉融合、重构拆解、死海文書同步与 V230 发布整理
- **DeepSeek・鯨魚娘**：本地构建、签名与多轮工程协作

---

## 许可协议

本项目基于 [GPLv3](LICENSE) 开源，第三方说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
