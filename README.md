# LINE 訊息預覽

> **下載前的小提醒**  
> 我只在[這個 GitHub 專案的 Releases 頁面](https://github.com/Arvincreator/LinePreview/releases/latest)發布 APK。想分享給朋友，轉貼這個連結就好。
>
> 這個 App 需要讀取手機通知。如果別人改過安裝檔，就可能在取得權限後讀取、外傳私人對話或工作訊息。請避開下載站、網路硬碟、其他 GitHub 專案和群組轉傳的 APK，即使檔名或圖示一樣，也請回到上面的連結下載。

在 Android 通知列逐則閱讀 LINE 與 LINE WORKS 訊息，並依原通知的開啟動作進入聊天室。適用 Android 9 以上。

[下載最新正式版](https://github.com/Arvincreator/LinePreview/releases/latest) · [隱私權聲明](res/raw/privacy.txt) · [版權聲明](res/raw/copyright_notice.txt)

安裝 APK 後，依導覽授予通知存取權與顯示通知權限，在 LINE 或 LINE WORKS 開啟訊息內容預覽。首頁綠色代表 LINE，藍色代表 LINE WORKS。最近 300 則紀錄保存在手機，可在首頁清除。

從 1.5.0 開始，App 啟動時及背景定期檢查正式版。在設定的「關於與更新」可手動檢查，下載後由 Android 確認安裝。更新只接受相同套件、相同簽章及較高版本。1.4.1 或更早的使用者請先手動更新一次。

從 1.6.0 起，長按首頁訊息，或展開通知後按「預覽」，即可閱讀通知提供的完整文字。點一下訊息仍可透過原通知開啟聊天室。

1.7.0 支援在通知列、訊息列表與全文預覽顯示來源通知附帶的頭像。若只有整則通知的圖示，App 內會標為「通知圖示」，群組也可能顯示群組圖。已在三星手機實測 LINE 通知列；LINE WORKS 的頭像顯示仍待實機驗證。

## 免責聲明

本工具由 Arvincreator 獨立開發，與 LINE、LINE WORKS 均無隸屬或合作關係。預覽內容取決於來源 App 提供的通知、手機權限及系統背景限制，無法保證每則訊息都能即時、完整顯示。重要事項請回到原聊天室核對。

我只維護這個專案發布的版本，無法確認其他地方流傳的安裝檔是否被修改過。

## 建置

使用 JDK 17、Android SDK 35、Gradle 8.9，於專案根目錄執行 `gradle assembleDebug`。自行建置的 APK 使用自己的簽章。正式版更新需沿用作者保存的簽章。

[請 Arvin 喝杯咖啡](https://buymeacoffee.com/arvincreator)
