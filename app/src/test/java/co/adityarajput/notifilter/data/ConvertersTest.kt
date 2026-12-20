package co.adityarajput.notifilter.data

import co.adityarajput.notifilter.data.models.Action
import co.adityarajput.notifilter.data.models.Schedule
import co.adityarajput.notifilter.data.models.TimeRange
import kotlin.test.Test
import kotlin.test.assertEquals

class ConvertersTest {
    @Test
    fun legacyWeeklySlotsCrossMidnightAndWeekBoundary() {
        val converter = Converters()
        val schedule = converter.toSchedule(
            """{"slots":[{"start":1380,"end":1500},{"start":10020,"end":10140}]}""",
        )
        assertEquals(
            mapOf(
                2 to listOf(TimeRange(0, 60), TimeRange(1380, 1440)),
                3 to listOf(TimeRange(0, 60)),
                1 to listOf(TimeRange(1380, 1440)),
            ),
            schedule.ranges,
        )
        assertEquals(schedule, converter.toSchedule(converter.fromSchedule(schedule)))
    }

    @Test
    fun emptySlotsPreserveLegacyDailyRanges() {
        val converter = Converters()
        val schedule = converter.toSchedule(
            """{"ranges":{"2":[{"start":60,"end":120}]},"slots":[]}""",
        )
        assertEquals(Schedule(mapOf(2 to listOf(TimeRange(60, 120)))), schedule)
    }

    @Test
    fun existingScheduleRemainsByteForByteUnchanged() {
        val converter = Converters()
        val existing = """{"ranges":{"2":[{"start":60,"end":120}]}}"""
        assertEquals(existing, converter.normalizeStoredSchedule(existing))
    }

    @Test
    fun Converters_Action_roundtrip() {
        Converters().run {
            Action.entries.forEach {
                assertEquals(it, toAction(fromAction(it)))
            }
        }
    }

    @Test
    fun Converters_Days_roundtrip() {
        Converters().run {
            listOf(
                setOf(1, 2), setOf(2, 1),
                setOf(2, 4, 6), setOf(2, 3, 5),
                setOf(0, 1, 2, 3, 4, 5, 6),
            ).forEach {
                assertEquals(it, toDays(fromDays(it)))
            }
        }
    }
}
