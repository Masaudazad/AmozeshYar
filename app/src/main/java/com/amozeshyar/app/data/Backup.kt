package com.amozeshyar.app.data

import android.content.Context
import android.util.Base64
import com.amozeshyar.app.util.Jalali
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File

data class TeacherBackup(
    val format: String = TeacherBackupIO.FORMAT,
    val version: Int = TeacherBackupIO.VERSION,
    val exportedAt: Long = 0L,
    val teacher: TeacherState = TeacherState()
)

object TeacherBackupIO {
    const val FORMAT = "amoozeshyar-teacher-backup"
    const val VERSION = 1

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(state: TeacherState): String {
        val snapshot = exportSnapshot(state)
        return gson.toJson(
            TeacherBackup(
                exportedAt = System.currentTimeMillis(),
                teacher = snapshot
            )
        )
    }

    fun decode(text: String): TeacherState? = decode(text, null)

    fun decode(text: String, context: Context?): TeacherState? {
        return try {
            val parsed = JsonParser.parseString(text)
            if (!parsed.isJsonObject) return null
            val root = unwrap(parsed.asJsonObject)
            val teacher = root.objectOrNull("teacher")
            val source = if (teacher != null && (teacher.has("schools") || teacher.has("classes"))) {
                teacher
            } else {
                root
            }
            val state = parseState(source).also { it.ensureSchools() }
            if (context != null) localizePhotos(context, state)
            state
        } catch (e: Exception) {
            null
        }
    }

