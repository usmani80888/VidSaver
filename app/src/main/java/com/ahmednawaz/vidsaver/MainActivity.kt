package com.ahmednawaz.vidsaver

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.LibraryBadgeFormatter
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.HistoryItem
import android.provider.Settings
import com.ahmednawaz.vidsaver.data.SystemMediaActions
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.ui.QuickDownloadResult
import com.ahmednawaz.vidsaver.ui.VidSaverViewModel
import com.ahmednawaz.vidsaver.ui.components.AudioMiniPlayerBar
import com.ahmednawaz.vidsaver.ui.components.BatchDownloadDialog
import com.ahmednawaz.vidsaver.ui.components.DuplicateDownloadDialog
import com.ahmednawaz.vidsaver.ui.components.FlyToLibraryEvent
import com.ahmednawaz.vidsaver.ui.components.FullAudioPlayerDialog
import com.ahmednawaz.vidsaver.ui.components.LibraryItemDetailsDialog
import com.ahmednawaz.vidsaver.ui.components.QuickDownloadFlightOverlay
import com.ahmednawaz.vidsaver.ui.components.RingtoneConfirmDialog
import com.ahmednawaz.vidsaver.ui.components.VideoPreviewDialog
import com.ahmednawaz.vidsaver.ui.components.WallpaperPreviewDialog
import com.ahmednawaz.vidsaver.ui.components.isReducedMotionEnabled
import com.ahmednawaz.vidsaver.ui.screens.DownloadsScreen
import com.ahmednawaz.vidsaver.ui.screens.GuideDialog
import com.ahmednawaz.vidsaver.ui.screens.HomeScreen
import com.ahmednawaz.vidsaver.ui.screens.ToolsScreen
import com.ahmednawaz.vidsaver.ui.theme.AppStrings
import com.ahmednawaz.vidsaver.ui.theme.BgDark
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.UiStrings
import com.ahmednawaz.vidsaver.ui.theme.VidSaverTheme
import com.ahmednawaz.vidsaver.ui.theme.VividPurple

class MainActivity : ComponentActivity() {

