package co.adityarajput.notifilter.views.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.adityarajput.notifilter.R
import co.adityarajput.notifilter.data.models.Action
import co.adityarajput.notifilter.data.models.Schedule
import co.adityarajput.notifilter.data.models.WeeklySlot
import co.adityarajput.notifilter.viewmodels.FormError
import co.adityarajput.notifilter.viewmodels.UpsertFilterViewModel
import co.adityarajput.notifilter.views.components.DurationInput
import co.adityarajput.notifilter.views.components.ErrorText
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun SchedulePage(viewModel: UpsertFilterViewModel) {
    val schedule = viewModel.state.values.schedule
    val slots = schedule.normalizedSlots()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val days = DateFormatSymbols.getInstance(locale).weekdays
    val names = scheduleDays.map { days[it] }
    var editing by remember { mutableStateOf<Int?>(null) }
    var notice by remember { mutableStateOf(false) }

    fun updateSchedule(updated: Schedule) {
        viewModel.updateForm(viewModel.state.page, viewModel.state.values.copy(schedule = updated))
    }

    Text(stringResource(R.string.schedule_page_title), style = MaterialTheme.typography.titleMedium)
    if (viewModel.state.error == FormError.INVALID_TIME_RANGE) {
        ErrorText(if (schedule.coversWholeWeek()) R.string.weekly_slot_full_week else R.string.invalid_time_range)
    }

    WeeklyTimeline(schedule, slots, locale) { editing = it }
    if (notice) {
        Text(
            stringResource(R.string.weekly_slot_merged),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }

    slots.forEachIndexed { index, slot ->
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().clickable { editing = index },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(slotLabel(slot.start, names, locale), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "→ " + slotLabel(slot.end, names, locale),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton({ editing = index }) {
                    Icon(painterResource(R.drawable.edit), stringResource(R.string.weekly_slot_edit))
                }
                IconButton({
                    updateSchedule(Schedule.fromWeeklySlots(slots.filterIndexed { i, _ -> i != index }))
                    notice = false
                }) {
                    Icon(painterResource(R.drawable.delete), stringResource(R.string.delete))
                }
            }
        }
    }

    OutlinedButton(onClick = { editing = -1 }, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.add), null)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.weekly_slot_add))
    }

    editing?.let { index ->
        key(index) {
            SlotEditor(
                slot = slots.getOrNull(index),
                names = names,
                locale = locale,
                onDismiss = { editing = null },
                onSave = { slot ->
                    val proposed = slots.toMutableList()
                    if (index < 0) proposed.add(slot)
                    else if (index in proposed.indices) proposed[index] = slot
                    val updated = Schedule.fromWeeklySlots(proposed)
                    if (!updated.isRangeValid()) false
                    else {
                        notice = updated.normalizedSlots().size < proposed.size
                        updateSchedule(updated)
                        editing = null
                        true
                    }
                },
            )
        }
    }

    if (viewModel.state.error == FormError.BLANK_FIELDS) {
        ErrorText(R.string.empty_active_days)
    }
    if (viewModel.state.values.action.let { it is Action.DELAY && it.delayLength == null }) {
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

private fun slotLabel(minute: Int, names: List<String>, locale: Locale): String {
    val local = minute % WeeklySlot.WEEK
    return "${names[local / WeeklySlot.DAY]} ${timelineTime(local % WeeklySlot.DAY, locale)}"
}

@Composable
private fun SlotEditor(
    slot: WeeklySlot?,
    names: List<String>,
    locale: Locale,
    onDismiss: () -> Unit,
    onSave: (WeeklySlot) -> Boolean,
) {
    val context = LocalContext.current
    var startDay by remember { mutableIntStateOf(slot?.start?.div(WeeklySlot.DAY) ?: 0) }
    var endDay by remember { mutableIntStateOf(slot?.end?.rem(WeeklySlot.WEEK)?.div(WeeklySlot.DAY) ?: 1) }
    var startMinute by remember { mutableIntStateOf(slot?.start?.rem(WeeklySlot.DAY) ?: 1110) }
    var endMinute by remember { mutableIntStateOf(slot?.end?.rem(WeeklySlot.DAY) ?: 510) }
    var warning by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (slot == null) R.string.weekly_slot_add else R.string.weekly_slot_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.weekly_slot_start), style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotDaySelector(names, startDay, { startDay = it; warning = false }, Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, h, m -> startMinute = h * 60 + m; warning = false },
                            startMinute / 60, startMinute % 60, true).show()
                    }) { Text(timelineTime(startMinute, locale)) }
                }
                Text(stringResource(R.string.weekly_slot_end), style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotDaySelector(names, endDay, { endDay = it; warning = false }, Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, h, m -> endMinute = h * 60 + m; warning = false },
                            endMinute / 60, endMinute % 60, true).show()
                    }) { Text(timelineTime(endMinute, locale)) }
                }
                if (endDay * WeeklySlot.DAY + endMinute < startDay * WeeklySlot.DAY + startMinute) {
                    Text(stringResource(R.string.weekly_slot_next_week), style = MaterialTheme.typography.bodySmall)
                }
                if (warning) {
                    Text(stringResource(R.string.weekly_slot_full_week), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val start = startDay * WeeklySlot.DAY + startMinute
                var end = endDay * WeeklySlot.DAY + endMinute
                if (end <= start) end += WeeklySlot.WEEK
                warning = if (end - start >= WeeklySlot.WEEK) true else !onSave(WeeklySlot(start, end))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun SlotDaySelector(names: List<String>, current: Int, update: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(names[current])
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            names.forEachIndexed { index, name ->
                DropdownMenuItem(text = { Text(name) }, onClick = { update(index); open = false })
            }
        }
    }
}

private val scheduleDays = listOf(2, 3, 4, 5, 6, 7, 1)

private fun timelineTime(minutes: Int, locale: Locale): String =
    String.format(locale, "%02d:%02d", minutes / 60, minutes % 60)

/** Exact-minute timeline; tapping a colored segment opens its continuous slot. */
@Composable
private fun WeeklyTimeline(schedule: Schedule, slots: List<WeeklySlot>, locale: Locale, onEdit: (Int) -> Unit) {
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
        Text(
            stringResource(R.string.weekly_timeline_edit_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        scheduleDays.forEachIndexed { dayIndex, day ->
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
                        .pointerInput(slots, dayIndex) {
                            detectTapGestures { point ->
                                if (size.width > 0) {
                                    val minute = dayIndex * WeeklySlot.DAY +
                                        (point.x / size.width * WeeklySlot.DAY).toInt().coerceIn(0, WeeklySlot.DAY - 1)
                                    val index = slots.indexOfFirst { it.contains(minute) }
                                    if (index >= 0) onEdit(index)
                                }
                            }
                        }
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
