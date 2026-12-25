# VidSaver PRO (English / Urdu) — v1.5.0

A clean, honest, reliable **Android video, audio & photo downloader** built with **Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer, youtubedl-android (`yt-dlp 2026.12.12`), and bundled FFmpeg**.

## Direct Android APK Downloads

- **64-bit APK (Recommended — Samsung, Infinix, Tecno, Vivo, Oppo, Xiaomi, Pixel):**  
  [Download VidSaver-EN-PRO-arm64-64bit.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-arm64-64bit.apk)
- **32-bit APK (Older Android phones only):**  
  [Download VidSaver-EN-PRO-armv7-32bit.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-armv7-32bit.apk)

### How to Install on Android
1. Tap **`Download VidSaver-EN-PRO-arm64-64bit.apk`** above on your phone.
2. Open **Files / Downloads** and tap the downloaded `.apk` file.
3. If Android asks for permission, tap **Settings → Install unknown apps → Allow**.
4. Tap **Install**, open **VidSaver** once, and then tap **Share → VidSaver** from **Facebook**, **YouTube**, **Instagram**, or **TikTok**.

## Verified Platforms (Live `yt-dlp 2026.12.12` Matrix)
- **Primary Row:** **Facebook**, **YouTube**, **Instagram**, **TikTok**
- **Verified Extra Platforms:** **Pinterest**, **Dailymotion**, **X (Twitter)**
- **Generic Public Link Mode:** Any valid public media link supported by `yt-dlp` is attempted honestly as **Web Video** (or its extractor name).
- **Hidden From Home UI (Login Required Anonymously):** **Vimeo** and **Reddit** still have URL detection + accurate `Login Required` classification for users who import their own `cookies.txt`, but are **not** advertised as one-tap Home cards until anonymous public access succeeds.

## Key Features
- **Real 2K / 4K Qualities Only:** Shows `2160p (4K)` and `1440p (2K)` strictly when the source stream actually provides them (never fake upscaling).
- **Photo / Image Downloads:** Saves genuine public image posts (e.g., Instagram photo posts, direct image URLs) to **`Pictures/VidSaver`** via MediaStore.
- **Optional Rename Before Download:** Sanitized custom filenames with automatic extension preservation and collision handling (`name (1).mp4`, `name (2).mp4`).
- **In-App How-to-Download Guide:** Covers Share Sheet flow, paste flow, save folders, and `Login Required` / `Rate Limited` guidance.
- **Theme Accent & English / Urdu (RTL):** Dark navy base with **Neon Green / Cyan / Purple / Orange** accents and starter **English / اردو** switching with automatic English fallback.
- **Full v1.4 Reliability Suite:** Foreground download service with notification controls, duplicate protection, Library search/sort/platform filters/storage summary, persistent Download Settings (default quality, Wi-Fi only, parallel limit 1/2/3), and redacted diagnostics.

## Changelog
### v1.5.0 (`versionCode 6`) — More Platforms, Same Honesty
- Promoted **TikTok** to the primary Home row (`FB • YT • IG • TT`) with custom Canvas-drawn icon.
- Added detection, branding, and unit tests for **Pinterest**, **Dailymotion**, **Vimeo**, **X (Twitter)**, **Reddit**, and generic **Web Video** links (showing Home UI cards **only** for live-verified anonymous platforms).
- Added **`MediaType.PHOTO`** saving to **`Pictures/VidSaver`** via MediaStore (never offered on video-only posts).
- Fixed `1080p` tier band overlap (`800..1249`) and added real **`1440p (2K)`** and **`2160p (4K)`** tiers.
- Added optional **Save As (Rename)** before download with sanitization and collision resolution.
- Added in-app **How to Download Guide**, **Theme Accent** picker, and starter **English / Urdu (`RTL`)** language toggle.

### v1.4.0 (`versionCode 5`)
- Foreground download service, duplicate protection, Library search/sort/filters/storage summary, measured bottom nav overlap fix, Download Settings, redacted diagnostics, and optional release signing config.

### v1.3.0 (`versionCode 4`)
- Reference-matched clean Main Screen, centralized `AppDownloadManager` + `TaskStore`, 3-section Library, and `Library (N)` nav badge.

### v1.2.0 (`versionCode 3`)
- Bundled `yt-dlp 2026.12.12`, startup auto-upgrade, 7-way error taxonomy, retries, and optional on-device `cookies.txt` import.

### v1.1.0 (`versionCode 2`) & v1.0.0 (`versionCode 1`)
- Edge-to-edge WindowInsets, `ProgressParser`, `InstagramEmbedExtractor`, dark navy/neon redesign, Share Sheet integration, Media3 ExoPlayer preview, and offline FFmpeg converter.

## Build From Source
```bash
gradle testDebugUnitTest assembleDebug --no-daemon -Dkotlin.daemon.jvm.options=-Xmx1536m
```

## Privacy & Notice
No account, no analytics, no ads, and no tracking. Cookies stay strictly on-device in app-private no-backup storage. VidSaver does not bypass private accounts, DRM, paywalls, or login walls.
