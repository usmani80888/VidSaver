# VidSaver PRO (English Edition)

A clean, modern **Android video & audio downloader app** built with **Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer, youtubedl-android (`yt-dlp`), and bundled FFmpeg**.

## Key Features
- **Universal Share Sheet Integration (`ACTION_SEND`)**: Tap **Share** on **Facebook**, **YouTube**, **Instagram**, or **TikTok**, and pick **VidSaver** right next to WhatsApp in the bottom Share Sheet.
- **Automatic Link & Format Detection**: Automatically extracts links from shared text or clipboard, detects the platform (Facebook, YouTube, Instagram, TikTok), identifies the content type (**Reel, Short, Watch, Post, Video**) and aspect ratio (**9:16 Vertical** vs **16:9 Landscape**), and loads the right formats automatically.
- **Side-by-Side Download Matrix**:
  - **Left — Video Quality (MP4)**: `1080p Full HD`, `720p HD`, `480p SD`, `360p / 320p`
  - **Right — HQ Audio**: `MP3 320 kbps`, `MP3 192 kbps`, `M4A Best`
- **Built-In Video Preview & Player**: Preview streams or play saved videos directly inside the app via Media3 ExoPlayer.
- **Offline Video-to-Audio Converter**: Pick any video from your phone Gallery or Library and convert to `MP3 320k / 192k` or `M4A` offline using bundled FFmpeg.
- **1-Tap Engine Update**: Update `yt-dlp` directly inside the app whenever platforms change their video formats.

## Build Command
```bash
gradle testDebugUnitTest assembleDebug
```
Output APKs:
- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` (64-bit — recommended for modern Android phones)
- `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk` (32-bit — older Android phones)

## Notice
For personal use with publicly accessible and permitted videos only. Private or login-protected content cannot be downloaded.
