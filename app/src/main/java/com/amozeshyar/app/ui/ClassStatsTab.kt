package com.amozeshyar.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.Exam
import com.amozeshyar.app.data.Student
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.examEquivalent20
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.util.toFa

data class StudentAverage(
    val student: Student,
    val average: Double?,
    val count: Int,
    val rank: Int
)

data class ClassStats(
    val scopeTitle: String,
    val students: List<StudentAverage>,
    val classAverage: Double?,
    val passed: Int,
    val failed: Int,
    val totalScores: Int
)

fun computeClassStats(classroom: ClassRoom, examId: String?): ClassStats {
    val exams = if (examId.isNullOrBlank()) classroom.exams else classroom.exams.filter { it.id == examId }
    val raw = classroom.students.map { student ->
        val values = exams.mapNotNull { exam ->
            val score = classroom.grades[exam.id]?.get(student.id) ?: return@mapNotNull null
            examEquivalent20(score, exam.max)
        }
        Triple(student, if (values.isEmpty()) null else values.average(), values.size)
    }
    val sorted = raw.sortedWith(compareByDescending<Triple<Student, Double?, Int>> { it.second ?: -1.0 }.thenBy { it.first.name })
    var lastAverage = Double.NaN
    var lastRank = 0
    val ranked = sorted.mapIndexed { index, item ->
        val average = item.second
        if (average != null && average != lastAverage) {
            lastAverage = average
            lastRank = index + 1
        }
        StudentAverage(item.first, average, item.third, if (average != null) lastRank else 0)
    }
    val averages = ranked.mapNotNull { it.average }
    val classAverage = averages.takeIf { it.isNotEmpty() }?.let { com.amozeshyar.app.data.roundToQuarter(it.average()) }
    val passed = ranked.count { it.average != null && it.average >= 10.0 }
    val failed = ranked.count { it.average != null && it.average < 10.0 }
    val scopeTitle = if (examId.isNullOrBlank()) {
        "همه آزمون‌ها"
    } else {
        classroom.exams.find { it.id == examId }?.title ?: "آزمون"
    }
    return ClassStats(scopeTitle, ranked, classAverage, passed, failed, averages.size)
}

fun examRowsForStudent(classroom: ClassRoom, studentId: String, examId: String?): List<ExamReportRow> {
    val exams = if (examId.isNullOrBlank()) classroom.exams else classroom.exams.filter { it.id == examId }
    return exams.map { exam ->
        val score = classroom.grades[exam.id]?.get(studentId)
        val normalized = score?.let { examEquivalent20(it, exam.max) }
        val classValues = classroom.students.mapNotNull { st ->
            classroom.grades[exam.id]?.get(st.id)?.let { examEquivalent20(it, exam.max) }
        }
        val classAverage = classValues.takeIf { it.isNotEmpty() }?.average()
        val rank = if (normalized == null) 0 else {
            classroom.students.mapNotNull { st ->
                classroom.grades[exam.id]?.get(st.id)?.let { examEquivalent20(it, exam.max) }
            }.sortedDescending().indexOfFirst { it <= normalized + 0.0001 } + 1
        }
        ExamReportRow(
            examTitle = exam.title,
            score = normalized,
            classAverage = classAverage,
            rank = rank,
            passed = (normalized ?: 0.0) >= 10.0,
            rawScore = score,
            max = exam.max
        )
    }
}

fun classReportData(
    classroom: ClassRoom,
    state: TeacherState,
    examId: String?,
    stats: ClassStats
): ClassReportData {
    val rows = stats.students.filter { it.average != null }.map {
        ClassReportRow(it.student.name, it.average, it.rank)
    }
    return ClassReportData(
        className = classroom.name,
        classCode = classroom.classCode,
        schoolName = state.schoolName,
        teacherName = state.teacherName,
        scopeTitle = stats.scopeTitle,
        classAverage = stats.classAverage,
        rows = rows
    )
}

fun studentReportData(
    classroom: ClassRoom,
    state: TeacherState,
    studentStat: StudentAverage,
    examId: String?
): ClassReportData {
    return ClassReportData(
        className = classroom.name,
        classCode = classroom.classCode,
        schoolName = state.schoolName,
        teacherName = state.teacherName,
        scopeTitle = if (examId.isNullOrBlank()) "همه آزمون‌ها" else classroom.exams.find { it.id == examId }?.title ?: "آزمون",
        classAverage = null,
        rows = emptyList(),
        singleStudentName = studentStat.student.name,
        singleStudentAverage = studentStat.average,
        singleStudentRank = studentStat.rank,
        examRows = examRowsForStudent(classroom, studentStat.student.id, examId)
    )
}

fun classReportText(classroom: ClassRoom, state: TeacherState, stats: ClassStats): String {
    val sb = StringBuilder()
    sb.appendLine("گزارش کلاس ${classroom.name}")
    if (classroom.classCode.isNotBlank()) sb.appendLine("کد کلاس: ${classroom.classCode}")
    sb.appendLine("محدوده: ${stats.scopeTitle}")
    sb.appendLine("میانگین کلاس: ${stats.classAverage?.let { formatNumber(it) } ?: "—"}")
    sb.appendLine("تعداد دارای نمره: ${toFa(stats.totalScores)}")
    sb.appendLine()
    stats.students.filter { it.average != null }.forEach { row ->
        sb.appendLine("${toFa(row.rank)}. ${row.student.name} — ${formatNumber(row.average ?: 0.0)}")
    }
    if (state.teacherName.isNotBlank()) sb.appendLine().append("استاد: ${state.teacherName}")
    return sb.toString()
}

