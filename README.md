# VidSaver PRO (English Edition) — v1.4.0

A clean, reliable **Android video & high-quality audio downloader** built with **Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer, youtubedl-android (`yt-dlp 2026.12.12`), and bundled FFmpeg**.

## Direct Android APK Downloads

- **64-bit APK (Recommended — Samsung, Infinix, Tecno, Vivo, Oppo, Xiaomi, Pixel):**  
  [Download VidSaver-EN-PRO-arm64-64bit.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-arm64-64bit.apk)
- **32-bit APK (Older Android phones only):**  
  [Download VidSaver-EN-PRO-armv7-32bit.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-armv7-32bit.apk)

### How to Install on Android
1. Tap **`Download VidSaver-EN-PRO-arm64-64bit.apk`** above on your phone.
2. Open **Files / Downloads** and tap the downloaded `.apk` file.
3. If Android asks for permission, tap **Settings → Install unknown apps → Allow**.
4. Tap **Install**, open **VidSaver** once, and then tap **Share → VidSaver** inside **Facebook**, **YouTube**, **Instagram**, or **TikTok**.

## Key Features
- **Universal Share Sheet Integration (`ACTION_SEND`)**: Shows up next to WhatsApp when sharing from **Facebook**, **YouTube**, **Instagram**, or **TikTok**.
- **Clean Main Screen**: Keeps the Download Home Screen uncluttered with zero active download progress cards, speeds, or ETAs on Home.
- **Foreground Download Service**: Silent ongoing notification with real-time progress plus **Pause / Resume / Cancel** (and batch **Pause All / Resume All / Cancel All**) controls; politely requests Android 13+ notification permission and keeps working if denied.
- **Duplicate Protection**: Checks normalized URL + media type + quality against active, paused, and completed items and shows **"Already downloaded"** (`Open in Library`, `Download Again`, `Cancel`).
- **Library Search, Sort, Platform Filters & Storage Summary**: Filter by **All / Facebook / YouTube / Instagram / TikTok / Audio**, search by title/creator/platform, sort by **Newest / Oldest / Largest / Smallest / Name A-Z**, and view real VidSaver storage totals plus device free space.
- **Persistent Download Settings** (Converter tab):
  - Default quality: **Best / 1080p / 720p / 480p / MP3 320k** (only selects real available source qualities)
  - **Wi-Fi only downloads** toggle with automatic resume on Wi-Fi
  - **Parallel downloads limit**: **1 / 2 / 3** (default `2`) with FIFO queuing
- **Diagnostics & Privacy**: Redacted **Copy Diagnostics** report (app version, `yt-dlp` version, Android/device info, last error category—all secrets/cookies/tokens stripped), plus offline FFmpeg converter and optional on-device `cookies.txt` import.

## Changelog
### v1.4.0 (`versionCode 5`) — Reliability Release
- Implemented `DownloadForegroundService` (`dataSync`) with silent progress notifications, throttled updates, Pause/Resume/Cancel controls, and clean self-shutdown.
- Added duplicate protection before enqueue (`DuplicateDetector` + `DuplicateDownloadDialog`).
- Added Library search, 5-way sort, platform filter chips, real Storage Summary Card, and optional `uploader` persistence.
- Fixed floating bottom navigation overlap on all 3 tabs using measured bottom bar height + safe inset clearance.
- Added persistent Download Settings (`SettingsStore`), Wi-Fi connectivity monitor (`NetworkMonitor`), and FIFO parallel-limit scheduler (`QueueScheduler`).
- Upgraded About card with app/engine versions, download folders, redacted `Copy Diagnostics`, and privacy note.
- Added optional release signing configuration via gitignored `keystore.properties` or environment variables.

### v1.3.0 (`versionCode 4`)
- Reference-matched clean Main Screen, centralized `AppDownloadManager` + `TaskStore`, 3-section Library (`Downloading` / `Completed` / `Failed`), and `Library (N)` nav badge.

### v1.2.0 (`versionCode 3`)
- Bundled `yt-dlp 2026.12.12`, startup auto-upgrade, 7-way error taxonomy, exponential retries, and optional on-device `cookies.txt` import.

### v1.1.0 (`versionCode 2`)
- Edge-to-edge WindowInsets fixes, `ProgressParser`, `InstagramEmbedExtractor`, dark navy/neon UI redesign, and real-format filtering.

### v1.0.0 (`versionCode 1`)
- Initial English LTR release with Share Sheet integration, Media3 ExoPlayer preview, and offline FFmpeg converter.

## Build From Source
```bash
gradle testDebugUnitTest assembleDebug --no-daemon -Dkotlin.daemon.jvm.options=-Xmx1536m
```
Output APKs:
- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` (64-bit)
- `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk` (32-bit)

### Optional Release Signing
Create a local gitignored `keystore.properties` in the project root (or set matching environment variables):
```properties
KEYSTORE_FILE=/path/to/your-release.jks
KEYSTORE_PASSWORD=your_store_password
KEY_ALIAS=your_key_alias
KEY_PASSWORD=your_key_password
```
Never commit keystores, passwords, or `cookies.txt` files.

## Privacy & Notice
No account, no analytics, and no tracking. Imported cookies stay strictly on-device in app-private no-backup storage. For personal use with publicly accessible and permitted content only; VidSaver does not bypass private accounts, DRM, paywalls, or login walls.
