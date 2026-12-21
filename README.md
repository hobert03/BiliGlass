# BiliGlass

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](./LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%20TV%20%7C%20Android%205.0%2B-3DDC84.svg)](#四平台適配優先級與實測相容矩陣)
[![ABIs](https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a%20%7C%20x86__64-0A84FF.svg)](#四平台適配優先級與實測相容矩陣)

**BiliGlass** 是一款面向 **Android TV 大屏與隨身電視盒** 生態的第三方原生 Bilibili 客戶端，承接原版 `blbl` 刪庫後的大屏觀影需求，並以純 Jetpack Compose Foundation 深度重構介面、音訊管線與跨晶片相容引擎。

> **專案定位**：主力為 **RayNeo Pocket TV 2（Amlogic S905X5M）** 度身訂造並重點傾斜優化，同時針對其他 Amlogic S905 系列盒仔作出專項適配，並兼顧 MediaTek 客廳大電視、舊款低配投影儀與 Android 手機／平板的通用相容性。

---

## 一、視覺設計與架構取捨

- **純 Jetpack Compose Foundation 手刻液態玻璃引擎（`LiquidGlassSurface.kt`）**：
  - 視覺方向融合 Apple tvOS 26 液態玻璃美學與 `bdFun` 排版質感，但主介面與播放器**刻意不引入 Compose Material 3**，直接以最輕量的 `compose.ui` + `compose.foundation` + `compose.animation` 手刻折射邊框、焦點彈跳動畫與向量圖示，避免多餘框架開銷並確保遙控器 D-pad 焦點精準可控。
- **三套內置視覺方案 ＋ 明暗主題一鍵熱切**（`設定 → 視覺與音效增強`）：
  1. **淺色液態玻璃（Light Liquid Glass）**：通透珍珠霧面質感與柔和封面動態氛圍背景，適合日間或 AR 眼鏡觀影。
  2. **深色液態玻璃（Dark Liquid Glass）**：低眩光夜幕霧銀玻璃，解決高亮度客廳大電視夜間刺眼問題。
  3. **M3 實色省電（Material 3 Tonal）**：自動關閉所有玻璃高光、漸層描邊與模糊背景，改用純 Foundation 單次繪製的 M3 實色色調階層，兼作低階盒仔／舊投影儀的極速省電模式。
  - 支援 **淺色 / 深色 / 跟隨系統** 即時切換，主介面、卡片與播放器 OSD 同步跟轉。
- **務實的混合架構邊界**：
  - 掃碼登入（`QrLoginActivity`）與直播播放（`LivePlayerActivity`）暫沿用原版 `blbl` 之 XML ViewBinding（因此目前仍保留 `material:1.12.0` 依賴，後續按需逐步收斂）。

---

## 二、核心功能亮點

### 1. 五合一磨砂玻璃播放器與原生「晶片與診斷」面板
- 播放器右側整合 **音質 / 畫質 / 倍速與畫面 / 選集與推薦 / 晶片與診斷** 五合一液態玻璃抽屜，直出音軌編碼（`ec-3` / `fLaC` / `mp4a`）與實際碼率。
- **原生「晶片與診斷」面板**：即時展示 SoC 平台、ABI、音軌 ID、採樣率／聲道數與當前掛載的底層解碼器名稱（如 `c2.*` / `FfmpegAudioRenderer`）。
- **播片期間熱切換音訊解碼引擎**（免退出影片即時生效）：
  - **內置 FFmpeg 軟解（全晶片最穩）**：以內置 `libffmpegJNI.so` 解碼杜比全景聲（`30250` E-AC-3 JOC）與 Hi-Res FLAC（`30251`），並對非多聲道功放環境（AR 眼鏡、藍牙耳機、手機、立體聲電視）執行 ITU-R BS.775 5.1/7.1 → 2.0 浮點下混，保留完整中置人聲與低頻。
  - **自動（系統解碼優先 + FFmpeg 後備）**：優先調用系統硬件／MS12 解碼器，遇無授權或初始化失敗即自動無縫切換 FFmpeg。
  - **僅系統硬件解碼 / HDMI 直通**：適合接駁支援杜比直通之 AV 功放或 eARC Soundbar。

### 2. 跨晶片硬件自動探測與防卡頓保護（`ChipsetProfile.kt`）
- 啟動自動探測 Qualcomm Snapdragon、MediaTek / Pentonic、Amlogic、Rockchip、Allwinner、NVIDIA Tegra、Exynos、Tensor、Kirin 及 x86 晶片之真實硬件解碼器。
- **智能編碼與杜比視界（DV）策略**：
  - 無 AV1 硬解之晶片自動跳過 AV1 防軟解掉幀；遇編碼報錯自動多級降級（`DV → HEVC → AVC → 降解析度`）。
  - 杜比視界支援「自動檢測 / 強制關閉 / 強制開啟」：擁有完整硬件 DV 授權的電視／旗艦晶片可直出 B 站 `126 杜比視界`；U-Boot 鎖死 DV 的機型（如 Pocket TV 2）自動回落 4K HDR10 避免崩潰。
- **低記憶體優化**：於 2–3 GB RAM 裝置自動限制圖片快取為 **≤ 22 MB（`RGB_565`）** 並縮緊播放器緩衝（15s/35s），防止 4K 播片觸發 OOM；高記憶體裝置自動放寬緩衝與快取。

### 3. 完整日常觀影體驗
- **斷點續播**（同步歷史進度與雲端 `last_play_time`）、**自動連播下一 P / 相關推薦**、**可選無縫幀率匹配**（Android 11+）。
- **全時長動態分段彈幕**：依播放時間自動追載後續 6 分鐘 Protobuf 彈幕分片，支援透明度／字號／顯示區域調整。
- **bdFun 浮點 WSOLA 變速引擎**：`1.0x` 原樣直通、倍速播放消除 Sonic 金屬音失真。
- **完整互動與多分類瀏覽**：點讚／投幣／收藏／稍後再看狀態即時同步；動態分區支援關注 **UP 主橫向篩選條**（新動態粉紅點置頂）；支援 **影片 / 番劇 / 直播 / UP 主** 四分類搜尋、即時聯想詞與 **`BV` / `av` 號直跳播放**；響應式網格同時適配大電視、平板與手機。

---

## 三、平台適配優先級與實測相容矩陣

| 適配層級 | 裝置 / 晶片平台 | 架構與系統 | 實測與優化狀態 |
|---|---|---|---|
| **核心主力** | **RayNeo Pocket TV 2**（Amlogic `S905X5M`） | `armeabi-v7a` · Android TV 14 (API 34) | ✅ 主力開發與重點優化平台；主介面、三套主題熱切、動態 UP 主分類、FFmpeg 杜比全景聲、WSOLA 變速與診斷鏈路均已實機驗證通過 |
| **次級優化** | **Amlogic S905 系列盒仔**（如 `S905L3` / `Mali-450`） | `armeabi-v7a` · Android 9 | ✅ 針對同系架構與低記憶體環境提供輕量實底 M3 模式、22 MB `RGB_565` 快取與自動編碼降級 |
| **通用相容驗證** | **TCL 客廳大電視**（MediaTek 平台） | `arm64-v8a` · Android TV | 🔄 基礎啟動、4K 排版與縮放已通過；深度雙杜比（DV/DA）與夜間深色主題持續實測中 |
| **通用相容驗證** | **舊款投影儀**（HiSilicon `Hi3751v350/352`，2 GB RAM） | `armeabi-v7a` · Android 9 | 🔄 針對 2 GB 記憶體與低效能 GPU 啟用低 RAM 緩衝策略與 M3 實色省電模式相容驗證 |

---

## 四、編譯與建置

### 環境需求
- JDK 17（推薦 Android Studio JBR）
- Android SDK (`compileSdk 36`, `targetSdk 34`, `minSdk 21`)

### 建置指令
```bash
# 編譯通用四架構 Release APK（內含 arm64-v8a / armeabi-v7a / x86 / x86_64）
./gradlew assembleRelease
```
產物位置：`app/build/outputs/apk/release/app-release.apk`

---

## 五、開源授權與鳴謝

- 本專案採用 **[GNU General Public License v3.0 (GPL-3.0)](./LICENSE)** 開源授權。
  - 任何修改、分發或衍生作品均須同樣以 GPL-3.0 開源並保留原始版權與變更聲明，禁止閉源套殼商用。
- 第三方組件依賴、授權明細與上游鳴謝（包含 `blbl`、`QxTeak/bdFun`、Jellyfin Media3 FFmpeg、AndroidX Media3、Aerial TV 與 Inter 字體）請參閱 **[THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md)**。
- **免責聲明**：本專案為第三方開源技術學習與大屏體驗改進客戶端，與 Bilibili（嗶哩嗶哩）官方無任何關聯；請遵守相關服務條款並支持正版內容。
