# LCL Sound 本地构建与 GitHub Release 流程

本文适用于 **LCL Sound 3.33.138（`V137.1`，ABSOLUTE BARRIER 視覺精修）**。仓库地址：<https://github.com/NakiamiX/LCLSound>。

## 1. 前置环境

- JDK 17（如 Eclipse Temurin 17）
- Android SDK Platform 35、Build-Tools 35.0.0
- 环境变量 `ANDROID_HOME`（或 `ANDROID_SDK_ROOT`）指向 Android SDK；`JAVA_HOME` 指向 JDK 17
- 仓库已包含 Gradle Wrapper **8.9**：`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`gradle/wrapper/gradle-wrapper.properties`
- 不需要全局安装 Gradle；首次运行 Wrapper 会按照 `distributionUrl` 下载并校验 Gradle 8.9（`distributionSha256Sum` 已写入 properties）

Windows 下把下文 `./gradlew` 替换为 `.\gradlew.bat`；在 PowerShell 中也可直接运行 `.\gradlew.bat ...`。

## 2. Debug 构建

```bash
./gradlew assembleFullDebug assembleCarLiteDebug --no-daemon
```

产物：`app/build/outputs/apk/full/debug/app-full-debug.apk` 与 `app/build/outputs/apk/carLite/debug/app-carLite-debug.apk`。

Debug 构建使用 Android 默认调试证书，仅用于开发/测试，不应作为正式发布包。

## 3. 正式签名 Release 构建

### 3.1 使用既有正式 keystore

继续使用已验证的现行 `LCL Sound Release` 证书（alias `lclsound-release`）。**不得重新生成、替换或回退到 V70 旧证书。** 按 [`SIGNING_AND_SECRETS.md`](SIGNING_AND_SECRETS.md) 核对现有证书指纹；原始 keystore 永不进入源码 ZIP 或公开仓库。

### 3.2 设置签名环境变量

PowerShell：

```powershell
$env:LCLSOUND_KEYSTORE_FILE = "$env:USERPROFILE\keystores\lclsound-release.p12"
$env:LCLSOUND_KEYSTORE_PASSWORD = '<storePassword>'
$env:LCLSOUND_KEY_ALIAS = 'lclsound-release'
$env:LCLSOUND_KEY_PASSWORD = '<keyPassword>'
```

bash：

```bash
export LCLSOUND_KEYSTORE_FILE="$HOME/keystores/lclsound-release.p12"
export LCLSOUND_KEYSTORE_PASSWORD='<storePassword>'
export LCLSOUND_KEY_ALIAS='lclsound-release'
export LCLSOUND_KEY_PASSWORD='<keyPassword>'
```

### 3.3 构建

```bash
./gradlew assembleFullRelease assembleCarLiteRelease --no-daemon
```

（或运行 `bash scripts/build-release.sh`，它先执行 `clean`，再分别构建 `assembleFullRelease` 与 `assembleCarLiteRelease` 并检查两个产物。）

产物：`app/build/outputs/apk/full/release/app-full-release.apk` 与 `app/build/outputs/apk/carLite/release/app-carLite-release.apk`。

Release 构建配置（见 `app/build.gradle`）：

- `minifyEnabled true`：R8 代码压缩、优化与混淆；
- `shrinkResources true`：移除未使用资源；
- `proguardFiles`：`proguard-android-optimize.txt` + `app/proguard-rules.pro`；
- `lint { disable 'ExpiredTargetSdkVersion' }`：项目为 Android 5.1.1 车机固定 `targetSdk 28`，显式仅关闭这一项 Google Play 政策检查；Release 的 `lintVital` 仍会运行；
- 只有设置 `LCLSOUND_KEYSTORE_FILE` 等四个环境变量时才附加 `signingConfigs.release`；未设置时产物为未签名包，不能正式发布。

## 4. 校验 Release APK

```bash
bash scripts/verify-release.sh

