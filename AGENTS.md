# AGENTS.md — 私映日記執行契約

> 文件序列：`3 / 4`（`STORYTELLING.md` → `SOUL.md` → `AGENTS.md` → `ROADMAP.md`）  
> 本文件是代理執行入口；父層 `AGENTS.md` 仍然生效，使用者即時指示優先。

## 1. 閱讀次序與單一真相

1. `STORYTELLING.md`：唯一擁有使用者價值、量度指標及非目標。
2. `SOUL.md`：唯一擁有取捨次序、資料公理及否決規則。
3. `AGENTS.md`：唯一擁有角色、執行指令、權限邊界及文件同步方式。
4. `ROADMAP.md`：唯一擁有工作依賴、狀態、rollback 及驗收證據。

下游不得靜默改寫上游語義。若代碼證明 Story 或 Soul 必須改變，停止並向使用者確認。

## 2. 角色與交接

| ID | 角色 | 負責範圍 | 必須交接 |
| --- | --- | --- | --- |
| `AGENT-001` | `survey-agent` | 核實功能參考範圍、目錄與工具鏈 | 功能觀察基線、可用 SDK／JDK／裝置，不修改參考原檔 |
| `AGENT-002` | `foundation-agent` | Gradle、Room、檔案儲存、媒體複製與資料交易 | 可重建專案、持久化測試、失敗清理規則 |
| `AGENT-003` | `experience-agent` | 現代視聽社交 Compose：日期光環／Feed／短片 Pager／搜尋／九宮格檔案／全屏建立器及 Media3 播放 | 不超過 6 步主流程、5-tab 導航、雙擊珍藏、可回收播放器 |
| `AGENT-004` | `portability-agent` | Room schema 遷移、ZIP＋JSON 備份、SHA-256、暫存還原及珍藏欄位 | 舊資料升級保留、可讀 manifest、無路徑穿越、無靜默覆寫 |
| `AGENT-005` | `qa-gate-agent` | lint、單元測試、build、裝置測試與 Story 追溯 | 實際指令、測試數、正向斷言、未驗證項及差異 |

角色是責任邊界，不要求額外服務或多代理框架；同一執行者必須按次序完成交接。

## 3. 專案地圖

- `:app`：唯一 Android application module，Kotlin DSL。
- `app/src/main/java/dev/privateavdiary/data/`：Room、媒體儲存及 Repository；版本 2 以 `MIGRATION_1_2` 加 `isFavorite`，schema 匯出至 `app/schemas/`。
- `app/src/main/java/dev/privateavdiary/backup/`：可搬遷備份與還原（JSON 向後相容，珍藏欄位選填）。
- `app/src/main/java/dev/privateavdiary/ui/DiaryUiModel.kt`：純 JVM 導覽／建立器／搜尋 reducer。
- `app/src/main/java/dev/privateavdiary/ui/DiaryApp.kt`：`Privé` Home Feed、日期光環、底部 5-tab。
- `app/src/main/java/dev/privateavdiary/ui/DiaryTabs.kt`：搜尋、九宮格檔案、短片 Pager、新 Detail。
- `app/src/main/java/dev/privateavdiary/ui/DiaryComposer.kt`：全屏現代視聽社交風格建立器。
- `app/src/main/java/dev/privateavdiary/ui/DiaryArtwork.kt`＋`DiaryTheme.kt`：原創漸變引言、圖片／影片縮圖、純黑主題。
- `app/src/test/`：純 JVM 規則測試。
- `app/src/androidTest/`：Room、備份、Media3 及 Compose 裝置測試。
- `scripts/`：可重複驗證入口。
- 設定範例：`.env.example`；禁止在對話輸出真實 `.env` 或秘密內容。

## 4. 技術基線

- JDK 17 語言目標（可使用 JDK 21 執行 Gradle）、Gradle Wrapper 與 AGP 由 `gradle/libs.versions.toml` 管理；AGP 9 內建 Kotlin 另於根 `build.gradle.kts` 固定同一 Kotlin 版本（`2.5.0`）以讀取 Compose metadata。
- `compileSdk = 37`／minor 2、`targetSdk = 36`、`minSdk = 29`。
- Kotlin、Jetpack Compose、Material3＋Material Icons Core、Room、Media3 ExoPlayer、Photo Picker 及 Storage Access Framework。
- 視覺契約：純黑 `#000000`、edge-to-edge、白色圖示、4:5 全闊媒體、藍色分享及原創暖色漸變；`enableEdgeToEdge` 必須用 `SystemBarStyle.dark` 保持白圖示。
- Schema 改動必須同步 version、migration、schema JSON 及裝置 migration 測試；目前版本為 2。
- 本地媒體存於 App 私人目錄；Room 保存元資料，不把大型媒體當 BLOB 寫入。
- 無後端、無廣告、無分析 SDK；`INTERNET` 權限如非必要不宣告。

## 5. 驗證指令

在專案根目錄執行，依實際 Gradle 任務核實，不猜測：

```bash
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
```

有已連接裝置時指定一部，避免多裝置造成假綠或互相干擾：

```bash
ANDROID_SERIAL=<device-serial> ./gradlew --no-daemon connectedDebugAndroidTest
```

完整閘門：

```bash
RUN_DEVICE_TESTS=1 ANDROID_SERIAL=<device-serial> ./scripts/verify.sh
```

`verify.sh` 會先安裝新 App、清除其測試資料、檢查合併 Manifest 無 `INTERNET`、檢查測試 XML 的實際數量及失敗，並切換飛機模式／保持亮屏（結束時還原）。測試數為 `0` 是失敗，不可當 SKIP 綠燈。`connected` 自動卸載後，腳本會以不卸載的 `am instrument` 重跑獨立 UI probe，再強制停止／冷啟動核查日記仍在；裝置不存在時只能標明裝置測試「未驗證」。

目前裝置實測：音訊可播到 `STATE_ENDED`；部分無畫面轉譯環境只確認影片解碼管線啟動且無錯誤，完整影片渲染留待真機，詳見 `ROADMAP.md` 殘餘風險。視覺及互動以公開社交媒體常見模式作功能參考，登入後細節留待真機校準。

## 6. 權限與資料安全

- 只修改本專案目錄；參考原檔唯讀，Gradle 可使用現有共享快取。
- 不做全局安裝，不修改其他專案；已授權清理的可重建建置產物除外。
- Git 操作只限已授權的 commit／push；不改寫歷史，除非使用者明確要求。
- 不清空其他專案源碼，不修改歷史 migrations、lock 檔或 CI，除非另行確認。
- 真實日記的刪除、還原及 migration 必須先備份；未完成雜湊／筆數核對立即停止。
- 除錯完成後清除臨時 `print()`、`console.log()` 及無必要的 Log。

## 7. 自動修復與停止條件

- 同一問題最多自動修復 **3 次**，不得靠無限 retry 或刪除斷言轉綠。
- 遇到需求矛盾、參考基線改變、非本輪測試持續失敗、真實資料差異、需要破壞性操作或空間不足，立即停止。
- 裝置閘門連續兩次因環境失敗，先改驗證策略並報告，不把環境失敗當產品通過。
- 測試無法執行必須寫「未驗證」；不得只憑截圖、APK 存在或工具退出碼宣告閉環。

## 8. 文件同步

- 結構、指令或權限改變時更新本文件。
- 初建四份核心 MD 同次交付；實作後只更新 `ROADMAP.md` 的狀態與證據，除非使用者批准上游語義變更。
- 最終交接必須列出「計劃 vs 實際」、驗證指令、測試數、未驗證項及 rollback 狀態。
