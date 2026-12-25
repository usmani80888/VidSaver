package com.ahmednawaz.vidsaver

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ahmednawaz.vidsaver.ui.theme.EmeraldBright
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.VidSaverTheme

class MainActivity : ComponentActivity() {

    private val viewModel: VidSaverViewModel by viewModels()
    private var launchedFromShareIntent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        launchedFromShareIntent = handleShareIntent(intent)

        setContent {
            VidSaverTheme {
                // Clean English Left-to-Right (LTR) layout
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val uiState by viewModel.uiState.collectAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BgDark)
                    ) {
                        when (uiState.selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onUrlChange = viewModel::onUrlInputChange,
                                onFetchClick = { viewModel.fetchMediaInfo() },
                                onClearClick = viewModel::clearCurrentLink,
                                onDownloadOptionClick = viewModel::startDownload,
                                onCancelDownload = viewModel::cancelActiveDownload,
                                onPreviewVideo = viewModel::openPreviewPlayer,
                                onPlayHistoryItem = ::openHistoryItem,
                                onShareHistoryItem = ::shareHistoryItem,
                                onDismissBanner = viewModel::clearBanner
                            )

                            AppTab.DOWNLOADS -> DownloadsScreen(
                                history = uiState.history,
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
                                onPickVideoAndConvert = { uri, bitrate, ext ->
                                    viewModel.convertVideoUriToAudio(
                                        uri = uri,
                                        bitrateKbps = bitrate,
                                        extension = ext
                                    )
                                },
                                onUpdateEngine = viewModel::updateYtDlpEngine
                            )
                        }

                        FloatingBottomNavBar(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Auto-detect copied Facebook / YouTube / Instagram / TikTok links when returning to the app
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
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceDark.copy(alpha = 0.96f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, BorderBright.copy(alpha = 0.55f)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val icon = when (tab) {
                    AppTab.HOME -> Icons.Rounded.Download
                    AppTab.DOWNLOADS -> Icons.Rounded.Folder
                    AppTab.TOOLS -> Icons.Rounded.GraphicEq
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) EmeraldSoft else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.title,
                            tint = if (selected) EmeraldBright else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tab.title,
                            color = if (selected) EmeraldBright else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
