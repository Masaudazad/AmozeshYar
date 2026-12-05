package com.amozeshyar.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.amozeshyar.app.data.AttendanceRecord
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.ClassSession
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.WEEK_DAYS
import com.amozeshyar.app.data.attendanceLabel
import com.amozeshyar.app.data.schedulePatternMatches
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.util.Jalali
import com.amozeshyar.app.util.toFa
import java.io.File
import java.io.FileOutputStream

@Composable
fun SessionsTab(
    store: JsonStore<TeacherState>,
    classroom: ClassRoom,
    onOpenAttendance: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ClassSession?>(null) }
    var deleting by remember { mutableStateOf<ClassSession?>(null) }
    val sessions = classroom.sessions.sortedWith(compareByDescending<ClassSession> { it.date }.thenByDescending { it.createdAt })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${toFa(sessions.size)} جلسه",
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
                    Text("جلسه جدید")
                }
            }
        }
        if (sessions.isEmpty()) {
            item { EmptyState("🗓️", "جلسه‌ای ثبت نشده", "برای ثبت حضور و غیاب، ابتدا یک جلسه بسازید.") }
        } else {
            items(sessions, key = { it.id }) { session ->
                Card(
                    modifier = Modifier.clickable { onOpenAttendance(session.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🗓️")
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                session.title.ifBlank { "جلسه" },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                listOf(
                                    Jalali.faJalali(session.date),
                                    session.time,
                                    if (session.note.isNotBlank()) session.note else ""
                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            editing = session
                            showDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { deleting = session }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        SessionFormDialog(
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = { session ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                    val index = cc.sessions.indexOfFirst { it.id == session.id }
                    if (index >= 0) cc.sessions[index] = session else cc.sessions.add(session)
                }
                showDialog = false
            }
        )
    }

    deleting?.let { session ->
        ConfirmDialog(
            title = "حذف جلسه",
            message = "جلسه «${session.title}» و حضور و غیاب آن حذف شود؟",
            onConfirm = {
                store.update { s ->
                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                    cc.sessions.removeAll { it.id == session.id }
                    cc.attendance.removeAll { it.sessionId == session.id }
                }
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun SessionFormDialog(
    existing: ClassSession?,
    onDismiss: () -> Unit,
    onSave: (ClassSession) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: Jalali.todayIso()) }
    var time by remember { mutableStateOf(existing?.time ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    FormDialog(
        title = if (existing == null) "جلسه جدید" else "ویرایش جلسه",
        confirmEnabled = title.trim().isNotEmpty() || date.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: ClassSession(id = uid(), createdAt = System.currentTimeMillis())
            onSave(
                base.copy(
                    title = title.trim().ifBlank { "جلسه" },
                    date = date,
                    time = time.trim(),
                    note = note.trim()
                )
            )
        }
    ) {
        AppTextField(title, { title = it }, "عنوان / شماره جلسه")
        Spacer(Modifier.height(10.dp))
        JalaliDateField("تاریخ جلسه", date, { date = it })
        Spacer(Modifier.height(10.dp))
        AppTextField(time, { time = it }, "ساعت (اختیاری مثل 08:00)")
        Spacer(Modifier.height(10.dp))
        AppTextField(note, { note = it }, "یادداشت", singleLine = false)
    }
}

@Composable
fun AttendanceTabV2(
    store: JsonStore<TeacherState>,
    classroom: ClassRoom,
    initialSessionId: String?,
    onOpenSessions: () -> Unit
) {
    val context = LocalContext.current
    val state = store.value
    val sessions = classroom.sessions.sortedWith(compareByDescending<ClassSession> { it.date }.thenByDescending { it.createdAt })
    var selectedSessionId by remember(classroom.sessions.size, initialSessionId) {
        mutableStateOf(initialSessionId ?: sessions.firstOrNull()?.id ?: "")
    }
    var fallbackDate by remember { mutableStateOf(Jalali.todayIso()) }
    var pendingStudentId by remember { mutableStateOf<String?>(null) }
    var showTransfer by remember { mutableStateOf(false) }
    val session = sessions.find { it.id == selectedSessionId }
    val date = session?.date ?: fallbackDate
    val sid = session?.id ?: ""
    val records = classroom.attendance.filter { if (sid.isBlank()) it.date == date && it.sessionId.isBlank() else it.sessionId == sid }
    val students = classroom.students.toList()
    val present = records.count { it.status == "present" }
    val absent = records.count { it.status == "absent" }
    val late = records.count { it.status == "late" }
    val excused = records.count { it.status == "excused" }

    fun updateRecord(studentId: String, status: String? = null, note: String? = null, path: String? = null) {
        store.update { s ->
            val cc = s.classes.find { it.id == classroom.id } ?: return@update
            val index = cc.attendance.indexOfFirst { it.studentId == studentId && (if (sid.isBlank()) it.date == date && it.sessionId.isBlank() else it.sessionId == sid) }
            val old = if (index >= 0) cc.attendance[index] else null
            val next = AttendanceRecord(
                studentId = studentId,
                status = status ?: old?.status ?: "present",
                date = date,
                sessionId = sid,
                note = note ?: old?.note.orEmpty(),
                documentPath = path ?: old?.documentPath.orEmpty()
            )
            if (index >= 0) cc.attendance[index] = next else cc.attendance.add(next)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val studentId = pendingStudentId
        if (uri != null && studentId != null) {
            val path = copyUriToAttendanceFile(context, uri, studentId)
            if (path != null) {
                updateRecord(studentId, path = path)
                ToastHelper.show(context, "سند پیوست شد")
            }
        }
        pendingStudentId = null
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        val studentId = pendingStudentId
        if (bitmap != null && studentId != null) {
            val path = saveAttendanceBitmap(context, bitmap, studentId)
            if (path != null) {
                updateRecord(studentId, path = path)
                ToastHelper.show(context, "عکس سند ذخیره شد")
            }
        }
        pendingStudentId = null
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
                    if (sessions.isNotEmpty()) {
                        Text("انتخاب جلسه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sessions.forEach { item ->
                                FilterChip(
                                    selected = selectedSessionId == item.id,
                                    onClick = { selectedSessionId = item.id },
                                    label = { Text("${item.title} • ${Jalali.faJalaliShort(item.date)}") }
                                )
                            }
                        }
                    } else {
                        Text("برای ثبت حضور، ابتدا یک جلسه بسازید", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenSessions, shape = RoundedCornerShape(12.dp)) {
                            Text("رفتن به تب جلسات")
                        }
                        Spacer(Modifier.height(10.dp))
                        JalaliDateField("تاریخ حضور (بدون جلسه)", fallbackDate, { fallbackDate = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("${toFa(present)} حاضر", androidx.compose.ui.graphics.Color(0xFF15803D))
                        Pill("${toFa(absent)} غایب", androidx.compose.ui.graphics.Color(0xFFB91C1C))
                        Pill("${toFa(late)} تأخیر", androidx.compose.ui.graphics.Color(0xFFB45309))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                store.update { s ->
                                    val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                    cc.students.forEach { student ->
                                        val index = cc.attendance.indexOfFirst { it.studentId == student.id && (if (sid.isBlank()) it.date == date && it.sessionId.isBlank() else it.sessionId == sid) }
                                        val old = if (index >= 0) cc.attendance[index] else null
                                        val next = AttendanceRecord(
                                            studentId = student.id,
                                            status = "present",
                                            date = date,
                                            sessionId = sid,
                                            note = old?.note.orEmpty(),
                                            documentPath = old?.documentPath.orEmpty()
                                        )
                                        if (index >= 0) cc.attendance[index] = next else cc.attendance.add(next)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("همه حاضر") }
                        Button(
                            onClick = { showTransfer = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("انتقال")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val text = absentMessage(state, classroom, session, date, records, students)
                            if (text == null) {
                                ToastHelper.show(context, "غایبی برای ارسال وجود ندارد")
                            } else {
                                shareText(context, text)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ارسال غایبین")
                    }
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("🧑‍🎓", "دانش‌آموزی نیست", "ابتدا از تب فراگیران، افراد کلاس را اضافه کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                val record = records.find { it.studentId == student.id }
                val status = record?.status ?: "present"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(student.name, 38.dp, student.photoPath)
                            Spacer(Modifier.width(10.dp))
                            Text(student.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Pill(attendanceLabel(status), when (status) {
                                "absent" -> androidx.compose.ui.graphics.Color(0xFFB91C1C)
                                "late" -> androidx.compose.ui.graphics.Color(0xFFB45309)
                                "excused" -> androidx.compose.ui.graphics.Color(0xFF0891B2)
                                else -> androidx.compose.ui.graphics.Color(0xFF15803D)
                            })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("present" to "حاضر", "absent" to "غایب", "late" to "تأخیر", "excused" to "موجه").forEach { (key, label) ->
                                FilterChip(
                                    selected = status == key,
                                    onClick = { updateRecord(student.id, status = key) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (status == "excused") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = record?.note.orEmpty(),
                                onValueChange = { updateRecord(student.id, note = it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("توضیح غیبت موجه") },
                                singleLine = false,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        pendingStudentId = student.id
                                        cameraLauncher.launch(null)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("دوربین")
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingStudentId = student.id
                                        galleryLauncher.launch("image/*")
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("گالری")
                                }
                                val path = record?.documentPath.orEmpty()
                                if (path.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openAttendanceDocument(context, path) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("مشاهده")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTransfer) {
        TransferAttendanceDialog(
            state = state,
            sourceClassroom = classroom,
            sourceSessionId = sid,
            sourceDate = date,
            onDismiss = { showTransfer = false },
            onTransfer = { targetClass, targetSession ->
                store.update { s ->
                    val source = s.classes.find { it.id == classroom.id } ?: return@update
                    val target = s.classes.find { it.id == targetClass.id } ?: return@update
                    val sourceRecords = source.attendance.filter {
                        if (sid.isBlank()) it.date == date && it.sessionId.isBlank() else it.sessionId == sid
                    }
                    sourceRecords.forEach { record ->
                        val student = source.students.find { it.id == record.studentId }
                        val targetStudent = target.students.find { it.id == record.studentId }
                            ?: target.students.find { student != null && it.name == student.name }
                        if (targetStudent != null) {
                            target.attendance.removeAll { it.studentId == targetStudent.id && it.sessionId == targetSession.id }
                            target.attendance.add(
                                AttendanceRecord(
                                    studentId = targetStudent.id,
                                    status = record.status,
                                    date = targetSession.date,
                                    sessionId = targetSession.id,
                                    note = record.note,
                                    documentPath = record.documentPath
                                )
                            )
                        }
                    }
                }
                showTransfer = false
                ToastHelper.show(context, "حضور به جلسه مقصد منتقل شد")
            }
        )
    }
}

private fun absentMessage(
    state: TeacherState,
    classroom: ClassRoom,
    session: ClassSession?,
    date: String,
    records: List<AttendanceRecord>,
    students: List<com.amozeshyar.app.data.Student>
): String? {
    val absent = records.filter { it.status == "absent" }.mapNotNull { record ->
        students.find { it.id == record.studentId }?.name
    }
    if (absent.isEmpty()) return null
    val weekday = Jalali.faWeekday(date)
    val dayIndex = WEEK_DAYS.indexOf(weekday)
    val sessionTime = session?.time?.takeIf { it.isNotBlank() }
    val classSlot = classroom.weeklySchedule.rows
        .filter { it.day == dayIndex && schedulePatternMatches(it, date) }
        .firstOrNull { row ->
            sessionTime == null || sessionTime == row.start || (sessionTime >= row.start && sessionTime <= row.end)
        }
    val legacySlot = state.schedule.firstOrNull {
        it.day == dayIndex &&
            schedulePatternMatches(it, date) &&
            it.title.isNotBlank() &&
            (it.title.contains(classroom.name) || classroom.name.contains(it.title))
    }
    val slot = classSlot ?: legacySlot
    val hourText = when {
        slot != null -> "ساعت ${toFa(slot.slot)}ام"
        sessionTime != null -> "ساعت: ${toFa(sessionTime)}"
        else -> "ساعت: —"
    }
    return buildString {
        appendLine("کلاس: ${classroom.name}${if (classroom.classCode.isNotBlank()) " (کد ${classroom.classCode})" else ""}")
        appendLine("$weekday ${Jalali.faJalali(date)}")
        appendLine(hourText)
        appendLine("غایبین:")
        absent.forEach { appendLine("• $it") }
        if (state.teacherName.isNotBlank()) append("استاد: ${state.teacherName}")
    }.trim()
}

@Composable
private fun TransferAttendanceDialog(
    state: TeacherState,
    sourceClassroom: ClassRoom,
    sourceSessionId: String,
    sourceDate: String,
    onDismiss: () -> Unit,
    onTransfer: (ClassRoom, ClassSession) -> Unit
) {
    val targets = state.classes.flatMap { classroom ->
        classroom.sessions.map { classroom to it }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتقال حضور") },
        text = {
            if (targets.isEmpty()) {
                Text("ابتدا برای کلاس مقصد یک جلسه بسازید.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(targets, key = { it.first.id + it.second.id }) { pair ->
                        val selected = pair.first.id == sourceClassroom.id && pair.second.id == sourceSessionId && pair.second.date == sourceDate
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !selected) { onTransfer(pair.first, pair.second) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(pair.first.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${pair.second.title} • ${Jalali.faJalali(pair.second.date)}${if (selected) " • جلسه فعلی" else ""}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

private fun attendanceDir(context: Context): File = File(context.filesDir, "attendance").apply { mkdirs() }

private fun saveAttendanceBitmap(context: Context, bitmap: Bitmap, studentId: String): String? {
    return try {
        val file = File(attendanceDir(context), "doc-${studentId}-${uid()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        file.absolutePath
    } catch (e: Exception) {
        null
    }
}

private fun copyUriToAttendanceFile(context: Context, uri: Uri, studentId: String): String? {
    return try {
        val file = File(attendanceDir(context), "doc-${studentId}-${uid()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        if (file.exists() && file.length() > 0) file.absolutePath else null
    } catch (e: Exception) {
        null
    }
}

private fun openAttendanceDocument(context: Context, path: String) {
    try {
        val file = File(path)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        ToastHelper.show(context, "امکان نمایش سند نیست")
    }
}

private object ToastHelper {
    fun show(context: Context, text: String) {
        android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
    }
}
