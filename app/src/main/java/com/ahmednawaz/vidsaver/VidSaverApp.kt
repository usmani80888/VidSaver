package com.ahmednawaz.vidsaver

import android.app.Application
import com.ahmednawaz.vidsaver.data.AppDownloadManager
import com.ahmednawaz.vidsaver.data.DownloadRepository
import com.ahmednawaz.vidsaver.data.NetworkMonitor
import com.ahmednawaz.vidsaver.data.PlaybackProgressStore
import com.ahmednawaz.vidsaver.data.SettingsStore

class VidSaverApp : Application() {
    lateinit var repository: DownloadRepository
        private set

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    lateinit var playbackProgressStore: PlaybackProgressStore
        private set

    lateinit var downloadManager: AppDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        repository = DownloadRepository(this).apply {
            customFolderUriProvider = {
                settingsStore.settings.value.customFolderUri to settingsStore.settings.value.customFolderLabel
            }
        }
        networkMonitor = NetworkMonitor(this)
        playbackProgressStore = PlaybackProgressStore(this)
        downloadManager = AppDownloadManager(this, repository, settingsStore, networkMonitor)
    }
}
