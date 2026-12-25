package com.ahmednawaz.vidsaver

import android.app.Application
import com.ahmednawaz.vidsaver.data.DownloadRepository

class VidSaverApp : Application() {
    lateinit var repository: DownloadRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DownloadRepository(this)
    }
}
