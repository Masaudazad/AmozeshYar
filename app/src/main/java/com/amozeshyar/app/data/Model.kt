package com.amozeshyar.app.data

import com.amozeshyar.app.util.Jalali
import java.util.UUID

data class Student(
    val id: String = "",
    val name: String = "",
    val code: String = "",
    val phone: String = "",
    val note: String = "",
    val photoPath: String = "",
    val starLevel: Int = 0,
    val leaves: MutableList<StudentLeave> = mutableListOf()
)

data class StudentLeave(
    val id: String = "",
    val fromDate: String = "",
    val toDate: String = "",
    val type: String = "مرخصی استحقاقی",
    val note: String = "",
    val certificateImage: String = "",
    val createdAt: String = ""
)

data class Exam(
    val id: String = "",
    val title: String = "",
    val max: Double = 20.0,
    val date: String = "",
    val term: String = "term1"
)

data class Behavior(
    val id: String = "",
    val studentId: String = "",
    val kind: String = "positive",
    val title: String = "",
    val points: Int = 0,
    val note: String = "",
    val date: String = "",
    val time: String = ""
)

data class AttendanceRecord(
    val studentId: String = "",
    val status: String = "present",
    val date: String = "",
    val sessionId: String = "",
    val note: String = "",
    val documentPath: String = ""
)

data class ClassSession(
    val id: String = "",
    val title: String = "",
    val date: String = "",
    val time: String = "",
    val note: String = "",
    val createdAt: Long = 0L
)

data class StudentGroup(
    val id: String = "",
    val name: String = "",
    val leaderId: String = "",
    val memberIds: MutableList<String> = mutableListOf(),
    val topics: MutableList<GroupTopic> = mutableListOf(),
    val reward: Int = 0,
    val penalty: Int = 0,
    val note: String = ""
)

data class GroupTopic(
    val id: String = "",
    val title: String = "",
    val done: Boolean = false
)

data class TardinessRecord(
    val id: String = "",
    val studentId: String = "",
    val date: String = "",
    val minutesLate: Int = 0,
    val penalty: Double = 0.0
)

data class TrafficEvent(
    val id: String = "",
    val studentId: String = "",
    val date: String = "",
    val outTime: String = "",
    val inTime: String = "",
    val note: String = "",
    val createdAt: Long = 0L
)

data class ScheduleSlot(
    val id: String = "",
    val day: Int = 0,
    val slot: Int = 1,
    val start: String = "08:00",
    val end: String = "09:30",
    val title: String = "",
    val room: String = "",
    val pattern: String = "all",
    val length: String = "single",
    val classId: String = ""
)

data class WeeklySchedule(
    var hoursCount: Int = 8,
    val rows: MutableList<ScheduleSlot> = mutableListOf()
)

data class School(
    val id: String = "",
    val name: String = "",
    val icon: String = "🏫",
    val classes: MutableList<ClassRoom> = mutableListOf()
)

data class ClassRoom(
    val id: String = "",
    val name: String = "",
    val subject: String = "",
    val grade: String = "",
    val teacherName: String = "",
    val icon: String = "📚",
    val classCode: String = "",
    val schoolId: String = "",
    val students: MutableList<Student> = mutableListOf(),
    val exams: MutableList<Exam> = mutableListOf(),
    val grades: MutableMap<String, MutableMap<String, Double>> = mutableMapOf(),
    val behaviors: MutableList<Behavior> = mutableListOf(),
    val attendance: MutableList<AttendanceRecord> = mutableListOf(),
    val sessions: MutableList<ClassSession> = mutableListOf(),
    val groups: MutableList<StudentGroup> = mutableListOf(),
    val tardiness: MutableList<TardinessRecord> = mutableListOf(),
    val traffic: MutableList<TrafficEvent> = mutableListOf(),
    val positives: MutableMap<String, MutableMap<String, Int>> = mutableMapOf(),
    val continuousModes: MutableMap<String, MutableMap<String, String>> = mutableMapOf(),
    val continuousManuals: MutableMap<String, MutableMap<String, Double>> = mutableMapOf(),
    val term1FinalScores: MutableMap<String, Double> = mutableMapOf(),
    val term2FinalScores: MutableMap<String, Double> = mutableMapOf(),
    val term1Locked: Boolean = false,
    val term2Locked: Boolean = false,
    val weeklySchedule: WeeklySchedule = WeeklySchedule(),
    val weeklyUnits: Int = 1,
    val baseDate: String = "",
    var activeTerm: String = "term1",
    val createdAt: Long = 0L
)

