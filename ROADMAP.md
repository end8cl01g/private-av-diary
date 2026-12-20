# ROADMAP.md — 私映日記由下而上實作與閉環

> 文件序列：`4 / 4`（`STORYTELLING.md` → `SOUL.md` → `AGENTS.md` → `ROADMAP.md`）  
> 狀態：`DONE`（2026-12-20，V2 私人視聽社交語法已完成並通過最終閘門）。

## 1. 大橋施工模型

| 層級 | 軟件結構 | 放行證據 |
| --- | --- | --- |
| 海床勘測 | 問答基線、功能參考範圍、獨立目錄、SDK／JDK／裝置 | 沒有阻塞中的待澄清項；參考原檔及他專案源碼不變 |
| 基樁 | Gradle、Kotlin、Room 模型、媒體複製、雜湊 | JVM 編譯及資料規則測試通過 |
| 橋墩 | Repository 交易、檔案清理、備份／還原暫存 | 重開持久化、原檔不變、失敗可 rollback |
| 試通車跨距 | 新增日記 → 時間軸 → 詳情 → 重開 | 裝置正向斷言且實際測試數大於 0 |
| 全橋合龍 | 相片／短片、錄音／音樂、播放、備份還原 | 離線核心流程及媒體校驗通過 |
| V2 面層 | 私人現代視聽社交語法：Feed、日期光環、短片 Pager、搜尋、九宮格檔案、建立器、珍藏 | 5-tab 實機截圖、JVM reducer 及裝置流程通過 |
| 載重驗收 | lint、單元測試、assembleDebug、裝置測試、追溯 | Story 全數有證據或明確未驗證項 |

## 2. 工作依賴與 rollback

| Task | 依賴 | 實作與輸出 | 驗收 | Rollback | 狀態 |
| --- | --- | --- | --- | --- | --- |
| `TASK-001` | 問答完成 | 建立四份 MD、Gradle Wrapper 與版本目錄 | 文件連結及 ID 完整，Gradle 可解析 | 只移除本輪新專案產物 | `DONE` |
| `TASK-002` | `TASK-001` | Room Entity／DAO／Database 與 Repository | 新增、更新、刪除及查詢可重複 | 新 schema，無歷史 migration；刪新建資料庫 | `DONE` |
| `TASK-003` | `TASK-002` | 原媒體複製、SHA-256、暫存檔及失敗清理 | 原檔雜湊不變，複本雜湊一致 | 刪除本輪孤立複本，不碰原檔 | `DONE` |
| `TASK-004` | `TASK-002` | V1 Compose 時間軸、新增／編輯／刪除及詳情 | 主流程不超過 6 個主要操作 | 還原本輪 UI 檔，不改資料契約 | `DONE` |
| `TASK-005` | `TASK-003`、`TASK-004` | Photo Picker、錄音／音樂及 Media3 播放 | 相片、短片與聲音可離線保存及回看 | 停止並釋放播放器／錄音器，保留原媒體 | `DONE` |
| `TASK-006` | `TASK-003` | ZIP＋`manifest.json` 備份與暫存還原 | 大小、雜湊、路徑及筆數核對；不靜默覆寫 | 還原失敗移除暫存及本輪新檔 | `DONE` |
| `TASK-007` | `TASK-004` 至 `TASK-006` | V1 JVM、Room／備份及 Compose 裝置測試 | XML `tests > 0`、`failures = 0`、`errors = 0` | 修正產品源頭，不刪斷言、不無限重試 | `DONE` |
| `TASK-008` | `TASK-007` | lint、debug APK、README、License 與最終追溯 | 指令全綠，Story 有證據，列出未驗證項 | 保留可重跑產物；不交未驗證項目為完成 | `DONE` |
| `TASK-009` | `TASK-008` | 純 JVM `DiaryUiState` reducer／查詢及分享 helper、V2 純黑主題與原創引言 Artwork | 導覽、Composer、收藏、搜尋與 Pager 狀態 JVM 測試全過 | 移除 V2 UI 檔即可回 V1，資料層未受影響 | `DONE` |
| `TASK-010` | `TASK-002` | Room v2 `isFavorite`、`MIGRATION_1_2`、備份 JSON 珍藏欄位、舊資料升級 | migration 保留舊列且 default false；備份還原保留珍藏 | 加欄位為向後相容；舊 App 資料先 tar 備份 | `DONE` |
| `TASK-011` | `TASK-009`、`TASK-010` | 5-tab 私人現代視聽社交 UI：日期光環、4:5 Feed、短片 Pager、搜尋、九宮格檔案、全屏建立器、雙擊珍藏、系統列深色 | 實機截圖及 Compose 流程通過 | 還原 V1 UI 檔；schema 可保留 v2 | `DONE` |
| `TASK-012` | `TASK-011` | V2 Lint／JVM／裝置／離線重開閘門、文件脫敏及 APK 重新交付 | 最終 `verify.sh` PASS、下載檔雜湊一致、文件零敏感識別 | 重新交付上一版 APK；保留 v1 DB tar | `DONE` |

## 3. 全自動狀態機

```text
TODO → IN_PROGRESS → VERIFYING → DONE
                     ├─→ BLOCKED（需求／資料／環境，停止回報）
                     └─→ IN_PROGRESS（同一問題最多修復 3 次）
```

- 每次只推進依賴已放行的 Task；上游檔案或雜湊改變，相關下游回到 `TODO`。
- 完成 `TASK-012` 前，必須重跑完整 `verify.sh`、核對 V2 APK 及交付下載完整性。
- 真實資料 migration／還原前備份、先驗證再切換；任何筆數或雜湊差異立即停止。

