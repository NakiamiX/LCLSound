<div align="center">

# LCL Sound — MAGI Edition

**把你的老车机和手机，改造成 EVA 驾驶舱里的离线音乐终端**  
*Android 5.1.1（768 MiB RAM）丝滑常驻 · Android 15 横竖屏通吃 · 三套机体主题全链路联动 · 零第三方依赖*

[![Source](https://img.shields.io/badge/Source-v3.33.176%20(33476)-FF9500?style=flat-square)](https://github.com/NakiamiX/LCLSound)
[![Platform](https://img.shields.io/badge/Android-5.1.1%2B%20(API%2022)-38BDF8?style=flat-square)](#目标环境与规格)
[![Archive](https://img.shields.io/badge/Dead%20Sea%20Scrolls-CRC32%20D294C586-34D399?style=flat-square)](CHANGELOG.md)
[![License](https://img.shields.io/badge/License-GPL--3.0-7A56CE?style=flat-square)](LICENSE)

[**立即前往 GitHub Releases 下载**](https://github.com/NakiamiX/LCLSound/releases) · [更新日志](CHANGELOG.md) · [已知问题](docs/KNOWN_ISSUES.md) · [问题反馈](https://github.com/NakiamiX/LCLSound/issues)

<br>

![LCL Sound Concept Key Visual](docs/assets/LCLSound_concept_key_visual.png)

</div>

---

## 为什么打造 LCL Sound？

大多数离线播放器只有两种归宿：**要么臃肿得像全家桶，在老车机上卡成 PPT；要么简陋得像上个世纪的文件夹管理器。**

**LCL Sound** 偏要走第三条路——**轻量、零臃肿依赖、离线优先，但浑身上下都是 EVA / MAGI 战术浪漫**。既能在 `768 MiB` 内存的 Android 5.1.1 老车机上稳稳跑一整天，也能在 Android 15 手机上切进全屏歌词，享受丝滑的 Apple 式波浪滚动与动态战术背景。

> **小彩蛋**：甚至连 App 的版本检查与更新框，都做成了 **NERV 非常事态警告**。

---

## 核心亮点

### 1. 三机 EVA 机体主题 × 双套专属 NERV 徽标
三套主题共用一套成熟骨架，全由 **纯 Canvas / Drawable** 实时绘制，零大图内存负担，切换瞬间全界面同步变色：
- **`EVA-00 蒼藍`**：深海蓝底 × 冰青 × 冷白，同心雷达环、菱形游标、圆形发光播放键。
- **`EVA-01 懸浮`（新装默认）**：经典紫绿视觉、悬浮坞与标志性荧光扫光。
- **`EVA-02 紅蓮`**：黑红装甲底 × 猩红 × 琥珀橙，分段刻度光环、八角切角播控键。
- **右上角 NERV 徽标双系可选**：**`經典純標`**（三机主题渐变无字纯标）与 **`三機專屬`**（吉祥物专属徽标），随时一键切换。

### 2. 三种氛围背景 × 后台静默预热（`full` & `carLite` 双版解锁）
不再是干巴巴的纯黑背景，从封面实时提取双色驱动：
- **`戰術網格`（新装默认）**：双层战术坐标线、雷达脉冲双环、四角 L 型准星框与自适应扫描线。
- **`流光極光`**：高饱和双色极光轨道缓动晕染。
- **`柔光模糊`**：按版本分级缓存（`full` `64×64` 细腻渐变 / `carLite` `32×32` 超省内存），配合静态 Shader 缓存与 `30fps` 限帧降耗。
- **提前预热下一首**：基于曲目清单提前 `1.8s` 后台静默预热下一首的模糊底图、双色色板、元数据与本地歌词，切歌尽量告别首帧卡顿。

### 3. 三套独立 AT 力场动画，长按展开全屏歌词
点按黑胶唱片即可触发 AT 力场，三套完全独立的渲染风格实时切换：
- **`經典力場`（新装默认）**：同轴八边形光学光带与层次干涉。
- **`絕對屏障`**：由中心向外揭示的六边/八边屏障与稳定波纹。
- **`撕裂突破`**：高张力破壁展开特效。

### 4. Apple 式全屏歌词：斜切左条贴首字 + 当前句放大 + 景深梯度
- **景深层次**：非当前行按距离自动衰减透明度与缩放（不用真高斯模糊，老车机也丝滑），配合竖屏 `56dp` 上下长渐隐与 `40%` 视线黄金锚点。
- **当前句视觉焦点**：保留标志性的**斜切左条紧贴首字**设计，全屏模式下当前句真字号额外 **`+4sp`**（小/中/大 `22 / 24 / 26sp`），配克制微弹进场（`0.94 → 1.0`）。
- **丝滑手势**：自定义 `ValueAnimator` 自适应缓动滚动 + `2.8s` 手动拖动冷却窗，不抢手；`full` 版额外开启 **Apple Music 式相邻行微延迟波浪滑移**。
- **离线歌词 + 多源检索**：优先读本地 `.lrc` / `.txt`（UTF-8 / GBK），无词可一键触发 NetEase / Kugou / LRCLIB 在线检索与批量补全。

### 5. 真·洗牌袋乱序 & 硬核车机优化
- **Fisher-Yates 洗牌袋 + 64 条真实历史栈**：乱序播放不再重复撞歌，上一首能真真正正回到上一首听过的歌。
- **`:playback` 独立双进程保活 + SQLite WAL**：支持 `START_STICKY` 重建、音频焦点闪避、睡眠定时与 U 盘热插拔路径级恢复。
- **方易通（FYT / SYU）车机免 Root 后台方控修复**：在 `:playback` 进程动态注册高优先级 `ACTION_MEDIA_BUTTON` 接收器并带 `350ms` 防抖，后台方向盘切歌直接生效。
- **繁简实时切换**：全 App 文案（含更新提示与弹窗）原生支持繁中 / 简中切换。

### 6. 会吐槽的情境台词 + 内置《死海文書》开发档案
- 根据真实时间（清晨 / 午间 / 深夜护耳提醒）、连续单曲循环次数与切换队列状态，触发专属情境台词。
- `full` 版内置 **《死海文書》**：完整记录版本履历、Bug 修复台账、开发时间线与 **13 篇可滚动解锁的隐藏故事**，带独立 `CRC32` 校验。

### 7. 零依赖 NERV 风格应用内更新器（V170 新增）
再也不用自己满世界找新包了：
- 双端启动 `5s` 后静默检查 GitHub Releases（`24h` 节流，绑定现有「無歌詞時自動聯網」开关），**绝不打扰听歌弹窗**——有新版只在设置页底部 `LCL Sound <ver>` 后亮起 **`NEW`**。
- 点击版本号自动滚动聚焦底部 **三机图标** 并切换「**觸控更新**」呼吸提示；再点三机图标拉起 **非常事态警告框**。
- 框内实时百分比进度条前台下载，或转入后台通知栏下载，完成后自动拉起系统安装器（`full` / `carLite` 自动匹配，API 24+ 走零依赖 `UpdateApkProvider`）；同签名覆盖安装 **100% 保留全部设置与歌单**。
  *(注：非 Root / 非系统签名 Android 无法绕过系统确认静默替换 APK，下载完会自动唤起系统安装确认界面。)*

---

## 选哪个版本下载？

正式安装包请以 [GitHub Releases 页面](https://github.com/NakiamiX/LCLSound/releases) 实际列出的版本为准：

| 版本 | 适用设备 | 区别 |
| --- | --- | --- |
| **`full`** | 手机 / 平板 / 性能充裕设备 | 完整版，含《死海文書》、`64×64` 模糊底、Apple 式歌词波浪滑移 |
| **`carLite`** | 老车机（Android 5.1.1 / `768 MiB` RAM） | 物理剔除《死海文書》与 JSON，默认开启车机轻量模式与 `32×32` 模糊底 |

> **升级与签名提示**：正式发布使用证书 **`CN=LCL Sound Release, O=LCL Sound, C=CN`**（SHA-256 `C9C61071…97F0B`）。同证书覆盖安装会完整保留所有设置、收藏、队列与歌词偏移；若从早期不同签名旧版迁移，需先卸载旧包。

---

## 目标环境与规格

| 项目 | 规格 |
| --- | --- |
| 当前源码版本 | **`3.33.176` / `33476`**（`V176`） |
| 应用包名 | `com.lclsound.player` |
| SDK 范围 | `minSdk 22`（Android 5.1.1）/ `targetSdk 28`（车机兼容）/ `compileSdk 35` |
| 构建工具链 | JDK `17` · AGP `8.6.1` · Gradle Wrapper `8.9` · Java `1.8` |
| 外部依赖 | **零第三方运行库依赖**（纯原生 Android SDK） |
| 开源协议 | **GPL-3.0-only**（见 [`LICENSE`](LICENSE)） |

---

## 开发者本地构建

前置条件：JDK 17、Android SDK Platform 35 与 Build-Tools 35.0.0（仓库已内置 Gradle Wrapper 8.9）。

```bash
# FULL / CARLITE Debug 包
./gradlew assembleFullDebug assembleCarLiteDebug --no-daemon

# 正式签名 Release 包（通过环境变量传入 keystore 与密码）
bash scripts/build-release.sh
bash scripts/verify-release.sh

# 独立校验《死海文書》JSON 与 CRC32
python3 scripts/verify-archive.py
```

Windows PowerShell 可用 `.\gradlew.bat assembleFullDebug assembleCarLiteDebug --no-daemon`。签名与 CI Secrets 详见 [`docs/SIGNING_AND_SECRETS.md`](docs/SIGNING_AND_SECRETS.md) 与 [`docs/BUILD_AND_RELEASE.md`](docs/BUILD_AND_RELEASE.md)。

---

## 文档与索引

[`CHANGELOG.md`](CHANGELOG.md) · [`docs/VERSION_HISTORY.md`](docs/VERSION_HISTORY.md) · [`docs/FIX_HISTORY.md`](docs/FIX_HISTORY.md) · [`docs/FEATURE_HISTORY.md`](docs/FEATURE_HISTORY.md) · [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) · [`HISTORY_AUDIT.md`](HISTORY_AUDIT.md) · [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)

## 当前状态与校验说明（`3.33.176` / `V176`）

- 源码 `app/build.gradle` 当前为 **`versionName '3.33.176'` / `versionCode 33476`**。
- `scripts/verify-archive.py` 校验通过：`versions=151` / `fixes=207` / `timeline=90` / `narrative_works=13` / **`CRC32=D294C586`**。
- **`V171` 重点更新**：模糊底淡入限帧与 `carLite` 单层直切、切歌 AT 力场改为错峰 + `postOnAnimation` 限幅帧推进（`dt≤40ms`）与 2 环精简、切换「精选全部出击」/ 历史列表后重启记忆续播、`AppUpdateManager` 补齐 API 22 复合 `X509TrustManager` 根证书加载钩子（本地构建可将真实公共根 CA PEM 放入 `app/src/main/res/raw/lcl_extra_roots.pem`）。
- 已实机通过：主题 2.0（`V148–V153`）、`V146` CarLite 5 点联动、`V155` `三機專屬` 徽标、`V156` `經典純標` 三机徽标、`V162` 横竖屏 `戰術網格` / `流光極光`。
- 已知限制：`START_STICKY` 与 `WakeLock` 无法保证厂商固件永不清理后台；FLAC / AAC / OGG 解码稳定性依赖设备固件；在线歌词与检查更新依赖第三方接口与网络可用性；`targetSdk 28` 为老车机兼容性有意保留，不面向 Google Play 上架。

## 命名、商标与许可证声明

- 本项目原名 `DriveMusic`，自 `3.33.61` 起更名为 **`LCL Sound`**。
- `EVA`、`NERV`、`MAGI`、`LCL`、`EVA-00`、`EVA-01`、`EVA-02` 及相关角色、标志、名称属于其各自权利人；本项目是非官方同人致敬作品，与权利人均无关联，**不声称获得授权、赞助或背书**。素材来源详见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。
- 除另有说明外，本项目原创源代码、构建脚本与原创文档采用 **GNU General Public License v3.0（GPL-3.0-only）**，完整条款见 [`LICENSE`](LICENSE)。
