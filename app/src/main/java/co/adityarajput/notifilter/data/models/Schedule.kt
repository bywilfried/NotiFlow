package co.adityarajput.notifilter.data.models

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import co.adityarajput.notifilter.R
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZonedDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Calendar

/** Minutes since Monday 00:00; end can cross into the following week. */
data class WeeklySlot(val start: Int, val end: Int) {
    init {
        require(start in 0 until WEEK && end > start && end <= start + WEEK)
    }

    fun contains(minute: Int): Boolean =
        minute in start until end || minute + WEEK in start until end

    companion object {
        const val DAY = 1440
        const val WEEK = 7 * DAY
    }
}

@Serializable
data class Schedule(val ranges: Map<Int, List<TimeRange>> = (1..7).associateWith { emptyList() }) {
    val description @Composable get() = buildString {
        val activeDays = ranges.filterValues { it.isNotEmpty() }.keys
        when (activeDays) {
            setOf(1, 2, 3, 4, 5, 6, 7) -> append("")
            setOf(2, 3, 4, 5, 6) -> append(stringResource(R.string.on_weekdays))
            setOf(1, 7) -> append(stringResource(R.string.on_weekends))
            else -> append("")
        }
    }

    fun includesNow(calendar: Calendar = Calendar.getInstance()): Boolean {
        val day = calendar.get(Calendar.DAY_OF_WEEK)
        val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return ranges[day].orEmpty().any { minute >= it.start && minute < it.end }
    }

    fun includes(time: ZonedDateTime): Boolean {
        val day = time.dayOfWeek.value % 7 + 1
        val minute = time.hour * 60 + time.minute
        return ranges[day].orEmpty().any { minute >= it.start && minute < it.end }
    }

    /** Rejoin daily fragments, including Sunday -> Monday, without changing stored coverage. */
    fun normalizedSlots(): List<WeeklySlot> {
        val pieces = ranges.flatMap { (day, dayRanges) ->
            if (day !in 1..7) emptyList()
            else {
                val base = ((day + 5) % 7) * WeeklySlot.DAY
                dayRanges.filter { it.start in 0 until WeeklySlot.DAY && it.end in 1..WeeklySlot.DAY && it.start < it.end }
                    .map { WeeklySlot(base + it.start, base + it.end) }
            }
        }
        return mergeWeeklySlots(pieces)
    }

    fun coversWholeWeek(): Boolean =
        normalizedSlots().any { it.end - it.start == WeeklySlot.WEEK }

    fun endOfActiveRange(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val minute = (now.dayOfWeek.value - 1) * WeeklySlot.DAY + now.hour * 60 + now.minute
        val slot = normalizedSlots().firstOrNull { it.contains(minute) } ?: return null

        // Existing all-week filters retain their former daily boundary behavior.
        // The editor rejects saving such coverage, but runtime must not drop existing notifications.
        if (slot.end - slot.start == WeeklySlot.WEEK) {
            val day = now.dayOfWeek.value % 7 + 1
            val minuteOfDay = now.hour * 60 + now.minute
            val range = ranges[day].orEmpty().filter { minuteOfDay in it.start until it.end }
                .maxByOrNull { it.end } ?: return null
            return boundary(now.toLocalDate(), range.end, now)
        }

        val monday = now.toLocalDate().minusDays((now.dayOfWeek.value - 1).toLong())
        val end = if (minute < slot.start) slot.end - WeeklySlot.WEEK else slot.end
        // Calendar arithmetic keeps local wall-clock times across daylight saving changes.
        return boundary(monday, end, now)
    }

    fun predictedRelease(committedUntil: Long): Long? {
        if (coversWholeWeek()) return null
        val cursor = Instant.ofEpochMilli(committedUntil).atZone(ZoneId.systemDefault())
        val end = endOfActiveRange(cursor) ?: return committedUntil
        return maxOf(committedUntil, end.toInstant().toEpochMilli())
    }

    private fun boundary(base: java.time.LocalDate, minute: Int, now: ZonedDateTime): ZonedDateTime {
        val date = base.plusDays((minute / WeeklySlot.DAY).toLong())
        val localMinute = minute % WeeklySlot.DAY
        val boundary = date.atTime(LocalTime.of(localMinute / 60, localMinute % 60)).atZone(now.zone)
        return if (!boundary.isAfter(now)) boundary.withLaterOffsetAtOverlap() else boundary
    }

    fun isRangeValid() =
        ranges.keys.all { it in 1..7 } &&
            ranges.values.flatten().all { it.start in 0..1440 && it.end in 0..1440 && it.start < it.end } &&
            !coversWholeWeek()

    companion object {
        /** Store the edited weekly intervals in the existing Room/JSON representation. */
        fun fromWeeklySlots(slots: List<WeeklySlot>): Schedule {
            val ranges = mutableMapOf<Int, MutableList<TimeRange>>()
            for (slot in mergeWeeklySlots(slots)) {
                var cursor = slot.start
                while (cursor < slot.end) {
                    val minute = cursor % WeeklySlot.WEEK
                    val day = (minute / WeeklySlot.DAY + 1) % 7 + 1
                    val start = minute % WeeklySlot.DAY
                    val duration = minOf(slot.end - cursor, WeeklySlot.DAY - start)
                    ranges.getOrPut(day) { mutableListOf() }.add(TimeRange(start, start + duration))
                    cursor += duration
                }
            }
            return Schedule(ranges.mapValues { (_, entries) -> entries.sortedBy { it.start } })
        }

        private fun mergeWeeklySlots(slots: List<WeeklySlot>): List<WeeklySlot> {
            val week = WeeklySlot.WEEK
            // Split intervals at the week boundary, merge overlapping or touching parts,
            // then join the Sunday and Monday ends when they are contiguous.
            val pieces = slots.flatMap { slot ->
                if (slot.end > week) listOf(slot.start to week, 0 to (slot.end - week))
                else listOf(slot.start to slot.end)
            }.sortedBy { it.first }
            val merged = mutableListOf<WeeklySlot>()
            for ((start, end) in pieces) {
                val last = merged.lastOrNull()
                if (last != null && start <= last.end) {
                    merged[merged.lastIndex] = WeeklySlot(last.start, maxOf(last.end, end))
                } else merged.add(WeeklySlot(start, end))
            }
            if (merged.size > 1 && merged.first().start == 0 && merged.last().end == week) {
                val first = merged.removeAt(0)
                val last = merged.removeAt(merged.lastIndex)
                merged.add(WeeklySlot(last.start, week + first.end))
            }
            return merged.sortedBy { it.start }
        }
    }
}
