package id.djawa.hrdtools.di

import android.content.Context
import id.djawa.hrdtools.data.HrdDatabase
import id.djawa.hrdtools.data.HrdRepository
import id.djawa.hrdtools.settings.SettingsRepository

class AppContainer(context: Context) {
    private val db = HrdDatabase.get(context)
    val repository = HrdRepository(db)
    val settings = SettingsRepository(context)
}
