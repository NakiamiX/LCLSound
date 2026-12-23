# LCL Sound 第三方依赖、素材与商标说明

本文件对应 **LCL Sound 3.33.70（V70）**，用于说明本仓库中第三方工具、外部服务、随包图像与叙事素材的许可证/权利边界。本文不构成法律意见。

## 1. 项目许可证范围

除文件自身另有明确说明外，本仓库的**原创源代码、构建与校验脚本、工作流文件及项目原创文档**采用 **GNU General Public License v3.0（GPL-3.0-only）**，完整条款见仓库根目录的 [`LICENSE`](LICENSE)。

GPL-3.0 只授予本项目贡献者有权许可的代码与文档；它不表示本项目拥有或有权许可第三方的商标、角色、作品、图像或服务。下列第三方名称、角色、工具与素材仍受各自权利人的条款约束。

## 2. 构建与发布工具（不随 APK 打包）

`app/build.gradle` 没有声明任何外部运行时 Maven/Java 依赖；应用使用 Android framework API 和 Android 平台内置的 `org.json`。

| 工具 / 组件 | 用途 | 许可 / 条款（以发行版自带文本为准） | 是否进入 APK |
| --- | --- | --- | --- |
| Gradle 8.9 与 Gradle Wrapper | 构建与 Wrapper 引导 | Apache License 2.0（Gradle 发行版 `LICENSE`） | 否 |
| Android Gradle Plugin 8.6.1 | Gradle Android 构建插件 | Apache License 2.0（其发布元数据标注） | 否 |
| R8 / Android 构建工具链 | DEX 压缩、混淆、资源压缩、签名校验 | 随 Android Gradle Plugin / Android SDK 提供的 Google 工具条款 | 否 |
| Android SDK Platform 35、Build-Tools 35.0.0、Platform-Tools | 编译、打包、对齐与安装调试 | Android SDK License Agreement 及 Google 相关条款 | 否 |
| Eclipse Temurin JDK 17 | 构建用 JVM | GPLv2 with Classpath Exception | 否 |
| GitHub Actions（`actions/checkout`、`actions/setup-java`、`android-actions/setup-android`、`gradle/actions/setup-gradle`）与 GitHub CLI（`gh`） | 自动化发布 | 各项目仓库自身许可证；仅在 CI 环境使用 | 否 |

`gradle/wrapper/gradle-wrapper.jar` 为 Gradle Wrapper 的引导 JAR，随 Gradle 8.9 Wrapper 生成，按 Gradle 的 Apache-2.0 条款使用；它不是应用运行时依赖。

## 3. 运行时可选访问的第三方歌词服务

`OnlineLyricsHelper` 可选择性访问公开的第三方歌词检索接口，包括 **NetEase Cloud Music（网易云音乐）**、**Kugou（酷狗）**与 **LRCLIB**。这些服务与本项目无隶属、合作或背书关系，其名称与商标归各自权利人所有。在线歌词由用户主动触发、来自第三方服务，未随源码包或 APK 预置；使用时应遵守对应服务的条款与适用版权规定。

## 4. EVA 相关名称、角色与视觉元素

**《新世纪福音战士》/ Neon Genesis Evangelion、NERV、MAGI、EVA-01、LCL、朗基努斯之枪（Longinus）** 等名称、角色、标志及相关视觉元素，归其各自的商标/著作权权利人所有。本项目的 EVA 风格视觉、命名与叙事致敬属于非官方同人创作方向，**与任何权利人均无关联，也未声称获得其授权、赞助或背书**。

本项目不以 GPL-3.0 或任何其他方式主张拥有上述第三方角色、商标或素材，亦不将其错误标注为本项目独占所有或已获授权。是否可再分发、商用或改编包含这些元素的 APK、图像或叙事文本，应由再利用者自行核实并承担相应责任。

## 5. 随仓库打包的图像、封面与叙事素材

### 5.1 Gemini 生成的视觉素材

本项目随仓库分发的视觉素材（包括应用图标、界面主视觉、角色插画、装饰图形及默认封面）由项目团队使用 **Google Gemini** 生成，并根据 LCL Sound 的设计需求进行提示、选择、整理及工程整合。相关文件包括但不限于：

- 应用图标：`app/src/main/res/mipmap-*/ic_launcher.webp`（多密度图标）
- 界面 / 概念视觉：`app/src/main/res/drawable-nodpi/logo_lclsound_unit01.webp`、`key_visual_lcl_trio.webp`、`nerv_asuka_logo.webp`、`docs/assets/LCLSound_concept_key_visual.png`
- 默认封面（100% MAGI 三机与单人轻量 WebP 封面池）：`app/src/main/res/drawable-nodpi/default_cover_07.webp`、`default_cover_08_trio_daily.webp`、`default_cover_09_white_dragon.webp`、`default_cover_10_hakimi.webp`、`default_cover_11_whale.webp`

**生成工具与贡献说明：**

- AI 生成工具：Google Gemini。
- 创意方向、需求、提示词、素材筛选与项目整合：LCL Sound 项目团队。
- 上述说明用于标注素材生成来源，不表示 Google 或 Gemini 是这些素材的版权所有者，也不构成 Google 对 LCL Sound 的赞助、背书或官方关联声明。
- AI 生成内容的版权归属、可保护性及再分发条件可能因司法辖区和具体生成服务条款而异；本项目不对所有司法辖区的法律结论作保证。

### 5.2 叙事与档案内容

叙事与档案文本包括 `app/src/main/assets/magi_archive.json`、`app/src/main/java/com/lclsound/player/DeadSeaScrollsDialog.java` 内的故事/对白，以及 `docs/` 下的历史与叙事记录。这些内容由训练员与 ChatGPT、Gemini、DeepSeek 等 AI 协作构思、撰写、审阅或整合；具体贡献以项目档案和开发记录为准。示例歌词文件为 `samples/sample.lrc`。

### 5.3 第三方知识产权边界

部分视觉设计、名称、角色元素或叙事概念可能受到《新世纪福音战士》（Neon Genesis Evangelion）及其他第三方作品启发。**AI 生成并不自动消除第三方知识产权风险，也不代表相关权利人已授权使用或再分发。** 本项目是非官方创作，与相关权利人无关联、未获其赞助或背书；第三方商标、角色及作品权利仍归各自权利人所有。

GPL-3.0 适用于项目贡献者有权许可的原创代码与文档，不会自动授予上述第三方知识产权的使用权，也不应被解释为所有视觉素材均已取得独立授权。再利用者应根据具体素材、生成服务条款及所在地法律自行核实适用权利。

若相关权利人认为某项素材不应公开分发，请通过当前 GitHub 仓库 [`NakiamiX/LCLSound`](https://github.com/NakiamiX/LCLSound) 的 Issue 联系维护者处理。移除或替换相关素材不影响项目原创源代码在 GPL-3.0 下的许可。

## 6. 音频内容

本项目不随源码包或 APK 分发商业音乐/歌词内容。应用播放的本地音乐与歌词文件来自用户设备自身存储；`samples/sample.lrc` 仅是仓库内的格式示例。