    private val viewModel: VidSaverViewModel by viewModels()
    private var launchedFromShareIntent = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Downloads continue fully regardless of grant/deny */ }

    private val customFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { contentResolver.takePersistableUriPermission(treeUri, flags) }
            val label = treeUri.lastPathSegment?.substringAfter(':')?.ifBlank { "Custom Folder" } ?: "Custom Folder"
            viewModel.setCustomFolder(treeUri.toString(), label)
            Toast.makeText(this, "Save folder set to $label", Toast.LENGTH_SHORT).show()
        }
    }

    private val writeSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (SystemMediaActions.canWriteSystemSettings(this)) {
            Toast.makeText(this, "Permission granted — tap Set Ringtone again to confirm", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Permission denied — VidSpot keeps working normally", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        handleOpenTabIntent(intent)
        launchedFromShareIntent = handleShareIntent(intent)

        setContent {
            VidSaverTheme {
                val uiState by viewModel.uiState.collectAsState()
                val strings = remember(uiState.settings.language) {
                    AppStrings.forLanguage(uiState.settings.language)
                }
                val accentColor = remember(uiState.settings.themeAccent) {
                    Color(uiState.settings.themeAccent.primaryHex)
                }
                val layoutDir = if (uiState.settings.language == AppLanguage.URDU) {
                    LayoutDirection.Rtl
                } else {
                    LayoutDirection.Ltr
                }

                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    val density = LocalDensity.current
                    val reducedMotion = remember { isReducedMotionEnabled(this@MainActivity) }
                    var measuredBottomBarHeightPx by remember { mutableIntStateOf(0) }
                    var quickButtonCenter by remember { mutableStateOf<Offset?>(null) }
                    var libraryIconCenter by remember { mutableStateOf<Offset?>(null) }
                    var flyEvent by remember { mutableStateOf<FlyToLibraryEvent?>(null) }
                    var flightSeq by remember { mutableLongStateOf(0L) }
                    var badgePulseSeq by remember { mutableLongStateOf(0L) }
                    var detailsItem by remember { mutableStateOf<HistoryItem?>(null) }
                    var ringtoneItem by remember { mutableStateOf<HistoryItem?>(null) }
                    var wallpaperItem by remember { mutableStateOf<HistoryItem?>(null) }

                    LaunchedEffect(uiState.audioState.errorMessage) {
                        val msg = uiState.audioState.errorMessage
                        if (!msg.isNullOrBlank()) {
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                            viewModel.clearAudioError()
                        }
                    }

                    LaunchedEffect(uiState.shouldRequestNotificationPermission) {
                        if (uiState.shouldRequestNotificationPermission) {
                            viewModel.consumeNotificationPermissionRequest()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0A122E),
                                        BgDark,
                                        Color(0xFF060B1A)
                                    )
                                )
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ElectricCyan.copy(alpha = 0.14f),
                                            Color.Transparent,
                                            VividPurple.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                        )

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged { measuredBottomBarHeightPx = it.height }
                                        .background(Color(0xFF060B1A).copy(alpha = 0.98f))
                                        .windowInsetsPadding(
                                            WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(Color(0xFF1A294B))
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        if (uiState.audioState.hasActiveTrack && !uiState.audioState.isFullPlayerVisible) {
                                            AudioMiniPlayerBar(
                                                state = uiState.audioState,
                                                accentColor = accentColor,
                                                onExpand = viewModel::expandAudioPlayer,
                                                onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                                onNext = viewModel::nextAudioTrack,
                                                onClose = viewModel::closeAudioPlayer
                                            )
                                            Spacer(Modifier.height(8.dp))
                                        }
                                        FloatingBottomNavBar(
                                            selectedTab = uiState.selectedTab,
                                            strings = strings,
                                            accentColor = accentColor,
                                            activeDownloadCount = uiState.activeDownloadCount,
                                            badgePulseTrigger = badgePulseSeq,
                                            onLibraryIconPositioned = { libraryIconCenter = it },
                                            onSelectTab = viewModel::selectTab
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            val measuredBottomDp = with(density) { measuredBottomBarHeightPx.toDp() }
                            val effectiveBottomPadding = maxOf(
                                innerPadding.calculateBottomPadding(),
                                measuredBottomDp
                            )
                            val listBottomPad = PaddingValues(bottom = 0.dp)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .consumeWindowInsets(innerPadding)
                                    .padding(
                                        top = innerPadding.calculateTopPadding(),
                                        bottom = effectiveBottomPadding
                                    )
                                    .clipToBounds()
                            ) {
                                when (uiState.selectedTab) {
                                    AppTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        accentColor = accentColor,
                                        bottomContentPadding = listBottomPad,
                                        onUrlChange = viewModel::onUrlInputChange,
                                        onCustomFileNameChange = viewModel::onCustomFileNameChange,
                                        onFetchClick = { viewModel.fetchMediaInfo() },
                                        onClearClick = viewModel::clearCurrentLink,
                                        onDownloadOptionClick = { option ->
                                            val result = viewModel.startDownload(option, showQuickBanner = true)
                                            if (result is QuickDownloadResult.Enqueued) {
                                                badgePulseSeq += 1L
                                            }
                                        },
                                        onQuickDownloadClick = { option ->
                                            val result = viewModel.startDownload(option, showQuickBanner = true)
                                            if (result is QuickDownloadResult.Enqueued) {
                                                flightSeq += 1L
                                                flyEvent = FlyToLibraryEvent(
                                                    id = flightSeq,
                                                    startOffset = quickButtonCenter,
                                                    endOffset = libraryIconCenter
                                                )
                                            }
                                        },
                                        onQuickButtonPositioned = { quickButtonCenter = it },
                                        onPreviewVideo = { title, uri -> viewModel.openPreviewPlayer(title, uri) },
                                        onOpenConverterTab = { viewModel.selectTab(AppTab.TOOLS) },
                                        onOpenGuide = viewModel::openGuide,
                                        onOpenBatch = { viewModel.openBatchDialog() },
                                        onRepairEngine = viewModel::repairYtDlpEngine,
                                        onRepairPillClick = viewModel::navigateToEngineRepair,
                                        onDismissBanner = viewModel::clearBanner
                                    )

                                    AppTab.DOWNLOADS -> DownloadsScreen(
                                        tasks = uiState.tasks,
                                        history = uiState.history,
                                        deviceFreeBytes = uiState.deviceFreeBytes,
                                        resumePositions = uiState.resumePositions,
                                        viewMode = uiState.settings.libraryViewMode,
                                        selectedMediaTab = uiState.selectedLibraryTab,
                                        strings = strings,
                                        customFolderLabel = uiState.settings.customFolderLabel,
                                        bottomContentPadding = listBottomPad,
                                        onSelectMediaTab = viewModel::setLibraryMediaTab,
                                        onSetViewMode = viewModel::setLibraryViewMode,
                                        onPauseTask = viewModel::pauseTask,
                                        onResumeTask = viewModel::resumeTask,
                                        onCancelTask = viewModel::cancelTask,
                                        onRetryTask = viewModel::retryTask,
                                        onRemoveTask = viewModel::removeTask,
                                        onPlay = ::openHistoryItem,
                                        onPlayAllAudio = { viewModel.playAllAudio(shuffle = false) },
                                        onShowDetails = { detailsItem = it },
                                        onOpenExternal = ::openExternalHistoryItem,
                                        onShare = ::shareHistoryItem,
                                        onShareMultiple = ::shareMultipleHistoryItems,
                                        onConvertToAudio = { item ->
                                            viewModel.selectTab(AppTab.TOOLS)
                                            viewModel.convertVideoUriToAudio(
                                                uri = Uri.parse(item.mediaUriString),
                                                title = item.title,
                                                bitrateKbps = 320,
                                                extension = "mp3"
                                            )
                                        },
                                        onDelete = viewModel::deleteHistoryItem,
                                        onDeleteMultiple = viewModel::deleteHistoryItems
                                    )

                                    AppTab.TOOLS -> ToolsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        bottomContentPadding = listBottomPad,
                                        scrollToEngineTrigger = uiState.scrollToEngineSeq,
                                        onPickVideoAndConvert = { uri, bitrate, ext ->
                                            viewModel.convertVideoUriToAudio(
                                                uri = uri,
                                                bitrateKbps = bitrate,
                                                extension = ext
                                            )
                                        },
                                        onSetDefaultQuality = viewModel::setDefaultQuality,
                                        onSetWifiOnly = viewModel::setWifiOnly,
                                        onSetMaxParallelDownloads = viewModel::setMaxParallelDownloads,
                                        onSetThemeAccent = viewModel::setThemeAccent,
                                        onSetLanguage = viewModel::setLanguage,
                                        onOpenGuide = viewModel::openGuide,
                                        onUpdateEngine = viewModel::updateYtDlpEngine,
                                        onRepairEngine = viewModel::repairYtDlpEngine,
                                        onImportCookies = viewModel::importAuthorizedCookies,
                                        onRemoveCookies = viewModel::removeAuthorizedCookies,
                                        onCopyDiagnostics = ::copyDiagnosticsToClipboard,
                                        onPlayConvertedAudio = viewModel::openAudioItem,
                                        onPickCustomFolder = { customFolderLauncher.launch(null) },
                                        onResetCustomFolder = {
                                            viewModel.setCustomFolder(null, null)
                                            Toast.makeText(this@MainActivity, "Reset to default VidSpot folders", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }

                        // Curved fly-to-Library visual feedback overlay (never blocks enqueue)
                        QuickDownloadFlightOverlay(
                            event = flyEvent,
                            accentColor = accentColor,
                            reducedMotion = reducedMotion,
                            onFlightComplete = { completedId ->
                                if (flyEvent?.id == completedId) {
                                    flyEvent = null
                                }
                                badgePulseSeq += 1L
                            }
                        )

                        if (uiState.isBatchDialogOpen) {
                            BatchDownloadDialog(
                                rawInput = uiState.batchInput,
                                entries = uiState.batchEntries,
                                isRunning = uiState.isBatchRunning,
                                accentColor = accentColor,
                                onInputChange = viewModel::onBatchInputChange,
                                onStartBatch = viewModel::startBatchDownload,
                                onDismiss = viewModel::closeBatchDialog
                            )
                        }

                        if (uiState.isGuideOpen) {
                            GuideDialog(
                                title = strings.guideTitle,
                                accentColor = accentColor,
                                onDismiss = viewModel::closeGuide
                            )
                        }

                        val dup = uiState.pendingDuplicate
                        if (dup != null) {
                            DuplicateDownloadDialog(
                                title = dup.existingTitle,
                                qualityLabel = dup.existingQualityLabel,
                                isActiveOrPaused = dup.isActiveOrPaused,
                                onOpenLibrary = viewModel::openDuplicateInLibrary,
                                onDownloadAgain = viewModel::confirmDuplicateDownloadAgain,
                                onCancel = viewModel::dismissDuplicateDialog
                            )
                        }

                        detailsItem?.let { item ->
                            LibraryItemDetailsDialog(
                                item = item,
                                onCopyText = ::copyPlainText,
                                onSetRingtone = { ringtoneItem = it },
                                onSetWallpaper = { wallpaperItem = it },
                                onExtractAudio = { vid ->
                                    viewModel.selectTab(AppTab.TOOLS)
                                    viewModel.convertVideoUriToAudio(
                                        uri = Uri.parse(vid.mediaUriString),
                                        title = vid.title,
                                        bitrateKbps = 320,
                                        extension = "mp3"
                                    )
                                },
                                onDismiss = { detailsItem = null }
                            )
                        }

                        ringtoneItem?.let { item ->
                            val needsPerm = !SystemMediaActions.canWriteSystemSettings(this@MainActivity)
                            RingtoneConfirmDialog(
                                item = item,
                                needsSystemPermission = needsPerm,
                                onRequestPermission = {
                                    ringtoneItem = null
                                    val permIntent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                        data = Uri.parse("package:$packageName")
                                    }
                                    runCatching { writeSettingsLauncher.launch(permIntent) }
                                        .onFailure {
                                            Toast.makeText(this@MainActivity, "Open Android Settings → Modify system settings for VidSpot", Toast.LENGTH_LONG).show()
                                        }
                                },
                                onConfirmSet = {
                                    val res = SystemMediaActions.setRingtone(this@MainActivity, item.mediaUriString)
                                    Toast.makeText(
                                        this@MainActivity,
                                        res.getOrElse { it.message ?: "Could not set ringtone." },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    ringtoneItem = null
                                },
                                onDismiss = { ringtoneItem = null }
                            )
                        }

                        wallpaperItem?.let { item ->
                            WallpaperPreviewDialog(
                                item = item,
                                onApplyWallpaper = { target ->
                                    val res = SystemMediaActions.setWallpaper(this@MainActivity, item.mediaUriString, target)
                                    Toast.makeText(
                                        this@MainActivity,
                                        res.getOrElse { it.message ?: "Could not set wallpaper." },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    wallpaperItem = null
                                },
                                onDismiss = { wallpaperItem = null }
                            )
                        }

                        if (uiState.audioState.isFullPlayerVisible && uiState.audioState.hasActiveTrack) {
                            FullAudioPlayerDialog(
                                state = uiState.audioState,
                                accentColor = accentColor,
                                onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                onSeekTo = viewModel::seekAudioTo,
                                onReplay10 = { viewModel.skipAudioBy(-AudioPlayerLogic.SKIP_INTERVAL_MS) },
                                onForward10 = { viewModel.skipAudioBy(AudioPlayerLogic.SKIP_INTERVAL_MS) },
                                onPrevious = viewModel::previousAudioTrack,
                                onNext = viewModel::nextAudioTrack,
                                onToggleShuffle = viewModel::toggleAudioShuffle,
                                onCycleRepeat = viewModel::cycleAudioRepeat,
                                onSetSpeed = viewModel::setAudioSpeed,
                                onSetSleepTimerMinutes = viewModel::setAudioSleepTimerMinutes,
                                onSetRingtone = { ringtoneItem = it },
                                onMinimize = viewModel::minimizeAudioPlayer,
                                onClose = viewModel::closeAudioPlayer,
                                onShare = ::shareHistoryItem,
                                onOpenExternal = ::openExternalHistoryItem
                            )
                        }

                        val previewUri = uiState.previewPlayerUri
                        if (previewUri != null) {
                            VideoPreviewDialog(
                                title = uiState.previewPlayerTitle.orEmpty(),
                                mediaUri = previewUri,
                                historyItem = uiState.previewPlayerItem,
                                initialResumeMs = viewModel.getVideoResumePosition(previewUri),
                                onSaveResumePosition = viewModel::saveVideoResumePosition,
                                onShare = ::shareHistoryItem,
                                onDelete = viewModel::deleteHistoryItem,
                                onExtractAudio = { vid ->
                                    viewModel.selectTab(AppTab.TOOLS)
                                    viewModel.convertVideoUriToAudio(
                                        uri = Uri.parse(vid.mediaUriString),
                                        title = vid.title,
                                        bitrateKbps = 320,
                                        extension = "mp3"
                                    )
                                },
                                onDismiss = viewModel::closePreviewPlayer
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNetworkStatus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !launchedFromShareIntent) {
            readClipboardText()?.let { clip ->
                viewModel.checkClipboardForSupportedLink(clip)
            }
        }
        if (hasFocus) {
            launchedFromShareIntent = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenTabIntent(intent)
        launchedFromShareIntent = handleShareIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        val tabName = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return
        val tab = runCatching { AppTab.valueOf(tabName) }.getOrNull() ?: return
        viewModel.selectTab(tab)
    }

    private fun handleShareIntent(intent: Intent?): Boolean {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.handleSharedText(sharedText)
                return true
            }
        }
        return false
    }

    private fun copyDiagnosticsToClipboard() {
        val report = viewModel.buildDiagnosticsReport()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("VidSpot Diagnostics", report))
        viewModel.markDiagnosticsCopied()
        Toast.makeText(this, "Diagnostics copied (secrets redacted)", Toast.LENGTH_SHORT).show()
    }

    private fun readClipboardText(): String? {
        return runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        }.getOrNull()
    }

    private fun openHistoryItem(item: HistoryItem) {
        when (item.mediaType) {
            MediaType.VIDEO -> viewModel.openPreviewPlayer(item.title, item.mediaUriString, historyItem = item)
            MediaType.AUDIO -> viewModel.openAudioItem(item)
            MediaType.PHOTO -> openExternalHistoryItem(item)
        }
    }

    private fun copyPlainText(label: String, value: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(this, "$label copied", Toast.LENGTH_SHORT).show()
    }

    private fun openExternalHistoryItem(item: HistoryItem) {
        val uri = Uri.parse(item.mediaUriString)
        val mime = when (item.mediaType) {
            MediaType.AUDIO -> "audio/*"
            MediaType.PHOTO -> "image/*"
            MediaType.VIDEO -> "video/*"
        }
        val playIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(playIntent) }
            .onFailure {
                when (item.mediaType) {
                    MediaType.AUDIO -> viewModel.openAudioItem(item)
                    MediaType.VIDEO -> viewModel.openPreviewPlayer(item.title, item.mediaUriString, historyItem = item)
                    MediaType.PHOTO -> Toast.makeText(this, "No image viewer found", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun shareHistoryItem(item: HistoryItem) {
        val uri = Uri.parse(item.mediaUriString)
        val mime = when (item.mediaType) {
            MediaType.AUDIO -> "audio/*"
            MediaType.PHOTO -> "image/*"
            MediaType.VIDEO -> "video/*"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, "Share via"))
        }.onFailure {
            Toast.makeText(this, "Could not share file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareMultipleHistoryItems(items: List<HistoryItem>) {
        if (items.isEmpty()) return
        if (items.size == 1) {
            shareHistoryItem(items.first())
            return
        }
        val uris = ArrayList(items.map { Uri.parse(it.mediaUriString) })
        val mime = if (items.all { it.mediaType == items.first().mediaType }) {
            when (items.first().mediaType) {
                MediaType.AUDIO -> "audio/*"
                MediaType.PHOTO -> "image/*"
                MediaType.VIDEO -> "video/*"
            }
        } else {
            "*/*"
        }
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mime
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, "Share ${items.size} files"))
        }.onFailure {
            Toast.makeText(this, "Could not share selected files", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun FloatingBottomNavBar(
    selectedTab: AppTab,
    strings: UiStrings,
    accentColor: Color,
    activeDownloadCount: Int,
    badgePulseTrigger: Long,
    onLibraryIconPositioned: (Offset) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeScale = remember { Animatable(1f) }
    var previousCount by remember { mutableIntStateOf(activeDownloadCount) }

    LaunchedEffect(badgePulseTrigger, activeDownloadCount) {
        val increased = activeDownloadCount > previousCount
        previousCount = activeDownloadCount
        if (activeDownloadCount > 0 && (badgePulseTrigger > 0L || increased)) {
            badgeScale.snapTo(1f)
            badgeScale.animateTo(1.30f, animationSpec = tween(durationMillis = 120))
            badgeScale.animateTo(1f, animationSpec = tween(durationMillis = 180))
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceDark.copy(alpha = 0.96f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(CyanBright.copy(alpha = 0.45f), BorderBright.copy(alpha = 0.55f), VividPurple.copy(alpha = 0.45f))
            )
        ),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val icon = when (tab) {
                    AppTab.HOME -> Icons.Rounded.Download
                    AppTab.DOWNLOADS -> Icons.Rounded.Folder
                    AppTab.TOOLS -> Icons.Rounded.GraphicEq
                }
                val baseTitle = when (tab) {
                    AppTab.HOME -> strings.tabDownload
                    AppTab.DOWNLOADS -> strings.tabLibrary
                    AppTab.TOOLS -> strings.tabConverter
                }
                val badgeText = if (tab == AppTab.DOWNLOADS) {
                    LibraryBadgeFormatter.formatCount(activeDownloadCount)
                } else null
                val a11yLabel = if (tab == AppTab.DOWNLOADS) {
                    LibraryBadgeFormatter.accessibilityLabel(baseTitle, activeDownloadCount)
                } else {
                    baseTitle
                }
                val activeBorder = if (selected) {
                    BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(CyanBright.copy(alpha = 0.65f), accentColor.copy(alpha = 0.65f))
                        )
                    )
                } else null

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .semantics { contentDescription = a11yLabel }
                        .clickable { onSelectTab(tab) },
                    color = Color.Transparent,
                    shape = RoundedCornerShape(20.dp),
                    border = activeBorder
                ) {
                    Box(
                        modifier = if (selected) {
                            Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            CyanBright.copy(alpha = 0.24f),
                                            accentColor.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .padding(vertical = 8.dp)
                        } else {
                            Modifier.padding(vertical = 8.dp)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.TopEnd,
                                modifier = if (tab == AppTab.DOWNLOADS) {
                                    Modifier.onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        onLibraryIconPositioned(
                                            Offset(
                                                x = pos.x + coords.size.width / 2f,
                                                y = pos.y + coords.size.height / 2f
                                            )
                                        )
                                    }
                                } else Modifier
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) accentColor else Color(0xFFD1D5DB),
                                    modifier = Modifier.size(22.dp)
                                )
                                if (badgeText != null) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 8.dp, y = (-5).dp)
                                            .graphicsLayer {
                                                scaleX = badgeScale.value
                                                scaleY = badgeScale.value
                                            }
                                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(accentColor)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = Color(0xFF031921),
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = baseTitle,
                                color = if (selected) accentColor else Color(0xFFE5E7EB),
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
