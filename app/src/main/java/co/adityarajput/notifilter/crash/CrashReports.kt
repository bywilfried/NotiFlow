package co.adityarajput.notifilter.crash

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.core.app.NotificationCompat
import co.adityarajput.notifilter.BuildConfig
import co.adityarajput.notifilter.R
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

/** Local crash reports only; no automatic sending or collection of notification history. */
object CrashReports {
    const val CHANNEL_ID = "notiflow_crash_reports"
    const val EXTRA_REPORT = "crash_report_name"
    private const val NOTIFICATION_TAG = "notiflow_crash_report"
    private const val MAX_REPORTS = 10
    private const val MAX_REPORT_CHARS = 128 * 1024
    private val handlingCrash = AtomicBoolean(false)

    private fun directory(context: Context) = File(context.noBackupFilesDir, "crash-reports")

    fun list(context: Context): List<File> =
        directory(context).listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.startsWith("NotiFlow-crash-") && it.extension == "txt" }
            .sortedByDescending { it.lastModified() }

    fun find(context: Context, name: String?): File? =
        list(context).firstOrNull { it.name == name }

    fun install(context: Context) {
        val app = context.applicationContext
        runCatching { createChannel(app) }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                if (handlingCrash.compareAndSet(false, true)) {
                    // Save before notifying, even when notification permission is denied.
                    runCatching {
                        val report = save(app, thread, error)
                        notify(app, report)
                    }
                }
            } finally {
                if (previous != null) {
                    previous.uncaughtException(thread, error)
                } else {
                    Process.killProcess(Process.myPid())
                    exitProcess(10)
                }
            }
        }
    }

    private fun save(context: Context, thread: Thread, error: Throwable): File {
        val folder = directory(context)
        check(folder.isDirectory || folder.mkdirs())
        val date = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
        val report = File(folder, "NotiFlow-crash-$date-${UUID.randomUUID()}.txt")
        val temp = File(folder, report.name + ".tmp")

        val stack = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        val contents = buildString {
            appendLine("NotiFlow crash report")
            appendLine("Date: ${Date()}")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Package: ${context.packageName}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thread: ${thread.name}")
            appendLine()
            appendLine(stack.take(MAX_REPORT_CHARS))
            if (stack.length > MAX_REPORT_CHARS) appendLine("[Stack trace truncated]")
        }
        try {
            temp.writeText(contents, Charsets.UTF_8)
            check(temp.renameTo(report))
        } finally {
            temp.delete()
        }

        // Keep recent reports whether or not their notifications were dismissed.
        list(context).drop(MAX_REPORTS).forEach { runCatching { it.delete() } }
        return report
    }

    private fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.crash_reports_title),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    description = context.getString(R.string.crash_reports_description)
                },
            )
    }

    private fun notify(context: Context, report: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.areNotificationsEnabled()) return
        createChannel(context)
        val intent = Intent(context, CrashReportActivity::class.java)
            .putExtra(EXTRA_REPORT, report.name)
        val open = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            NOTIFICATION_TAG, 1,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.notifications_off)
                .setContentTitle(context.getString(R.string.crash_report_notification_title))
                .setContentText(context.getString(R.string.crash_report_notification_body))
                .setContentIntent(open)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .build(),
        )
    }
}