# 或显式传入单个 / 多个 APK 路径：
bash scripts/verify-release.sh app/build/outputs/apk/full/release/app-full-release.apk app/build/outputs/apk/carLite/release/app-carLite-release.apk
```

Git Bash / Linux / macOS 可使用封装脚本：

```bash
bash scripts/verify-release.sh
```

不带参数时脚本会依次核对 FULL 与 CARLITE 两个 Release APK；也可显式传入一个或多个 APK 路径。脚本核对 APK 是否非 `debuggable`、包名 `com.lclsound.player` 与 `versionCode`/`versionName` 是否匹配 `app/build.gradle`、`apksigner` 是否验证通过、证书 SHA-256 是否严格匹配既有 LCL Sound Release 指纹 `C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B`、`zipalign` 是否通过，并输出 APK SHA-256。

## 5. GitHub Actions

### 5.1 已有 Debug CI（保留）

`.github/workflows/build-apk.yml` 未被移除或覆盖：

- 触发：推送到任意分支、手动 `workflow_dispatch`；
- 运行：JDK 17、Android SDK、Gradle 8.9，执行 `./gradlew assembleFullDebug assembleCarLiteDebug --no-daemon`，并分别上传两个 Debug APK artifact；
- 分別上傳 artifact：`LCLSound-<versionName>-full-debug-apk` 與 `LCLSound-<versionName>-carLite-debug-apk`（版本名稱動態讀取 `app/build.gradle`）。

### 5.2 Tag 触发的正式发布工作流

新增 `.github/workflows/release.yml`：

- 触发：**推送 `v*` 格式的 Tag**（版本 Tag 由发布负责人在验收后明确创建，例如 `v3.33.133`；本次 V133 源码迭代未创建 Tag）；
- 运行环境：`ubuntu-latest`、JDK 17、Android SDK Platform 35 / Build-Tools 35.0.0、Gradle Wrapper 8.9；
- 从 Repository Secrets 读取 `LCLSOUND_KEYSTORE_BASE64`、`LCLSOUND_KEYSTORE_PASSWORD`、`LCLSOUND_KEY_ALIAS`、`LCLSOUND_KEY_PASSWORD`（详见 `SIGNING_AND_SECRETS.md`）；
- 执行 `scripts/build-release.sh` 进行签名 Release 构建；
- 执行 `scripts/verify-release.sh` 检查 APK 存在、签名、非 debuggable、包名、版本号与对齐；
- 用 `git archive` 生成源码 ZIP（直接包含 `gradlew`、`app/` 等，无嵌套 `LCLSound/LCLSound/`），并把构建/校验脚本复制为独立附件；
- 计算并写入 `SHA256SUMS.txt`；
- 用 GitHub CLI 创建 GitHub Release，上传：
  - `LCLSound-<version>-release.apk`
  - `LCLSound-<version>-source.zip`
  - `LCLSound-<version>-build-release.sh`
  - `LCLSound-<version>-verify-release.sh`
  - `LCLSound-<version>-verify-archive.py`
  - `SHA256SUMS.txt`
- 权限最小化：工作流顶层 `contents: read`，只有发布 Job 具备 `contents: write`；
- 构建完成或失败都会清理 `$RUNNER_TEMP` 中解码出的临时 keystore。

### 5.3 触发 Tag 示例（仅在训练员确认后手动执行）

```bash
git tag v3.33.133
git push origin v3.33.133
```

推送 Tag 会自动运行 `.github/workflows/release.yml`。**在正式确认前，请不要执行这一步；本仓库的本地交付准备未上传 GitHub、没有创建 Tag，也没有创建 Release。**

## 6. 发布前验证记录

历史 `V70` 发布前验证档案见（不代表 `V133` 独立自动化测试报告）：

- [`docs/release/V70_BUILD_VERIFICATION_REPORT.md`](release/V70_BUILD_VERIFICATION_REPORT.md)
- [`docs/release/V70_DEAD_SEA_SCROLLS_AUDIT_REPORT.md`](release/V70_DEAD_SEA_SCROLLS_AUDIT_REPORT.md)


## 7. V133 本次源码交付状态

- 源码版本：`3.33.133` / `33433`；FULL / CARLITE 共用 `applicationId`，最低 API 22 与原签名配置保持不变。
- 本次静态交付不包含 APK；Gradle / R8 / `shrinkResources` / 正式签名 / API 22 实机 / 手机端回归均未执行。
- 正式 Release 必须继续使用项目既有 `LCL Sound Release` 证书；不得新建、迁移或替换密钥。
- GitHub Tag 与 Release 必须在两个 flavor 构建、签名指纹核对和设备验收完成后，由发布负责人另行执行。

## Release 正文与发布署名约定

- APK 与源码包文件名保持不变：`LCLSound-<version>-full-release.apk`、`LCLSound-<version>-carLite-release.apk`、`LCLSound-<version>-source.zip`（不追加个人署名后缀）。
- `.github/workflows/release.yml` 在新建 GitHub Release 时，自动从 `CHANGELOG.md` 提取对应 `## <version>` 段落作为正文，并附带版本对比链接与发布署名行：
  `built-by-DeepSeek-Whale — official release build & publish attribution (build, packaging & publishing only; does not represent application development or architecture review)`
- 若目标 Tag 的 Release 已存在，workflow 仅上传/覆盖资产，不覆写已有的标题与正文。
