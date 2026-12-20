package co.adityarajput.notifilter.services

import android.app.AlarmManager
import android.app.Notification.FLAG_AUTO_CANCEL
import android.app.Notification.FLAG_GROUP_SUMMARY
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.os.Build
import android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import co.adityarajput.notifilter.Constants
import co.adityarajput.notifilter.crash.CrashReports
import co.adityarajput.notifilter.R
import co.adityarajput.notifilter.data.AppContainer
import co.adityarajput.notifilter.data.Cache
import co.adityarajput.notifilter.data.models.*
import co.adityarajput.notifilter.utils.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit.MILLIS
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class NotificationListener : NotificationListenerService() {
    companion object {
        @Volatile
        private var _instance: NotificationListener? = null

        var instance: NotificationListener
            get() = _instance ?: throw IllegalStateException("NotificationListener not initialized")
            private set(value) {
                _instance = value
            }

        val isServiceInitialized get() = _instance != null

        val activeNotifications
            get() = _instance?.readActiveNotifications()
                ?.filter { it.notification.flags and FLAG_GROUP_SUMMARY == 0 }
                ?.mapIndexedNotNull { id, sbn -> runCatching { Notification(sbn, id = id) }.getOrNull() }
                ?: emptyList()

        const val NOTIFICATION_SOUND_DURATION = 3000L

        fun createAlertNotificationChannel() {
            if (instance.notificationManager.getNotificationChannel(Constants.ALERT_NOTIFICATION_CHANNEL_ID) == null) {
                instance.notificationManager.createNotificationChannel(
                    NotificationChannel(
                        Constants.ALERT_NOTIFICATION_CHANNEL_ID,
                        instance.getString(R.string.alert_channel_name),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = instance.getString(R.string.alert_channel_description)
                    },
                )
            }
        }

        fun createReplaceNotificationChannel(filterId: Int, openSettings: Boolean = false) {
            val channelId = Constants.getReplaceNotificationChannelId(filterId)
            if (instance.notificationManager.getNotificationChannel(channelId) == null) {
                instance.notificationManager.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        instance.getString(R.string.replace_channel_name, filterId),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = instance.getString(R.string.replace_channel_description)
                    },
                )
            }
            if (openSettings) {
                instance.startActivity(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, instance.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }

        fun updateForegroundStatus(runInForeground: Boolean): Boolean {
            if (!isServiceInitialized) {
                Logger.i(
                    "NotificationListener",
                    "Skipping foreground toggle because service is not initialized",
                )
                return false
            }

            if (runInForeground) {
                instance.startForeground()
            } else {
                instance.stopForeground(STOP_FOREGROUND_REMOVE)
            }

            return true
        }
    }

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    private val repository by lazy { AppContainer(this).repository }

    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val notificationManager by lazy { getSystemService(NOTIFICATION_SERVICE) as NotificationManager }
    private val alarmManager by lazy { getSystemService(ALARM_SERVICE) as AlarmManager }

    @Volatile
    private var filters: List<Filter> = emptyList()

    @Volatile
    private var notifications: List<Notification> = emptyList()

    @Volatile
    private var cooldowns: Map<Int, Long> = emptyMap()

    override fun onCreate() {
        super.onCreate()
        instance = this
        PendingNotificationRegistry.initialize(this)
        serviceScope.launch { while (isActive) { refreshPendingNotifications(); delay(2.seconds) } }
        Logger.i("NotificationListener", "Service created")

        if (Preferences.runInForeground)
            startForeground()

        serviceScope.launch { repository.notifications().collectLatest { notifications = it } }
        serviceScope.launch {
            repository.filters().collectLatest { newFilters ->
                filters = newFilters
            }
        }
    }

    fun startForeground() {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                Constants.FOREGROUND_NOTIFICATION_CHANNEL_ID,
                getString(R.string.foreground_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.foreground_channel_description)
                enableLights(false)
                enableVibration(false)
                setShowBadge(false)
                setSound(null, null)
            },
        )
        startForeground(
            Constants.FOREGROUND_NOTIFICATION_ID,
            NotificationCompat.Builder(this, Constants.FOREGROUND_NOTIFICATION_CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name_launcher))
                .setContentText(getString(R.string.foreground_notification_content))
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true).setSilent(true).build(),
        )
        Logger.i("NotificationListener", "Promoted to foreground")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        serviceScope.launch { delay(500.milliseconds); reconcilePendingNotifications() }
        Logger.i("NotificationListener", "Listener connected")
        serviceScope.launch { TextToSpeech.initialize(this@NotificationListener) }
        setListenerHints(0)
    }

    private fun reconcilePendingNotifications() { runCatching { PendingNotificationRegistry.reconcile(this, snoozedNotifications) }.onFailure { Logger.e("NotificationListener", "Failed to reconcile pending notifications", it) } }
    private fun refreshPendingNotifications() {
        runCatching {
            PendingNotificationRegistry.reconcile(this, snoozedNotifications)
            val now = System.currentTimeMillis()
            val expired = PendingNotificationRegistry.all().mapNotNull { item ->
                val release = predictPendingRelease(item.notification, item.committedUntil, filters, item.filterId)
                item.key.takeIf { release != null && release <= now }
            }
            PendingNotificationRegistry.removeAll(this, expired)
        }.onFailure { Logger.e("NotificationListener", "Failed to refresh pending notifications", it) }
    }
    private fun removePending(key: String) = PendingNotificationRegistry.remove(this, key)
    private fun snoozePending(sbn: StatusBarNotification, filter: Filter, duration: Long) { val now = System.currentTimeMillis(); PendingNotificationRegistry.record(this, sbn, filter.id, now, now + duration); snoozeNotification(sbn.key, duration); serviceScope.launch { delay(1500.milliseconds); reconcilePendingNotifications() } }


    private fun readActiveNotifications(): List<StatusBarNotification> =
        runCatching { super.activeNotifications?.toList().orEmpty() }
            .onFailure { Logger.e("NotificationListener", "Failed to read active notifications", it) }
            .getOrDefault(emptyList())
            .filterNot { isCrashReport(it) }

    private fun isCrashReport(sbn: StatusBarNotification): Boolean =
        sbn.packageName == packageName && sbn.notification.channelId == CrashReports.CHANNEL_ID

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (isCrashReport(sbn)) return
        if (sbn.notification.flags and FLAG_GROUP_SUMMARY != 0) {
            Logger.d(
                "NotificationListener",
                "Ignoring group summary notification $sbn",
            )
            return
        }

        val notification = Notification(sbn)
        val intents = Intents(sbn)

        // INFO: Snapshot volatiles
        val filters = filters.toList()
        val notifications = notifications.toList()

        val filter = filters.filter {
            (notification.origin == it.app.packageName || it.app == Any)
                    && it.enabled
                    && it.schedule.includesNow()
                    && it.matchesTextOf(notification)
                    && (PendingNotificationRegistry.entries.value.containsKey(sbn.key) || it.isNotOnCooldown(notifications))
        }.minByOrNull { it.priority } ?: return

        val shouldRegisterHit = executeFilterOnNotification(filter, sbn, notification, intents)

        if (shouldRegisterHit)
            serviceScope.launch {
                repository.registerHit(
                    filter,
                    notification.copy(
                        filterId = filter.id,
                        showInHistory = filter.historyEnabled,
                        showInWidget = filter.widgetEnabled,
                    ),
                )
                Cache.intents[notification.data.hashCode()] = intents
                this@NotificationListener.notifications = repository.notifications().first()
            }
    }

    private fun executeFilterOnNotification(
        filter: Filter,
        sbn: StatusBarNotification,
        notification: Notification = Notification(sbn),
        intents: Intents = Intents(sbn),
    ): Boolean {
        val wasPending = PendingNotificationRegistry.entries.value.containsKey(sbn.key)
        when (filter.action) {
            is Action.DISMISS -> dismissNotification(sbn.key)

            is Action.TAP_NOTIFICATION ->
                try {
                    intents.launchMain()
                } catch (e: Exception) {
                    Logger.e("NotificationListener", "Failed to tap notification", e)
                    return false
                }

            is Action.TAP_BUTTON ->
                try {
                    intents.actions.entries.find {
                        filter.action.buttonRegex.containsMatchIn(it.key)
                    }?.value?.send()
                } catch (e: Exception) {
                    Logger.e("NotificationListener", "Failed to tap button", e)
                    return false
                }

            is Action.BATCH -> {
                val zone = ZoneId.systemDefault()
                val now = ZonedDateTime.now(zone)
                val today = now.toLocalDate().atStartOfDay(zone)
                var batchLength = (filter.action.batchLength * 3600000L).toLong()
                if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) batchLength /= 60
                if (batchLength <= 0L) return false
                val until = batchLength - today.until(now, MILLIS) % batchLength
                if (until < 1000L || batchLength - until < 1000L) {
                    if (wasPending) removePending(sbn.key)
                } else if (notifications.any { it.data == notification.data }) return false
                else snoozePending(sbn, filter, min(until, now.until(today.plusDays(1), MILLIS)))
            }

            is Action.DELAY -> {
                val zone = ZoneId.systemDefault()
                val now = ZonedDateTime.now(zone)
                val delay = if (filter.action.delayLength != null) {
                    (filter.action.delayLength * 60000L).toLong()
                } else {
                    val end = filter.schedule.endOfActiveRange(now) ?: return false
                    now.until(end, MILLIS)
                }
                if (delay < 1000L) {
                    if (wasPending) removePending(sbn.key)
                } else if (notifications.any { notification.matches(it, delay) }) return false
                else snoozePending(sbn, filter, delay)
            }

            is Action.DEBOUNCE -> {
                if (!cooldowns.containsKey(filter.id)) {
                    Logger.d("NotificationListener", "Setting cooldown")
                    cooldowns += filter.id to (System.currentTimeMillis() + (filter.action.cooldownLength * 60_000L).toLong())
                    muteNotificationsWhileCooldown(filter)
                } else {
                    Logger.i("NotificationListener", "Updating cooldown")
                    cooldowns += filter.id to (System.currentTimeMillis() + (filter.action.cooldownLength * 60_000L).toLong())
                }
            }

            is Action.MUTE -> serviceScope.launch {
                delay(300.milliseconds)
                Logger.i("NotificationListener", "Muting")
                setListenerHints(HINT_HOST_DISABLE_NOTIFICATION_EFFECTS)
                delay(NOTIFICATION_SOUND_DURATION.milliseconds)
                Logger.d("NotificationListener", "Unmuting")
                setListenerHints(0)
            }

            is Action.ALERT -> {
                notificationManager.notify(
                    Constants.ALERT_NOTIFICATION_ID,
                    NotificationCompat.Builder(this, Constants.ALERT_NOTIFICATION_CHANNEL_ID)
                        .setContentTitle(getString(R.string.app_name_launcher))
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setAutoCancel(true)
                        .setTimeoutAfter((filter.action.alertLifespan * 1000L).toLong())
                        .build(),
                )
            }

            is Action.DISTURB -> {
                if (!cooldowns.containsKey(filter.id) && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                    Logger.d("NotificationListener", "Disabling DND")
                    cooldowns += filter.id to (System.currentTimeMillis() + (filter.action.pauseLength * 60_000L).toLong())
                    snoozeNotification(sbn.key, 100)
                    disableDNDWhileCooldown(filter)
                }
            }

            is Action.DISMISS_STALE -> {
                serviceScope.launch {
                    var retentionLength = (filter.action.retentionLength * 60_000L).toLong()
                    if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                        // INFO: While debugging, retain for shorter intervals
                        retentionLength /= 5
                    }

                    alarmManager.sendIntent(
                        this@NotificationListener,
                        retentionLength,
                        sbn.key.hashCode(),
                    ) {
                        action = Constants.ACTION_DISMISS_STALE
                        putExtra(Constants.EXTRA_SBN_KEY, sbn.key)
                        putExtra(Constants.EXTRA_SBN_IS_CLEARABLE, sbn.isClearable)
                    }
                }
            }

            is Action.REPLACE -> {
                createReplaceNotificationChannel(filter.id)
                val allPackages = Cache.getAllPackages(packageManager)

                cancelNotification(sbn.key)
                notificationManager.notify(
                    Constants.getReplaceNotificationId(filter.id),
                    NotificationCompat
                        .Builder(this, Constants.getReplaceNotificationChannelId(filter.id))
                        .setContentTitle(
                            filter.action.titleTemplate.replaceWithNotificationData(
                                notification, allPackages,
                            ),
                        )
                        .setContentText(
                            filter.action.contentTemplate.replaceWithNotificationData(
                                notification, allPackages,
                            ),
                        )
                        .setAutoCancel(sbn.notification.flags and FLAG_AUTO_CANCEL != 0)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentIntent(sbn.notification.contentIntent)
                        .build(),
                )
            }

            is Action.READ -> {
                if (!TextToSpeech.available) return false
                TextToSpeech.speak(
                    filter.action.speechTemplate.replaceWithNotificationData(
                        notification,
                        Cache.getAllPackages(packageManager),
                    ),
                    sbn.id,
                )
            }
        }

        return true
    }

    /**
     * Acts on active notifications that match the filter.
     *
     * Disregards `filter.enabled`, `filter.schedule`, and `filter.cooldown`.
     */
    fun executeFilterOnActiveNotifications(filter: Filter) =
        readActiveNotifications().filter {
            it.notification.flags and FLAG_GROUP_SUMMARY == 0 &&
            (it.packageName == filter.app.packageName || filter.app == Any)
                    && filter.matchesTextOf(Notification(it))
        }.forEach { sbn ->
            executeFilterOnNotification(filter, sbn)
        }

    fun dismissNotification(key: String) {
        try {
            Logger.d("NotificationListener", "Canceling notification $key")
            cancelNotification(key)
        } catch (e: Exception) {
            Logger.e("NotificationListener", "Failed to cancel notification $key", e)
        }

        try {
            Logger.d("NotificationListener", "Snoozing notification $key")
            snoozeNotification(key, 5 * 60 * 60 * 1000L)
        } catch (e: Exception) {
            Logger.e("NotificationListener", "Failed to snooze notification $key", e)
        }
    }

    private fun muteNotificationsWhileCooldown(filter: Filter) {
        serviceScope.launch {
            delay(NOTIFICATION_SOUND_DURATION.milliseconds) // INFO: Wait for original notification sound
            Logger.d("NotificationListener", "Applying cooldown")
            setListenerHints(HINT_HOST_DISABLE_NOTIFICATION_EFFECTS)
            try {
                while (true) {
                    val cooldownEnd = cooldowns[filter.id] ?: break
                    if (System.currentTimeMillis() > cooldownEnd) break
                    delay(500.milliseconds)
                }
            } finally {
                Logger.d("NotificationListener", "Cooldown ended")
                cooldowns -= filter.id
                setListenerHints(0)
            }
        }
    }

    private fun disableDNDWhileCooldown(filter: Filter) {
        val originalInterruptionFilter = notificationManager.currentInterruptionFilter
        val originalRingerMode = audioManager.ringerMode

        audioManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL)
        if (Build.VERSION.SDK_INT <= VANILLA_ICE_CREAM) {
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }

        serviceScope.launch {
            try {
                while (true) {
                    val cooldownEnd = cooldowns[filter.id] ?: break
                    if (System.currentTimeMillis() > cooldownEnd) break
                    delay(500.milliseconds)
                }
            } finally {
                Logger.d("NotificationListener", "Disturbance ended")
                cooldowns -= filter.id

                audioManager.ringerMode = originalRingerMode
                if (Build.VERSION.SDK_INT <= VANILLA_ICE_CREAM) {
                    notificationManager.setInterruptionFilter(originalInterruptionFilter)
                }
            }
        }
    }

    private fun setListenerHints(hints: Int) {
        try {
            requestListenerHints(hints)
        } catch (e: SecurityException) {
            Logger.e("NotificationListener", "Couldn't request hints", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (_instance == this) _instance = null
        Logger.i("NotificationListener", "Listener disconnected")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (_instance == this) _instance = null
        if (Preferences.runInForeground)
            stopForeground(STOP_FOREGROUND_REMOVE)
        serviceJob.cancel()
    }
}
