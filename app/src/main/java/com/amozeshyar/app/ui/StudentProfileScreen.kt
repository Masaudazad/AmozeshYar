package com.amozeshyar.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.PhotoStore
import com.amozeshyar.app.data.Student
import com.amozeshyar.app.data.StudentLeave
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.examEquivalent20
import com.amozeshyar.app.data.formatScore2
import com.amozeshyar.app.data.roundToQuarter
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.util.Jalali
import com.amozeshyar.app.util.toFa
import kotlin.math.max
import kotlin.math.roundToInt

private val StarGold = Color(0xFFFFC107)

@Composable
fun StudentProfileScreen(
    store: JsonStore<TeacherState>,
    classroom: ClassRoom,
    studentId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state = store.value
    val currentClass = state.classes.find { it.id == classroom.id }
    val student = currentClass?.students?.find { it.id == studentId }
    if (currentClass == null || student == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("پرونده فراگیر پیدا نشد")
                Spacer(Modifier.height(8.dp))
                Button(onClick = onBack) { Text("بازگشت") }
            }
        }
        return
    }
    val school = state.schools.find { it.id == currentClass.schoolId }
    var showEdit by remember { mutableStateOf(false) }
    var editingLeave by remember { mutableStateOf<StudentLeave?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var deletingLeave by remember { mutableStateOf<StudentLeave?>(null) }
    var viewingCertificate by remember { mutableStateOf<String?>(null) }
    var confirmDeletePhoto by remember { mutableStateOf(false) }
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) cropSource = bitmap
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bitmap = PhotoStore.loadBitmap(context, uri)
            if (bitmap != null) cropSource = bitmap
        }
    }

    fun updateStudent(block: (Student) -> Student) {
        store.update { s ->
            val cc = s.classes.find { it.id == classroom.id } ?: return@update
            val index = cc.students.indexOfFirst { it.id == studentId }
            if (index >= 0) cc.students[index] = block(cc.students[index])
        }
    }

    fun setStar(level: Int) = updateStudent { it.copy(starLevel = level.coerceIn(0, 3)) }

    fun saveLeave(leave: StudentLeave) {
        updateStudent { current ->
            val leaves = current.leaves.toMutableList()
            val index = leaves.indexOfFirst { it.id == leave.id }
            if (index >= 0) leaves[index] = leave else leaves.add(leave)
            current.copy(leaves = leaves)
        }
        showLeaveDialog = false
        editingLeave = null
    }

    fun removeLeave(id: String) {
        updateStudent { current ->
            current.copy(leaves = current.leaves.filterNot { it.id == id }.toMutableList())
        }
        deletingLeave = null
    }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت")
                }
                Text(
                    "پرونده فراگیر",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش فراگیر")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Avatar(student.name, 96.dp, student.photoPath)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            student.name.ifBlank { "بدون نام" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        StudentStars(student.starLevel, size = 26)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (student.code.isBlank()) "⚠ بدون کد" else "کد فراگیر: ${toFa(student.code)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (student.code.isBlank()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            listOf(currentClass.name, school?.name.orEmpty()).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { gallery.launch("image/*") }) {
                                Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تغییر عکس")
                            }
                            OutlinedButton(onClick = { camera.launch(null) }) {
                                Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("دوربین")
                            }
                            if (student.photoPath.isNotBlank()) {
                                TextButton(onClick = { confirmDeletePhoto = true }) {
                                    Icon(Icons.Filled.Delete, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف عکس", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("درجه‌بندی ستاره", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentStars(student.starLevel, size = 32, onClick = ::setStar)
                            TextButton(onClick = { setStar(0) }) { Text("بدون ستاره") }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..3).forEach { level ->
                                val selected = student.starLevel == level
                                if (selected) {
                                    Button(onClick = { setStar(level) }) { Text("$level ستاره") }
                                } else {
                                    OutlinedButton(onClick = { setStar(level) }) { Text("$level ستاره") }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val records = currentClass.attendance.filter { it.studentId == student.id }
                val absences = records.count { it.status == "absent" }
                val lates = records.count { it.status == "late" }
                val scores = currentClass.exams.mapNotNull { exam ->
                    currentClass.grades[exam.id]?.get(student.id)?.let { examEquivalent20(it, exam.max) }
                }
                val average = if (scores.isEmpty()) null else roundToQuarter(scores.average())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryBox("غیبت", toFa(absences), Modifier.weight(1f))
                    SummaryBox("تأخیر", toFa(lates), Modifier.weight(1f))
                    SummaryBox("میانگین از ۲۰", average?.let { toFa(formatScore2(it)) } ?: "—", Modifier.weight(1f))
                }
            }

            item {
                val examScores = currentClass.exams
                    .sortedByDescending { it.date }
                    .mapNotNull { exam ->
                        val raw = currentClass.grades[exam.id]?.get(student.id) ?: return@mapNotNull null
                        Triple(exam, raw, examEquivalent20(raw, exam.max))
                    }
                if (examScores.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("نمرات آزمون‌ها", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            examScores.forEach { (exam, raw, equivalent) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(exam.title, fontWeight = FontWeight.Medium)
                                        Text(
                                            scoreEquivalentText(raw, exam.max),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        toFa(formatNumber(equivalent)) + " از ۲۰",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2563EB)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "مرخصی‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            editingLeave = null
                            showLeaveDialog = true
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ثبت مرخصی جدید")
                    }
                }
            }

            if (student.leaves.isEmpty()) {
                item {
                    EmptyState("🗓️", "مرخصی ثبت نشده", "برای این فراگیر هنوز مرخصی و گواهی ثبت نشده است.")
                }
            } else {
                items(student.leaves, key = { it.id }) { leave ->
                    LeaveCard(
                        leave = leave,
                        onViewCertificate = { viewingCertificate = leave.certificateImage },
                        onEdit = {
                            editingLeave = leave
                            showLeaveDialog = true
                        },
                        onDelete = { deletingLeave = leave }
                    )
                }
            }
        }
    }

    if (showEdit) {
        StudentEditDialog(
            student = student,
            onDismiss = { showEdit = false },
            onSave = {
                updateStudent { current -> current.copy(name = it.name, code = it.code) }
                showEdit = false
            }
        )
    }

    if (showLeaveDialog) {
        LeaveDialog(
            existing = editingLeave,
            onDismiss = {
                showLeaveDialog = false
                editingLeave = null
            },
            onSave = ::saveLeave
        )
    }

    deletingLeave?.let { leave ->
        ConfirmDialog(
            title = "حذف مرخصی",
            message = "مرخصی ${leaveTitle(leave)} حذف شود؟",
            onConfirm = { removeLeave(leave.id) },
            onDismiss = { deletingLeave = null }
        )
    }

    if (confirmDeletePhoto) {
        ConfirmDialog(
            title = "حذف عکس",
            message = "عکس پروفایل این فراگیر حذف شود؟",
            onConfirm = {
                updateStudent { it.copy(photoPath = "") }
                confirmDeletePhoto = false
            },
            onDismiss = { confirmDeletePhoto = false }
        )
    }

    cropSource?.let { bitmap ->
        CropPhotoDialog(
            bitmap = bitmap,
            onDismiss = { cropSource = null },
            onCropped = { cropped ->
                val path = PhotoStore.saveBitmap(context, cropped, "student-$studentId")
                if (path != null) updateStudent { it.copy(photoPath = path) }
                cropSource = null
            }
        )
    }

    viewingCertificate?.let { path ->
        CertificateViewer(path = path, onDismiss = { viewingCertificate = null })
    }
}

@Composable
fun StudentStars(level: Int, size: Int = 14, onClick: ((Int) -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        (1..3).forEach { index ->
            val filled = index <= level
            Icon(
                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = "$index ستاره",
                tint = if (filled) StarGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(size.dp)
                    .then(if (onClick != null) Modifier.clickable { onClick(index) } else Modifier)
            )
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LeaveCard(
    leave: StudentLeave,
    onViewCertificate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val certificate = remember(leave.certificateImage) { PhotoStore.decodeFile(leave.certificateImage) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(leaveTitle(leave), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        listOf(leave.type.ifBlank { "مرخصی" }, leaveStatus(leave)).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "ویرایش") }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
            if (leave.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(leave.note, style = MaterialTheme.typography.bodyMedium)
            }
            if (certificate != null) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = certificate.asImageBitmap(),
                        contentDescription = "گواهی مرخصی",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onViewCertificate)
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(onClick = onViewCertificate) {
                        Icon(Icons.Filled.Image, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاهده گواهی")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentEditDialog(student: Student, onDismiss: () -> Unit, onSave: (Student) -> Unit) {
    var name by remember { mutableStateOf(student.name) }
    var code by remember { mutableStateOf(student.code) }
    FormDialog(
        title = "ویرایش فراگیر",
        confirmEnabled = name.trim().isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = { onSave(student.copy(name = name.trim(), code = code.trim())) }
    ) {
        AppTextField(name, { name = it }, "نام و نام خانوادگی")
        Spacer(Modifier.height(10.dp))
        AppTextField(code, { code = it }, "کد فراگیر")
    }
}

@Composable
private fun LeaveDialog(
    existing: StudentLeave?,
    onDismiss: () -> Unit,
    onSave: (StudentLeave) -> Unit
) {
    val context = LocalContext.current
    val presets = listOf("مرخصی استحقاقی", "مرخصی استعلاجی", "سایر")
    var fromDate by remember { mutableStateOf(existing?.fromDate.orEmpty()) }
    var toDate by remember { mutableStateOf(existing?.toDate.orEmpty()) }
    var typeChoice by remember {
        mutableStateOf(existing?.type?.takeIf { it in presets } ?: if (existing == null) presets.first() else "سایر")
    }
    var customType by remember {
        mutableStateOf(existing?.type?.takeIf { it !in presets }.orEmpty())
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var certificate by remember { mutableStateOf(existing?.certificateImage.orEmpty()) }
    var viewing by remember { mutableStateOf(false) }

    fun storeBitmap(bitmap: Bitmap) {
        val path = PhotoStore.saveBitmap(context, bitmap, "leave-${existing?.id ?: uid()}")
        if (path != null) certificate = path
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) storeBitmap(bitmap)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) PhotoStore.loadBitmap(context, uri)?.let(::storeBitmap)
    }

    val type = if (typeChoice == "سایر") customType.trim().ifBlank { "سایر" } else typeChoice
    FormDialog(
        title = if (existing == null) "ثبت مرخصی جدید" else "ویرایش مرخصی",
        confirmEnabled = fromDate.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: StudentLeave(id = uid(), createdAt = System.currentTimeMillis().toString())
            onSave(
                base.copy(
                    fromDate = fromDate,
                    toDate = toDate,
                    type = type,
                    note = note.trim(),
                    certificateImage = certificate
                )
            )
        }
    ) {
        JalaliDateField("تاریخ شروع", fromDate, { fromDate = it })
        Spacer(Modifier.height(10.dp))
        JalaliDateField("تاریخ پایان (اختیاری)", toDate, { toDate = it })
        if (toDate.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { toDate = "" }) { Text("یک‌روزه") }
            }
        }
        Spacer(Modifier.height(8.dp))
        DropdownSelector(
            label = "نوع مرخصی",
            options = presets,
            selected = typeChoice,
            display = { it },
            onSelect = { typeChoice = it }
        )
        if (typeChoice == "سایر") {
            Spacer(Modifier.height(10.dp))
            AppTextField(customType, { customType = it }, "نوع مرخصی (قابل ویرایش)")
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(note, { note = it }, "توضیحات", singleLine = false)
        Spacer(Modifier.height(12.dp))
        Text("گواهی / مدرک", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val certificateBitmap = remember(certificate) { PhotoStore.decodeFile(certificate) }
        if (certificateBitmap != null) {
            Image(
                bitmap = certificateBitmap.asImageBitmap(),
                contentDescription = "گواهی",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { viewing = true }
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { gallery.launch("image/*") }) {
                Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (certificate.isBlank()) "انتخاب از گالری" else "جایگزینی از گالری")
            }
            OutlinedButton(onClick = { camera.launch(null) }) {
                Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (certificate.isBlank()) "گرفتن عکس" else "جایگزینی با دوربین")
            }
            if (certificate.isNotBlank() && certificateBitmap != null) {
                OutlinedButton(onClick = { viewing = true }) {
                    Icon(Icons.Filled.Image, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مشاهده")
                }
                TextButton(onClick = { certificate = "" }) {
                    Text("حذف گواهی", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (viewing) {
        CertificateViewer(certificate) { viewing = false }
    }
}

@Composable
private fun CertificateViewer(path: String, onDismiss: () -> Unit) {
    val bitmap = remember(path) { PhotoStore.decodeFile(path) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "گواهی تمام‌صفحه",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
            } else {
                Text("تصویر گواهی پیدا نشد", color = Color.White)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color.White)
            }
        }
    }
}

@Composable
fun CropPhotoDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onCropped: (Bitmap) -> Unit
) {
    val density = LocalDensity.current
    val viewportPx = with(density) { 280.dp.toPx() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("برش عکس", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .size(280.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectDragGestures { _, dragAmount ->
                                offset += dragAmount
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "پیش‌نمایش برش",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("بزرگ‌نمایی", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..4f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                }
                Text("با کشیدن انگشت، کادر عکس را جابه‌جا کنید.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("انصراف") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onCropped(cropBitmap(bitmap, zoom, offset, viewportPx))
                    }) { Text("برش و ذخیره") }
                }
            }
        }
    }
}

private fun cropBitmap(bitmap: Bitmap, zoom: Float, offset: Offset, viewportPx: Float): Bitmap {
    val baseScale = max(viewportPx / bitmap.width, viewportPx / bitmap.height)
    val effectiveScale = baseScale * zoom
    val sideInSource = (viewportPx / effectiveScale).coerceAtMost(minOf(bitmap.width, bitmap.height).toFloat())
    val centerX = bitmap.width / 2f - offset.x / effectiveScale
    val centerY = bitmap.height / 2f - offset.y / effectiveScale
    val left = (centerX - sideInSource / 2f).coerceIn(0f, bitmap.width - sideInSource)
    val top = (centerY - sideInSource / 2f).coerceIn(0f, bitmap.height - sideInSource)
    val side = sideInSource.roundToInt().coerceAtLeast(1)
    val safeLeft = left.roundToInt().coerceIn(0, bitmap.width - side)
    val safeTop = top.roundToInt().coerceIn(0, bitmap.height - side)
    val cropped = Bitmap.createBitmap(bitmap, safeLeft, safeTop, side, side)
    return Bitmap.createScaledBitmap(cropped, 600, 600, true)
}

private fun leaveTitle(leave: StudentLeave): String {
    val from = leave.fromDate.takeIf { it.isNotBlank() }?.let { Jalali.faJalali(it) } ?: "بدون تاریخ"
    val to = leave.toDate.takeIf { it.isNotBlank() }?.let { Jalali.faJalali(it) }
    return if (to.isNullOrBlank() || to == from) from else "$from تا $to"
}

private fun leaveStatus(leave: StudentLeave): String {
    val today = Jalali.todayIso()
    val to = leave.toDate.ifBlank { leave.fromDate }
    return when {
        leave.fromDate.isBlank() -> "بدون تاریخ"
        today < leave.fromDate -> "در انتظار"
        today > to -> "پایان‌یافته"
        else -> "در جریان"
    }
}
