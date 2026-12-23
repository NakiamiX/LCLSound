# LCL Sound 当前已知问题与待办事项

1. **低内存车机进程回收不可绝对避免**：`START_STICKY`、前台服务与 WakeLock 只能降低被杀概率，厂商固件强制清理仍可能导致进程终止；本版保留 `intent == null` 重建恢复与持久化 `user_paused` 保护。
2. **车机硬件 codec 差异**：FLAC / AAC / OGG 播放稳定性依赖固件底层解码器，需在目标车机上验收。
3. **在线歌词依赖第三方服务**：NetEase / Kugou / QQ 音乐 / LRCLIB 公开接口可能变化或不可用；请遵守第三方服务条款与版权规定。
4. **极端非标系统与带鱼屏差异**：Android 10+ 手势导航栏已完成全透明 edge-to-edge 适配（OriginOS 15 实机通过），极少数定制固件与极端超宽带鱼屏仍建议按目标设备实测。
5. **历史归档原始 ZIP 不随仓库分发**：`archive/ARCHIVE_INDEX.md` 只是索引；早期部分版本的逐版详细 diff 仍未全部补录。


## V128 尚待運行驗證的項目

- `PlaybackPrefs` 仍有少量播放狀態由主進程與 `:playback` 分別讀取；本版未作資料層遷移，需以雙進程日誌驗證後再設計權威狀態來源。
- V124 已接通 `manual_locked` 手動封面選取 UI 與 `decodeManualCoverUri()` 顯示鏈路；跨進程持久化 URI 權限（特別是 Android 5.1.1 與 Android 15 系統相冊差異）仍待雙端實機驗證。
- V123 已實裝歌詞切行增量刷新（僅更新前後 2 行 View）；長歌詞首次完整建立 View 與死海文書首次 JSON／CRC 同步載入仍待量測 API 22 設備實際卡頓後再決定是否虛擬化或異步化。
- V122 尚未執行 Gradle、R8、正式簽名、GitHub Actions、模擬器或真機測試；不得將靜態檢查視為發布驗收。
