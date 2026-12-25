package com.ahmednawaz.vidsaver

import android.app.Application
import com.ahmednawaz.vidsaver.data.AppDownloadManager
import com.ahmednawaz.vidsaver.data.DownloadRepository
import com.ahmednawaz.vidsaver.data.NetworkMonitor
import com.ahmednawaz.vidsaver.data.SettingsStore

class VidSaverApp : Application() {
    lateinit var repository: DownloadRepository
        private set

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    lateinit var downloadManager: AppDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DownloadRepository(this)
        settingsStore = SettingsStore(this)
        networkMonitor = NetworkMonitor(this)
        downloadManager = AppDownloadManager(this, repository, settingsStore, networkMonitor)
    }
}
