# LCL Sound 3.33.70（V70）GitHub 发布前完整构建验证报告

- 日期：2026-12-19
- 验证对象：`LCLSound_3.33.70_MAGI_V70_auditfix.zip`（2,125,388 字节；SHA-256 `738C0CAC0EFEE52E3F8AB0FA1A24535B32D2E9A3B06FF2518A225BFD3EB02D21`）
- 结论：**本机实际执行的 Debug 构建、带签名 Release 构建、R8/资源压缩、APK/签名/包信息/对齐校验、JSON/CRC32、XML 与项目文件检查全部通过。** 未上传 GitHub、未创建 Tag/Release，GitHub Actions 尚未在远端实际运行。

## 1. 验证环境

| 项目 | 值 |
| --- | --- |
| 操作系统 | Windows 11 10.0 amd64 |
| JDK | Amazon Corretto 17.0.21.1（JAVA_HOME 指向 JDK 17 安装目录） |
| Gradle Wrapper | **8.9**（`./gradlew --version` 实测：Gradle 8.9，Launcher JVM 17.0.21.1） |
| Android Gradle Plugin | 8.6.1 |
| Android SDK | Platform `android-35`；Build-Tools `35.0.0`；compileSdk 35 |
| 工程 | `com.lclsound.player`，versionName `3.33.70`，versionCode `33370` |
| 本地测试签名 | 机器上既有 release keystore（CN=`DriveMusic Release, O=DriveMusic, C=CN`，SHA-256 `D0850DFD04A8684F38120C59880696FB1E7FB7D4A8A33E824D4693B60B7FA6D4`），不在仓库/源码 ZIP 内（来源见第 7 节） |

## 2. 实际执行的构建

### 2.1 Gradle Wrapper

- Wrapper 文件：`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`（43,504 字节，ZIP CRC 检查通过，含 `org/gradle/wrapper/GradleWrapperMain.class`）、`gradle/wrapper/gradle-wrapper.properties`。
- `distributionUrl` 指向 `https://services.gradle.org/distributions/gradle-8.9-bin.zip`，并写入官方 `distributionSha256Sum=d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab`。
- 实测命令：Git Bash 下 `./gradlew --version --no-daemon --console=plain` → **Gradle 8.9**，退出码 0。Windows PowerShell 下 `.\gradlew.bat --version` 同样通过。

### 2.2 Debug 构建（实际执行）

- 命令：Git Bash 下 `./gradlew --no-daemon --console=plain --offline --init-script <本机镜像 init.gradle> assembleDebug`（`--init-script`/`--offline` 仅用于本机离线镜像缓存；等价于 `./gradlew assembleDebug`；GitHub Actions 工作流不依赖本机 init script）。
- 结果：**BUILD SUCCESSFUL in 27s**，31 个任务实际执行（`compileDebugJavaWithJavac`、`dexBuilderDebug`、`packageDebug`、`assembleDebug` 均完成）。
- 另有早期 `.\gradlew.bat ... assembleDebug` 成功（36s，31 tasks executed）；两种 Wrapper 调用方式均可用。
- 产物：`app/build/outputs/apk/debug/app-debug.apk`（交付副本 `LCLSound_3.33.70_MAGI_V70_debug.apk`）
  - 大小：516,898 字节
  - SHA-256：`5D86946FAFA811AEB93D9B677784476BC39FB57D72D1DA73C69EA2FC5A9A3F9F`
  - 包信息：`package: name='com.lclsound.player' versionCode='33370' versionName='3.33.70'`，label `LCL Sound`，`sdkVersion:'22'`，`targetSdkVersion:'28'`，`application-debuggable` 存在（Debug 预期）。
  - 签名：`apksigner verify` → `Verifies`；v1 true、v2 true；`CN=Android Debug`；SHA-256 `c1d52b09d3dc733b8dc3b7c4e04bb5f88fd9db3b2d7a82724c47abc5c3b6b2fd`。
  - `zipalign -c -P 16 4`：退出码 0。

### 2.3 Release 构建（实际执行）

