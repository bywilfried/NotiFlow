package co.adityarajput.notifilter.data

import androidx.room.TypeConverter
import co.adityarajput.notifilter.data.models.Action
import co.adityarajput.notifilter.data.models.Schedule
import co.adityarajput.notifilter.data.models.TimeRange
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class Converters {
    private val json = Json

    @TypeConverter
    fun fromAction(action: Action) = action.toString()

    @TypeConverter
    fun toAction(value: String) = Action.fromString(value)

    @TypeConverter
    fun fromDays(days: Set<Int>) = days.joinToString(",")

    @TypeConverter
    fun toDays(value: String) = value.split(",").map { it.toInt() }.toSet()

    @TypeConverter
    fun fromSchedule(schedule: Schedule): String =
        json.encodeToString(schedule)

    @TypeConverter
    fun toSchedule(value: String): Schedule =
        json.decodeFromString(normalizeStoredSchedule(value))

    /**
     * The earlier weekly-slot development branch stored minutes since Monday,
     * including intervals crossing the end of Sunday. Convert to the current
     * per-day representation (Calendar Sunday=1) without changing coverage.
     */
    internal fun normalizeStoredSchedule(value: String): String {
        val root = json.parseToJsonElement(value).jsonObject
        val slots = root["slots"]?.jsonArray ?: return value
        if (slots.isEmpty()) return JsonObject(root - "slots").toString()

        val ranges = mutableMapOf<Int, MutableList<TimeRange>>()
        val dayMinutes = 1440
        val weekMinutes = 7 * dayMinutes
        for (element in slots) {
            val slot = element.jsonObject
            val start = slot.getValue("start").jsonPrimitive.int
            val end = slot.getValue("end").jsonPrimitive.int
            require(start in 0 until weekMinutes && end > start && end <= start + weekMinutes) {
                "Invalid weekly schedule interval"
            }
            var cursor = start
            while (cursor < end) {
                val minuteOfWeek = cursor % weekMinutes
                val dayIndex = minuteOfWeek / dayMinutes
                val minuteOfDay = minuteOfWeek % dayMinutes
                val duration = minOf(end - cursor, dayMinutes - minuteOfDay)
                val calendarDay = (dayIndex + 1) % 7 + 1
                ranges.getOrPut(calendarDay) { mutableListOf() }
                    .add(TimeRange(minuteOfDay, minuteOfDay + duration))
                cursor += duration
            }
        }
        val normalized = ranges.mapValues { (_, entries) ->
            val merged = mutableListOf<TimeRange>()
            for (entry in entries.sortedBy { it.start }) {
                val last = merged.lastOrNull()
                if (last != null && entry.start <= last.end) {
                    merged[merged.lastIndex] = TimeRange(last.start, maxOf(last.end, entry.end))
                } else merged.add(entry)
            }
            merged.toList()
        }
        return fromSchedule(Schedule(ranges = normalized))
    }
}
