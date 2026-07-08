package com.example.divido

import android.app.Application
import com.example.divido.core.database.DividoDatabase
import com.example.divido.core.notifications.ExpenseNotifier

class DividoApplication : Application() {
    val database by lazy { DividoDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        com.example.divido.core.settings.SettingsManager.init(this)
        // Vytvori notifikacny kanal raz, pri starte aplikacie.
        ExpenseNotifier.createChannel(this)
    }
}
