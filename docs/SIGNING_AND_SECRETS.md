# 本地签名密钥与 GitHub Actions Secrets 配置

本文说明如何安全地将 **LCL Sound（`com.lclsound.player`）** 的既有 Release 签名密钥接入 GitHub Actions。

> **重要：自 2026-12-22 起，LCL Sound 已正式迁移至全新 `LCL Sound Release` 签名证书（旧 `DriveMusic Release` / V70 证书已停用归档）。后续版本必须继续使用同一把新 keystore，才能保持覆盖升级连续性。**

## 1. 确认现行 LCL Sound Release keystore

现行正式 Release 证书信息（已由 `LCLSound_3.33.107_release_3.apk` 实测验证）：

- 证书 SHA-256：`C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B`
- 证书 DN：`CN=LCL Sound Release, O=LCL Sound, C=CN`
- 本地 keystore：`E:\AndroidSigning\LCLSound\LCLSound-release.p12`（alias：`lclsound-release`）

历史归档证书（已停用，仅留作记录）：

- 旧证书 SHA-256：`D0850DFD04A8684F38120C59880696FB1E7FB7D4A8A33E824D4693B60B7FA6D4`
- 旧证书 DN：`CN=DriveMusic Release, O=DriveMusic, C=CN`

请继续使用上述现行 **`LCL Sound Release` keystore**（`E:\AndroidSigning\LCLSound\LCLSound-release.p12`，alias：`lclsound-release`），不要回退使用已停用的旧 `DriveMusic Release` / V70 证书。不要把密钥文件或密码发到聊天中。

使用 JDK 17 的 `keytool` 检查证书：

```powershell
keytool -list -v -keystore "E:\AndroidSigning\LCLSound\LCLSound-release.p12" -alias lclsound-release
```

核对输出的 SHA-256 指纹必须与上面的现行 **`LCL Sound Release` 指纹**（`C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B`）一致。若不一致，先停止，不要配置或触发 Release；应先找回正确密钥。

## 2. 配置 GitHub 仓库 Secrets

打开 <https://github.com/NakiamiX/LCLSound> → **Settings → Secrets and variables → Actions → New repository secret**，建立以下 4 个 **Repository secrets**：

| Secret 名称 | 值 |
| --- | --- |
| `LCLSOUND_KEYSTORE_BASE64` | 现行 `LCLSound-release.p12` 文件的单行 Base64 文本 |
| `LCLSOUND_KEYSTORE_PASSWORD` | 该 keystore 的 store password |
| `LCLSOUND_KEY_ALIAS` | 该 keystore 中实际的 key alias |
| `LCLSOUND_KEY_PASSWORD` | 对应 key password |

### 生成 Base64

PowerShell（将路径替换为实际的既有 keystore 路径）：

```powershell
$b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\keystores\<原有密钥文件名>"))
$b64 | Set-Clipboard
```

Linux/macOS：

```bash
base64 < "$HOME/keystores/<原有密钥文件名>" | tr -d '\n'
```

将剪贴板中的单行内容粘贴到 `LCLSOUND_KEYSTORE_BASE64` 的 GitHub Secret 值栏。其余三个 Secret 分别填写原有 keystore 的真实密码和 alias。

**不要将 keystore、密码或 Base64 内容提交到仓库、源码 ZIP、Issue、PR 或聊天中。** 不要把 Secret 值截图发给任何人。

## 3. 工作流如何使用 Secrets

`.github/workflows/release.yml`：

1. 仅由推送 `v*` 格式的 Tag 触发；
2. 将 `LCLSOUND_KEYSTORE_BASE64` 解码到 Runner 临时目录；
3. 通过环境变量向 Gradle 传入签名文件路径、store password、alias 和 key password；
4. 构建签名 Release APK，并校验包名、版本、签名和 zipalign；
5. 校验死海文书 JSON/CRC32，生成源码 ZIP 与 SHA256 清单；
6. 创建 GitHub Release 并上传附件；
7. 无论成功或失败，清理 Runner 临时目录中的解码密钥文件。

工作流顶层权限为 `contents: read`，只有发布 Job 具有 `contents: write`。

## 4. 本地签名构建（可选）

PowerShell：

```powershell
$env:LCLSOUND_KEYSTORE_FILE = "$env:USERPROFILE\keystores\<原有密钥文件名>"
$env:LCLSOUND_KEYSTORE_PASSWORD = '<原有 store password>'
$env:LCLSOUND_KEY_ALIAS = '<原有 alias>'
$env:LCLSOUND_KEY_PASSWORD = '<原有 key password>'

.\gradlew.bat assembleRelease --no-daemon
```

Linux/macOS/Git Bash：

```bash
export LCLSOUND_KEYSTORE_FILE="$HOME/keystores/<原有密钥文件名>"
export LCLSOUND_KEYSTORE_PASSWORD='<原有 store password>'
export LCLSOUND_KEY_ALIAS='<原有 alias>'
export LCLSOUND_KEY_PASSWORD='<原有 key password>'
./gradlew assembleRelease --no-daemon
```

未设置签名环境变量时，Release 产物不会附加正式签名，不能直接作为正式发布 APK。

## 5. 签名验证命令

```bash
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
"$ANDROID_HOME/build-tools/35.0.0/aapt" dump badging app/build/outputs/apk/release/app-release.apk | head -n 3
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c -P 16 4 app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
```

Windows 对应工具后缀为 `.exe` / `.bat`。也可运行 `scripts/verify-release.sh`。
