package co.adityarajput.notifilter.views.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.adityarajput.notifilter.R
import co.adityarajput.notifilter.data.models.Action
import co.adityarajput.notifilter.data.models.TimeRange
import co.adityarajput.notifilter.data.models.Schedule
import co.adityarajput.notifilter.viewmodels.FormError
import co.adityarajput.notifilter.viewmodels.UpsertFilterViewModel
import co.adityarajput.notifilter.views.components.ErrorText
import co.adityarajput.notifilter.views.components.DurationInput
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun SchedulePage(viewModel: UpsertFilterViewModel) {
    val context = LocalContext.current
    val schedule = viewModel.state.values.schedule
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

    var pickerTarget by remember {
        mutableStateOf<Triple<Int, Int, Boolean>?>(null)
    }

    LaunchedEffect(pickerTarget) {
        val target = pickerTarget ?: return@LaunchedEffect
        val (day, rangeIndex, isEnd) = target
        val range = schedule.ranges[day]?.getOrNull(rangeIndex)

        if (range == null) {
            pickerTarget = null
            return@LaunchedEffect
        }

        val initialMinutes = if (isEnd) {
            range.end.coerceAtMost(1439)
        } else {
            range.start
        }

        TimePickerDialog(
            context,
            { _, hour, minute ->
                val newMinutes = if (isEnd && hour == 0 && minute == 0) 1440 else hour * 60 + minute
                val newRanges = schedule.ranges.toMutableMap()
                val ranges = newRanges[day].orEmpty().toMutableList()

                if (rangeIndex in ranges.indices) {
                    val current = ranges[rangeIndex]
                    ranges[rangeIndex] = if (isEnd) {
                        current.copy(end = newMinutes)
                    } else {
                        current.copy(start = newMinutes)
                    }
                    newRanges[day] = ranges
                    viewModel.updateForm(
                        viewModel.state.page,
                        viewModel.state.values.copy(
                            schedule = schedule.copy(ranges = newRanges),
                        ),
                    )
                }
                pickerTarget = null
            },
            initialMinutes / 60,
            initialMinutes % 60,
            true,
        ).apply {
            setOnCancelListener {
                pickerTarget = null
            }
        }.show()
    }

    Text(
        stringResource(R.string.schedule_page_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Normal,
    )

    if (viewModel.state.error == FormError.INVALID_TIME_RANGE) {
        ErrorText(R.string.invalid_time_range)
    }

    WeeklyTimeline(schedule, locale)

    Column(
        Modifier.fillMaxWidth(),
    ) {
        scheduleDays.forEach { day ->
            val dayName = DateFormatSymbols.getInstance(locale).weekdays[day]
            val ranges = schedule.ranges[day].orEmpty()

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = dimensionResource(R.dimen.padding_small)),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .background(
                                if (ranges.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else Color.Transparent,
                                CircleShape,
                            )
                            .padding(dimensionResource(R.dimen.padding_small))
                            .selectable(ranges.isNotEmpty()) {
                                if (ranges.isEmpty()) {
                                    val newRanges = schedule.ranges.toMutableMap()
                                    newRanges[day] = listOf(TimeRange(0, 60))
                                    viewModel.updateForm(
                                        viewModel.state.page,
                                        viewModel.state.values.copy(
                                            schedule = schedule.copy(ranges = newRanges),
                                        ),
                                    )
                                } else {
                                    val newRanges = schedule.ranges.toMutableMap()
                                    newRanges.remove(day)
                                    viewModel.updateForm(
                                        viewModel.state.page,
                                        viewModel.state.values.copy(
                                            schedule = schedule.copy(ranges = newRanges),
                                        ),
                                    )
                                }
                            },
                    ) {
                        Text(
                            dayName,
                            color = if (ranges.isNotEmpty())
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Spacer(
                        Modifier.width(
                            dimensionResource(R.dimen.padding_medium)
                        )
                    )

                    Text(
                        if (ranges.isEmpty()) {
                            stringResource(R.string.no_time_ranges)
                        } else {
                            pluralStringResource(
                                R.plurals.time_range_count,
                                ranges.size,
                                ranges.size,
                            )
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                ranges.forEachIndexed { rangeIndex, range ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = dimensionResource(R.dimen.padding_large)
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                range.start / 60,
                                range.start % 60,
                            ),
                            Modifier.clickable {
                                pickerTarget = Triple(day, rangeIndex, false)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline,
                        )

                        Text(
                            stringResource(R.string.to),
                            Modifier.padding(
                                horizontal = dimensionResource(R.dimen.padding_small)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )

                        Text(
                            if (range.end == 1440) {
                                "24:00"
                            } else {
                                String.format(
                                    Locale.getDefault(),
                                    "%02d:%02d",
                                    range.end / 60,
                                    range.end % 60,
                                )
                            },
                            Modifier.clickable {
                                pickerTarget = Triple(day, rangeIndex, true)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline,
                        )

                        Text(
                            "×",
                            Modifier
                                .padding(
                                    start = dimensionResource(
                                        R.dimen.padding_small
                                    )
                                )
                                .clickable {
                                    val newRanges = schedule.ranges.toMutableMap()
                                    val updatedRanges = newRanges[day]
                                        .orEmpty()
                                        .toMutableList()
                                    updatedRanges.removeAt(rangeIndex)

                                    if (updatedRanges.isEmpty()) {
                                        newRanges.remove(day)
                                    } else {
                                        newRanges[day] = updatedRanges
                                    }

                                    viewModel.updateForm(
                                        viewModel.state.page,
                                        viewModel.state.values.copy(
                                            schedule = schedule.copy(
                                                ranges = newRanges
                                            ),
                                        ),
                                    )
                                },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Text(
                    stringResource(R.string.add_time_range),
                    Modifier
                        .padding(
                            start = dimensionResource(R.dimen.padding_large)
                        )
                        .clickable {
                            val newRanges = schedule.ranges.toMutableMap()
                            val updatedRanges = newRanges[day].orEmpty().toMutableList()
                            updatedRanges.add(TimeRange(0, 60))
                            newRanges[day] = updatedRanges
                            viewModel.updateForm(
                                viewModel.state.page,
                                viewModel.state.values.copy(
                                    schedule = schedule.copy(
                                        ranges = newRanges
                                    ),
                                ),
                            )
                        },
                    style = MaterialTheme.typography.labelLarge,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }
    }

    if (viewModel.state.error == FormError.BLANK_FIELDS) {
        ErrorText(R.string.empty_active_days)
    }

    if (viewModel.state.values.action.let {
            it is Action.DELAY && it.delayLength == null
        }) {
        Text(
            stringResource(R.string.delay_action_reminder),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Normal,
        )
    }

    var showCooldownInput by remember { mutableStateOf(viewModel.state.values.cooldown != null) }
    Row(
        Modifier.toggleable(showCooldownInput) {
            showCooldownInput = it
            viewModel.updateForm(
                    viewModel.state.page,
                    viewModel.state.values.copy(cooldown = if (it) 60_000L else null),
                )
        },
        Arrangement.spacedBy(dimensionResource(R.dimen.padding_small)),
        Alignment.CenterVertically,
    ) {
        Checkbox(showCooldownInput, null)
        Text(
            stringResource(R.string.filter_cooldown),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Normal,
        )
    }
    AnimatedVisibility(showCooldownInput) {
        DurationInput(
            viewModel.state.values.cooldown ?: 0,
            {
                viewModel.updateForm(
                    viewModel.state.page,
                    viewModel.state.values.copy(cooldown = it),
                )
            },
            stringResource(R.string.filter_cooldown_length),
            viewModel.state.error == FormError.INVALID_FILTER_COOLDOWN_LENGTH,
            R.string.invalid_filter_cooldown_length,
        )
    }
}

private val scheduleDays = listOf(2, 3, 4, 5, 6, 7, 1)

private fun timelineTime(minutes: Int, locale: Locale): String =
    String.format(locale, "%02d:%02d", minutes / 60, minutes % 60)

/** Read-only preview of exactly the currently configured daily ranges. */
@Composable
private fun WeeklyTimeline(schedule: Schedule, locale: Locale) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
    val dayNames = DateFormatSymbols.getInstance(locale)
    val labelWidth = 42.dp
    Column(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(R.string.weekly_timeline_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(10.dp).background(activeColor, RoundedCornerShape(2.dp)))
                Text(stringResource(R.string.weekly_timeline_active), style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(10.dp).background(inactiveColor, RoundedCornerShape(2.dp)))
                Text(stringResource(R.string.weekly_timeline_inactive), style = MaterialTheme.typography.labelSmall)
            }
        }
        scheduleDays.forEach { day ->
            val ranges = schedule.ranges[day].orEmpty()
                .filter { it.start in 0..1440 && it.end in 0..1440 && it.start < it.end }
            val summary = if (ranges.isEmpty()) stringResource(R.string.no_time_ranges)
                else ranges.sortedBy { it.start }.joinToString(", ") {
                    "${timelineTime(it.start, locale)} – ${timelineTime(it.end, locale)}"
                }
            val description = "${dayNames.weekdays[day]}: $summary"
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    dayNames.shortWeekdays[day],
                    Modifier.width(labelWidth),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Canvas(
                    Modifier.weight(1f).height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .semantics { contentDescription = description },
                ) {
                    drawRect(inactiveColor)
                    ranges.forEach { range ->
                        drawRect(
                            activeColor,
                            topLeft = Offset(size.width * range.start / 1440f, 0f),
                            size = Size(size.width * (range.end - range.start) / 1440f, size.height),
                        )
                    }
                    for (hour in listOf(6, 12, 18)) {
                        val x = size.width * hour / 24f
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(labelWidth))
            BoxWithConstraints(Modifier.weight(1f)) {
                val tickWidth = maxWidth / 5
                listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEachIndexed { index, label ->
                    val offset = when (index) {
                        0 -> 0.dp
                        4 -> maxWidth - tickWidth
                        else -> maxWidth * (index / 4f) - tickWidth / 2
                    }
                    Text(
                        label,
                        Modifier.offset(x = offset).width(tickWidth),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = when (index) {
                            0 -> TextAlign.Start
                            4 -> TextAlign.End
                            else -> TextAlign.Center
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
