# TEST_REPORT · LCL Sound V202 (`3.33.202` / `33502`)

## 1. JUnit 4 单元测试清单

| 测试类 | 行数 | `@Test` 数 | 覆盖范围 |
|---|---:|---:|---|
| `player/PlaybackStateMachineTest.java` | 135 | 9 | 播放/暂停/切歌/循环模式/边界状态转移 |
| `LyricsParserTest.java` | 70 | 5 | LRC 时间戳解析、异常行容错、`-1L` 回退行为 |
| `ui/PlayerFormattersTest.java` | 33 | 3 | 时间与标题信息格式化 |
| `ui/LyricsSyncHelperTest.java` | 23 | 2 | 偏移裁剪（对齐 `±120,000 ms`）与索引查找 |
| `update/UpdateFlavorGuardTest.java` | 26 | 2 | `full` / `carLite` 更新包风味匹配校验 |
| `data/TrackFilterHelperTest.java` | 26 | 2 | 曲库搜索与筛选规则 |
| **合计** | **313** | **23** | **纯 JVM 可执行，零 Android 设备依赖** |

运行命令：
```bash
./gradlew testFullDebugUnitTest
```

## 2. 本次发布环境静态校验结果（云端沙盒）
- **Java 文件括号/花括号平衡检查**：`44` 个 Java 文件，`0` 个不平衡。
- **`scripts/verify-archive.py`**：与 `magi_archive.json`、`CHANGELOG.md`、`docs/VERSION_HISTORY.md`、`docs/FIX_HISTORY.md`、`HISTORY_AUDIT.md` 对齐后通过（无截断、无 schema 缺口）。
- **`scripts/ci-static-check.py`**：`versionName`（`3.33.202`）、`versionCode`（`33502`）、`:playback` 独立进程、`Api26AudioFocus`、`PlaybackPrefs.isUserPaused()` SQLite 路径、`LyricsParser.parseText(String)` 与 GitHub Actions SHA 锁定全部通过。

## 3. 验证边界声明
云端打包沙盒仅配备 `python3` 与 JRE `java`，不包含 `javac`、Gradle 或 Android SDK。因此：
- **已完成**：源码补丁、44 个 Java 文件括号平衡检查、静态门禁脚本与档案一致性校验。
- **待本地 / GitHub Actions 执行**：`./gradlew testFullDebugUnitTest`、`assembleFullDebug` / `assembleCarLiteDebug` 及真机安装回归（重点回归 V202 默认主题 EVA-00、液態玻璃一圈连续扫光、锁屏/后台恢复 64ms 缓冲动画、精简后的设置页）。
