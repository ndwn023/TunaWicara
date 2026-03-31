package com.tunawicara.app

import android.app.Application
import com.tunawicara.app.data.sync.SessionSyncWorker
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for Tuna Wicara
 * Annotated with @HiltAndroidApp to enable Hilt dependency injection
 */
@HiltAndroidApp
class SpeechTherapyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Saat app dibuka, coba sync sesi yang belum ter-upload (misal dari sesi offline sebelumnya)
        SessionSyncWorker.schedule(this)
    }
}
