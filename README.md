# VidSaver PRO (English Edition)

A clean, modern **Android video & high-quality audio downloader** built with **Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer, youtubedl-android (`yt-dlp`), and bundled FFmpeg**.

## Direct Android APK Downloads

- **64-bit APK (Recommended — Samsung, Infinix, Tecno, Vivo, Oppo, Xiaomi, Pixel):**  
  [Download VidSaver-EN-PRO-arm64-64bit.apk (73 MB)](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-arm64-64bit.apk)
- **32-bit APK (Older Android phones only):**  
  [Download VidSaver-EN-PRO-armv7-32bit.apk (67 MB)](https://github.com/usmani80888/VidSaver/raw/downloads/VidSaver-EN-PRO-armv7-32bit.apk)

### How to Install on Android
1. Tap **`Download VidSaver-EN-PRO-arm64-64bit.apk`** above on your phone.
2. Open **Files / Downloads** and tap the downloaded `.apk` file.
3. If Android asks for permission, tap **Settings → Install unknown apps → Allow**.
4. Tap **Install**, open **VidSaver** once, and then tap **Share → VidSaver** inside **Facebook**, **YouTube**, **Instagram**, or **TikTok**!

## Key Features
- **Universal Share Sheet Integration (`ACTION_SEND`)**: Shows up next to WhatsApp when sharing from **Facebook**, **YouTube**, **Instagram**, or **TikTok**.
- **Automatic Link & Format Detection**: Automatically extracts links from shared text or clipboard, identifies the platform & content type (**Reel, Short, Watch, Post, Video**), and detects **9:16 Vertical** vs **16:9 Landscape** orientation.
- **Side-by-Side Download Matrix**:
  - **Video Quality (MP4)**: `1080p Full HD`, `720p HD`, `480p SD`, `360p / 320p`
  - **HQ Audio**: `MP3 320 kbps`, `MP3 192 kbps`, `M4A Best`
- **Built-In Video Preview & Player**: Preview streams or play saved videos directly inside the app via Media3 ExoPlayer.
- **Offline Video-to-Audio Converter**: Pick any video from your phone Gallery or Library and convert to `MP3 320k / 192k` or `M4A` offline using bundled FFmpeg.
- **1-Tap Engine Update**: Update `yt-dlp` directly inside the app whenever platforms change their video formats.

## Build From Source
```bash
gradle testDebugUnitTest assembleDebug
```
Output APKs:
- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` (64-bit)
- `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk` (32-bit)

## Notice
For personal use with publicly accessible and permitted videos only. Private or login-protected content cannot be downloaded.
