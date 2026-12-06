package com.amozeshyar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.data.ScheduleSlot
import com.amozeshyar.app.data.WEEK_DAYS
import com.amozeshyar.app.data.WeeklySchedule
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.util.toFa

@Composable
fun WeeklyScheduleEditor(
    schedule: WeeklySchedule,
    defaultTitle: String,
    onChange: (WeeklySchedule) -> Unit
) {
    var editing by remember { mutableStateOf<ScheduleSlot?>(null) }
    var editingDay by remember { mutableStateOf(0) }
    var editingSlot by remember { mutableStateOf(1) }
    val hours = schedule.hoursCount.coerceIn(1, 8)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "برنامه هفتگی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "تعداد ساعت",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            listOf(1, 2, 3, 4, 5, 6, 7, 8).forEach { value ->
                FilterChip(
                    selected = hours == value,
                    onClick = {
                        val rows = schedule.rows.filter { it.slot <= value }.toMutableList()
                        onChange(schedule.copy(hoursCount = value, rows = rows))
                    },
                    label = { Text(toFa(value)) }
                )
                Spacer(Modifier.width(3.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Spacer(Modifier.width(72.dp))
            for (slot in 1..hours) {
                Text(
                    "ساعت ${toFa(slot)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(82.dp),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        for (day in 0..6) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    WEEK_DAYS[day],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
                for (slot in 1..hours) {
                    val row = schedule.rows.find { it.day == day && it.slot == slot }
                    Card(
                        modifier = Modifier
                            .padding(2.dp)
                            .width(78.dp)
                            .height(48.dp)
                            .clickable {
                                editingDay = day
                                editingSlot = slot
                                editing = row ?: ScheduleSlot(
                                    id = uid(),
                                    day = day,
                                    slot = slot,
                                    title = defaultTitle,
                                    classId = ""
                                )
                            },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (row == null) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                    ) {
                        Box(Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
                            Text(
                                row?.title?.ifBlank { "زنگ" } ?: "+",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (row == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    val current = editing
    if (current != null) {
        WeeklySlotDialog(
            existing = schedule.rows.find { it.day == current.day && it.slot == current.slot } ?: current,
            onDismiss = { editing = null },
            onDelete = {
                onChange(schedule.copy(rows = schedule.rows.filterNot { it.day == current.day && it.slot == current.slot }.toMutableList()))
                editing = null
            },
            onSave = { slot ->
                val rows = schedule.rows.filterNot { it.day == slot.day && it.slot == slot.slot }.toMutableList()
                rows.add(slot)
                rows.sortWith(compareBy({ it.day }, { it.slot }))
                onChange(schedule.copy(rows = rows))
                editing = null
            }
        )
    }
}

@Composable
private fun WeeklySlotDialog(
    existing: ScheduleSlot,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (ScheduleSlot) -> Unit
) {
    var day by remember { mutableStateOf(existing.day) }
    var slot by remember { mutableStateOf(existing.slot) }
    var start by remember { mutableStateOf(existing.start) }
    var end by remember { mutableStateOf(existing.end) }
    var title by remember { mutableStateOf(existing.title) }
    var room by remember { mutableStateOf(existing.room) }
    var pattern by remember { mutableStateOf(existing.pattern) }
    var length by remember { mutableStateOf(existing.length) }

    FormDialog(
        title = "ویرایش برنامه",
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                existing.copy(
                    day = day,
                    slot = slot,
                    start = start,
                    end = end,
                    title = title.trim(),
                    room = room.trim(),
                    pattern = pattern,
                    length = length
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownSelector(
                label = "روز",
                options = WEEK_DAYS.indices.toList(),
                selected = day,
                display = { WEEK_DAYS[it] },
                onSelect = { day = it },
                modifier = Modifier.weight(1f)
            )
            DropdownSelector(
                label = "ساعت",
                options = (1..8).toList(),
                selected = slot,
                display = { "ساعت ${toFa(it)}" },
                onSelect = { slot = it },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(title, { title = it }, "نام کلاس")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField("شروع", start, { start = it }, Modifier.weight(1f))
            TimeField("پایان", end, { end = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(room, { room = it }, "کلاس / مکان")
        Spacer(Modifier.height(10.dp))
        Text("نوع هفته", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all" to "همه", "even" to "زوج", "odd" to "فرد", "monthly" to "ماهانه").forEach { (key, label) ->
                FilterChip(selected = pattern == key, onClick = { pattern = key }, label = { Text(label) })
            }
        }
        if (pattern == "monthly") {
            Text(
                "ماهانه یعنی فقط اولین وقوع این روز در هر ماه شمسی.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("مدت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("single" to "یک زنگ", "double" to "دو زنگ").forEach { (key, label) ->
                FilterChip(selected = length == key, onClick = { length = key }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onDelete) {
            Text("حذف این زنگ", color = Color(0xFFB91C1C))
        }
    }
}
