# VidSpot (English / Urdu) — v1.7.0

**VidSpot: Video Downloader** — *Save public videos, reels and MP3 audio in HD. Fast library, offline converter.*

A clean, honest, reliable **Android video, audio & photo downloader** built with **Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer + MediaSession, youtubedl-android (`yt-dlp 2026.12.12`), and bundled FFmpeg**.

## Direct Android APK Downloads

- **64-bit APK (Recommended — Samsung, Infinix, Tecno, Vivo, Oppo, Xiaomi, Pixel):**  
  [Download VidSpot-1.7.0-arm64-v8a.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSpot-1.7.0-arm64-v8a.apk)
- **32-bit APK (Older Android phones only):**  
  [Download VidSpot-1.7.0-armeabi-v7a.apk](https://github.com/usmani80888/VidSaver/raw/downloads/VidSpot-1.7.0-armeabi-v7a.apk)

> Existing `VidSaver` / `VidSpot` installs update **in place** (`applicationId = com.ahmednawaz.vidsaver` is intentionally preserved). Earlier downloads in `Movies/VidSaver`, `Music/VidSaver`, and `Pictures/VidSaver` remain visible, playable, shareable, and duplicate-protected.

### How to Install on Android
1. Download **`VidSpot-1.7.0-arm64-v8a.apk`** (or `armeabi-v7a` for older 32-bit devices).
2. Open **Files / Downloads** and tap the `.apk` file.
3. If Android asks for permission, tap **Settings → Install unknown apps → Allow**.
4. Tap **Install**, open **VidSpot** once, and then tap **Share → VidSpot** from any supported social app.

## Supported Platforms (Live `yt-dlp 2026.12.12` Matrix)
- **Home 4 × 2 Grid:**
  - **Row 1:** **Facebook**, **Instagram**, **YouTube**, **TikTok**
  - **Row 2:** **X (Twitter)**, **Dailymotion**, **Pinterest**, **Snapchat** *(tile restored per owner request; generic public **Web Links** remain supported in Smart Link Detector & Batch Download)*
- **Honest Verification Status:**
  - **Verified in Tested Apps list (`FB, IG, YT, TikTok, X, DM, PIN` + Generic Web Video):** Passed public-link testing on `yt-dlp 2026.12.12` *(note: YouTube requires a JS runtime on headless servers, passes metadata/24 formats).*
  - **Snapchat (Unverified — Anonymous Access Blocked):** URL detection, `/@user/spotlight/<id>` normalization, and the Home icon are included, **but** live anonymous tests on `yt-dlp 2026.12.12` return `HTTP Error 403`. Snapchat is **not** claimed as verified in Header/About/Store text.
  - **Vimeo & Reddit:** Detection and accurate `Login Required` classification remain available for authorized `cookies.txt` use, but they are not advertised on the Home grid.

## Key Features
- **Full Video Player Pro:** Custom dark-navy/neon controls, buffered seek bar, `-10s`/`+10s`, speed (`0.5x–2x`), fullscreen + rotate, screen lock/unlock, Share/Delete/Extract Audio, and per-video resume position (`Continue Watching`).
- **Audio Player Pro + MediaSession:** Playlist (`Play All`), shuffle, repeat (`Off`/`All`/`One`), playback speed, sleep timer (`Off/10/20/30/60m` countdown), background playback + lock-screen/headset notification controls (`media3-session:1.5.1`), mini-player, and automatic skip for missing/corrupt files.
- **Library Filter Tabs (`All / Videos / Audio`):** Clean selectable filter tabs with exact counts and reconciled sizes (`0 MB` instead of `Auto`), `Free Space` caption, `Photos` tab only when photos exist, `Continue Watching` kept separate without duplication, persisted Grid/List toggle, search/platform filter/sort, Item Details (`Copy Link`/`Copy Description`), and Multi-select Share & Delete.
- **Ringtone, Wallpaper, Custom Folder & Batch Queue:** Opt-in Ringtone (`WRITE_SETTINGS`), Wallpaper preview (`Home`/`Lock`/`Both`), optional SAF custom download folder (SD card supported), and multi-link Batch Download Queue with duplicate/error isolation.
- **Quick Download + Fly-to-Library Feedback:** Floating `48dp` download icon directly on the video preview with real quality/size chip (no scrolling), curved fly-to-Library animation, and clear `1..99` / `99+` Library badge.

## Save Folders
- **Videos (MP4):** `Movies/VidSpot` (or your chosen SAF custom folder)
- **Audio (MP3 / M4A):** `Music/VidSpot` (or your chosen SAF custom folder)
- **Photos (JPG / PNG / WebP):** `Pictures/VidSpot` (or your chosen SAF custom folder)
- Earlier `Movies/VidSaver`, `Music/VidSaver`, and `Pictures/VidSaver` items remain readable in Library and are never moved or deleted automatically.

## Changelog
### v1.7.0 (`versionCode 13`) — Release Polish & Library Filter Redesign
**English:**
- **Library `All / Videos / Audio` Filter Tabs:** Removed cluttered Folder Breakdown & Largest Files from the main Library card and replaced them with crisp selectable **`All` / `Videos` / `Audio` (+ `Photos` only when photo downloads exist)** tabs showing exact counts and reconciled sizes. Free Space is now a clean caption line.
- **Zero-Size `"Auto"` Bug Fixed:** Added `MediaFormatBuilder.formatStorageBytes()` so stored file and category sizes display **`0 MB`** (never `"Auto"`) across Library tabs, cards, grid tiles, multi-select, Item Details, and Audio Player.
- **`Continue Watching` Deduplication & Session Tab Memory:** Selected media tab persists during the session; `Continue Watching` videos stay separate on `All`/`Videos` without duplicating below (still returned in Search); `Play All` plays audio only on `All`/`Audio`; platform chips now contain only platforms (`All, FB, YT, IG, TT, PIN, DM, X`).
- **Live Foreground Network Refresh & Polish:** Added `MainActivity.onResume()` calling `refreshNetworkStatus()` so `Online`/`Offline` updates instantly after Airplane/Wi-Fi changes. Expanded English/Urdu strings (`AppStrings`), improved accessibility/TalkBack labels, and aligned `docs/store-listing.txt` with verified claims.
- **Release Build Prep:** Built both `debug` and `release` APK splits (`arm64-v8a` & `armeabi-v7a`) and ran `lintDebug`. *(Note: personal `keystore.properties` is not configured in repo — release APKs use fallback signing until signed locally.)*

**اردو (خلاصہ):**
- **لائبریری فلٹر ٹیبز (`سب / ویڈیوز / آڈیو`):** غیر ضروری `Folder Breakdown` ہٹا کر صاف ٹیبز بنائے گئے ہیں جن میں درست تعداد اور کل سائز (`0 MB`، `Auto` نہیں) نظر آتا ہے۔ خالی جگہ نیچے مختصر لائن میں دکھائی جاتی ہے۔
- **اردو/انگلش اور ایکسیسیبلٹی پالش:** ایپ کے اہم لیبلز مکمل اردو/انگلش میں، `onResume` پر فوری `Online/Offline` اپڈیٹ اور `lintDebug` + ریلیز اے پی کے بلڈ شامل۔

### v1.6.3 (`versionCode 12`) — Emergency Engine Reset Fix
**English:**
- **Full Emergency Engine Reset (`CLEANUP → EXTRACT → INIT → VERSION_CHECK → METADATA_CHECK → READY`):** Safely stops active downloads/fetches (marking tasks `PAUSED`), rescues any stray cookie file, clears ONLY `no_backup/youtubedl-android/` + `vidspot-engine-staging/` + engine SharedPreferences markers synchronously (`.commit()`), resets static `YoutubeDL.initialized`/`FFmpeg.initialized` flags, extracts fresh bundled `R.raw.ytdlp` + Python + FFmpeg, verifies real `libpython.so yt-dlp --version`, and runs a public metadata check when online.
- **Shebang-Safe Zipapp Parser:** Added `PK\x03\x04` offset-skipping `ZipInputStream` fallback + `hasValidZipappStructure()` in `EngineDiagnostics` so Android ART never falsely rejects `res/raw/ytdlp`'s 23-byte `#!/usr/bin/env python3\n` shebang preamble.
- **Stage Diagnostics & Repair Navigation:** `Copy Diagnostics` (now also shown directly inside the Engine card during `NEEDS_REPAIR`) reports `Network Status`, `Engine State`, `Last Engine Stage`, redacted exception, and file existence/sizes (zero cookies/tokens/URLs). Tapping the top-right **Repair** pill jumps directly to the Engine card.
- **Independent Network vs Engine Status:** Added `NetworkMonitor.isOnline` and a separate `Online` / `Offline` indicator in `ProHeaderBar` so engine failures never flip network status.

**اردو (خلاصہ):**
- **ایمرجنسی انجن ری سیٹ:** اب `Repair Engine` پرانی ٹوٹی ہوئی `youtubedl-android` اسٹیٹ اور ورژن مارکرز کو صاف کر کے (ڈاؤن لوڈز، ہسٹری، سیٹنگز اور کوکیز محفوظ رکھتے ہوئے) بنڈلڈ `yt-dlp`، `Python` اور `FFmpeg` کو تازہ بحال کر کے حقیقی `--version` اور میٹا ڈیٹا سے تصدیق کرتا ہے۔
- **آسان ڈائیگنوسٹکس اور الگ نیٹ ورک اسٹیٹس:** ہوم پر `Online/Offline` الگ دکھایا گیا ہے اور ٹاپ رائٹ `Repair` پِل سیدھا انجن کارڈ پر لے جاتی ہے۔

### v1.6.2 (`versionCode 11`) — Engine State Consistency Fix
**English:**
- **Single-Source 5-State Engine Machine:** Replaced conflicting `engineStatus`/`isUpdatingEngine`/`isRepairingEngine`/`updateMessage` fields with one immutable `EngineStatus(state, version, message)` using `EngineHealthState`: `READY`, `UPDATING`, `REPAIRING`, `NEEDS_REPAIR`, `UPDATE_FAILED_WORKING_ENGINE_KEPT`.
- **Root-Cause Repair/Update Preflight Fix:** Moved rollback backup **outside** `youtubedl-android/yt-dlp/` (`no_backup/vidspot-engine-backup/yt-dlp.bak`) so library cleanup can never wipe it. Both **Repair** and **Init** now clean stale `yt-dlp.upgrading*` files and restore a valid binary **before** calling `YoutubeDL.init()`. Online **Update** now streams atomically via `vidspot-engine-staging/` instead of calling `YoutubeDLUpdater`'s destructive `FileUtils.deleteDirectory(ytdlpDir)`.
- **Zero Contradictions / Duplicates:** Home pill, Converter engine card, and About version row all derive from the exact same `uiState.engineStatus`. `NEEDS_REPAIR` shows the warning once; `UPDATE_FAILED_WORKING_ENGINE_KEPT` keeps `Ready`/green active with one clear info line: `"Update did not complete. Your working engine is active."`
- **Persistence:** `EngineStateStore` persists last verified engine version and clears any stale `NEEDS_REPAIR` flag automatically upon verification.

**اردو (خلاصہ):**
- **انجن اسٹیٹ مشین درست:** متضاد اور ڈپلیکیٹ وارننگ پیغامات ختم کر کے ایک ہی `EngineStatus` (`READY`, `UPDATING`, `REPAIRING`, `NEEDS_REPAIR`, `UPDATE_FAILED_WORKING_ENGINE_KEPT`) نافذ کر دیا گیا۔
- **ریپیئر اور اپڈیٹ فکس:** اب بیک اپ محفوظ بیرونی فولڈر (`vidspot-engine-backup`) میں رہتا ہے اور `Repair Engine` پہلے پرانی `yt-dlp.upgrading` فائلیں صاف کر کے درست بائنری بحال کرتا ہے، پھر انجن کو شروع اور تصدیق کرتا ہے۔

### v1.6.1 (`versionCode 10`) — Screenshot Fixes & Engine Self-Heal
**English:**
- **FIX 0 — Atomic `yt-dlp` Engine Self-Heal:** Eliminated `yt-dlp.upgrading: The source file doesn't exist` crashes with new pure-Kotlin `YtDlpEngineManager`, `Mutex`-serialized engine init/update/repair (`withEngineUsage`), stale `.upgrading` artifact cleanup, archive verification, `yt-dlp.bak` rollback backup, friendly path-free UI errors (`"Download engine needs repair. Tap Repair Engine."`), redacted diagnostics detail, and an explicit **Repair Engine** button in Converter & Error cards.
- **FIX 1 — Snapchat Tile Restored (Honest Status):** Restored the recognizable **Snapchat** Canvas tile in slot 8 of the `4 × 2` Home grid with Web Link caption below. Kept Snapchat **out** of verified claims because anonymous `yt-dlp 2026.12.12` probes still return `HTTP Error 403: Forbidden`.
- **FIX 2 — Bottom Navigation Overlap Fixed:** Constrained `Scaffold` content strictly above the floating bottom navigation & mini-player with `clipToBounds()` and solid navy dock divider so cards/buttons never slide behind or hide under the bar.
- **FIX 3 — Honest Share-Sheet Text:** Removed guaranteed `"next to WhatsApp"` position claims across English/Urdu `AppStrings`, `GuideSheet`, and `AndroidManifest.xml` comment.

**اردو (خلاصہ):**
- **`yt-dlp` انجن سیلف ہیل:** `yt-dlp.upgrading` کریش ختم، آٹومیٹک کلین اپ، رول بیک بیک اپ اور محفوظ **Repair Engine** بٹن شامل (ڈاؤن لوڈز/کوکیز محفوظ رہتی ہیں)۔
- **Snapchat آئیکن بحال:** ہوم گرڈ میں Snapchat آئیکن واپس شامل (ایماندار اسٹیٹس کے ساتھ؛ گمنام ٹیسٹ پر ابھی `HTTP 403` آ رہا ہے)۔
- **باٹم نیویگیشن اوورلیپ ختم:** ہوم، لائبریری اور کنورٹر اسکرینز کا مواد اب نیچے والے نیویگیشن بار اور منی پلیئر کے اوپر صاف نظر آتا ہے۔
- **شیئر شیٹ متن درست:** `"WhatsApp کے ساتھ"` کی غیر یقینی عبارت ہٹا کر `"Share Sheet سے VidSpot منتخب کریں"` کر دیا گیا۔

### v1.6.0 (`versionCode 9`) — Library & Player Pro
**English:**
- **Video Player Pro:** Buffered seek bar, `-10s`/`+10s`, `0.5x–2x` speed, fullscreen + rotate, screen lock with unlock pill, Share/Delete/Extract Audio inside player, per-video resume position + `Continue Watching`, `9:16` / `16:9` fit without stretching.
- **Audio Player Pro + Playlist:** `Play All`, shuffle, repeat (`Off`/`All`/`One`), `0.5x–2x` speed, sleep timer (`Off/10/20/30/60 min` live countdown), background playback + lock-screen/headset controls via `VidSpotAudioService` (`androidx.media3:media3-session:1.5.1`), and safe skipping of missing/corrupt tracks.
- **Library Pro:** Persisted Grid/List toggle, Item Details sheet (`Copy Link`, `Copy Description`), multi-select Share & Delete with count/total size confirm, expandable Storage Dashboard (largest files + `VidSaver` vs `VidSpot` vs Custom breakdown).
- **Ringtone & Wallpaper:** Explicit user-confirmed Ringtone (`WRITE_SETTINGS` requested only on tap with explanation) and Wallpaper preview (`Home`/`Lock`/`Both`, no live wallpaper).
- **Custom Folder (SAF) & Batch Queue:** Optional Storage Access Framework folder/SD card picker with Reset to Default, plus multi-link Batch Download Queue isolating bad/duplicate links with Queued/Skipped/Failed summary.

**اردو (خلاصہ):**
- **ویڈیو پلیئر پرو:** بفرڈ سیک بار، `-10s/+10s`، اسپیڈ (`0.5x–2x`)، فل اسکرین/روٹیٹ، اسکرین لاک، پلیئر کے اندر سے شیئر/ڈیلیٹ/آڈیو ایکسٹریکٹ اور `Continue Watching` ریزیوم پوزیشن۔
- **آڈیو پلیئر پرو:** پلے لسٹ (`Play All`)، شفل، ریپیٹ (`Off/All/One`)، اسپیڈ، سلیپ ٹائمر اور `MediaSession` بیک گراؤنڈ / لاک اسکرین کنٹرولز۔
- **لائبریری پرو:** گرڈ/لسٹ ٹوگل، آئٹم ڈیٹیلز (`Copy Link/Description`)، ملٹی سلیکٹ شیئر/ڈیلیٹ (تعداد اور کل سائز کے ساتھ) اور اسٹوریج ڈیش بورڈ۔
- **رنگ ٹون، وال پیپر، کسٹم فولڈر اور بیچ ڈاؤن لوڈ:** اجازت کے ساتھ رنگ ٹون/وال پیپر، ایس ڈی کارڈ / کسٹم SAF فولڈر، اور ایک ساتھ متعدد لنکس کی بیچ ڈاؤن لوڈ قطار۔

### v1.5.2 (`versionCode 8`) — Quick Download + Library Badge + Audio Player
- Added floating **`48dp` quick-download button** + compact real quality/size chip (`1080p • 24 MB`) directly on the video preview (duration moved to bottom-left so controls never overlap on 9:16 or 16:9 previews).
- Added **`QueueScheduler.pickQuickDownloadOption`** prioritizing saved default quality, then highest real `2160p/4K → 1440p/2K → 1080p → 720p → 480p → 360p → lower/original` without inventing qualities or silently downgrading large files.
- Added curved **fly-to-Library animation** (`QuickDownloadFlightOverlay`, respects reduced-motion settings), double-tap/duplicate guard, queued check state, and transient `"Downloading ... — see Library"` banner (Home stays clean with no progress cards/speed/ETA).
- Upgraded bottom-nav **Library badge** (`LibraryBadgeFormatter`) to display exact `1..99` and `99+` for `QUEUED + DOWNLOADING + PROCESSING` only, hidden at `0`, pulsing once on enqueue/arrival, with `"Library, N files downloading"` accessibility text.
- Added **built-in Media3 ExoPlayer audio player** (`VidSpotAudioController`, `AudioPlayerLogic`, `FullAudioPlayerDialog`, `AudioMiniPlayerBar`) for MP3/M4A from `Music/VidSpot`, legacy `Music/VidSaver`, and offline Converter — with play/pause, seek bar, `-10s`/`+10s`, previous/next, audio focus, headphone-unplug pause, mutual pause with video, missing/corrupt file error handling, secondary `Open with` action, and Converter **`Play Audio`** button. *(Lock-screen `MediaSessionService` controls deferred — zero new dependencies added.)*

### v1.5.1 (`versionCode 7`) — VidSpot Rebrand + 4 × 2 Platform Grid
- Rebranded all user-visible surfaces from **VidSaver PRO** to **VidSpot** (launcher label, Share Sheet label, header, hero, guide, About card, notifications, diagnostics, and APK names). Removed visible `PRO` badges.
- Created original **VidSpot** adaptive launcher icon (`neon green → cyan` pin/spot + play triangle + download chevron), Android 13+ monochrome icon, and reusable `VidSpotLogoMark()` Compose mark.
- Added `docs/store-listing.txt` and expanded **About VidSpot** with approved description, tested platform list, folders, privacy/responsible-use note, and non-affiliation disclaimer.
- Replaced the Home icon strip with a clean **`4 × 2` grid** (**Facebook | Instagram | YouTube | TikTok** / **X | Dailymotion | Pinterest | Web Link**) with custom vector/Canvas icons and tap-to-focus link hints (no in-app browser).
- Added **`Platform.SNAPCHAT`** detection, `/@user/spotlight/<id>` normalization, tracking-parameter stripping (`sc_referrer`, `share_id`), and unit tests. Kept Snapchat hidden from supported claims because live anonymous Spotlight tests returned `HTTP 403` + anti-bot CSP headers.
- Switched new MediaStore saves to **`Movies/VidSpot`**, **`Music/VidSpot`**, and **`Pictures/VidSpot`** while preserving full Library and duplicate-detection compatibility with existing `VidSaver` downloads.

### v1.5.0 (`versionCode 6`) — More Platforms, Same Honesty
- Promoted **TikTok** to primary row, added verified **Pinterest**, **Dailymotion**, **X (Twitter)**, generic **Web Video**, `MediaType.PHOTO`, real `1440p`/`2160p` tiers, optional rename, Guide dialog, Theme Accent picker, and starter English/Urdu (`RTL`).

### v1.4.0 (`versionCode 5`)
- Foreground download service, duplicate protection, Library search/sort/filters/storage summary, bottom nav overlap fix, Download Settings, redacted diagnostics, and optional release signing config.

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

## Privacy & Non-Affiliation Notice
No account, no analytics, no ads, and no tracking. Imported cookies stay strictly on-device in app-private no-backup storage. VidSpot does not bypass private accounts, DRM, paywalls, or login walls. Only download or convert content you own or have permission to save. VidSpot is an independent app and is not affiliated with or endorsed by Facebook, Instagram, YouTube, TikTok, X, Dailymotion, Pinterest, Snapchat, or any other social media platform.
