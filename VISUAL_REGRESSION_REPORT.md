# VISUAL_REGRESSION_REPORT · LCL Sound V193–V200

本报告记录 V193–V200 基于真机截图验收的视觉与动效问题及修复状态。

## 1. 已验证视觉基线（V193 → V194）
| 版本 | 证据截图 | 现象 | 处理与结果 |
|---|---|---|---|
| V193 | `1000212122.jpg`（V192 横屏对比） | 横屏唱片被 `maxR` 过度限制，外圈存在空隙 | 释放横屏 `maxR` 钳制并光学居中，收紧封面与外圈融合比例（`ringStyle` 1/2/3：`0.935f` / `0.960f` / `0.930f`）；用户实机截图 `1000212123.jpg` 确认融合观感显著改善 |
| V194 | `1000212123.jpg`（V193 横屏暴走模式） | 暴走模式下左上角 `LCL Sound // UNIT-00` 徽标重新压在唱片上，中心播放键保持蓝色 | 移除 `useAltTopBar` / `hideTopBar` 中的紧急模式例外；非经典模式下将 `btnPlay` 染为 `COLOR_EMERGENCY_RED` |

## 2. V200 视觉与动效修复项
1. **液態玻璃（`ringStyle == 1`）旋转一圈线条跳帧修复**
   - `EvaThemeViews.java`：使用单调 `while (< 0) += 360` / `while (>= 360) -= 360` 取代 `%` 取模回绕，并使用对称连续的 `SweepGradient` 端点（`cClear = Color.argb(28, 232, 240, 255)`，stops `{0f, 0.14f, 0.26f, 0.50f, 0.68f, 0.84f, 1f}`）。
2. **后台切回 / 解锁恢复唱片卡顿修复**
   - `LclSyncTurntableView.resetRotationClock()` 清空上一帧时间戳基线，单帧旋转 `delta` 钳制在 `[-4.5f, +4.5f]`。
   - `MainActivity.onResume()` 先重置时钟并延迟 `64ms` 恢复背景动效、唱片动画与 `uiTicker`；`onPause()` 取消待执行回调并重置时钟，避免切回首帧与系统解码/窗口过渡争抢主线程。
3. **默认视觉配置升级**
   - 默认主题：**EVA-00 蒼藍**（ID `0`）
   - 默认唱片外圈：**液態玻璃**（ID `1`）
   - 默认背景氛圍：**流光極光**（style `1`）
   - 保留「柔光模糊」原始通透参数（`alpha=155`, `washPaint=argb(56,4,4,8)`, vignette `centerY=0.44h/radius=0.74x/alpha=115`）。
