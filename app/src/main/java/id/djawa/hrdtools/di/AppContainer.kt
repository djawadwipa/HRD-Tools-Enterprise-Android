package id.djawa.hrdtools.di

import android.content.Context
import id.djawa.hrdtools.data.CustomAssessmentBootstrapper
import id.djawa.hrdtools.data.HrdDatabase
import id.djawa.hrdtools.data.HrdRepository
import id.djawa.hrdtools.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val db = HrdDatabase.get(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository = HrdRepository(db)
    val settings = SettingsRepository(appContext)

    init {
        scope.launch { CustomAssessmentBootstrapper.sync(appContext, db) }
    }
}
