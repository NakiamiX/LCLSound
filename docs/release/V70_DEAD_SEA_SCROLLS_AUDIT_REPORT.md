# LCL Sound V70 死海文書档案校验报告

- 日期：2026-12-19
- 对象：`app/src/main/assets/magi_archive.json`（死海文書 // DEAD SEA SCROLLS 2.0）
- 结论：**JSON 结构、版本一致性、归档计数、锚点、唯一性、`MAGI_ARCHIVE_V3` 规范 CRC32 与 APK 内嵌副本校验全部通过。**
- 复算工具：`scripts/verify-archive.py`（Python 标准库独立实现，不依赖 Android `org.json` 或 Java 代码运行）

## 1. 文件与来源校验

| 项目 | 值 |
| --- | --- |
| 原始 V70 源码 ZIP | 2,125,388 字节；SHA-256 `738C0CAC0EFEE52E3F8AB0FA1A24535B32D2E9A3B06FF2518A225BFD3EB02D21` |
| 原始 ZIP CRC 测试 | `zipfile.testzip()` → `None`（全部条目 CRC 正常）；50 个条目 |
| `magi_archive.json` 大小 | 67,969 字节 |
| `magi_archive.json` SHA-256 | `30157cf97e18d82f063696dc186ab461c70f6ee21bc9619eb802fc5f3479ae35` |
| JSON 解码 | UTF-8 严格解码成功，`json.loads` 完整解析成功 |
| `schemaVersion` | `2` |
| `archiveName` / `displayTitle` | `MAGI Archive` / `死海文書 // DEAD SEA SCROLLS 2.0` |

## 2. 版本与构建配置一致性

| 字段 | 档案值 | `app/build.gradle` / APK |
| --- | --- | --- |
| `currentVersion` | `3.33.70` | `versionName '3.33.70'`；APK badging `versionName='3.33.70'` |
| `currentVersionCode` | `33370` | `versionCode 33370`；APK badging `versionCode='33370'` |
| `systemStatus.currentVersion` | `3.33.70` | 一致 |
| `systemStatus.versionCode` | `33370` | 一致 |
| `applicationId` | —（JSON 不保存） | `com.lclsound.player`（README、Gradle、APK 一致） |

## 3. 内容计数与完整性约束

| 项目 | 档案实际值 | integrity 声明/基线 | 结果 |
| --- | ---: | ---: | --- |
| versions | 49 | `expectedVersions=25`；`versionCount=49` | 通过（49 ≥ 25，且等于声明计数） |
| fixes | 30 | `expectedFixes=20`；`fixCount=30` | 通过（30 ≥ 20，且等于声明计数） |
| timeline | 15 | `expectedTimeline=5`；`timelineCount=15` | 通过（15 ≥ 5，且等于声明计数） |
| narrativeArchive.works | 6 | —（不计入 CRC 规范串） | 解析结构有效 |
| narrativeArchive.contributors | 4 | —（不计入 CRC 规范串） | 解析结构有效 |

- `anchorVersions` 共 15 个，**全部存在于 versions 列表，缺失 0 个**：
  `0.3`、`0.4 Lyrics`、`0.5 UI`、`0.6 Integrated`、`1.3.0–1.6.0`、`3.33.36`、`3.33.37`、`3.33.38`、`3.33.39`、`3.33.40`、`3.33.41`、`3.33.42`、`3.33.43`、`3.33.45`、`3.33.46`。
- `versions` 共 49 条版本名**无重复**；最新到最旧为 `3.33.70` → `0.3`；最大 `versionCode=33370` 与当前版本一致。
- `fixes` 共 30 条，ID `FIX-30` → `FIX-01`，**无重复**。
- 所有版本条目的 `items`、修复 `detail`、时间线 `summary`/`decision`、`systemStatus.buildChecks` / `knownIssues` / `todos` 均可正常解析为字符串。

## 4. 独立 CRC32 复算

`MagiArchiveStore.verifyIntegrity()` 的 `MAGI_ARCHIVE_V3` 规范串算法用 Python 标准库 `zlib.crc32` 独立重做，步骤如下：

1. 前缀：`MAGI_ARCHIVE_V3|` + `currentVersion` + `currentVersionCode` + versions/fixes/timeline 的实际条数；
2. 每个版本：`V:<version>|<versionCode>|<date>|<status>|<title>|<contributor>|`，随后按序连接每个 `items`（`item;`）与换行；
3. 每个修复：`F:<id>|<version>|<status>|<title>|<detail>\n`；
4. 每个时间线：`T:<era>|<actor>|<summary>|<decision>\n`；
5. `systemStatus`：`S:<targetDevice>|`、每个 buildCheck `label=state;`、`|`、每个 knownIssue `;`、`|`、每个 todo `;`；
6. 以 UTF-8 编码，计算 `zlib.crc32 & 0xFFFFFFFF`，格式化为 8 位大写十六进制。

| 项目 | 值 |
| --- | ---: |
| 规范串字节数 | 45,572 |
| 声明 `integrity.crc32` | `98336282` |
| Python `zlib.crc32` 复算 | `98336282` |
| 结果 | **一致，通过** |

> 覆盖边界（如实说明）：按当前 Java `MagiArchiveStore.verifyIntegrity()` 实现，`narrativeArchive`（作品与贡献者名单）**不包含在 CRC 规范串中**；它只参与了完整 JSON 解析的语法检查。`crc32` 保护的是 versions/fixes/timeline/systemStatus 及当前版本计数等主档案结构。

## 5. APK 内嵌档案校验（R8/资源压缩后）

`python scripts/verify-archive.py app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/debug/app-debug.apk` 实际执行：

| 检查 | Debug APK | Release APK |
| --- | --- | --- |
| `assets/magi_archive.json` 存在 | 是 | 是 |
| 与源 JSON **逐字节相同** | 是（SHA-256 `30157c…9ae35`） | 是（SHA-256 `30157c…9ae35`） |
| APK ZIP 条目 CRC 校验 | 通过（`testzip()=None`） | 通过（`testzip()=None`） |
| 嵌入 JSON 计数/锚点/CRC32 | 49/30/15、缺失 0、`98336282` | 49/30/15、缺失 0、`98336282` |
| 结果 | PASS | PASS |

APK ZIP 内含 `assets/magi_archive.json` 67,969 字节且字节一致，说明 R8 与 `shrinkResources` 没有破坏或移除该离线档案。

## 6. 历史归档索引与未验证范围

- `archive/ARCHIVE_INDEX.md` 是历史归档 ZIP 的**索引**；其中表格含 99 行（早期 97 行 + 后续追加的 V42/V43 两行）。原始 97 份历史 ZIP 未随本次 V70 源码包提供，**本次没有对这些未分发历史 ZIP 做文件级 CRC/内容复核**，只确认了索引文档存在且保留。
- 本报告未在真实 Android 设备上重新打开 `STORY RECORDS` 阅读全部正文做视觉验收；本次验证为 JSON/算法级复算与 APK 内容校验，不替代训练员实机 UI/阅读体验验收。
- 未发现 JSON 语法错误、计数不一致、缺失锚点、重复版本/修复 ID 或 CRC32 不匹配；本次档案校验无失败项。

## 7. 可复现命令

```bash
python3 scripts/verify-archive.py
python3 scripts/verify-archive.py app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/debug/app-debug.apk
```
