package co.adityarajput.notifilter.data.models

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Calendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleTest {
    private val zone = ZoneId.of("Europe/Paris")
    private fun time(day: Int, hour: Int, minute: Int = 0): ZonedDateTime =
        ZonedDateTime.of(2026, 10, 12, hour, minute, 0, 0, zone).plusDays(day.toLong())

    @Test fun continuousOvernightSlot() {
        val schedule = Schedule.fromWeeklySlots(listOf(WeeklySlot(1110, 1440 + 510)))
        assertEquals(listOf(WeeklySlot(1110, 1950)), schedule.normalizedSlots())
        assertFalse(schedule.includes(time(0, 18, 29)))
        assertTrue(schedule.includes(time(0, 18, 30)))
        assertTrue(schedule.includes(time(1, 0)))
        assertTrue(schedule.includes(time(1, 8, 29)))
        assertFalse(schedule.includes(time(1, 8, 30)))
        assertEquals(time(1, 8, 30), schedule.endOfActiveRange(time(0, 19)))
        assertEquals(time(1, 8, 30), schedule.endOfActiveRange(time(1, 7)))
    }

    @Test fun existingDailyRangesAreAutomaticallyRejoined() {
        val legacy = Schedule(ranges = mapOf(
            Calendar.SATURDAY to listOf(TimeRange(0, 1440)),
            Calendar.SUNDAY to listOf(TimeRange(0, 1440)),
            Calendar.MONDAY to listOf(TimeRange(0, 510)),
        ))
        assertEquals(listOf(WeeklySlot(5 * 1440, 7 * 1440 + 510)), legacy.normalizedSlots())
        assertEquals(time(7, 8, 30), legacy.endOfActiveRange(time(5, 0)))
        assertEquals(time(7, 8, 30), legacy.endOfActiveRange(time(7, 0)))
    }

    @Test fun overlapAndIdenticalSlotsAreMergedAndSorted() {
        val schedule = Schedule.fromWeeklySlots(listOf(
            WeeklySlot(2000, 2100), WeeklySlot(80, 120), WeeklySlot(60, 100),
            WeeklySlot(60, 100), WeeklySlot(120, 160),
        ))
        assertEquals(listOf(WeeklySlot(60, 160), WeeklySlot(2000, 2100)), schedule.normalizedSlots())
    }

    @Test fun sundayToMondayOverlapsMergeWithoutLosingCoverage() {
        val schedule = Schedule.fromWeeklySlots(listOf(
            WeeklySlot(6 * 1440 + 1110, 10080 + 300), WeeklySlot(200, 510),
        ))
        assertEquals(listOf(WeeklySlot(6 * 1440 + 1110, 10080 + 510)), schedule.normalizedSlots())
        assertTrue(schedule.includes(time(7, 8, 29)))
        assertFalse(schedule.includes(time(7, 8, 30)))
        assertEquals(time(7, 8, 30), schedule.endOfActiveRange(time(6, 23)))
    }

    @Test fun fullWeekRejectedEvenWhenCoveredBySeveralSlots() {
        val schedule = Schedule.fromWeeklySlots(listOf(WeeklySlot(0, 5000), WeeklySlot(4900, 10080)))
        assertTrue(schedule.coversWholeWeek())
        assertFalse(schedule.isRangeValid())
        assertNull(schedule.predictedRelease(time(0, 0).toInstant().toEpochMilli()))
        // Existing full-week schedules still have a finite Android snooze boundary.
        assertEquals(time(1, 0), schedule.endOfActiveRange(time(0, 12)))
    }

    @Test fun oneFreeMinuteAndEmptySchedule() {
        assertTrue(Schedule.fromWeeklySlots(listOf(WeeklySlot(0, 10079))).isRangeValid())
        val empty = Schedule.fromWeeklySlots(emptyList())
        assertTrue(empty.normalizedSlots().isEmpty())
        assertFalse(empty.includes(time(0, 0)))
        assertNull(empty.endOfActiveRange(time(0, 0)))
    }

    @Test fun legacyRoundTripPreservesAllMinutes() {
        val original = Schedule(ranges = mapOf(
            Calendar.MONDAY to listOf(TimeRange(0, 510), TimeRange(1110, 1440)),
            Calendar.TUESDAY to listOf(TimeRange(0, 510), TimeRange(1110, 1440)),
            Calendar.SUNDAY to listOf(TimeRange(1150, 1440)),
        ))
        val restored = Schedule.fromWeeklySlots(original.normalizedSlots())
        repeat(10080) { minute ->
            val calendar = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, (minute / 1440 + 1) % 7 + 1)
                set(Calendar.HOUR_OF_DAY, minute % 1440 / 60)
                set(Calendar.MINUTE, minute % 60)
            }
            assertEquals(original.includesNow(calendar), restored.includesNow(calendar))
        }
    }

    @Test fun localEndTimeSurvivesDaylightSavingChange() {
        val schedule = Schedule.fromWeeklySlots(listOf(WeeklySlot(5 * 1440 + 1110, 6 * 1440 + 510)))
        val saturday = ZonedDateTime.of(2026, 10, 24, 19, 0, 0, 0, zone)
        val sunday = ZonedDateTime.of(2026, 10, 25, 8, 30, 0, 0, zone)
        assertEquals(sunday, schedule.endOfActiveRange(saturday))
    }
}
