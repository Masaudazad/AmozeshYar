package com.amozeshyar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.Exam
import com.amozeshyar.app.data.GroupTopic
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.StudentGroup
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.TrafficEvent
import com.amozeshyar.app.data.changePositives
import com.amozeshyar.app.data.continuousFor
import com.amozeshyar.app.data.continuousManualScore
import com.amozeshyar.app.data.examsForTerm
import com.amozeshyar.app.data.finalScoresForTerm
import com.amozeshyar.app.data.isTermLocked
import com.amozeshyar.app.data.normalizeTerm
import com.amozeshyar.app.data.setContinuousManualScore
import com.amozeshyar.app.data.setContinuousMode
import com.amozeshyar.app.data.trafficDurationMinutes
import com.amozeshyar.app.data.trafficPenalty
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.license.LockManager
import com.amozeshyar.app.util.Jalali
import com.amozeshyar.app.util.toFa
import java.util.Calendar

@Composable
fun GroupsTab(store: JsonStore<TeacherState>, classroom: ClassRoom) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudentGroup?>(null) }
    var deleting by remember { mutableStateOf<StudentGroup?>(null) }
    val groups = classroom.groups.toList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${toFa(groups.size)} گروه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        editing = null
                        showDialog = true
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("گروه جدید")
                }
            }
        }
        if (groups.isEmpty()) {
            item { EmptyState("👥", "گروهی ساخته نشده", "سرگروه و حداکثر ۷ عضو را در یک گروه قرار دهید.") }
        } else {
            items(groups, key = { it.id }) { group ->
                val leader = classroom.students.find { it.id == group.leaderId }
                val members = group.memberIds.mapNotNull { id -> classroom.students.find { it.id == id } }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("👑") }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(group.name.ifBlank { "گروه" }, fontWeight = FontWeight.Bold)
                                Text(
                                    "سرگروه: ${leader?.name ?: "—"} • ${toFa(members.size)} عضو",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                editing = group
                                showDialog = true
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deleting = group }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "امتیاز سرگروه: پاداش ${toFa(group.reward)} • جریمه ${toFa(group.penalty)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        GroupTopicsEditor(store, classroom, group)
                    }
                }
            }
        }
    }

    if (showDialog) {
        GroupFormDialog(
            classroom = classroom,
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = { group ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                    val index = cc.groups.indexOfFirst { it.id == group.id }
                    if (index >= 0) cc.groups[index] = group else cc.groups.add(group)
                }
                showDialog = false
            }
        )
    }

    deleting?.let { group ->
        ConfirmDialog(
            title = "حذف گروه",
            message = "گروه «${group.name}» حذف شود؟",
            onConfirm = {
                store.update { s ->
                    s.classes.find { it.id == classroom.id }?.groups?.removeAll { it.id == group.id }
                }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun GroupTopicsEditor(store: JsonStore<TeacherState>, classroom: ClassRoom, group: StudentGroup) {
    var text by remember(group.id) { mutableStateOf("") }
    Column {
        group.topics.forEach { topic ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = topic.done,
                    onCheckedChange = { checked ->
                        store.update { s ->
                            val cc = s.classes.find { it.id == classroom.id } ?: return@update
                            val gg = cc.groups.find { it.id == group.id } ?: return@update
                            val index = gg.topics.indexOfFirst { it.id == topic.id }
                            if (index >= 0) gg.topics[index] = topic.copy(done = checked)
                        }
                    }
                )
                Text(topic.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    store.update { s ->
                        val cc = s.classes.find { it.id == classroom.id } ?: return@update
                        val gg = cc.groups.find { it.id == group.id } ?: return@update
                        gg.topics.removeAll { it.id == topic.id }
                    }
                }) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف موضوع", modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("موضوع جدید گروه") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(Modifier.width(6.dp))
            TextButton(
                enabled = text.trim().isNotEmpty(),
                onClick = {
                    store.update { s ->
                        val cc = s.classes.find { it.id == classroom.id } ?: return@update
                        val gg = cc.groups.find { it.id == group.id } ?: return@update
                        gg.topics.add(GroupTopic(id = uid(), title = text.trim()))
                    }
                    text = ""
                }
            ) { Text("افزودن") }
        }
    }
}

@Composable
private fun GroupFormDialog(
    classroom: ClassRoom,
    existing: StudentGroup?,
    onDismiss: () -> Unit,
    onSave: (StudentGroup) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var leaderId by remember { mutableStateOf(existing?.leaderId ?: "") }
    val memberIds = remember(existing) { (existing?.memberIds ?: mutableListOf()).toMutableList() }
    var reward by remember { mutableStateOf((existing?.reward ?: 0).toString()) }
    var penalty by remember { mutableStateOf((existing?.penalty ?: 0).toString()) }

    FormDialog(
        title = if (existing == null) "گروه جدید" else "ویرایش گروه",
        confirmEnabled = name.trim().isNotEmpty() && leaderId.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: StudentGroup(id = uid())
            onSave(
                base.copy(
                    name = name.trim(),
                    leaderId = leaderId,
                    memberIds = memberIds.take(7).toMutableList(),
                    reward = reward.toIntOrNull() ?: 0,
                    penalty = penalty.toIntOrNull() ?: 0
                )
            )
        }
    ) {
        AppTextField(name, { name = it }, "نام گروه")
        Spacer(Modifier.height(10.dp))
        Text("سرگروه", style = MaterialTheme.typography.labelMedium)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            classroom.students.forEach { student ->
                FilterChip(
                    selected = leaderId == student.id,
                    onClick = {
                        leaderId = student.id
                        memberIds.remove(student.id)
                    },
                    label = { Text(student.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("اعضای گروه (حداکثر ۷ نفر)", style = MaterialTheme.typography.labelMedium)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            classroom.students.filter { it.id != leaderId }.forEach { student ->
                val selected = student.id in memberIds
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) {
                            memberIds.remove(student.id)
                        } else if (memberIds.size < 7) {
                            memberIds.add(student.id)
                        }
                    },
                    label = { Text(student.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = reward,
                onValueChange = { reward = it.filter { ch -> ch.isDigit() || ch == '-' } },
                modifier = Modifier.weight(1f),
                label = { Text("پاداش") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = penalty,
                onValueChange = { penalty = it.filter { ch -> ch.isDigit() || ch == '-' } },
                modifier = Modifier.weight(1f),
                label = { Text("جریمه") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
fun TrafficTab(store: JsonStore<TeacherState>, classroom: ClassRoom) {
    var date by remember { mutableStateOf(Jalali.todayIso()) }
    var editing by remember { mutableStateOf<TrafficEvent?>(null) }
    var deleting by remember { mutableStateOf<TrafficEvent?>(null) }
    var clearingDay by remember { mutableStateOf(false) }
    val students = classroom.students.toList()
    val records = classroom.traffic.filter { it.date == date }.sortedBy { it.outTime }
    val now = currentClock()
    val openRecords = records.filter { it.inTime.isBlank() }
    val outsideIds = openRecords.map { it.studentId }.toSet()
    val totalPenalty = records.sumOf { trafficPenalty(trafficDurationMinutes(it.outTime, it.inTime, now)) }

    fun addEvent(student: com.amozeshyar.app.data.Student) {
        store.update { s ->
            val cc = s.classes.find { it.id == classroom.id } ?: return@update
            cc.traffic.add(
                TrafficEvent(
                    id = uid(),
                    studentId = student.id,
                    date = date,
                    outTime = currentClock(),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun finishEvent(event: TrafficEvent) {
        store.update { s ->
            val cc = s.classes.find { it.id == classroom.id } ?: return@update
            val index = cc.traffic.indexOfFirst { it.id == event.id }
            if (index >= 0) cc.traffic[index] = cc.traffic[index].copy(inTime = currentClock())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    JalaliDateField("تاریخ تردد", date, { date = it })
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "تا ۷ دقیقه بدون جریمه؛ ۸ تا ۱۰ دقیقه ۰٫۲۵، ۱۱ تا ۱۳ دقیقه ۰٫۵ و به همین ترتیب هر ۳ دقیقه ۰٫۲۵ اضافه می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("${toFa(outsideIds.size)} خارج", Color(0xFFB45309))
                        Pill("${toFa(records.size)} رویداد", Color(0xFF0891B2))
                        Pill("جریمه ${toFa(formatNumber(totalPenalty))}", Color(0xFFB91C1C))
                    }
                    if (records.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { clearingDay = true }) {
                            Text("پاک کردن رکوردهای این روز", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("⏱️", "فراگیری نیست", "ابتدا فراگیران کلاس را اضافه کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                val studentEvents = records.filter { it.studentId == student.id }
                val open = studentEvents.lastOrNull { it.inTime.isBlank() }
                val latest = studentEvents.lastOrNull()
                val active = open ?: latest
                val duration = active?.let { trafficDurationMinutes(it.outTime, it.inTime, now) } ?: 0
                val penalty = trafficPenalty(duration)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(student.name, 38.dp, student.photoPath)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(student.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        open != null -> "خارج از ${toFa(open.outTime)} • ${toFa(duration)} دقیقه"
                                        latest != null -> "آخرین تردد ${toFa(latest.outTime)} تا ${toFa(latest.inTime)} • ${toFa(duration)} دقیقه"
                                        else -> "ترددی برای این روز ثبت نشده"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (open != null) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Pill(
                                if (open != null) "خارج" else if (latest != null) "ثبت‌شده" else "داخل",
                                if (open != null) Color(0xFFB45309) else Color(0xFF15803D)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (open != null) {
                                Button(onClick = { finishEvent(open) }, shape = RoundedCornerShape(12.dp)) {
                                    Text("ثبت برگشت")
                                }
                            } else {
                                Button(onClick = { addEvent(student) }, shape = RoundedCornerShape(12.dp)) {
                                    Text("ثبت خروج")
                                }
                            }
                            if (active != null) {
                                OutlinedButton(
                                    onClick = { editing = active },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("ویرایش") }
                            }
                        }
                        if (active != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "جریمه این تردد: ${toFa(formatNumber(penalty))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (penalty > 0) Color(0xFFB91C1C) else Color(0xFF15803D)
                            )
                            if (active.note.isNotBlank()) {
                                Text(
                                    active.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "تاریخچه تردد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        val history = classroom.traffic.sortedWith(compareByDescending<TrafficEvent> { it.date }.thenByDescending { it.outTime }).take(40)
        if (history.isEmpty()) {
            item { EmptyState("📋", "تاریخچه‌ای نیست", "با ثبت خروج و برگشت، تاریخچه این کلاس ساخته می‌شود.") }
        } else {
            items(history, key = { "history-${it.id}" }) { event ->
                val studentName = students.find { it.id == event.studentId }?.name ?: "فراگیر"
                val duration = trafficDurationMinutes(event.outTime, event.inTime)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("$studentName • ${Jalali.faJalaliShort(event.date)}", fontWeight = FontWeight.Bold)
                            Text(
                                "${toFa(event.outTime)} تا ${if (event.inTime.isBlank()) "بدون برگشت" else toFa(event.inTime)} • ${toFa(duration)} دقیقه",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editing = event }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deleting = event }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    editing?.let { event ->
        TrafficEventDialog(
            event = event,
            onDismiss = { editing = null },
            onSave = { updated ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                    val index = cc.traffic.indexOfFirst { it.id == updated.id }
                    if (index >= 0) cc.traffic[index] = updated
                }
                editing = null
            }
        )
    }

    deleting?.let { event ->
        ConfirmDialog(
            title = "حذف تردد",
            message = "این رویداد تردد حذف شود؟",
            onConfirm = {
                store.update { s ->
                    s.classes.find { it.id == classroom.id }?.traffic?.removeAll { it.id == event.id }
                }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    if (clearingDay) {
        ConfirmDialog(
            title = "پاک کردن روز",
            message = "همه رویدادهای تردد تاریخ ${Jalali.faJalali(date)} پاک شوند؟",
            onConfirm = {
                store.update { s ->
                    s.classes.find { it.id == classroom.id }?.traffic?.removeAll { it.date == date }
                }
                clearingDay = false
            },
            onDismiss = { clearingDay = false }
        )
    }
}

@Composable
private fun TrafficEventDialog(
    event: TrafficEvent,
    onDismiss: () -> Unit,
    onSave: (TrafficEvent) -> Unit
) {
    var date by remember(event.id) { mutableStateOf(event.date) }
    var outTime by remember(event.id) { mutableStateOf(event.outTime) }
    var inTime by remember(event.id) { mutableStateOf(event.inTime) }
    var note by remember(event.id) { mutableStateOf(event.note) }
    val duration = trafficDurationMinutes(outTime, inTime)

    FormDialog(
        title = "ویرایش تردد",
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                event.copy(
                    date = date,
                    outTime = outTime,
                    inTime = inTime,
                    note = note.trim()
                )
            )
        }
    ) {
        JalaliDateField("تاریخ", date, { date = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField("خروج", outTime, { outTime = it }, Modifier.weight(1f))
            TimeField("برگشت", inTime, { inTime = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "مدت: ${toFa(duration)} دقیقه • جریمه: ${toFa(formatNumber(trafficPenalty(duration)))}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            if (inTime.isNotBlank()) {
                TextButton(onClick = { inTime = "" }) { Text("بدون برگشت") }
            }
        }
        Spacer(Modifier.height(8.dp))
        AppTextField(note, { note = it }, "یادداشت", singleLine = false)
    }
}

private fun currentClock(): String {
    val now = Calendar.getInstance()
    return String.format("%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
}

@Composable
fun TermsTab(store: JsonStore<TeacherState>, classroom: ClassRoom, onOpenExam: (Exam) -> Unit) {
    val active = normalizeTerm(classroom.activeTerm)
    val locked = classroom.isTermLocked(active)
    val exams = classroom.examsForTerm(active).sortedByDescending { it.date }
    val students = classroom.students.toList()
    val termLabel = if (active == "term2") "نوبت دوم" else "نوبت اول"
    var confirmingLock by remember { mutableStateOf(false) }
    var unlockingTerm by remember { mutableStateOf<String?>(null) }
    var autoConfirmId by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = active == "term1",
                onClick = {
                    store.update { s -> s.classes.find { it.id == classroom.id }?.activeTerm = "term1" }
                },
                label = { Text("نوبت اول") }
            )
            FilterChip(
                selected = active == "term2",
                onClick = {
                    store.update { s -> s.classes.find { it.id == classroom.id }?.activeTerm = "term2" }
                },
                label = { Text("نوبت دوم") }
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (locked) Color(0xFFFFF7ED) else Color(0xFFECFDF5)
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (locked) "🔒" else "🔓", fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "$termLabel ${if (locked) "قفل شده" else "باز است"}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (locked) Color(0xFFB45309) else Color(0xFF047857)
                                )
                                Text(
                                    if (locked) {
                                        "ویرایش نمرات و آزمون‌های این نوبت بسته است."
                                    } else {
                                        "پس از پایان ثبت، نوبت را نهایی و قفل کنید."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (locked) {
                            OutlinedButton(
                                onClick = { unlockingTerm = active },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("باز کردن $termLabel با رمز یا اثر انگشت")
                            }
                        } else {
                            Button(
                                onClick = { confirmingLock = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("نهایی کردن $termLabel")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "آزمون‌های $termLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (exams.isEmpty()) {
                item { EmptyState("📅", "آزمونی در این نوبت نیست", "از تب آزمون‌ها یک آزمون با این نوبت بسازید.") }
            } else {
                items(exams, key = { "exam-${it.id}" }) { exam ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(exam.title, fontWeight = FontWeight.Bold)
                                Text(
                                    "${Jalali.faJalali(exam.date)} • از ${toFa(formatNumber(exam.max))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onOpenExam(exam) }) { Text("نمرات") }
                        }
                    }
                }
            }

            item {
                Text(
                    "نمره مستمر $termLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "خودکار: میانگین معادل ۲۰ + مثبت/منفی + اثر رفتار منفی و غیبت غیرموجه (از غیبت چهارم، هر جلسه ۰٫۲۵-). نمره نهایی تا ۲ رقم اعشار و روی پله‌های ۰٫۲۵ گرد می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (students.isEmpty()) {
                item { EmptyState("🧑‍🎓", "فراگیر نیست", "ابتدا فراگیران کلاس را اضافه کنید.") }
            } else {
                items(students, key = { "continuous-${it.id}" }) { student ->
                    val continuous = classroom.continuousFor(student.id, active)
                    var manualText by remember(student.id, active, continuous.manualScore, continuous.mode) {
                        mutableStateOf(continuous.manualScore?.let { formatNumber(it) } ?: "")
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(student.name, 34.dp, student.photoPath)
                                Spacer(Modifier.width(8.dp))
                                Text(student.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Pill(
                                    "مستمر ${continuous.score?.let { toFa(formatNumber(it)) } ?: "—"}",
                                    if (continuous.mode == "manual") Color(0xFFB45309) else Color(0xFF4F46E5)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = continuous.mode == "auto",
                                    onClick = {
                                        val manual = continuous.manualScore
                                        val auto = continuous.autoScore
                                        if (continuous.mode == "manual" && manual != null && auto != null && kotlin.math.abs(manual - auto) > 0.001) {
                                            autoConfirmId = student.id
                                        } else {
                                            store.update { s ->
                                                val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                                cc.setContinuousMode(student.id, active, "auto")
                                            }
                                        }
                                    },
                                    enabled = !locked,
                                    label = { Text("خودکار") }
                                )
                                FilterChip(
                                    selected = continuous.mode == "manual",
                                    onClick = {
                                        store.update { s ->
                                            val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                            cc.setContinuousMode(student.id, active, "manual")
                                            if (cc.continuousManualScore(student.id, active) == null) {
                                                cc.setContinuousManualScore(student.id, active, continuous.autoScore ?: 0.0)
                                            }
                                        }
                                    },
                                    enabled = !locked,
                                    label = { Text("دستی") }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "میانگین: ${continuous.average20?.let { toFa(com.amozeshyar.app.data.formatScore2(it)) } ?: "—"} • آزمون: ${toFa(continuous.examCount)} • مثبت/منفی: ${toFa(continuous.positives)} • رفتار منفی: -${toFa(com.amozeshyar.app.data.formatScore2(continuous.behaviorDeduction))} • غیبت غیرموجه: ${toFa(continuous.absenceCount)} (کسر از ${toFa(continuous.countedAbsences)}) -${toFa(com.amozeshyar.app.data.formatScore2(continuous.absenceDeduction))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "خودکار: ${continuous.autoScore?.let { toFa(formatNumber(it)) } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF047857)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("مثبت/منفی:", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = {
                                        store.update { s ->
                                            s.classes.find { it.id == classroom.id }
                                                ?.changePositives(student.id, active, -1)
                                        }
                                    },
                                    enabled = !locked,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                                ) { Text("−", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) }
                                Text(
                                    toFa(continuous.positives),
                                    fontWeight = FontWeight.Bold,
                                    color = if (continuous.positives < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                Button(
                                    onClick = {
                                        store.update { s ->
                                            s.classes.find { it.id == classroom.id }
                                                ?.changePositives(student.id, active, 1)
                                        }
                                    },
                                    enabled = !locked,
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("+") }
                            }
                            if (continuous.mode == "manual") {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = manualText,
                                    onValueChange = { raw ->
                                        manualText = raw
                                        if (!locked) {
                                            store.update { s ->
                                                val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                                val number = raw.replace("٫", ".").toDoubleOrNull()
                                                cc.setContinuousManualScore(student.id, active, if (raw.isBlank() || number == null) null else number)
                                            }
                                        }
                                    },
                                    enabled = !locked,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    label = { Text("نمره مستمر دستی (۰ تا ۲۰)") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "نمره پایانی $termLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "نمره دستی استاد از ۲۰؛ ذخیره خودکار در همین نوبت",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(students, key = { "final-${it.id}" }) { student ->
                val finalScore = classroom.finalScoresForTerm(active)[student.id]
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(student.name, 34.dp, student.photoPath)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(student.name, fontWeight = FontWeight.Bold)
                            Text(
                                if (finalScore == null) "ثبت نشده" else "ثبت‌شده: ${toFa(formatNumber(finalScore))} از ۲۰",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = finalScore?.let { formatNumber(it) } ?: "",
                            onValueChange = { raw ->
                                if (!locked) {
                                    store.update { s ->
                                        val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                        val map = cc.finalScoresForTerm(active)
                                        val number = raw.replace("٫", ".").toDoubleOrNull()
                                        if (raw.isBlank() || number == null) {
                                            map.remove(student.id)
                                        } else {
                                            map[student.id] = number.coerceIn(0.0, 20.0)
                                        }
                                    }
                                }
                            },
                            enabled = !locked,
                            modifier = Modifier.width(100.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("از ۲۰") }
                        )
                    }
                }
            }
        }
    }

    if (confirmingLock) {
        val target = active
        ConfirmDialog(
            title = "نهایی کردن $termLabel",
            message = "پس از نهایی شدن، ویرایش نمرات و آزمون‌های این نوبت بسته می‌شود. ادامه می‌دهید؟",
            confirmText = "نهایی کن",
            onConfirm = {
                store.update { s ->
                    val index = s.classes.indexOfFirst { it.id == classroom.id }
                    if (index >= 0) {
                        val current = s.classes[index]
                        s.classes[index] = if (normalizeTerm(target) == "term2") {
                            current.copy(term2Locked = true, activeTerm = "term2")
                        } else {
                            current.copy(term1Locked = true, activeTerm = "term2")
                        }
                    }
                }
                confirmingLock = false
            },
            onDismiss = { confirmingLock = false }
        )
    }

    autoConfirmId?.let { targetStudent ->
        ConfirmDialog(
            title = "بازگشت به محاسبه خودکار",
            message = "نمره دستی این فراگیر با مقدار محاسبه‌شده خودکار جایگزین شود؟",
            confirmText = "جایگزین کن",
            onConfirm = {
                store.update { s ->
                    s.classes.find { it.id == classroom.id }
                        ?.setContinuousMode(targetStudent, active, "auto")
                }
                autoConfirmId = null
            },
            onDismiss = { autoConfirmId = null }
        )
    }

    unlockingTerm?.let { target ->
        val targetLabel = if (normalizeTerm(target) == "term2") "نوبت دوم" else "نوبت اول"
        TermUnlockDialog(
            termLabel = targetLabel,
            onDismiss = { unlockingTerm = null },
            onUnlocked = {
                store.update { s ->
                    val index = s.classes.indexOfFirst { it.id == classroom.id }
                    if (index >= 0) {
                        val current = s.classes[index]
                        s.classes[index] = if (normalizeTerm(target) == "term2") {
                            current.copy(term2Locked = false)
                        } else {
                            current.copy(term1Locked = false)
                        }
                    }
                }
                unlockingTerm = null
            }
        )
    }
}

@Composable
private fun TermUnlockDialog(
    termLabel: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var biometricInFlight by remember { mutableStateOf(false) }
    val lockEnabled = LockManager.enabled
    val biometricEnabled = LockManager.biometricEnabled
    val biometricStatus = BiometricAuth.status(context)
    val canUseBiometric = biometricEnabled && biometricStatus == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS && activity != null

    fun authenticateBiometric() {
        if (!canUseBiometric || biometricInFlight) return
        val host = activity ?: return
        biometricInFlight = true
        error = ""
        BiometricAuth.prompt(
            activity = host,
            onSuccess = {
                biometricInFlight = false
                onUnlocked()
            },
            onError = { _, _ ->
                biometricInFlight = false
                error = "ورود با اثر انگشت لغو یا رد شد؛ رمز را وارد کنید یا دوباره تلاش کنید"
            },
            onFailed = {
                error = "اثر انگشت شناسایی نشد؛ دوباره تلاش کنید"
            }
        )
    }

    FormDialog(
        title = "باز کردن $termLabel",
        confirmText = "باز کردن با رمز",
        confirmEnabled = lockEnabled && pin.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            if (LockManager.verifyPin(context, pin)) {
                onUnlocked()
            } else {
                pin = ""
                error = "رمز عبور اشتباه است"
            }
        }
    ) {
        Text(
            "برای باز کردن قفل، رمز عبور برنامه یا اثر انگشت لازم است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        if (!lockEnabled) {
            Text(
                "قفل برنامه فعال نیست. ابتدا از تنظیمات، قفل و رمز عبور را فعال کنید.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    pin = it.filter { ch -> ch.isDigit() }.take(12)
                    error = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رمز عبور") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )
            if (biometricEnabled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { authenticateBiometric() },
                    enabled = canUseBiometric,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("ورود با اثر انگشت")
                }
                if (!canUseBiometric) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        BiometricAuth.statusMessage(biometricStatus),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ExamsTab(
    store: JsonStore<TeacherState>,
    classroom: ClassRoom,
    onAdd: () -> Unit,
    onEdit: (Exam) -> Unit,
    onDelete: (Exam) -> Unit,
    onOpenGrades: (Exam) -> Unit
) {
    val context = LocalContext.current
    val exams = classroom.exams.sortedByDescending { it.date }
    var deleting by remember { mutableStateOf<Exam?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${toFa(exams.size)} آزمون",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (!classroom.term1Locked || !classroom.term2Locked) {
                    Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("آزمون جدید")
                    }
                }
            }
        }
        if (exams.isEmpty()) {
            item { EmptyState("📝", "آزمونی ثبت نشده", "با دکمه آزمون جدید، اولین آزمون را بسازید.") }
        } else {
            items(exams, key = { it.id }) { exam ->
                val filled = classroom.grades[exam.id]?.values?.count { it > 0 } ?: 0
                val locked = classroom.isTermLocked(exam.term)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(exam.title, fontWeight = FontWeight.Bold)
                                Text(
                                    "${Jalali.faJalali(exam.date)} • ${if (exam.term == "term2") "نوبت دوم" else "نوبت اول"} • ${toFa(filled)} نمره",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (locked) {
                                Pill("قفل", Color(0xFFB45309))
                            } else {
                                IconButton(onClick = { onEdit(exam) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { deleting = exam }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onOpenGrades(exam) }, shape = RoundedCornerShape(10.dp)) {
                                Text("ثبت نمره")
                            }
                            OutlinedButton(
                                onClick = {
                                    val stats = computeClassStats(classroom, exam.id)
                                    val bitmap = ClassReportImage.renderClass(classReportData(classroom, store.value, exam.id, stats))
                                    ClassReportImage.shareBitmap(context, bitmap, ClassReportImage.classFileName(classroom.name, exam.title))
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تصویر")
                            }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { exam ->
        ConfirmDialog(
            title = "حذف آزمون",
            message = "آزمون «${exam.title}» و نمرات آن حذف شود؟",
            onConfirm = {
                onDelete(exam)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}
