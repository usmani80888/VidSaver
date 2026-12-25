package com.ahmednawaz.vidsaver

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.ui.VidSaverViewModel
import com.ahmednawaz.vidsaver.ui.components.VideoPreviewDialog
import com.ahmednawaz.vidsaver.ui.screens.DownloadsScreen
import com.ahmednawaz.vidsaver.ui.screens.HomeScreen
import com.ahmednawaz.vidsaver.ui.screens.ToolsScreen
import com.ahmednawaz.vidsaver.ui.theme.BgDark
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.VidSaverTheme
import com.ahmednawaz.vidsaver.ui.theme.VividPurple

class MainActivity : ComponentActivity() {

    private val viewModel: VidSaverViewModel by viewModels()
    private var launchedFromShareIntent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Proper edge-to-edge with crisp light system bar icons over dark navy background
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        launchedFromShareIntent = handleShareIntent(intent)

        setContent {
            VidSaverTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val uiState by viewModel.uiState.collectAsState()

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
                        // Subtle top-right purple & top-left cyan ambient glows behind content (never behind system icons ambiguously)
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
                                        activeDownloadCount = uiState.activeDownloadCount,
                                        onSelectTab = viewModel::selectTab
                                    )
                                }
                            }
                        ) { innerPadding ->
                            // Apply top + horizontal safeDrawing padding cleanly; pass bottom inset into LazyColumn
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = innerPadding.calculateTopPadding()
                                    )
                            ) {
                                val listBottomPad = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                                when (uiState.selectedTab) {
                                    AppTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        bottomContentPadding = listBottomPad,
                                        onUrlChange = viewModel::onUrlInputChange,
                                        onFetchClick = { viewModel.fetchMediaInfo() },
                                        onClearClick = viewModel::clearCurrentLink,
                                        onDownloadOptionClick = viewModel::startDownload,
                                        onPreviewVideo = viewModel::openPreviewPlayer,
                                        onOpenConverterTab = { viewModel.selectTab(AppTab.TOOLS) },
                                        onDismissBanner = viewModel::clearBanner
                                    )

                                    AppTab.DOWNLOADS -> DownloadsScreen(
                                        tasks = uiState.tasks,
                                        history = uiState.history,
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
                                        bottomContentPadding = listBottomPad,
                                        onPickVideoAndConvert = { uri, bitrate, ext ->
                                            viewModel.convertVideoUriToAudio(
                                                uri = uri,
                                                bitrateKbps = bitrate,
                                                extension = ext
                                            )
                                        },
                                        onUpdateEngine = viewModel::updateYtDlpEngine,
                                        onImportCookies = viewModel::importAuthorizedCookies,
                                        onRemoveCookies = viewModel::removeAuthorizedCookies
                                    )
                                }
                            }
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
        launchedFromShareIntent = handleShareIntent(intent)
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

    private fun readClipboardText(): String? {
        return runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        }.getOrNull()
    }

    private fun openHistoryItem(item: HistoryItem) {
        val uri = Uri.parse(item.mediaUriString)
        val mime = if (item.mediaType == MediaType.AUDIO) "audio/*" else "video/*"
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
                viewModel.openPreviewPlayer(item.title, item.mediaUriString)
            }
    }

    private fun shareHistoryItem(item: HistoryItem) {
        val uri = Uri.parse(item.mediaUriString)
        val mime = if (item.mediaType == MediaType.AUDIO) "audio/*" else "video/*"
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
}

@Composable
private fun FloatingBottomNavBar(
    selectedTab: AppTab,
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
                val tabLabel = if (tab == AppTab.DOWNLOADS && activeDownloadCount > 0) {
                    "${tab.title} ($activeDownloadCount)"
                } else {
                    tab.title
                }
                val activeBorder = if (selected) {
                    BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(CyanBright.copy(alpha = 0.65f), NeonGreen.copy(alpha = 0.65f))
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
                                            NeonGreen.copy(alpha = 0.14f)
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
                                    tint = if (selected) NeonGreen else Color(0xFFD1D5DB),
                                    modifier = Modifier.size(22.dp)
                                )
                                if (tab == AppTab.DOWNLOADS && activeDownloadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(NeonGreen),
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
                                color = if (selected) NeonGreen else Color(0xFFE5E7EB),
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