- 先直接执行过 `.\gradlew.bat --no-daemon --console=plain --offline --init-script ... assembleRelease`（带签名环境变量），**BUILD SUCCESSFUL in 50s，45 tasks executed**。
- 随后在 Git Bash 下执行正式发布脚本 `bash scripts/build-release.sh --offline --init-script <本机镜像 init.gradle>`；脚本内部执行 `./gradlew --no-daemon clean assembleRelease`，**BUILD SUCCESSFUL in 45s，46 tasks executed**，退出码 0。**最终交付的 Release APK 为此次脚本构建产物。**
- 实际执行的 Release 关键任务：`compileReleaseJavaWithJavac`、`validateSigningRelease`、**`minifyReleaseWithR8`**、**`shrinkReleaseRes`**、`optimizeReleaseResources`、`lintVitalAnalyzeRelease`、`lintVitalReportRelease`、`lintVitalRelease`、`packageRelease`、`assembleRelease`。
- 产物：`app/build/outputs/apk/release/app-release.apk`（交付副本 `LCLSound_3.33.70_MAGI_V70_release.apk`）
  - 大小：434,914 字节
  - SHA-256：`807B4F354EA0107E09AAACCCBEEED31447927E9A75DDB1CFE03D31A9DBB2FF0C`
  - 包信息：`package: name='com.lclsound.player' versionCode='33370' versionName='3.33.70'`，label `LCL Sound`，`sdkVersion:'22'`，`targetSdkVersion:'28'`，**无 `application-debuggable`**。
  - 签名：`apksigner verify --verbose --print-certs` → `Verifies`；**v1 true、v2 true**；single signer `CN=DriveMusic Release, O=DriveMusic, C=CN`，SHA-256 `d0850dfd04a8684f38120c59880696fb1e7fb7d4a8a33e824d4693b60b7fa6d4`，非 `CN=Android Debug`。
  - `zipalign -c -P 16 4`：退出码 0。
  - `scripts/verify-release.sh` 实际执行通过：包名/版本匹配 `app/build.gradle`，签名通过，zipalign OK。

### 2.4 R8 / shrinkResources 验证边界

- `app/build.gradle` 中 Release 配置：`minifyEnabled true`、`shrinkResources true`、`proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'`。
- R8 实际输出存在且非空：`app/build/outputs/mapping/release/mapping.txt`（1,096,160 字节）、`seeds.txt`（7,669）、`usage.txt`（19,701）、`configuration.txt`（5,150）、`resources.txt`（5,181）。
- `minifyReleaseWithR8`、`shrinkReleaseRes`、`optimizeReleaseResources` 任务在构建日志中实际执行；**不是仅在 README 中声明**。
- 体积对照（带签名 Release 与 Debug）：APK 516,898 → 434,914 字节；Debug 有 `classes.dex`（2,280）+ `classes2.dex`（444,564），Release 为单个 `classes.dex`（286,152）。两者均保留 `assets/magi_archive.json` 与 15 个 `res/` 资源条目；`shrinkReleaseRes` 已执行，但本包没有实际删除资源条目（不夸大资源瘦身效果）。
- 构建期已验证 R8 产物可打包并可签名；**未在真实设备上运行混淆后的 Release APK 做功能回归**，故不将 R8 构建成功写成实机运行全部正常。

## 3. APK 内容与死海文书一致性

- 源 JSON：`app/src/main/assets/magi_archive.json`，67,969 字节，SHA-256 `30157cf97e18d82f063696dc186ab461c70f6ee21bc9619eb802fc5f3479ae35`。
- `python scripts/verify-archive.py app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/debug/app-debug.apk`：
  - 源 JSON 与 Release / Debug APK 中 `assets/magi_archive.json` **逐字节一致**；
  - 两个 APK 的 ZIP CRC 校验通过（`zipfile.testzip()`）；
  - JSON 解析通过；版本/修复/时间线/锚点计数与 CRC32 均通过。
- 独立复算 `MAGI_ARCHIVE_V3` 规范串（UTF-8，45,572 字节）：`zlib.crc32 = 98336282`，与 JSON 声明 `98336282` 一致。
- 详见 [`V70_DEAD_SEA_SCROLLS_AUDIT_REPORT.md`](V70_DEAD_SEA_SCROLLS_AUDIT_REPORT.md)。

## 4. XML 与项目文件检查

- XML 解析（Python `xml.etree.ElementTree`）：
  - `app/src/main/AndroidManifest.xml`：解析通过；application label `LCL Sound`；`launchable-activity` 为 `com.lclsound.player.MainActivity`。
  - `app/src/main/res/layout/notification_player_car.xml`：解析通过。
  - 工程源码树中共 2 个 XML 文件；无残留旧包名引用在活动 Java 文件（17 个 Java 文件均 `package com.lclsound.player;`）。