## 4. Story → Task → Test 追溯

| Story | 主要 Task | 證據 |
| --- | --- | --- |
| `STORY-001` | `TASK-004`、`TASK-011` | 中央 `＋` → 建立器 → 藍色分享；Compose 流程 |
| `STORY-002` | `TASK-002`、`TASK-003`、`TASK-010`、`TASK-012` | Room 重開、v1→v2 migration、強制停止冷啟動 |
| `STORY-003` | `TASK-004`、`TASK-005`、`TASK-012` | 無 `INTERNET`、飛機模式裝置測試與重開 |
| `STORY-004` | `TASK-003`、`TASK-006`、`TASK-009` | 無廣告／分析、私人珍藏、只主動 URI 滙出 |
| `STORY-005` | `TASK-005`、`TASK-011` | 4:5 媒體、全屏詳情、Media3 釋放、短片頁 |
| `STORY-006` | `TASK-003`、`TASK-006`、`TASK-010` | 備份還原、珍藏保留、原媒體 SHA-256 |
| `STORY-007` | `TASK-009`、`TASK-011`、`TASK-012` | 5-tab、日期光環、Feed、搜尋／九宮格、全屏建立器及 V2 截圖 |

## 5. 閉環定義

1. `lintDebug`、`testDebugUnitTest`、`assembleDebug` 全通過。
2. 有裝置時 `connectedDebugAndroidTest` 通過，XML 測試數大於零且有正向內容斷言。
3. 參考應用維持唯讀；介面、字標、圖示及素材均原創，不含第三方商標或專屬資源。
4. `STORY-001` 至 `STORY-007` 均有證據；不能自動化的項目明確標「未驗證」。
5. 交接列出計劃與實際差異、APK 路徑、測試數、未驗證項及 rollback。

## 6. 執行證據

> 實作後只在本區及 Task 狀態追加證據，不改寫上游 Story／Soul 語義。

### V1 基線（已完成）

- 四份核心 MD 同次建立；V1 閘門曾通過 JVM 5／裝置 6；音訊 `STATE_ENDED`、影片管線啟動、離線冷啟動、備份負路及 Media3 均有實證。
- 清理其他專案的可重建建置產物，其他專案源碼及共享快取保持不變。

### V2 私人現代視聽社交語法（本輪）

- **文件閘門**：`scripts/check_docs.py` 通過（`core=4; requirements=7; tasks=12; links=present; urls=absent; ipv4=absent`），四份核心 MD 次序及追溯完整。
- **JVM 測試**：`14 tests, executed=14, failures=0, errors=0, skipped=0`；涵蓋 reducer、tab、composer mode、Back 優先序、短片頁碼、搜尋 token 及收藏 filter。
- **建置與私隱**：`lintDebug` PASS、`assembleDebug` PASS、合併 Manifest 無 `INTERNET`；APK 建置成功。
- **裝置測試**：`7 tests, executed=7, failures=0, errors=0, skipped=0`：資料／媒體／備份 3（珍藏 round-trip）、Room v1→v2 migration 1、V2 Compose 全流程 1（日期光環→建立→保存→珍藏→搜尋→九宮格→短片→Home）、Media3 2。
- **真實升級**：先備份舊 v1 App 資料，`adb install -r` 安裝 V2 後舊「E2E 私人日記」仍出現，九宮格顯示珍藏 0、由 migration default 而來。
- **視覺驗收**：裝置截圖確認 `Privé` 字標、日期漸變光環、4:5 漸變引言 Feed、黑底 5-tab、全屏建立器、搜尋分頁、私人檔案／九宮格及全屏短片頁；圖示、漸變、字標均為原創。
- **功能參考**：只採用公開社交媒體常見的日期光環、4:5 Feed、短片 Pager、建立器及九宮格檔案模式，未使用第三方代碼、商標、圖示或專屬素材。
- **V2 最終閘門**：`RUN_DEVICE_TESTS=1 ANDROID_SERIAL=<device-serial> ./scripts/verify.sh` → `verification_gate=PASS`；`lintDebug`、`testDebugUnitTest`（14/14）、`assembleDebug`、`connectedDebugAndroidTest`（7/7）、無 `INTERNET`、不卸載 UI probe（`OK (1 test)`）及飛機模式 `am force-stop`／冷啟動後 UI XML 仍見「E2E 私人日記」。
- **V2 交付物**：`app/build/outputs/apk/debug/app-debug.apk` 建置成功並更新至交付下載位置，下載檔雜湊一致；系統列已用 `SystemBarStyle.dark` 修正白圖示及黑色導覽列。
- **升級備份**：升級前已備份舊版 App 資料，V2 截圖留存本機；私人資料不受測試清理影響。
- **文件脫敏**：指定文件及 `scripts/` 已移除公網 IP、平台／商店名稱、參考檔名／版本／大小／雜湊、裝置序號及本機路徑，改為純功能描述。

### 殘餘風險（不冒充已驗證）

- 部分無畫面轉譯環境的影片解碼器成功啟動但未渲染第一格；完整影片渲染到 `STATE_ENDED` 及真機播放手勢仍需實機驗證。
- Photo Picker 系統畫面、麥克風權限互動、MediaRecorder 實際錄音、分享 chooser 及系統返回手勢未經自動 UI 測試。
- 通用 SAF 若覆蓋舊目標備份而最終 copy 失敗，舊目標可能已部分更新；本機日記不受影響。

### 交付方式

GitHub-ready 本地專案；公開 Repository 只包含源碼、測試、schema、腳本及文件，不含 APK、私人日記、備份、本機設定或憑證。
