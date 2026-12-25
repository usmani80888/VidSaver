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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.ui.VidSaverViewModel
import com.ahmednawaz.vidsaver.ui.components.DuplicateDownloadDialog
import com.ahmednawaz.vidsaver.ui.components.VideoPreviewDialog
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
                    var measuredBottomBarHeightPx by remember { mutableIntStateOf(0) }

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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged { measuredBottomBarHeightPx = it.height }
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    BgDark.copy(alpha = 0f),
                                                    BgDark.copy(alpha = 0.92f),
                                                    BgDark
                                                )
                                            )
                                        )
                                        .windowInsetsPadding(
                                            WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    FloatingBottomNavBar(
                                        selectedTab = uiState.selectedTab,
                                        strings = strings,
                                        accentColor = accentColor,
                                        activeDownloadCount = uiState.activeDownloadCount,
                                        onSelectTab = viewModel::selectTab
                                    )
                                }
                            }
                        ) { innerPadding ->
                            val measuredBottomDp = with(density) { measuredBottomBarHeightPx.toDp() }
                            val effectiveBottomPadding = maxOf(
                                innerPadding.calculateBottomPadding(),
                                measuredBottomDp
                            )
                            val listBottomPad = PaddingValues(bottom = effectiveBottomPadding)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .consumeWindowInsets(innerPadding)
                                    .padding(top = innerPadding.calculateTopPadding())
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
                                        onDownloadOptionClick = { viewModel.startDownload(it) },
                                        onPreviewVideo = viewModel::openPreviewPlayer,
                                        onOpenConverterTab = { viewModel.selectTab(AppTab.TOOLS) },
                                        onOpenGuide = viewModel::openGuide,
                                        onDismissBanner = viewModel::clearBanner
                                    )

                                    AppTab.DOWNLOADS -> DownloadsScreen(
                                        tasks = uiState.tasks,
                                        history = uiState.history,
                                        deviceFreeBytes = uiState.deviceFreeBytes,
                                        bottomContentPadding = listBottomPad,
                                        onPauseTask = viewModel::pauseTask,
                                        onResumeTask = viewModel::resumeTask,
                                        onCancelTask = viewModel::cancelTask,
                                        onRetryTask = viewModel::retryTask,
                                        onRemoveTask = viewModel::removeTask,
                                        onPlay = ::openHistoryItem,
                                        onShare = ::shareHistoryItem,
                                        onConvertToAudio = { item ->
                                            viewModel.selectTab(AppTab.TOOLS)
                                            viewModel.convertVideoUriToAudio(
                                                uri = Uri.parse(item.mediaUriString),
                                                title = item.title,
                                                bitrateKbps = 320,
                                                extension = "mp3"
                                            )
                                        },
                                        onDelete = viewModel::deleteHistoryItem
                                    )

                                    AppTab.TOOLS -> ToolsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        bottomContentPadding = listBottomPad,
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
                                        onImportCookies = viewModel::importAuthorizedCookies,
                                        onRemoveCookies = viewModel::removeAuthorizedCookies,
                                        onCopyDiagnostics = ::copyDiagnosticsToClipboard
                                    )
                                }
                            }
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

                        if (uiState.previewPlayerUri != null) {
                            VideoPreviewDialog(
                                title = uiState.previewPlayerTitle.orEmpty(),
                                mediaUri = uiState.previewPlayerUri!!,
                                onDismiss = viewModel::closePreviewPlayer
                            )
                        }
                    }
                }
            }
        }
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
        cm?.setPrimaryClip(ClipData.newPlainText("VidSaver Diagnostics", report))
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
        val uri = Uri.parse(item.mediaUriString)
        val mime = when (item.mediaType) {
            MediaType.AUDIO -> "audio/*"
            MediaType.PHOTO -> "image/*"
            MediaType.VIDEO -> "video/*"
        }
        if (item.mediaType == MediaType.VIDEO) {
            viewModel.openPreviewPlayer(item.title, item.mediaUriString)
            return
        }
        val playIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(playIntent) }
            .onFailure {
                if (item.mediaType != MediaType.PHOTO) {
                    viewModel.openPreviewPlayer(item.title, item.mediaUriString)
                } else {
                    Toast.makeText(this, "No image viewer found", Toast.LENGTH_SHORT).show()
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
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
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
                val tabLabel = if (tab == AppTab.DOWNLOADS && activeDownloadCount > 0) {
                    "$baseTitle ($activeDownloadCount)"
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
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tabLabel,
                                    tint = if (selected) accentColor else Color(0xFFD1D5DB),
                                    modifier = Modifier.size(22.dp)
                                )
                                if (tab == AppTab.DOWNLOADS && activeDownloadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activeDownloadCount.coerceAtMost(9).toString(),
                                            color = Color(0xFF031921),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tabLabel,
                                color = if (selected) accentColor else Color(0xFFE5E7EB),
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