- 项目文件静态检查（本地一次性校验脚本，**102 项 PASS / 0 FAIL**）：
  - 必需文件存在：`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`gradle-wrapper.properties`、`.gitignore`、`LICENSE`、`README.md`、`THIRD_PARTY_NOTICES.md`、`docs/BUILD_AND_RELEASE.md`、`docs/SIGNING_AND_SECRETS.md`、两份 workflow、三个 script。
  - `LICENSE`：35,149 字节，SHA-256 `3972DC9744F6499F0F9B2DBF76696F2AE7AD8AF9B23DDE66D6AF86C9DFB36986`，与 gnu.org 官方 GPL-3.0 文本一致。
  - README：含 `GPL-3.0-only` / `LICENSE` 链接、`https://github.com/NakiamiX/LCLSound`、正确 `applicationId com.lclsound.player`，不含错误旧包名，不含“非商用/非商业”限制，含非官方声明与第三方说明链接。
  - `THIRD_PARTY_NOTICES.md`：覆盖 Gradle、AGP、R8/Android SDK、Temurin、Actions/gh、在线歌词服务、EVA 名称/角色、随包图像/叙事素材与权利边界。
  - Workflow YAML（PyYAML 解析通过）：
    - `release.yml` 仅 `push.tags: ['v*']` 触发，无分支/dispatch 触发；
    - 顶层 `permissions.contents: read`，发布 Job 仅获得 `permissions.contents: write`；
    - 含 JDK 17、Android SDK、Gradle Wrapper 8.9 调用、4 个 LCLSOUND Secrets 引用、`scripts/build-release.sh`、`scripts/verify-release.sh`、`scripts/verify-archive.py`、`git archive`、`gh release create`、`SHA256SUMS.txt`；
    - `app/build.gradle` 中无硬编码密码，仅从环境变量读取。
    - 原有 `.github/workflows/build-apk.yml` **与 V70 原包逐字节一致**（未被覆盖/删除）。
  - `.gitignore`（Git `check-ignore` 实测）会忽略 `.gradle/`、`app/build/`、`local.properties`、`.idea/`、`*.iml`、`*.jks`、`*.keystore`、`*.p12`；不会忽略 `README.md`、`LICENSE`、Java 源码、`mipmap` 资源、`magi_archive.json`、`archive/ARCHIVE_INDEX.md`、`CHANGELOG.md`、`HISTORY_AUDIT.md`、`gradle-wrapper.jar`。
- 与原 V70 源码包对比：**45 个原始文件逐字节相同**；仅有 5 个文件因发布准备而修改：`app/build.gradle`、`README.md`、`docs/KNOWN_ISSUES.md`、`CHANGELOG.md`、`HISTORY_AUDIT.md`。业务 Java 源码、资源、`magi_archive.json` 与历史归档索引均未改。新增文件为 Wrapper 四个文件、`.gitignore`、`.gitattributes`、`LICENSE`、`THIRD_PARTY_NOTICES.md`、三个 `scripts/` 文件、两份新增 docs、release workflow、本报告与档案报告。
- 最终源码 ZIP（由 `git archive` 从最终本地提交生成）解压自包含复核：92 个 ZIP 条目、66 个文件、CRC 全部正常；`gradlew` 与 `scripts/` 均保留 Unix 可执行权限（`0100755`）且为 LF；解压根目录直接包含 `gradlew`、`settings.gradle`、`app/build.gradle`，**没有 `LCLSound/LCLSound/` 嵌套**，也无 `.git/`、`build/`、`.gradle/`、`local.properties`、keystore 等不应分发内容。将 ZIP 解压到空目录后执行 `./gradlew --version`（Gradle 8.9）成功，并执行 `./gradlew assembleDebug` 成功（BUILD SUCCESSFUL in 28s，31 tasks executed），生成的 Debug APK 大小 516,898 字节、SHA-256 `5D86946FAFA811AEB93D9B677784476BC39FB57D72D1DA73C69EA2FC5A9A3F9F`，与交付的 Debug APK **完全一致**。

## 5. 构建中的编译提示

- `javac` 输出了“某些输入文件使用了已过时的 API”及 `-Xlint:deprecation` 提示（源码既有提示）；无编译错误、无 `FAILURE`，Debug/Release 均构建成功。

## 6. 未验证 / 未执行 / 失败项

**失败项：无**（本次要求范围内的实际执行项目全部通过）。

**本次未验证或未执行：**

