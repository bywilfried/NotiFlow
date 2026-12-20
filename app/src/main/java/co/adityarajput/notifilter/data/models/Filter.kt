package co.adityarajput.notifilter.data.models

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import co.adityarajput.notifilter.utils.containsMatchIn
import co.adityarajput.notifilter.utils.evaluateAgainst
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "filters")
data class Filter(
    @Embedded(prefix = "app_")
    val app: App,

    // INFO: Can also hold an expression or a serialized NotificationSearchConfig.
    val regexPattern: String,

    val action: Action,

    val regexTarget: RegexTarget = RegexTarget.OR,

    val secondaryRegexPattern: String? = null,

    val schedule: Schedule = Schedule(),

    val enabled: Boolean = true,

    val historyEnabled: Boolean = true,

    @ColumnInfo(defaultValue = "0")
    val widgetEnabled: Boolean = false,

    @ColumnInfo(defaultValue = "0")
    val priority: Int = 0,

    @ColumnInfo(defaultValue = "NULL")
    val cooldown: Long? = null,

    val hits: Int = 0,

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
) {
    init {
        if (regexTarget == RegexTarget.AND) {
            requireNotNull(secondaryRegexPattern) { "Secondary pattern must be provided for AND target" }
        }
    }

    val title
        get() = buildString {
            when (regexTarget) {
                RegexTarget.ALL -> append("*")
                RegexTarget.EXPRESSION -> append("`${regexPattern}`")
                RegexTarget.SEARCH_FIELDS -> {
                    val config = NotificationSearchConfig.decode(regexPattern)
                    if (config.allFields) {
                        append("/${config.allFieldsPattern}/")
                    } else {
                        append(config.criteria.joinToString(" | ") { criterion ->
                            "${criterion.field.name.lowercase()}:/${criterion.pattern}/${if (criterion.required) "!" else ""}"
                        })
                    }
                }
                else -> {
                    append("/${regexPattern}/")

                    if (regexTarget == RegexTarget.AND)
                        append(" && /${secondaryRegexPattern}/")
                }
            }
        }

    fun matchesTextOf(notification: Notification): Boolean {
        return when (regexTarget) {
            RegexTarget.ALL -> true

            RegexTarget.TITLE ->
                regexPattern.containsMatchIn(notification.title)

            RegexTarget.CONTENT ->
                regexPattern.containsMatchIn(notification.content)

            RegexTarget.OR ->
                regexPattern.containsMatchIn(notification.title) ||
                        regexPattern.containsMatchIn(notification.content)

            RegexTarget.AND ->
                regexPattern.containsMatchIn(notification.title) &&
                        secondaryRegexPattern!!.containsMatchIn(notification.content)

            RegexTarget.CONTEXT ->
                regexPattern.containsMatchIn(notification.contextualData)

            RegexTarget.CHANNEL ->
                regexPattern.containsMatchIn(notification.channel)

            RegexTarget.SEARCH_FIELDS ->
                NotificationSearchConfig.decode(regexPattern).matches(notification)

            RegexTarget.EXPRESSION ->
                regexPattern.evaluateAgainst(notification)
        }
    }

    fun isNotOnCooldown(notifications: List<Notification>): Boolean {
        if (cooldown == null)
            return true

        val latestFilteredNotification =
            notifications.filter { it.filterId == id }.maxByOrNull { it.timestamp }

        if (latestFilteredNotification == null)
            return true

        return System.currentTimeMillis() - latestFilteredNotification.timestamp > cooldown
    }
}
