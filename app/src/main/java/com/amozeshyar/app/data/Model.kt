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
    val weeklySchedule: WeeklySchedule = WeeklySchedule(),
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
    val even = Jalali.isoToJalali(dateIso)?.getOrNull(2)?.let { it % 2 == 0 } ?: return true
    return when (slot.pattern) {
        "even" -> even
        "odd" -> !even
        else -> true
    }
}