1. **未上传 GitHub、未创建 Tag、未创建 GitHub Release**（按训练员要求只做本地准备）。
2. **GitHub Actions 远端未实际运行**：`release.yml` 只完成 YAML 解析与静态流程检查；远端 Actions 的 Secrets 注入、下载缓存、`gh release create` 需训练员上传仓库、配置 Secrets 并推送 `v*` Tag 后实际确认。
3. **未用训练员最终生产 keystore 测试**：本地签名使用机器上既有的本地 release keystore（CN=DriveMusic Release，非仓库文件）；若训练员为 GitHub 正式发布准备另一把新 keystore，需要自行运行一次签名 Release 构建并核对新的证书指纹。工作流本身不限定证书 DN，只验证签名有效且非 Debug 证书。
4. **未重新执行 Android 5.1.1 车机 / 模拟器运行验收**：本次只完成本地构建与静态/产物级验证。`magi_archive.json` 中记录的 V70 训练员历史实机反馈不属于本次构建测试。
5. **未实际执行完整 `lintRelease` 报告**：`assembleRelease` 的 `lintVital` 已实际执行通过；`lint { disable 'ExpiredTargetSdkVersion' }` 是针对固定 API 28 车机目标的显式政策豁免，不宣称已通过 Google Play 目标 API 审核。
6. **未验证无 Secrets 时的远端失败/报错 UX**：本地构建有签名环境变量；工作流对缺失 Secrets 有显式检查和失败分支，但未在远端验证。

## 7. 最终签名来源说明

- 本地交付的 Release APK 是**真实签名**的：`apksigner` 显示 `Verifies`，v1/v2 通过，certificate DN `CN=DriveMusic Release, O=DriveMusic, C=CN`，certificate SHA-256 `D0850DFD04A8684F38120C59880696FB1E7FB7D4A8A33E824D4693B60B7FA6D4`。
- 该密钥为训练员本机此前生成的既有 release 密钥（保存在仓库外的私有目录，**未进入仓库/源码 ZIP**）；本次没有新建密钥，也没有把密钥或密码写入公开项目。
- GitHub Actions 工作流使用 `.github/workflows/release.yml` 中映射的 `LCLSOUND_KEYSTORE_*` Secrets；训练员应按 [`docs/SIGNING_AND_SECRETS.md`](../SIGNING_AND_SECRETS.md) 自行生成/备份正式 keystore 并配置 Secrets。远端 CI 尚未运行，因此不能把本地签名包称为“由 GitHub Actions 正式发布的包”。

## 8. 产物哈希与证据日志

| 文件 | 大小 | SHA-256 |
| --- | ---: | --- |
| `LCLSound_3.33.70_MAGI_V70_debug.apk` | 516,898 | `5D86946FAFA811AEB93D9B677784476BC39FB57D72D1DA73C69EA2FC5A9A3F9F` |
| `LCLSound_3.33.70_MAGI_V70_release.apk` | 434,914 | `807B4F354EA0107E09AAACCCBEEED31447927E9A75DDB1CFE03D31A9DBB2FF0C` |
| `LICENSE` | 35,149 | `3972DC9744F6499F0F9B2DBF76696F2AE7AD8AF9B23DDE66D6AF86C9DFB36986` |
| `gradle-wrapper.jar` | 43,504 | `498495120A03B9A6AB5D155F5DE3C8F0D986A449153702FB80FC80E134484F17` |

源码 ZIP 与全部交付件的最终 SHA-256 见交付目录 `SHA256SUMS.txt`（源码 ZIP 内含本报告，因此其最终哈希在 ZIP 生成后记录）。

本地证据日志（交付目录的 `verification_evidence/` 中提供副本）：`gradlew-version.log`、`assembleDebug-gradlew.log`、`build-release-script.log`、`verify-release-script.log`、`verify-archive-script.log`、`repo-static-checks.log`。


## 9. 发布文档修订补充（2026-12-19）

- 本报告及发布文档中的 GitHub 仓库地址已统一更新为 `https://github.com/NakiamiX/LCLSound`。
- `.github/workflows/release.yml` 已增加 Tag 与 `app/build.gradle` 中 `versionName` 一致性检查；不匹配时在签名构建前终止。
- `THIRD_PARTY_NOTICES.md` 已明确标注随仓库分发的视觉素材由项目团队使用 Google Gemini 生成，并补充 AI 生成内容与 EVA 等第三方知识产权的边界说明。
- 本次修订仅涉及文档与 Release 工作流，不修改 Android Java 源码、资源文件、`magi_archive.json` 或已提供的 Debug/Release APK。工作流改动仍需在 GitHub Actions 远端实际运行验证。
