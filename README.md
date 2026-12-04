# LINE 訊息預覽

> [!WARNING]
> **唯一官方下載來源是 GitHub 的 `Arvincreator/LinePreview` 倉庫。** 請從[本倉庫的 Releases 下載正式版 APK](https://github.com/Arvincreator/LinePreview/releases/latest)。分享給朋友時，請轉貼此連結。
>
> **請勿安裝**第三方 APK 下載站、網路硬碟、群組附件、其他 GitHub 倉庫或私訊轉傳的安裝檔，即使檔名、圖示與版本號相同。來路不明的 APK 可能經過竄改；一旦授予通知存取權，惡意版本可能讀取並外傳手機通知中的私人對話或工作訊息。若無法確認來源，請回到上方官方連結重新下載。

在 Android 通知列逐則閱讀 LINE 與 LINE WORKS 訊息，並依原通知的開啟動作進入聊天室。適用 Android 9 以上。

[下載最新正式版](https://github.com/Arvincreator/LinePreview/releases/latest) · [隱私權聲明](res/raw/privacy.txt) · [版權聲明](res/raw/copyright_notice.txt)

安裝官方 APK 後，依導覽授予通知存取權與顯示通知權限，在 LINE 或 LINE WORKS 開啟訊息內容預覽。首頁綠色代表 LINE，藍色代表 LINE WORKS。最近 300 則紀錄保存在手機，可在首頁清除。

從 1.5.0 開始，App 啟動時及背景定期檢查正式版。在設定的「關於與更新」可手動檢查，下載後由 Android 確認安裝。更新只接受相同套件、相同簽章及較高版本。1.4.1 或更早的使用者請先手動更新一次。

## 免責聲明

本工具由 Arvincreator 獨立開發，與 LINE 或 LINE WORKS 官方無隸屬或合作關係。預覽內容取決於來源 App 提供的通知、手機權限及系統背景限制，無法保證每則訊息都能即時、完整顯示。重要事項請回到原聊天室核對。

開發者僅發布並維護本倉庫的官方版本，無法驗證其他來源安裝檔的內容、完整性或資料處理方式。

## 建置

使用 JDK 17、Android SDK 35、Gradle 8.9，於專案根目錄執行 `gradle assembleDebug`。自行建置的 APK 使用自己的簽章。正式版更新需沿用作者保存的簽章。

[請 Arvin 喝杯咖啡](https://buymeacoffee.com/arvincreator)
