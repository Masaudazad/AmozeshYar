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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.Exam
import com.amozeshyar.app.data.GroupTopic
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.StudentGroup
import com.amozeshyar.app.data.TardinessRecord
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.util.Jalali
import com.amozeshyar.app.util.toFa
import kotlin.math.ceil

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
fun TardinessTab(store: JsonStore<TeacherState>, classroom: ClassRoom) {
    var date by remember { mutableStateOf(Jalali.todayIso()) }
    val students = classroom.students.toList()
    val records = classroom.tardiness.filter { it.date == date }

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
                        "پنجره مجاز ۷ دقیقه است؛ بعد از آن هر ۱٫۵ دقیقه تأخیر یک جریمه محاسبه می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    val total = records.sumOf { it.penalty }
                    Pill("مجموع جریمه ${toFa(formatNumber(total))}", Color(0xFFB45309))
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("⏱️", "دانش‌آموزی نیست", "ابتدا فراگیران کلاس را اضافه کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                val record = records.find { it.studentId == student.id }
                var minutes by remember(record?.minutesLate, date, student.id) {
                    mutableStateOf((record?.minutesLate ?: 0).toString())
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(student.name, 38.dp, student.photoPath)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(student.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val penalty = if ((minutes.toIntOrNull() ?: 0) <= 7) 0 else ceil(((minutes.toIntOrNull() ?: 0) - 7) / 1.5).toInt()
                            Text(
                                if (penalty > 0) "جریمه ${toFa(penalty)}" else "بدون جریمه",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (penalty > 0) Color(0xFFB91C1C) else Color(0xFF15803D)
                            )
                        }
                        OutlinedTextField(
                            value = minutes,
                            onValueChange = { raw ->
                                minutes = raw.filter { it.isDigit() }.take(3)
                                val value = minutes.toIntOrNull() ?: 0
                                val penalty = if (value <= 7) 0.0 else ceil((value - 7) / 1.5)
                                store.update { s ->
                                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                    cc.tardiness.removeAll { it.studentId == student.id && it.date == date }
                                    cc.tardiness.add(
                                        TardinessRecord(
                                            id = uid(),
                                            studentId = student.id,
                                            date = date,
                                            minutesLate = value,
                                            penalty = penalty
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.width(92.dp),
                            singleLine = true,
                            label = { Text("دقیقه") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TermsTab(store: JsonStore<TeacherState>, classroom: ClassRoom, onOpenExam: (Exam) -> Unit) {
    val active = classroom.activeTerm.ifBlank { "term1" }
    val exams = classroom.exams.filter { (it.term.ifBlank { "term1" }) == active }.sortedByDescending { it.date }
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
                Text(
                    if (active == "term1") "آزمون‌های نوبت اول" else "آزمون‌های نوبت دوم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (exams.isEmpty()) {
                item { EmptyState("📅", "آزمونی در این نوبت نیست", "از تب آزمون‌ها یک آزمون با این نوبت بسازید.") }
            } else {
                items(exams, key = { it.id }) { exam ->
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
                Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("آزمون جدید")
                }
            }
        }
        if (exams.isEmpty()) {
            item { EmptyState("📝", "آزمونی ثبت نشده", "با دکمه آزمون جدید، اولین آزمون را بسازید.") }
        } else {
            items(exams, key = { it.id }) { exam ->
                val filled = classroom.grades[exam.id]?.values?.count { it > 0 } ?: 0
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
                            IconButton(onClick = { onEdit(exam) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deleting = exam }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
