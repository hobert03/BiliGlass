# Third-Party Notices & Acknowledgments

BiliGlass (`https://github.com/hobert03/BiliGlass`) is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.
This project builds upon and integrates the following open-source libraries, components, and upstream references.

---

## 1. Upstream & Reference Projects

| Project | License | Usage in BiliGlass |
|---|---|---|
| **blbl (Original Android TV Bilibili client)** | Open Source (Legacy upstream) | Base Bilibili API networking (`BiliApi` / `BiliClient`), protobuf danmaku renderer (`DanmakuView`), and legacy XML activities (`QrLoginActivity`, `LivePlayerActivity`). |
| **[QxTeak/bdFun](https://github.com/QxTeak/bdFun)** | **GPL-3.0** | Float WSOLA time-scale audio engine adapted in `WsolaTempoStretcher.kt` & `TempoAudioProcessor.kt`, multi-mirror UPOS CDN failover idea, and visual design inspiration. |
| **Aerial TV** | Open Source | Visual design inspiration for tvOS-style Liquid Glass focus elevation, floating glass chrome, and `Inter` variable typography pairing. |
| **Inter Font (`inter.ttf`)** | **SIL Open Font License 1.1 (OFL-1.1)** | Variable UI & display typeface bundled in `app/src/main/res/font/inter.ttf`. |

---

## 2. Direct Gradle Dependencies (`app/build.gradle.kts`)

### Media Playback & Native Audio Decoders
| Component | Version | License |
|---|---|---|
| **Jellyfin Media3 FFmpeg Decoder** (`org.jellyfin.media3:media3-ffmpeg-decoder`, bundling `libffmpegJNI.so` / FFmpeg) | `1.8.0+1` | **GPL-3.0** (FFmpeg / Jellyfin Media3 extension) |
| **AndroidX Media3 ExoPlayer** (`media3-exoplayer`, `media3-exoplayer-hls`, `media3-ui`, `media3-datasource-okhttp`) | `1.8.1` | **Apache-2.0** |
| **IjkPlayer** (`app/libs/ijkplayer-cmake-release.aar`, Java wrapper; native `libijkplayer.so` excluded from APK) | Bundled AAR | **LGPL-2.1+** |

### UI, Jetpack Compose & AndroidX
| Component | Version | License |
|---|---|---|
| **Jetpack Compose** (`compose-bom`, `compose.ui`, `compose.foundation`, `compose.animation`) | `2025.11.01` | **Apache-2.0** |
| **AndroidX Activity Compose** (`androidx.activity:activity-compose`) | `1.10.1` | **Apache-2.0** |
| **AndroidX Core / AppCompat / Lifecycle / RecyclerView / ViewPager2 / ConstraintLayout / SwipeRefreshLayout** | Various (`1.1.0`–`2.7.0`) | **Apache-2.0** |
| **Material Components for Android** (`com.google.android.material:material`, used only by legacy XML screens such as `QrLoginActivity` & `LivePlayerActivity`) | `1.12.0` | **Apache-2.0** |

### Networking, Serialization & Utilities
| Component | Version | License |
|---|---|---|
| **Kotlinx Coroutines Android** (`org.jetbrains.kotlinx:kotlinx-coroutines-android`) | `1.8.1` | **Apache-2.0** |
| **Square OkHttp** (`com.squareup.okhttp3:okhttp`) | `4.12.0` | **Apache-2.0** |
| **Google Brotli Decoder** (`org.brotli:dec`) | `0.1.2` | **MIT** |
| **Protocol Buffers JavaLite** (`com.google.protobuf:protobuf-javalite` / `protoc`) | `3.25.3` | **BSD-3-Clause** |
| **ZXing Core** (`com.google.zxing:core`) | `3.5.3` | **Apache-2.0** |

### Testing
| Component | Version | License |
|---|---|---|
| **JUnit 4** (`junit:junit`) | `4.13.2` | **Eclipse Public License 1.0 (EPL-1.0)** |
| **Kotlinx Coroutines Test** (`org.jetbrains.kotlinx:kotlinx-coroutines-test`) | `1.8.1` | **Apache-2.0** |

---

## 3. License Compatibility Note

All third-party libraries bundled into the release APK are licensed under GPL-3.0-compatible licenses (GPL-3.0, LGPL-2.1+, Apache-2.0, MIT, BSD-3-Clause, and OFL-1.1 for font assets). In accordance with the **GNU General Public License v3.0**, the complete corresponding source code of BiliGlass is made available at `https://github.com/hobert03/BiliGlass`.


# THIRD_PARTY_NOTICES.md — GPL-3.0 Compliance Patch

Append the following entries to Section **1. Upstream & Reference Projects** of root `THIRD_PARTY_NOTICES.md` (all three upstream sources have been verified as **GPL-3.0 compatible**; no full libraries or extra Gradle dependencies were imported).

---

## Table Rows to Append to `THIRD_PARTY_NOTICES.md`

| Project | License | Usage in BiliGlass |
|---|---|---|
| **[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)** (`Copyright 2025 Kyant`) | **Apache-2.0** (GPL-3.0 compatible) | Minimal AGSL rounded-rectangle SDF edge refraction (`sdRoundedRect`, `gradSdRoundedRect`, `circleMap`) and directional specular rim highlight shader snippets adapted in `app/src/main/java/blbl/cat3399/ui/theme/BiliGlassThemeTokens.kt` (`MinimalLiquidGlassAgsl`). |
| **[NEORUAA/Glasmio](https://github.com/NEORUAA/Glasmio)** | **Apache-2.0** (GPL-3.0 compatible) | Dark/light translucent glass surface alpha ratios (`0.54f` / `0.64f`), subtle hairline stroke tokens, and ambient specular highlight hierarchy ideas (`GlassTokens.kt`, `HighlightStyle.kt`) referenced in `app/src/main/java/blbl/cat3399/ui/theme/BiliGlassThemeTokens.kt` (`GlassOpticalTokens`). |
| **[anilbeesetti/nextplayer](https://github.com/anilbeesetti/nextplayer)** (`Copyright Anil Beesetti and Next Player Contributors`) | **GPL-3.0** (GPL-3.0 compatible) | Dolby Vision RFC 6381 profile parsing (`dvhe`/`dvh1` Profile 5 vs. Profile 8 detection), `Display.HdrCapabilities` dynamic-range classification (`VideoDynamicRange.kt`, `DolbyVisionExtractorsFactory.kt`), and Media3 `DefaultTrackSelector` pre-filtering patterns adapted in `app/src/main/java/blbl/cat3399/player/hdr/HdrCompatEngine.kt`. |

---

## License Verification Summary (Audited on 2026-12-21)

1. **`Kyant0/AndroidLiquidGlass`**: Root `LICENSE` is **Apache License, Version 2.0 (January 2004)**; `Shaders.kt` carries `Copyright 2025 Kyant` Apache-2.0 header. Preserved in `BiliGlassThemeTokens.kt`. Compatible with GPL-3.0 per FSF license compatibility matrix.
2. **`NEORUAA/Glasmio`**: Root `LICENSE` is **Apache License, Version 2.0 (January 2004)**. Only design/optical parameter concepts were referenced (zero library code copied). Attributed in `BiliGlassThemeTokens.kt`. Compatible with GPL-3.0.
3. **`anilbeesetti/nextplayer`**: Root `LICENSE` is **GNU General Public License Version 3 (29 June 2007)**. Adapted logic carries attribution header in `HdrCompatEngine.kt`. Directly compatible with BiliGlass's GPL-3.0 license.
