package id.djawa.hrdtools

import android.app.Application
import id.djawa.hrdtools.di.AppContainer

class HrdApplication : Application() {
    lateinit var container: AppContainer
        private set
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
