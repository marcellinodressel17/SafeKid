package com.marcellino.safekid

import android.app.Application

/**
 * Memuat model lokal satu kali ketika proses aplikasi dibuat.
 */
class SafeKidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ModelManager.initialize(this)
    }
}
