package co.adityarajput.notifilter

import android.app.Application
import co.adityarajput.notifilter.crash.CrashReports
import co.adityarajput.notifilter.data.AppContainer
import co.adityarajput.notifilter.services.Preferences
import co.adityarajput.notifilter.utils.setWidgetPreviews
import co.adityarajput.notifilter.utils.subscribeWidgetsToFlows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotiFilterApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()

        // The report viewer must remain usable even when the main process crashes on startup.
        if (Application.getProcessName().endsWith(":crashreport")) return

        CrashReports.install(this)
        Preferences.init(this)

        container = AppContainer(this)

        if (BuildConfig.DEBUG) {
            // INFO: While debugging, populate database with demo data for screenshots
            container.seedDemoData()
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            this@NotiFilterApplication.setWidgetPreviews()
            subscribeWidgetsToFlows(this@NotiFilterApplication)
        }
    }
}
