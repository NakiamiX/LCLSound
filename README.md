<div align="center">

# LCL Sound — MAGI Edition

**专为老车机与手机打造的 EVA 战术风离线音乐播放器**  
*Android 5.1.1（768 MiB RAM）丝滑常驻 · Android 15 横竖屏通吃 · 三机机体主题全链路联动*

[![Source](https://img.shields.io/badge/Source-v3.33.130%20(33430)-FF9500?style=flat-square)](https://github.com/NakiamiX/LCLSound)
[![Platform](https://img.shields.io/badge/Android-5.1.1%2B%20(API%2022)-38BDF8?style=flat-square)](#目标环境与规格)
[![License](https://img.shields.io/badge/License-GPL--3.0-7A56CE?style=flat-square)](LICENSE)

[**查看 GitHub Releases**](https://github.com/NakiamiX/LCLSound/releases) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/NakiamiX/LCLSound/issues)

<br>

![LCL Sound Concept Key Visual](docs/assets/LCLSound_concept_key_visual.png)

</div>

---

## 为什么要试试 LCL Sound？

大多数音乐播放器要么太臃肿、在老车机上卡成幻灯片，要么丑得像上个世纪的文件管理器。  
**LCL Sound** 走的是另一条路——**轻量、离线优先、有灵魂的 EVA / MAGI 战术美学**，既能在 768 MiB 内存的 Android 5.1.1 老车机上稳稳跑起来，也能在 Android 15 手机上横竖屏随时切着用。

### 三机 EVA 机体主题，换一套皮肤就像换了一台播放器
三套主题共用成熟的横竖屏骨架，全部使用 **纯 Canvas / Drawable** 绘制，零额外大图内存负担：
- **`EVA-02 紅蓮`**（原 `CASPER-3`）：黑红装甲底 `#0A0608` × 猩红 `#FF3B30` × 琥珀橙 `#FF9500`，分段刻度光环、八角切角播控键与专属透明字标。
- **`EVA-00 蒼藍`**（原 `MELCHIOR-1`）：深海蓝底 `#050A12` × 冰青 `#38BDF8` × 冷白 `#E0F2FE`，同心雷达环、菱形游标、圆形发光播放键与专属透明字标。
- **`EVA-01 懸浮`**：经典紫绿视觉，悬浮坞与标志性荧光扫光。

> 不止主界面换皮——从左上角 `LCL Sound` 机体字标、歌词卡拉 OK 扫光、唱片内圈脉冲，到搜索栏、「同步歌詞」、抽屉、设置页、播放列表、档案库和死海文书外框，**全链路实时联动变色**。

### 会陪你听歌，还会记住你单曲循环到深夜
- **`MAGI RANDOM ARCHIVE` 三模式随机封面**：内置 5 张专属 WebP 默认封面，切歌时按规则随机轮换，支持在设置里切换显示策略。
- **`MAGI CONTEXTUAL QUOTES` 情境台词**：根据本地真实时间（清晨 / 上午 / 午间 / 下午 / 傍晚 / 夜晚 / 深夜护耳提醒）、连续重播次数与切换队列状态，触发专属角色吐槽；竖屏独立居中跑马灯显示。
- **内置《死海文書》开发档案**：把版本履历、Bug 修复台账、开发时间线和 **12 篇可滚动解锁的隐藏故事**（含最新 `非公開記錄 08`、`09`）直接塞进了 App 里，带 `CRC32` 完整性校验。

### 为低内存车机与日常通勤打磨的真·硬核体验
- **离线优先，歌词省心**：支持 MP3 / FLAC / WAV / M4A / AAC / OGG（解码取决于设备固件）；优先读取本地同名 `.lrc` / `.txt`（UTF-8 / GBK），无歌词时可一键触发多源在线检索（NetEase / Kugou / LRCLIB，含批量补全），切歌自动收起搜索框并清空旧关键词。
- **独立 `:playback` 双进程保活 + SQLite WAL**：播放服务独立常驻，支持 `START_STICKY` 重建、音频焦点闪避、睡眠定时（`SECTOR 04 // 活動限界協議`）与 U 盘热插拔路径级恢复；封面抽签状态与跨进程关键视觉配置统一由启用 **WAL 模式**的 SQLite `cover_config` 表协调；播放队列、恢复位置及部分用户偏好仍沿用现有服务与 SharedPreferences 流程，跨进程播放状态一致性列为后续专项验证项。
- **方易通（FYT / SYU）车机后台方控免 Root 原生修复**：针对 Intel SoFIA 3GR（Android 5.1.1、`com.syu.ms`）平台后台切歌无响应的顽疾，在 `:playback` 播放进程动态注册高优先级 `ACTION_MEDIA_BUTTON` 接收器（API 33+ 显式 `RECEIVER_EXPORTED`），统一接入 `350ms` 同键防抖与共享按键分发；**无需 Root、无需 Xposed、无需替换 `SofiaServer`**，实测后台方向盘切歌直接生效。
- **横竖屏无缝切换**：车机端横屏大封面左对齐歌词，手机端竖屏居中斜切高亮歌词与紧凑控制坞；旋转屏幕自动同步空态提示、按钮与歌词行排版（`FIX-81`、`FIX-82`）。

---

## 立即体验

当前源码迭代为 **V130（`3.33.130` / `33430`）**，属于待构建与实机验收的源码候选版本，**本次未生成 APK，也未创建 GitHub Release**。正式安装包请以 [GitHub Releases 页面](https://github.com/NakiamiX/LCLSound/releases) 实际列出的版本为准。

- `full`：完整版，包含死海文書。
- `carLite`：车机精简版，物理剔除死海文書与 JSON，默认启用车机轻量模式。
- **签名与升级说明**：正式发布必须继续使用既有证书 **`CN=LCL Sound Release, O=LCL Sound, C=CN`**（SHA-256 `C9C61071…97F0B`）。本次未访问或修改密钥，未执行 APK 签名验证；同证书正式包之间的覆盖升级行为仍以实际安装测试为准。

---

## 目标环境与规格

| 项目 | 规格 |
| --- | --- |
| 当前源码版本 | **`3.33.130` / `33430`**（`V130`，待构建与实机验收） |
| 应用包名 | `com.lclsound.player` |
| 最低 / 目标 / 编译 SDK | `minSdk 22`（Android 5.1.1）/ `targetSdk 28`（车机兼容）/ `compileSdk 35` |
| 构建工具链 | JDK `17` · AGP `8.6.1` · Gradle Wrapper `8.9` · Java `1.8` |
| 通知栏适配 | API 22 精简 `RemoteViews` · Android 6.0+ 原生 `MediaStyle` |
| 开源协议 | **GPL-3.0-only**（见 [`LICENSE`](LICENSE)） |

---

## 开发者本地构建

前置条件：JDK 17、Android SDK Platform 35 与 Build-Tools 35.0.0（项目已内置 Gradle Wrapper 8.9，无需全局安装 Gradle）。

```bash
# FULL / CARLITE Debug 测试包
./gradlew assembleFullDebug assembleCarLiteDebug --no-daemon

# 正式签名 FULL / CARLITE Release 包（需通过环境变量传入既有 keystore 与密码）
bash scripts/build-release.sh
bash scripts/verify-release.sh

# 校验源码内嵌死海文書；构建 APK 后可把一个或两个 APK 路径作为参数传入
python3 scripts/verify-archive.py
```

Windows PowerShell 可使用 `.\gradlew.bat assembleFullDebug assembleCarLiteDebug --no-daemon`。签名与 GitHub Actions Secrets 配置详见 [`docs/SIGNING_AND_SECRETS.md`](docs/SIGNING_AND_SECRETS.md) 与 [`docs/BUILD_AND_RELEASE.md`](docs/BUILD_AND_RELEASE.md)。

---

## 版本状态与校验说明（`3.33.130` / `V130`）

- 源码 `app/build.gradle` 当前为 `versionName '3.33.130'` / `versionCode 33430`；本次迭代仅交付源码 ZIP，未构建 APK、未签名、未发布 GitHub Tag / Release。
- `scripts/verify-archive.py` 应用于源码 JSON；V130 的最终 CRC32 与条目统计以脚本实跑结果为准（`versions=107` / `fixes=122` / `timeline=47` / `narrative_works=13` / `CRC32=E4018238`）。
- V120 本轮变更涉及播放器计时器、切歌异步结果保护、封面后台决策、频谱生命周期、扫描缓存清理保护、轻量歌词元数据及双风味 CI。
- FULL / CARLITE 的 Gradle、R8、签名、Android 5.1.1 实机与手机回归均为 `NOT TESTED`，不可将静态检查等同于发布验收。
- 历史报告 `docs/release/V70_*.md` 仅为 `v3.33.70` 归档记录，不代表 V130 的构建或测试报告。

## 文档与索引

[`CHANGELOG.md`](CHANGELOG.md) · [`docs/VERSION_HISTORY.md`](docs/VERSION_HISTORY.md) · [`docs/FIX_HISTORY.md`](docs/FIX_HISTORY.md) · [`docs/FEATURE_HISTORY.md`](docs/FEATURE_HISTORY.md) · [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) · [`archive/ARCHIVE_INDEX.md`](archive/ARCHIVE_INDEX.md) · [`HISTORY_AUDIT.md`](HISTORY_AUDIT.md) · [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)

## 已知限制

- `START_STICKY`、前台服务与 `WakeLock` 只能降低低内存车机回收概率，无法保证厂商固件永不清理。
- FLAC / AAC / OGG 播放稳定性依赖车机固件解码器；在线歌词依赖第三方接口可用性。
- `targetSdk 28` 为老车机兼容性有意保留，不面向 Google Play 上架。

## 命名、商标与许可证声明

- 本项目原名 `DriveMusic`，自 `3.33.61` 起更名为 **`LCL Sound`**（历史版本、归档与冻结故事正文保留原名）。
- `EVA`、`NERV`、`MAGI`、`LCL`、`EVA-01`、`EVA-02`、`EVA-00`、朗基努斯之枪及相关角色、标志、名称属于其各自的权利人；本项目是非官方同人致敬作品，与权利人均无关联，**不声称获得授权、赞助或背书**。素材来源与边界详见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。
- 除另有说明外，本项目原创源代码、构建脚本与原创文档采用 **GNU General Public License v3.0（GPL-3.0-only）**，完整条款见 [`LICENSE`](LICENSE)。
