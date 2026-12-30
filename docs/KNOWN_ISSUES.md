# LCL Sound 当前已知问题与待办事项

1. **低内存车机进程回收不可绝对避免**：`START_STICKY`、前台服务与 WakeLock 只能降低被杀概率，厂商固件强制清理仍可能导致进程终止；本版保留 `intent == null` 重建恢复与持久化 `user_paused` 保护。
2. **车机硬件 codec 差异**：FLAC / AAC / OGG 播放稳定性依赖固件底层解码器，需在目标车机上验收。
3. **在线歌词依赖第三方服务**：NetEase / Kugou / QQ 音乐 / LRCLIB 公开接口可能变化或不可用；请遵守第三方服务条款与版权规定。
4. **极端非标系统与带鱼屏差异**：Android 10+ 手势导航栏已完成全透明 edge-to-edge 适配（OriginOS 15 实机通过），极少数定制固件与极端超宽带鱼屏仍建议按目标设备实测。
5. **历史归档原始 ZIP 不随仓库分发**：`archive/ARCHIVE_INDEX.md` 只是索引；早期部分版本的逐版详细 diff 仍未全部补录。


## 歷史待運行驗證項目

- **跨進程播放狀態**：`user_paused` 已遷移至 `CoverRollStore` 的 SQLite `cover_config` 權威鍵；播放佇列、最後曲目與進度仍沿用 SharedPreferences，雖由播放服務作主要寫入者，仍需以雙進程日誌驗證其快取一致性。
- V124 已接通 `manual_locked` 手動封面選取 UI 與 `decodeManualCoverUri()` 顯示鏈路；跨進程持久化 URI 權限（特別是 Android 5.1.1 與 Android 15 系統相冊差異）仍待雙端實機驗證。
- V123 已實裝歌詞切行增量刷新（僅更新前後 2 行 View）；長歌詞首次完整建立 View 與死海文書首次 JSON／CRC 同步載入仍待量測 API 22 設備實際卡頓後再決定是否虛擬化或異步化。
- V122 尚未執行 Gradle、R8、正式簽名、GitHub Actions、模擬器或真機測試；不得將靜態檢查視為發布驗收。

## V131 審查後補充說明（`3.33.131` / `33431`）
- `V123`–`V130` 檔案狀態標記為「已通過」屬於訓練員授權之「無異常反饋即收口」規則，不等同於全量實機回歸已完成。
- `FIX-127`（亮屏暫停態續播）、`FIX-128`（手動封面持久授權回退私有快取與原子寫入）及 `FIX-129`（SQLite 覆寫返回值與 UI 校驗）已完成源碼修復與靜態核對，Android 5.1.1 API 22 與 Android 15 實機回歸待執行（`NEED DEVICE`）。

## V132 死海文書性能優化補充（`3.33.132` / `33432`）
- `FIX-131` / `FIX-132` 已完成死海文書非同步載入、進程級已驗證快取與欄位懶渲染／滾動狀態保留（靜態核對通過）；實際 API 22 老車機與手機上的分階段耗時（`dialogShownMs` / `readMs` / `parseMs` / `verifyMs` / 峰值內存）待實機採集（`NEED DEVICE`）。
7. **V136 AT 力場穩定性驗收**：TRAINER 已於 2026-12-23 確認 V136 通過；其手勢計時、短按路由、動畫清理與全屏幾何作為 V137.1 穩定基線。

## V137.1 ABSOLUTE BARRIER 視覺精修審查項目（`3.33.138` / `33438`）

- 確認六邊形膜面確實隨八邊形裁切邊界從唱片中心向外揭示，不再整屏瞬間出現。
- 確認雙層邊界與膜面同步抵達四角，並保留約 200ms FIELD STABILIZATION 後再交接歌詞。
- 確認八頂點依序點亮、膜面透明度與尾段淡出自然，沒有遮蔽主介面資訊。
- 確認 CarLite 30ms 節流下沒有明顯掉幀或觸控阻塞；正常模式沿用 15ms 節流。
- 確認切歌自動展開仍不進入歌詞頁，手動長按仍只在蓄滿後觸發一次觸覺回饋。
- Gradle Debug／Release、R8、正式證書 APK 驗簽及實機回歸按訓練員指定的既定流程處理；本文件不將其重複列為每版阻塞條件。

## V192 音訊焦點與系統鏈路審查（`3.33.192` / `33492`）

- 已修復：準備中焦點暫失／恢復競態、準備中暫停與繼續、媒體會話／通知／媒體按鍵共用播放意圖、顯式暫停釋放焦點、切歌與播放器釋放清理舊焦點／WakeLock；API 26+ 採用支援 delayed focus gain 的 `AudioFocusRequest`，API 22 保留相容路徑。
- 已修復：`user_paused` 跨進程 SharedPreferences 快取分歧；改由 SQLite `cover_config` 提供權威讀寫。
- 已修復：線上歌詞記憶體結果不再寫入共用暫存檔；網路文字回應設大小上限；更新器不再以唯一但 edition 不明的 APK 作跨 FULL/CARLITE 回退。
- 靜態與資料完整性檢查通過；Gradle 8.9 因執行環境無法連線下載、Android SDK 未提供，編譯／Lint／R8 未能執行。API 22 與 Android 15+ 的實機驗收仍屬 `NEED DEVICE`，不得以靜態檢查代替。
- GitHub Actions 第三方 Action 已全部改為 40 位 commit SHA，舊 `build-apk.yml` 也改為 `contents: read`；CI 靜態門禁會拒絕重新引入可變 tag。
- Android 15 的 `BOOT_COMPLETED` 禁止啟動 `mediaPlayback` 前台服務，以及 Android 15 音訊焦點 top-app／FGS 條件，官方變更目前針對 target SDK 35+；本工程維持 `targetSdk 28` 以保留既定 API 22 車機相容性。若未來提高 targetSdk，必須先重設開機續播與背景音訊焦點啟動流程。