    fun fileName(state: TeacherState): String {
        val name = state.teacherName.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "-")
            .trim('-')
            .ifBlank { "teacher" }
        return "amoozeshyar-$name-backup.json"
    }

    private fun exportSnapshot(state: TeacherState): TeacherState {
        val normalized = state.copy(
            schools = state.schools.toMutableList(),
            classes = state.classes.toMutableList()
        )
        normalized.ensureSchools()
        val exportedClasses = normalized.classes.map { exportedClass(it) }
        val schools = normalized.schools.map { school ->
            school.copy(
                icon = embedPhoto(school.icon),
                classes = exportedClasses.filter { it.schoolId == school.id }.toMutableList()
            )
        }.toMutableList()
        val orphan = exportedClasses.filter { item -> schools.none { s -> s.classes.any { it.id == item.id } } }
        if (orphan.isNotEmpty()) {
            val first = schools.first()
            schools[0] = first.copy(classes = (first.classes + orphan).toMutableList())
        }
        return normalized.copy(
            schools = schools,
            classes = mutableListOf(),
            teacherPhotoPath = embedPhoto(normalized.teacherPhotoPath)
        )
    }

    private fun exportedClass(classroom: ClassRoom): ClassRoom {
        return classroom.copy(
            icon = embedPhoto(classroom.icon),
            students = classroom.students.map { student ->
                student.copy(
                    photoPath = embedPhoto(student.photoPath),
                    leaves = student.leaves.map { leave ->
                        leave.copy(certificateImage = embedPhoto(leave.certificateImage))
                    }.toMutableList()
                )
            }.toMutableList()
        )
    }

    private fun embedPhoto(path: String): String {
        val value = path.trim()
        if (value.isBlank() || value.startsWith("data:")) return value
        val file = File(value)
        if (!file.exists() || !file.isFile) return value
        return runCatching {
            val bytes = file.readBytes()
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrDefault(value)
    }

    private fun localizePhotos(context: Context, state: TeacherState) {
        state.teacherPhotoPath = PhotoStore.import(context, state.teacherPhotoPath, "teacher")
        state.schools.forEachIndexed { index, school ->
            if (isPhotoValue(school.icon)) {
                val path = PhotoStore.import(context, school.icon, "school-${school.id.ifBlank { index.toString() }}")
                if (path.isNotBlank()) state.schools[index] = school.copy(icon = path)
            }
        }
        state.classes.forEachIndexed { classIndex, classroom ->
            var working = classroom
            if (isPhotoValue(classroom.icon)) {
                val path = PhotoStore.import(context, classroom.icon, "class-${classroom.id.ifBlank { classIndex.toString() }}")
                if (path.isNotBlank()) working = working.copy(icon = path)
            }
            working.students.forEachIndexed { index, student ->
                val path = PhotoStore.import(context, student.photoPath, "student-${student.id.ifBlank { index.toString() }}")
                val leaves = student.leaves.mapIndexed { leaveIndex, leave ->
                    val certificate = PhotoStore.import(
                        context,
                        leave.certificateImage,
                        "leave-${leave.id.ifBlank { "$index-$leaveIndex" }}"
                    )
                    leave.copy(certificateImage = certificate.ifBlank { leave.certificateImage })
                }.toMutableList()
                if (path.isNotBlank() || leaves != student.leaves) {
                    working.students[index] = student.copy(photoPath = path, leaves = leaves)
                }
            }
            state.classes[classIndex] = working
        }
    }

    private fun isPhotoValue(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.startsWith("data:") ||
            trimmed.startsWith("content://") ||
            trimmed.startsWith("file://") ||
            File(trimmed).isAbsolute
    }

    private fun unwrap(root: JsonObject): JsonObject {
        for (key in listOf("data", "state")) {
            val child = root.objectOrNull(key) ?: continue
            if (child.has("schools") || child.has("classes") || child.has("teacher") || child.has("teacherName")) {
                return child
            }
        }
        return root
    }

    private fun parseState(source: JsonObject): TeacherState {
        val teacherName = source.string("teacherName")
            .ifBlank { source.string("name") }
            .ifBlank { source.objectOrNull("teacher")?.string("name").orEmpty() }
            .ifBlank { source.objectOrNull("teacher")?.string("teacherName").orEmpty() }
        val photoRaw = source.string("teacherPhotoPath")
            .ifBlank { source.string("teacherPhoto") }
            .ifBlank { source.string("photo") }
            .ifBlank { source.string("avatar") }
        val schoolName = source.string("schoolName")
            .ifBlank { source.objectOrNull("teacher")?.string("schoolName").orEmpty() }
        val classes = mutableListOf<ClassRoom>()
        val schools = mutableListOf<School>()
        val schoolRows = source.arrayOrNull("schools")
        if (schoolRows != null) {
            for (schoolElement in schoolRows) {
                val schoolObject = schoolElement.objectOrNull() ?: continue
                val schoolId = schoolObject.string("id").ifBlank { uid() }
                val school = School(
                    id = schoolId,
                    name = schoolObject.string("name").ifBlank { "آموزشگاه" },
                    icon = schoolObject.string("icon").ifBlank { "🏫" }
                )
                val schoolClasses = schoolObject.arrayOrNull("classes")
                    ?: schoolObject.arrayOrNull("classrooms")
                if (schoolClasses != null) {
                    for (classElement in schoolClasses) {
                        val classObject = classElement.objectOrNull() ?: continue
                        classes.add(parseClass(classObject, schoolId))
                    }
                }
                schools.add(school)
            }
        }
        val defaultSchoolId = schools.firstOrNull()?.id ?: uid()
        val topClasses = source.arrayOrNull("classes") ?: source.arrayOrNull("classrooms")
        if (topClasses != null) {
            for (classElement in topClasses) {
                val classObject = classElement.objectOrNull() ?: continue
                val schoolId = classObject.string("schoolId").ifBlank { defaultSchoolId }
                val parsed = parseClass(classObject, schoolId)
                if (classes.none { it.id == parsed.id }) classes.add(parsed)
                if (schools.none { it.id == schoolId }) {
                    schools.add(School(id = schoolId, name = schoolName.ifBlank { "آموزشگاه من" }))
                }
            }
        }
        if (schools.isEmpty()) {
            schools.add(School(id = defaultSchoolId, name = schoolName.ifBlank { "آموزشگاه من" }))
        }
        for (index in classes.indices) {
            if (schools.none { it.id == classes[index].schoolId }) {
                classes[index] = classes[index].copy(schoolId = schools.first().id)
            }
        }
        val appointments = mutableListOf<Appointment>()
        val appointmentRows = source.arrayOrNull("appointments")
        if (appointmentRows != null) {
            for (element in appointmentRows) {
                val row = element.objectOrNull() ?: continue
                appointments.add(parseAppointment(row))
            }
        }
        val schedule = mutableListOf<ScheduleSlot>()
        val legacySchedule = source.arrayOrNull("schedule")
        if (legacySchedule != null) {
            schedule.addAll(parseSlots(legacySchedule, "", ""))
        }
        return TeacherState(
            teacherName = teacherName,
            schoolName = schoolName.ifBlank { schools.firstOrNull()?.name.orEmpty() },
            teacherPhotoPath = photoRaw,
            schools = schools,
            classes = classes,
            schedule = schedule,
            appointments = appointments,
            connectCode = source.string("connectCode"),
            lastSync = source.long("lastSync")
        )
    }

    private fun parseClass(classroom: JsonObject, schoolId: String): ClassRoom {
        val classId = classroom.string("id").ifBlank { uid() }
        val students = mutableListOf<Student>()
        val studentRows = classroom.arrayOrNull("students")
        if (studentRows != null) {
            for (studentElement in studentRows) {
                val row = studentElement.objectOrNull() ?: continue
                val leaves = mutableListOf<StudentLeave>()
                val leaveRows = row.arrayOrNull("leaves")
                if (leaveRows != null) {
                    for (leaveElement in leaveRows) {
                        val leave = leaveElement.objectOrNull() ?: continue
                        leaves.add(
                            StudentLeave(
                                id = leave.string("id").ifBlank { uid() },
                                fromDate = leave.string("fromDate").ifBlank { leave.string("from") },
                                toDate = leave.string("toDate").ifBlank { leave.string("to") },
                                type = leave.string("type").ifBlank { "مرخصی استحقاقی" },
                                note = leave.string("note").ifBlank { leave.string("description") },
                                certificateImage = leave.string("certificateImage")
                                    .ifBlank { leave.string("certificate") },
                                createdAt = leave.string("createdAt")
                            )
                        )
                    }
                }
                students.add(
                    Student(
                        id = row.string("id").ifBlank { uid() },
                        name = row.string("name"),
                        code = row.string("code"),
                        phone = row.string("phone"),
                        note = row.string("note"),
                        photoPath = row.string("photoPath")
                            .ifBlank { row.string("photo") }
                            .ifBlank { row.string("avatar") },
                        starLevel = (row.double("starLevel") ?: row.double("stars") ?: 0.0)
                            .toInt().coerceIn(0, 3),
                        leaves = leaves
                    )
                )
            }
        }
        val exams = mutableListOf<Exam>()
        val examRows = classroom.arrayOrNull("exams")
        if (examRows != null) {
            for (examElement in examRows) {
                val row = examElement.objectOrNull() ?: continue
                exams.add(
                    Exam(
                        id = row.string("id").ifBlank { uid() },
                        title = row.string("title").ifBlank { row.string("name") },
                        max = row.double("max") ?: 20.0,
                        date = row.string("date"),
                        term = row.string("term").ifBlank { "term1" }
                    )
                )
            }
        }
        val grades = mutableMapOf<String, MutableMap<String, Double>>()
        val gradeRows = classroom.objectOrNull("grades")
        if (gradeRows != null) {
            for ((examId, studentScores) in gradeRows.entrySet()) {
                val scores = studentScores.objectOrNull() ?: continue
                val map = mutableMapOf<String, Double>()
                for ((studentId, scoreElement) in scores.entrySet()) {
                    val score = scoreElement.doubleOrNull() ?: continue
                    map[studentId] = score
                }
                if (map.isNotEmpty()) grades[examId] = map
            }
        }
        addTermScores(classroom, classId, "term1", "نوبت اول", exams, grades)
        addTermScores(classroom, classId, "term2", "نوبت دوم", exams, grades)
        val positives = parsePositives(classroom)
        val continuousModes = parseTermStringMap(classroom, "continuousModes", "continuousMode")
        val continuousManuals = parseTermDoubleMap(classroom, "continuousManuals", "continuousManualScore", "continuousManual")
        val term1FinalScores = parseFinalScores(classroom, "term1")
        val term2FinalScores = parseFinalScores(classroom, "term2")
        val term1Object = classroom.objectOrNull("term1")
        val term2Object = classroom.objectOrNull("term2")
        val term1Locked = classroom.bool("term1Locked")
            ?: term1Object?.bool("locked")
            ?: false
        val term2Locked = classroom.bool("term2Locked")
            ?: term2Object?.bool("locked")
            ?: false
        val baseDate = classroom.string("baseDate").ifBlank { classroom.string("startDate") }

        val sessions = mutableListOf<ClassSession>()
        val sessionDates = mutableMapOf<String, String>()
        val sessionRows = classroom.arrayOrNull("sessions")
        if (sessionRows != null) {
            for (sessionElement in sessionRows) {
                val row = sessionElement.objectOrNull() ?: continue
                val id = row.string("id").ifBlank { uid() }
                val date = row.string("date").ifBlank { row.string("day") }
                sessionDates[id] = date
                sessions.add(
                    ClassSession(
                        id = id,
                        title = row.string("title").ifBlank { row.string("name") }.ifBlank { "جلسه" },
                        date = date,
                        time = row.string("time").ifBlank { row.string("startTime") },
                        note = row.string("note"),
                        createdAt = row.long("createdAt").takeIf { it > 0 } ?: System.currentTimeMillis()
                    )
                )
            }
        }
        val attendance = mutableListOf<AttendanceRecord>()
        val attendanceRows = classroom.get("attendance")
        if (attendanceRows != null && attendanceRows.isJsonObject) {
            for ((sessionId, studentStatuses) in attendanceRows.asJsonObject.entrySet()) {
                val statuses = studentStatuses.objectOrNull() ?: continue
                val date = sessionDates[sessionId].orEmpty()
                for ((studentId, statusElement) in statuses.entrySet()) {
                    attendance.add(
                        AttendanceRecord(
                            studentId = studentId,
                            status = normalizeAttendance(statusElement.stringValue()),
                            date = date,
                            sessionId = sessionId
                        )
                    )
                }
            }
        } else if (attendanceRows != null && attendanceRows.isJsonArray) {
            for (attendanceElement in attendanceRows.asJsonArray) {
                val row = attendanceElement.objectOrNull() ?: continue
                attendance.add(
                    AttendanceRecord(
                        studentId = row.string("studentId").ifBlank { row.string("student_id") },
                        status = normalizeAttendance(row.string("status")),
                        date = row.string("date"),
                        sessionId = row.string("sessionId").ifBlank { row.string("session_id") },
                        note = row.string("note"),
                        documentPath = row.string("documentPath")
                    )
                )
            }
        }

        val behaviors = mutableListOf<Behavior>()
        val behaviorRows = classroom.arrayOrNull("behaviors")
        if (behaviorRows != null) {
            for (behaviorElement in behaviorRows) {
                val row = behaviorElement.objectOrNull() ?: continue
                val kind = row.string("kind").ifBlank { row.string("type") }
                val text = row.string("text").ifBlank { row.string("note") }
                val points = when (kind) {
                    "pos", "positive" -> 1
                    "neg", "negative" -> -1
                    else -> if ((row.double("penalty") ?: 0.0) > 0.0) -1 else 0
                }
                behaviors.add(
                    Behavior(
                        id = row.string("id").ifBlank { uid() },
                        studentId = row.string("studentId").ifBlank { row.string("student_id") },
                        kind = when (kind) {
                            "pos" -> "positive"
                            "neg" -> "negative"
                            else -> "note"
                        },
                        title = row.string("title").ifBlank { text },
                        points = points,
                        note = text,
                        date = row.string("date"),
                        time = row.string("time")
                    )
                )
            }
        }

        val groups = mutableListOf<StudentGroup>()
        val groupRows = classroom.arrayOrNull("groups")
        if (groupRows != null) {
            for (element in groupRows) {
                val row = element.objectOrNull() ?: continue
                val memberIds = mutableListOf<String>()
                row.arrayOrNull("memberIds")?.forEach { item ->
                    val value = item.stringValue()
                    if (value.isNotBlank()) memberIds.add(value)
                }
                val topics = mutableListOf<GroupTopic>()
                row.arrayOrNull("topics")?.forEach { topicElement ->
                    val topic = topicElement.objectOrNull() ?: return@forEach
                    topics.add(
                        GroupTopic(
                            id = topic.string("id").ifBlank { uid() },
                            title = topic.string("title"),
                            done = topic.get("done")?.let { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean && it.asBoolean } ?: false
                        )
                    )
                }
                groups.add(
                    StudentGroup(
                        id = row.string("id").ifBlank { uid() },
                        name = row.string("name"),
                        leaderId = row.string("leaderId").ifBlank { row.string("leader_id") },
                        memberIds = memberIds,
                        topics = topics,
                        reward = row.double("reward")?.toInt() ?: 0,
                        penalty = row.double("penalty")?.toInt() ?: 0,
                        note = row.string("note")
                    )
                )
            }
        }

        val tardiness = mutableListOf<TardinessRecord>()
        val tardinessRows = classroom.arrayOrNull("tardiness")
        if (tardinessRows != null) {
            for (element in tardinessRows) {
                val row = element.objectOrNull() ?: continue
                tardiness.add(
                    TardinessRecord(
                        id = row.string("id").ifBlank { uid() },
                        studentId = row.string("studentId").ifBlank { row.string("student_id") },
                        date = row.string("date"),
                        minutesLate = row.double("minutesLate")?.toInt() ?: 0,
                        penalty = row.double("penalty") ?: 0.0
                    )
                )
            }
        }

        val traffic = mutableListOf<TrafficEvent>()
        val trafficRows = classroom.arrayOrNull("traffic") ?: classroom.arrayOrNull("trafficEvents")
        if (trafficRows != null) {
            for (element in trafficRows) {
                val row = element.objectOrNull() ?: continue
                traffic.add(
                    TrafficEvent(
                        id = row.string("id").ifBlank { uid() },
                        studentId = row.string("studentId").ifBlank { row.string("student_id") },
                        date = row.string("date"),
                        outTime = row.string("outTime").ifBlank { row.string("out") },
                        inTime = row.string("inTime").ifBlank { row.string("in") },
                        note = row.string("note"),
                        createdAt = row.long("createdAt").takeIf { it > 0 } ?: System.currentTimeMillis()
                    )
                )
            }
        }

        val weeklySchedule = parseWeeklySchedule(classroom, classId)

        return ClassRoom(
            id = classId,
            name = classroom.string("name").ifBlank { "کلاس" },
            subject = classroom.string("subject"),
            grade = classroom.string("grade"),
            teacherName = classroom.string("teacherName"),
            icon = classroom.string("icon").ifBlank { "📚" },
            classCode = classroom.string("classCode")
                .ifBlank { classroom.string("code") },
            schoolId = schoolId,
            students = students,
            exams = exams,
            grades = grades,
            behaviors = behaviors,
            attendance = attendance,
            sessions = sessions,
            groups = groups,
            tardiness = tardiness,
            traffic = traffic,
            positives = positives,
            continuousModes = continuousModes,
            continuousManuals = continuousManuals,
            term1FinalScores = term1FinalScores,
            term2FinalScores = term2FinalScores,
            term1Locked = term1Locked,
            term2Locked = term2Locked,
            weeklySchedule = weeklySchedule,
            weeklyUnits = (classroom.double("weeklyUnits")
                ?: classroom.double("units")
                ?: classroom.double("weeklySessions")
                ?: 1.0).toInt().coerceAtLeast(1),
            baseDate = baseDate,
            activeTerm = classroom.string("activeTerm").ifBlank { "term1" },
            createdAt = classroom.long("createdAt")
        )
    }

    private fun parseWeeklySchedule(classroom: JsonObject, classId: String): WeeklySchedule {
        val container = classroom.objectOrNull("weeklySchedule")
        val rowsElement = container?.get("rows")
            ?: container?.get("days")
            ?: classroom.get("weeklySchedule")
            ?: classroom.get("schedule")
        val rows = mutableListOf<ScheduleSlot>()
        if (rowsElement != null && rowsElement.isJsonArray) {
            rows.addAll(parseSlots(rowsElement.asJsonArray, classId, classroom.string("name")))
        }
        val hoursCount = container?.double("hoursCount")?.toInt()
            ?: container?.double("hours")?.toInt()
            ?: 8
        val maxSlot = rows.maxOfOrNull { it.slot } ?: hoursCount
        return WeeklySchedule(hoursCount = maxOf(1, minOf(8, maxOf(hoursCount, maxSlot))), rows = rows)
    }

    private fun parseSlots(array: JsonArray, classId: String, className: String): List<ScheduleSlot> {
        val rows = mutableListOf<ScheduleSlot>()
        array.forEachIndexed { index, element ->
            val row = element.objectOrNull() ?: return@forEachIndexed
            val day = dayIndex(row.string("day").ifBlank { row.string("weekday") })
            val slot = row.double("slot")?.toInt()
                ?: row.double("hour")?.toInt()
                ?: row.double("period")?.toInt()
                ?: (index + 1)
            if (day == null) return@forEachIndexed
            rows.add(
                ScheduleSlot(
                    id = row.string("id").ifBlank { uid() },
                    day = day,
                    slot = slot.coerceIn(1, 8),
                    start = row.string("startTime").ifBlank { row.string("start") }.ifBlank { "08:00" },
                    end = row.string("endTime").ifBlank { row.string("end") }.ifBlank { "09:30" },
                    title = row.string("className").ifBlank { row.string("title") }.ifBlank { className },
                    room = row.string("room"),
                    pattern = normalizePattern(row.string("pattern")),
                    length = normalizeLength(row.string("length")),
                    classId = row.string("classId").ifBlank { classId }
                )
            )
        }
        return rows
    }

    private fun parseAppointment(row: JsonObject): Appointment {
        return Appointment(
            id = row.string("id").ifBlank { uid() },
            title = row.string("title"),
            note = row.string("note"),
            date = row.string("date"),
            time = row.string("time").ifBlank { "10:00" },
            createdBy = row.string("createdBy"),
            target = row.string("target").ifBlank { "both" },
            status = row.string("status").ifBlank { "pending" },
            updatedAt = row.long("updatedAt"),
            deleted = row.get("deleted")?.let { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean && it.asBoolean } ?: false
        )
    }

    private fun dayIndex(raw: String): Int? {
        return when (raw.trim().lowercase()) {
            "0", "sat", "saturday", "شنبه" -> 0
            "1", "sun", "sunday", "یکشنبه", "يكشنبه" -> 1
            "2", "mon", "monday", "دوشنبه", "دوشنبه" -> 2
            "3", "tue", "tuesday", "سه‌شنبه", "سه شنبه", "سشنبه" -> 3
            "4", "wed", "wednesday", "چهارشنبه" -> 4
            "5", "thu", "thursday", "پنجشنبه", "پنج‌شنبه" -> 5
            "6", "fri", "friday", "جمعه" -> 6
            else -> raw.trim().toIntOrNull()
        }
    }

    private fun normalizePattern(raw: String): String {
        return when (raw.trim().lowercase()) {
            "even", "زوج" -> "even"
            "odd", "فرد" -> "odd"
            "monthly", "month", "ماهانه", "ماهیانه" -> "monthly"
            else -> "all"
        }
    }

    private fun normalizeLength(raw: String): String {
        return when (raw.trim().lowercase()) {
            "double", "2", "دو" -> "double"
            else -> "single"
        }
    }

    private fun addTermScores(
        classroom: JsonObject,
        classId: String,
        termKey: String,
        termLabel: String,
        exams: MutableList<Exam>,
        grades: MutableMap<String, MutableMap<String, Double>>
    ) {
        val term = classroom.objectOrNull(termKey) ?: return
        addTermScore(
            term = term,
            classId = classId,
            termKey = termKey,
            field = "continuousScores",
            title = "مستمر $termLabel",
            exams = exams,
            grades = grades
        )
    }

    private fun addTermScore(
        term: JsonObject,
        classId: String,
        termKey: String,
        field: String,
        title: String,
        exams: MutableList<Exam>,
        grades: MutableMap<String, MutableMap<String, Double>>
    ) {
        val scoreRows = term.objectOrNull(field) ?: return
        val scores = mutableMapOf<String, Double>()
        for ((studentId, scoreElement) in scoreRows.entrySet()) {
            val score = scoreElement.doubleOrNull() ?: continue
            scores[studentId] = score
        }
        if (scores.isEmpty()) return
        val examId = "${classId}_${termKey}_$field"
        if (exams.none { it.id == examId }) {
            exams.add(Exam(id = examId, title = title, max = 20.0, date = "", term = termKey))
        }
        grades[examId] = scores
    }

    private fun parsePositives(classroom: JsonObject): MutableMap<String, MutableMap<String, Int>> {
        val result = mutableMapOf<String, MutableMap<String, Int>>()
        fun add(studentId: String, term: String, raw: Double?) {
            val value = raw?.toInt() ?: return
            if (value == 0) return
            result.getOrPut(studentId) { mutableMapOf() }[normalizeTerm(term)] = value
        }
        fun parseStudentMap(rows: JsonObject, fixedTerm: String? = null) {
            for ((studentId, value) in rows.entrySet()) {
                val termRows = value.objectOrNull()
                if (termRows != null && fixedTerm == null) {
                    for ((term, count) in termRows.entrySet()) {
                        add(studentId, term, count.doubleOrNull())
                    }
                } else {
                    add(studentId, fixedTerm ?: "term1", value.doubleOrNull())
                }
            }
        }
        classroom.objectOrNull("positives")?.let { parseStudentMap(it) }
        classroom.objectOrNull("continuousBonus")?.let { parseStudentMap(it) }
        for (termKey in listOf("term1", "term2")) {
            val term = classroom.objectOrNull(termKey) ?: continue
            term.objectOrNull("positives")?.let { parseStudentMap(it, termKey) }
            term.objectOrNull("continuousBonus")?.let { parseStudentMap(it, termKey) }
        }
        return result
    }

    private fun parseTermStringMap(classroom: JsonObject, vararg names: String): MutableMap<String, MutableMap<String, String>> {
        val result = mutableMapOf<String, MutableMap<String, String>>()
        for (name in names) {
            val rows = classroom.objectOrNull(name) ?: continue
            for ((studentId, value) in rows.entrySet()) {
                val byTerm = value.objectOrNull()
                if (byTerm != null) {
                    for ((term, v) in byTerm.entrySet()) {
                        val text = v.stringValue()
                        if (text.isNotBlank()) result.getOrPut(studentId) { mutableMapOf() }[normalizeTerm(term)] = text
                    }
                } else {
                    val text = value.stringValue()
                    if (text.isNotBlank()) result.getOrPut(studentId) { mutableMapOf() }["term1"] = text
                }
            }
        }
        return result
    }

    private fun parseTermDoubleMap(classroom: JsonObject, vararg names: String): MutableMap<String, MutableMap<String, Double>> {
        val result = mutableMapOf<String, MutableMap<String, Double>>()
        for (name in names) {
            val rows = classroom.objectOrNull(name) ?: continue
            for ((studentId, value) in rows.entrySet()) {
                val byTerm = value.objectOrNull()
                if (byTerm != null) {
                    for ((term, v) in byTerm.entrySet()) {
                        val n = v.doubleOrNull() ?: continue
                        result.getOrPut(studentId) { mutableMapOf() }[normalizeTerm(term)] = n.coerceIn(0.0, 20.0)
                    }
                } else {
                    val n = value.doubleOrNull() ?: continue
                    result.getOrPut(studentId) { mutableMapOf() }["term1"] = n.coerceIn(0.0, 20.0)
                }
            }
        }
        return result
    }

    private fun parseFinalScores(classroom: JsonObject, termKey: String): MutableMap<String, Double> {
        val result = mutableMapOf<String, Double>()
        val groups = listOfNotNull(
            classroom.objectOrNull("${termKey}FinalScores"),
            classroom.objectOrNull(termKey)?.objectOrNull("finalScores")
        )
        for (rows in groups) {
            for ((studentId, value) in rows.entrySet()) {
                val score = value.doubleOrNull() ?: continue
                result[studentId] = score.coerceIn(0.0, 20.0)
            }
        }
        return result
    }

    private fun normalizeAttendance(raw: String): String {
        return when (raw.trim().lowercase()) {
            "absent", "a", "غایب" -> "absent"
            "late", "l", "تأخیر", "تاخیر" -> "late"
            "excused", "e", "مرخصی", "موجه" -> "excused"
            else -> "present"
        }
    }

    private fun JsonObject.objectOrNull(name: String): JsonObject? {
        val element = get(name) ?: return null
        return element.objectOrNull()
    }

    private fun JsonElement.objectOrNull(): JsonObject? {
        return if (isJsonObject) asJsonObject else null
    }

    private fun JsonObject.arrayOrNull(name: String): JsonArray? {
        val element = get(name) ?: return null
        return if (element.isJsonArray) element.asJsonArray else null
    }

    private fun JsonObject.string(name: String): String {
        val element = get(name) ?: return ""
        return element.stringValue()
    }

    private fun JsonElement.stringValue(): String {
        if (!isJsonPrimitive) return ""
        return try {
            asString.trim()
        } catch (e: Exception) {
            ""
        }
    }

    private fun JsonObject.double(name: String): Double? {
        return get(name)?.doubleOrNull()
    }

    private fun JsonElement.doubleOrNull(): Double? {
        if (!isJsonPrimitive) return null
        val primitive = asJsonPrimitive
        if (primitive.isBoolean) return null
        return primitive.asString.trim().toDoubleOrNull()
    }

    private fun JsonObject.bool(name: String): Boolean? {
        val element = get(name) ?: return null
        if (!element.isJsonPrimitive) return null
        val primitive = element.asJsonPrimitive
        if (primitive.isBoolean) return primitive.asBoolean
        return when (primitive.asString.trim().lowercase()) {
            "true", "1", "yes", "بله" -> true
            "false", "0", "no", "خیر" -> false
            else -> null
        }
    }

    private fun JsonObject.long(name: String): Long {
        val element = get(name) ?: return 0L
        if (!element.isJsonPrimitive) return 0L
        return element.asJsonPrimitive.asString.trim().toLongOrNull() ?: 0L
    }
}