fun formatNumber(value: Double): String {
    return com.amozeshyar.app.data.formatScore2(value)
}

fun scoreEquivalentText(raw: Double, max: Double): String {
    val safeMax = max.coerceAtLeast(1.0)
    val equivalent = examEquivalent20(raw, safeMax)
    return if (kotlin.math.abs(safeMax - 20.0) < 0.001) {
        "${toFa(formatNumber(raw))} از ۲۰"
    } else {
        "${toFa(formatNumber(raw))} از ${toFa(formatNumber(safeMax))} (معادل ${toFa(formatNumber(equivalent))} از ۲۰)"
    }
}

@Composable
fun ClassStatsTab(store: com.amozeshyar.app.data.JsonStore<TeacherState>, classroom: ClassRoom) {
    val context = LocalContext.current
    val state = store.value
    var selectedExamId by remember(classroom.exams.size) { mutableStateOf<String?>(null) }
    val stats = computeClassStats(classroom, selectedExamId)
    val scrolled = rememberScrollState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("محدوده گزارش", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.horizontalScroll(scrolled),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedExamId == null,
                            onClick = { selectedExamId = null },
                            label = { Text("همه آزمون‌ها") }
                        )
                        classroom.exams.forEach { exam ->
                            FilterChip(
                                selected = selectedExamId == exam.id,
                                onClick = { selectedExamId = exam.id },
                                label = { Text(exam.title) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("میانگین ${stats.classAverage?.let { toFa(formatNumber(it)) } ?: "—"}", Color(0xFF4F46E5))
                        Pill("${toFa(stats.totalScores)} دارای نمره", Color(0xFF0891B2))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { shareText(context, classReportText(classroom, state, stats)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("گزارش متنی")
                        }
                        Button(
                            onClick = {
                                val bitmap = ClassReportImage.renderClass(classReportData(classroom, state, selectedExamId, stats))
                                ClassReportImage.shareBitmap(context, bitmap, ClassReportImage.classFileName(classroom.name, stats.scopeTitle))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("گزارش تصویری")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("نمودار میانگین", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    StatsChart(stats)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stats.students.forEach { row ->
                            Text(
                                row.student.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(74.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("وضعیت قبولی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "قبول ${toFa(stats.passed)} • مردود ${toFa(stats.failed)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PieChart(stats.passed, stats.failed)
                }
            }
        }

        item {
            Text("رتبه‌بندی کلاس", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (stats.students.none { it.average != null }) {
            item { EmptyState("📊", "نمره‌ای ثبت نشده", "ابتدا از دفتر نمره، نمره آزمون‌ها را وارد کنید.") }
        } else {
            items(stats.students.filter { it.average != null }, key = { it.student.id }) { row ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(toFa(row.rank), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.student.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "میانگین ${toFa(formatNumber(row.average ?: 0.0))} • ${toFa(row.count)} آزمون",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(if ((row.average ?: 0.0) >= 10.0) "✓" else "✗", color = if ((row.average ?: 0.0) >= 10.0) Color(0xFF15803D) else Color(0xFFB91C1C))
                        IconButton(onClick = {
                            val bitmap = ClassReportImage.renderStudent(studentReportData(classroom, state, row, selectedExamId))
                            ClassReportImage.shareBitmap(context, bitmap, ClassReportImage.studentFileName(classroom.name, row.student.name))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "ارسال کارنامه")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsChart(stats: ClassStats) {
    val rows = stats.students.filter { it.average != null }
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            Text("داده‌ای برای نمودار نیست", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    Column {
        Row(
            Modifier.fillMaxWidth().height(170.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            rows.forEach { row ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(toFa(formatNumber(row.average ?: 0.0)), style = MaterialTheme.typography.labelSmall)
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height((((row.average ?: 0.0) / 20.0).coerceIn(0.0, 1.0) * 130).dp)
                            .background(
                                if ((row.average ?: 0.0) >= 10.0) Color(0xFF2563EB) else Color(0xFFDC2626),
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            )
                    )
                }
            }
        }
        val avg = stats.classAverage
        if (avg != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(2.dp).background(Color(0xFFF97316)))
                Text("  میانگین ${toFa(formatNumber(avg))}", color = Color(0xFFC2410C), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PieChart(passed: Int, failed: Int) {
    val total = (passed + failed).coerceAtLeast(1)
    Canvas(Modifier.size(72.dp)) {
        val stroke = size.minDimension * 0.22f
        drawArc(
            color = Color(0xFF15803D),
            startAngle = -90f,
            sweepAngle = 360f * (passed.toFloat() / total),
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            size = Size(size.width - stroke, size.height - stroke),
            topLeft = Offset(stroke / 2f, stroke / 2f)
        )
        if (failed > 0) {
            drawArc(
                color = Color(0xFFB91C1C),
                startAngle = -90f + 360f * (passed.toFloat() / total),
                sweepAngle = 360f * (failed.toFloat() / total),
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                size = Size(size.width - stroke, size.height - stroke),
                topLeft = Offset(stroke / 2f, stroke / 2f)
            )
        }
    }
}