data class Appointment(
    val id: String = "",
    val title: String = "",
    val note: String = "",
    val date: String = "",
    val time: String = "10:00",
    val createdBy: String = "",
    val target: String = "both",
    val status: String = "pending",
    val updatedAt: Long = 0L,
    val deleted: Boolean = false
)

data class TeacherSummary(
    val id: String = "",
    val name: String = "",
    val subject: String = "",
    val phone: String = "",
    val note: String = "",
    val classesCount: Int = 0,
    val studentsCount: Int = 0,
    val lastActive: Long = 0L
)

data class TeacherState(
    var teacherName: String = "",
    var schoolName: String = "",
    var teacherPhotoPath: String = "",
    val schools: MutableList<School> = mutableListOf(),
    val classes: MutableList<ClassRoom> = mutableListOf(),
    val schedule: MutableList<ScheduleSlot> = mutableListOf(),
    val appointments: MutableList<Appointment> = mutableListOf(),
    var connectCode: String = "",
    var lastSync: Long = 0L
)

data class ImportedTeacher(
    val id: String = "",
    val teacherName: String = "",
    val schoolName: String = "",
    val importedAt: Long = 0L,
    val sourceFile: String = "",
    val classes: MutableList<ClassRoom> = mutableListOf()
)

data class IssuedTeacherCode(
    val code: String = "",
    val teacherDeviceId: String = "",
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L
)

data class ManagerState(
    var managerName: String = "",
    var schoolName: String = "",
    val teachers: MutableList<TeacherSummary> = mutableListOf(),
    val appointments: MutableList<Appointment> = mutableListOf(),
    val imports: MutableList<ImportedTeacher> = mutableListOf(),
    var connectCode: String = "",
    var lastSync: Long = 0L,
    var teacherQuotaLimit: Int = 15,
    var teacherQuotaUsed: Int = 0,
    val issuedTeacherCodes: MutableList<IssuedTeacherCode> = mutableListOf()
)

fun uid(): String = UUID.randomUUID().toString().replace("-", "").take(12)

val WEEK_DAYS = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

fun attendanceLabel(status: String): String = when (status) {
    "absent" -> "غایب"
    "late" -> "تأخیر"
    "excused" -> "مرخصی"
    else -> "حاضر"
}

fun statusLabel(status: String): String = when (status) {
    "accepted" -> "تأییدشده"
    "declined" -> "ردشده"
    else -> "در انتظار"
}

fun TeacherState.ensureSchools() {
    val fallbackName = schoolName.trim().ifBlank { "آموزشگاه من" }
    if (schools.isEmpty()) {
        schools.add(School(id = uid(), name = fallbackName, icon = "🏫"))
    }
    for (index in schools.indices) {
        val school = schools[index]
        val id = school.id.ifBlank { uid() }
        val name = school.name.trim().ifBlank { if (index == 0) fallbackName else "آموزشگاه ${index + 1}" }
        schools[index] = school.copy(id = id, name = name, icon = school.icon.ifBlank { "🏫" })
    }
    val firstId = schools.first().id
    val ids = schools.map { it.id }.toSet()
    for (index in classes.indices) {
        val classroom = classes[index]
        if (classroom.schoolId.isBlank() || classroom.schoolId !in ids) {
            classes[index] = classroom.copy(schoolId = firstId)
        }
    }
    if (schoolName.isBlank()) schoolName = schools.first().name
}

fun School.classesIn(state: TeacherState): List<ClassRoom> = state.classes.filter { it.schoolId == id }

