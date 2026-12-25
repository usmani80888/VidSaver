package com.ahmednawaz.vidsaver

import android.app.Application
import com.ahmednawaz.vidsaver.data.AppDownloadManager
import com.ahmednawaz.vidsaver.data.DownloadRepository

class VidSaverApp : Application() {
    lateinit var repository: DownloadRepository
        private set

    lateinit var downloadManager: AppDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DownloadRepository(this)
        downloadManager = AppDownloadManager(this, repository)
    }
}
