# 私映日記／Private AV Diary

一款本地優先、無帳號、無廣告的私人視聽日記 Android App。以現代視聽社交媒體的沉浸語法作靈感，獨立建立為私人日記，不包含公開 Feed、公開按讚、追蹤或推薦演算法。

## V2 現代視聽社交風格私人體驗

- 純黑 edge-to-edge：`Privé` 原創字標、日期光環、4:5 全闊漸變引言貼文。
- 底部 5-tab：Home Feed、搜尋、中央漸變 `＋` 建立器、全屏短片 Pager、九宮格檔案。
- 全屏建立器：貼文／片段／今日模式、媒體預覽、音樂／錄音、藍色分享。
- 雙擊 Feed 或按愛心切換私人珍藏；九宮格檔案顯示珍藏 filter；搜尋支援文字、日期及珍藏。
- 所有漸變、字標、圖示配置均為原創，不包含任何第三方商標、圖示、代碼或專有資源。

## 首版功能

- 標題、文字、相片／短片、錄音／音樂。
- 新增、文字編輯、刪除、日期 Feed、全屏短片、搜尋、九宮格檔案及私人珍藏。
- Media3 本地視聽播放。
- ZIP＋可讀 JSON＋SHA-256 完整備份與暫存還原。
- 離線使用，原始媒體不壓縮、不覆寫。

## 文件次序

1. [`STORYTELLING.md`](STORYTELLING.md)：使用者、故事與可量度終點。
2. [`SOUL.md`](SOUL.md)：取捨次序、資料公理與否決規則。
3. [`AGENTS.md`](AGENTS.md)：角色、工具鏈、權限及驗證契約。
4. [`ROADMAP.md`](ROADMAP.md)：依賴、工作、測試及完成證據。

## 本機建置

需要 JDK 17+、Android SDK 37.2 及一部 Android 10+ 裝置（裝置測試用）。

```bash
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
```

指定一部裝置執行完整閘門：

```bash
RUN_DEVICE_TESTS=1 ANDROID_SERIAL=<device-serial> ./scripts/verify.sh
```

完整閘門會清除**這個新 App** 的測試資料、切換裝置飛機模式、執行裝置測試，並在結束時還原飛機模式；只操作本 App 測試資料。

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。

## 原創與私隱

視覺及互動只參考公開社交媒體常見功能模式，不反編譯、不重新打包、不複製任何第三方商標、圖示、代碼或專有資源；介面、字標、漸變及圖形均為原創。日記媒體、資料庫與備份不應提交公開 Repository。App 沒有 `INTERNET` 權限，並停用系統自動雲端備份，只有主動滙出／分享才讓內容離機。

## License

MIT，見 [`LICENSE`](LICENSE)。第三方依賴保留各自 License。