fun TeacherState.schoolOf(classroom: ClassRoom): School? = schools.find { it.id == classroom.schoolId }

fun schedulePatternMatches(slot: ScheduleSlot, dateIso: String): Boolean {
    val dayOfMonth = Jalali.isoToJalali(dateIso)?.getOrNull(2) ?: return true
    val even = dayOfMonth % 2 == 0
    return when (slot.pattern) {
        "even" -> even
        "odd" -> !even
        "monthly" -> dayOfMonth <= 7
        else -> true
    }
}

fun trafficDurationMinutes(outTime: String, inTime: String?, fallbackNow: String? = null): Int {
    val start = minutesOfDay(outTime) ?: return 0
    val end = minutesOfDay(inTime.orEmpty()) ?: minutesOfDay(fallbackNow.orEmpty()) ?: return 0
    return (end - start).coerceAtLeast(0)
}

fun trafficPenalty(minutes: Int): Double {
    if (minutes <= 7) return 0.0
    val steps = ((minutes - 8) / 3) + 1
    return steps * 0.25
}

fun minutesOfDay(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

fun TeacherState.currentClassIds(dateIso: String, nowTime: String): Set<String> {
    val day = Jalali.weekdayIndex(dateIso) ?: return emptySet()
    val now = minutesOfDay(nowTime) ?: return emptySet()
    return classes.filter { classroom ->
        classroom.weeklySchedule.rows.any { row ->
            row.day == day &&
                schedulePatternMatches(row, dateIso) &&
                minutesOfDay(row.start)?.let { now >= it } == true &&
                minutesOfDay(row.end)?.let { now <= it } == true
        }
    }.map { it.id }.toSet()
}

fun TeacherState.upcomingClassIds(dateIso: String, nowTime: String, withinMinutes: Int = 10): Set<String> {
    val day = Jalali.weekdayIndex(dateIso) ?: return emptySet()
    val now = minutesOfDay(nowTime) ?: return emptySet()
    val current = currentClassIds(dateIso, nowTime)
    return classes.filter { classroom ->
        classroom.id !in current &&
        classroom.weeklySchedule.rows.any { row ->
            val start = minutesOfDay(row.start) ?: return@any false
            row.day == day && schedulePatternMatches(row, dateIso) && start > now && (start - now) <= withinMinutes
        }
    }.map { it.id }.toSet()
}


fun normalizeTerm(term: String): String = if (term == "term2") "term2" else "term1"

fun ClassRoom.examsForTerm(term: String): List<Exam> {
    val key = normalizeTerm(term)
    return exams.filter { normalizeTerm(it.term) == key }
}

fun ClassRoom.isTermLocked(term: String): Boolean {
    return if (normalizeTerm(term) == "term2") term2Locked else term1Locked
}

fun ClassRoom.finalScoresForTerm(term: String): MutableMap<String, Double> {
    return if (normalizeTerm(term) == "term2") term2FinalScores else term1FinalScores
}

fun ClassRoom.positivesFor(studentId: String, term: String): Int {
    return positives[studentId]?.get(normalizeTerm(term)) ?: 0
}

fun ClassRoom.changePositives(studentId: String, term: String, delta: Int) {
    val key = normalizeTerm(term)
    val byTerm = positives.getOrPut(studentId) { mutableMapOf() }
    val next = (byTerm[key] ?: 0) + delta
    if (next == 0) byTerm.remove(key) else byTerm[key] = next
    if (byTerm.isEmpty()) positives.remove(studentId)
}

fun ClassRoom.continuousMode(studentId: String, term: String): String {
    return continuousModes[studentId]?.get(normalizeTerm(term)) ?: "auto"
}

fun ClassRoom.setContinuousMode(studentId: String, term: String, mode: String) {
    val key = normalizeTerm(term)
    val byTerm = continuousModes.getOrPut(studentId) { mutableMapOf() }
    if (mode == "manual") byTerm[key] = "manual" else byTerm.remove(key)
    if (byTerm.isEmpty()) continuousModes.remove(studentId)
}

fun ClassRoom.continuousManualScore(studentId: String, term: String): Double? {
    return continuousManuals[studentId]?.get(normalizeTerm(term))
}

fun ClassRoom.setContinuousManualScore(studentId: String, term: String, score: Double?) {
    val key = normalizeTerm(term)
    val byTerm = continuousManuals.getOrPut(studentId) { mutableMapOf() }
    if (score == null) byTerm.remove(key) else byTerm[key] = score.coerceIn(0.0, 20.0)
    if (byTerm.isEmpty()) continuousManuals.remove(studentId)
}

fun examEquivalent20(raw: Double, max: Double): Double {
    return (raw / max.coerceAtLeast(1.0)) * 20.0
}

fun roundToQuarter(value: Double): Double {
    val clamped = value.coerceIn(0.0, 20.0)
    return (kotlin.math.round(clamped * 4.0) / 4.0).coerceIn(0.0, 20.0)
}

fun formatScore2(value: Double?): String {
    if (value == null) return "—"
    return String.format(java.util.Locale.US, "%.2f", value)
}

data class ContinuousScore(
    val average20: Double?,
    val positives: Int,
    val score: Double?,
    val examCount: Int,
    val autoScore: Double?,
    val manualScore: Double?,
    val mode: String = "auto",
    val behaviorDeduction: Double = 0.0,
    val absenceDeduction: Double = 0.0,
    val absenceCount: Int = 0,
    val countedAbsences: Int = 0
)

fun defaultAcademicBaseDate(todayIso: String = Jalali.todayIso()): String {
    val today = Jalali.isoToJalali(todayIso) ?: return Jalali.jalaliToIso(1403, 7, 1)
    val jy = today[0]
    val baseYear = if (today[1] >= 7) jy else jy - 1
    return Jalali.jalaliToIso(baseYear, 7, 1)
}

fun ClassRoom.resolvedBaseDate(): String = baseDate.ifBlank { defaultAcademicBaseDate() }

fun ClassRoom.termDateRange(term: String): Pair<String, String> {
    val key = normalizeTerm(term)
    val base = resolvedBaseDate()
    val baseJ = Jalali.isoToJalali(base) ?: return base to base
    val baseYear = baseJ[0]
    return if (key == "term1") {
        base to Jalali.jalaliToIso(baseYear, 10, Jalali.monthDays(baseYear, 10))
    } else {
        Jalali.jalaliToIso(baseYear, 11, 1) to Jalali.jalaliToIso(baseYear + 1, 6, 31)
    }
}

fun ClassRoom.continuousFor(studentId: String, term: String): ContinuousScore {
    val values = examsForTerm(term).mapNotNull { exam ->
        grades[exam.id]?.get(studentId)?.let { examEquivalent20(it, exam.max) }
    }
    val positiveCount = positivesFor(studentId, term)
    val average = values.takeIf { it.isNotEmpty() }?.let { roundToQuarter(it.average()) }
    val (from, to) = termDateRange(term)
    val behaviorDeduction = behaviors.count { it.studentId == studentId && it.kind == "negative" && it.date >= from && it.date <= to } * 0.25
    val absenceCount = attendance.count { it.studentId == studentId && it.status == "absent" && it.date >= from && it.date <= to }
    val countedAbsences = (absenceCount - 3).coerceAtLeast(0)
    val absenceDeduction = countedAbsences * 0.25
    val auto = if (average == null && positiveCount == 0 && behaviorDeduction == 0.0 && absenceDeduction == 0.0) {
        null
    } else {
        roundToQuarter(((average ?: 0.0) + positiveCount * 0.25 - behaviorDeduction - absenceDeduction).coerceIn(0.0, 20.0))
    }
    val mode = continuousMode(studentId, term)
    val manual = continuousManualScore(studentId, term)?.let { roundToQuarter(it) }
    val score = if (mode == "manual") manual else auto
    return ContinuousScore(average, positiveCount, score, values.size, auto, manual, mode, behaviorDeduction, absenceDeduction, absenceCount, countedAbsences)
}
