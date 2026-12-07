package com.amozeshyar.app.data

import com.amozeshyar.app.util.Jalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupImportTest {
    @Test
    fun importsNestedSchoolsSessionsSchedulePhotosAndAttendance() {
        val json = """
            {
              "format": "amoozeshyar-teacher-backup",
              "teacher": {
                "teacherName": "استاد آزمون",
                "schoolName": "مدرسه الف",
                "schools": [
                  {
                    "id": "school-1",
                    "name": "مدرسه الف",
                    "icon": "🏫",
                    "classes": [
                      {
                        "id": "class-1",
                        "name": "ریاضی",
                        "code": "R-101",
                        "subject": "ریاضی",
                        "students": [
                          {
                            "id": "student-1",
                            "name": "علی رضایی",
                            "photo": "data:image/png;base64,AA==",
                            "starLevel": 3,
                            "leaves": [
                              {
                                "id": "leave-1",
                                "fromDate": "2026-12-01",
                                "toDate": "2026-12-02",
                                "type": "مرخصی استعلاجی",
                                "note": "استراحت پزشکی",
                                "certificateImage": "data:image/jpeg;base64,BB==",
                                "createdAt": "1764600000000"
                              }
                            ]
                          }
                        ],
                        "sessions": [
                          {"id": "session-1", "title": "جلسه اول", "date": "2026-12-05", "time": "08:00"}
                        ],
                        "attendance": {"session-1": {"student-1": "absent"}},
                        "weeklySchedule": {
                          "hoursCount": 3,
                          "rows": [
                            {
                              "day": "شنبه",
                              "slot": 1,
                              "startTime": "08:00",
                              "endTime": "09:30",
                              "pattern": "odd",
                              "length": "double",
                              "className": "ریاضی"
                            }
                          ]
                        }
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val state = TeacherBackupIO.decode(json)
        assertNotNull(state)
        state!!
        assertEquals("استاد آزمون", state.teacherName)
        assertEquals(1, state.schools.size)
        assertEquals(1, state.classes.size)
        val classroom = state.classes.first()
        assertEquals("school-1", classroom.schoolId)
        assertEquals("R-101", classroom.classCode)
        assertEquals(1, classroom.students.size)
        assertEquals("data:image/png;base64,AA==", classroom.students.first().photoPath)
        assertEquals(3, classroom.students.first().starLevel)
        assertEquals(1, classroom.students.first().leaves.size)
        assertEquals("leave-1", classroom.students.first().leaves.first().id)
        assertEquals("2026-12-01", classroom.students.first().leaves.first().fromDate)
        assertEquals("مرخصی استعلاجی", classroom.students.first().leaves.first().type)
        assertEquals("data:image/jpeg;base64,BB==", classroom.students.first().leaves.first().certificateImage)
        assertEquals(1, classroom.sessions.size)
        assertEquals("session-1", classroom.attendance.first().sessionId)
        assertEquals("absent", classroom.attendance.first().status)
        assertEquals(3, classroom.weeklySchedule.hoursCount)
        assertEquals("odd", classroom.weeklySchedule.rows.first().pattern)
        assertEquals("double", classroom.weeklySchedule.rows.first().length)
        assertEquals(1, classroom.weeklySchedule.rows.first().slot)
    }

    @Test
    fun importsSchoolsFromDataWrapper() {
        val json = """
            {
              "data": {
                "teacher": {"name": "استاد داده"},
                "schools": [
                  {
                    "name": "مدرسه داده",
                    "classes": [
                      {"id": "class-data", "name": "شیمی"}
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val state = TeacherBackupIO.decode(json)
        assertNotNull(state)
        state!!
        assertEquals("استاد داده", state.teacherName)
        assertEquals("مدرسه داده", state.schoolName)
        assertEquals(1, state.schools.size)
        assertEquals(1, state.classes.size)
        assertEquals(state.schools.first().id, state.classes.first().schoolId)
    }

    @Test
    fun importsFlatClassesIntoDefaultSchool() {
        val json = """
            {
              "teacherName": "استاد ساده",
              "classes": [
                {"id": "class-flat", "name": "فیزیک", "students": [{"id": "s1", "name": "سارا"}]}
              ]
            }
        """.trimIndent()

        val state = TeacherBackupIO.decode(json)
        assertNotNull(state)
        state!!
        assertEquals(1, state.schools.size)
        assertEquals("آموزشگاه من", state.schools.first().name)
        assertEquals(1, state.classes.size)
        assertEquals(state.schools.first().id, state.classes.first().schoolId)
        assertTrue(state.classes.first().students.first().name == "سارا")
    }

    @Test
    fun roundTripKeepsStarsLeavesAndCertificatePaths() {
        val school = School(id = "school-rt", name = "آموزشگاه بازگشتی")
        val classroom = ClassRoom(
            id = "class-rt",
            name = "کلاس بازگشتی",
            schoolId = school.id,
            icon = "data:image/png;base64,CLASS",
            weeklyUnits = 2,
            positives = mutableMapOf("student-rt" to mutableMapOf("term1" to 2)),
            term1FinalScores = mutableMapOf("student-rt" to 17.5),
            term2FinalScores = mutableMapOf("student-rt" to 15.0),
            term1Locked = true,
            traffic = mutableListOf(
                TrafficEvent(
                    id = "traffic-rt",
                    studentId = "student-rt",
                    date = "2026-12-03",
                    outTime = "08:05",
                    inTime = "08:18",
                    note = "بازگشت سریع"
                )
            ),
            students = mutableListOf(
                Student(
                    id = "student-rt",
                    name = "فراگیر بازگشتی",
                    starLevel = 2,
                    leaves = mutableListOf(
                        StudentLeave(
                            id = "leave-rt",
                            fromDate = "2026-12-03",
                            type = "مرخصی استحقاقی",
                            note = "سفر",
                            certificateImage = "data:image/png;base64,CC==",
                            createdAt = "1764600000001"
                        )
                    )
                )
            )
        )
        val state = TeacherState(
            teacherName = "استاد بازگشتی",
            teacherPhotoPath = "data:image/png;base64,TEACHER-RT",
            schools = mutableListOf(school),
            classes = mutableListOf(classroom)
        )

        val restored = TeacherBackupIO.decode(TeacherBackupIO.encode(state))
        assertNotNull(restored)
        restored!!
        assertEquals("data:image/png;base64,TEACHER-RT", restored.teacherPhotoPath)
        val student = restored.classes.first().students.first()
        assertEquals(2, student.starLevel)
        assertEquals(1, student.leaves.size)
        assertEquals("leave-rt", student.leaves.first().id)
        assertEquals("سفر", student.leaves.first().note)
        assertEquals("data:image/png;base64,CC==", student.leaves.first().certificateImage)
        val restoredClass = restored.classes.first()
        assertEquals(2, restoredClass.weeklyUnits)
        assertEquals("data:image/png;base64,CLASS", restoredClass.icon)
        assertEquals(1, restoredClass.traffic.size)
        assertEquals("traffic-rt", restoredClass.traffic.first().id)
        assertEquals("08:18", restoredClass.traffic.first().inTime)
        assertEquals(2, restoredClass.positivesFor("student-rt", "term1"))
        assertEquals(17.5, restoredClass.finalScoresForTerm("term1")["student-rt"] ?: 0.0, 0.001)
        assertEquals(15.0, restoredClass.finalScoresForTerm("term2")["student-rt"] ?: 0.0, 0.001)
        assertTrue(restoredClass.isTermLocked("term1"))
        assertFalse(restoredClass.isTermLocked("term2"))
        assertEquals(0.5, restoredClass.continuousFor("student-rt", "term1").score ?: 0.0, 0.001)
    }

    @Test
    fun importsTrafficWeeklyUnitsMonthlyPatternAndTeacherPhoto() {
        val json = """
            {
              "teacherName": "استاد تردد",
              "teacherPhoto": "data:image/png;base64,TEACHER",
              "schools": [
                {
                  "name": "مدرسه تردد",
                  "classes": [
                    {
                      "id": "class-traffic",
                      "name": "ریاضی",
                      "weeklyUnits": 3,
                      "term1": {
                        "locked": true,
                        "finalScores": {"student-1": 18.5},
                        "positives": {"student-1": 3}
                      },
                      "term2FinalScores": {"student-1": 12.25},
                      "trafficEvents": [
                        {
                          "id": "traffic-1",
                          "studentId": "student-1",
                          "date": "2026-12-06",
                          "out": "08:10",
                          "in": "08:20",
                          "note": "خروج کوتاه"
                        }
                      ],
                      "weeklySchedule": {
                        "rows": [
                          {
                            "day": "شنبه",
                            "slot": 1,
                            "startTime": "08:00",
                            "endTime": "09:30",
                            "pattern": "ماهانه"
                          }
                        ]
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val state = TeacherBackupIO.decode(json)
        assertNotNull(state)
        state!!
        assertEquals("data:image/png;base64,TEACHER", state.teacherPhotoPath)
        val classroom = state.classes.first()
        assertEquals(3, classroom.weeklyUnits)
        assertTrue(classroom.isTermLocked("term1"))
        assertEquals(18.5, classroom.finalScoresForTerm("term1")["student-1"] ?: 0.0, 0.001)
        assertEquals(12.25, classroom.finalScoresForTerm("term2")["student-1"] ?: 0.0, 0.001)
        assertEquals(3, classroom.positivesFor("student-1", "term1"))
        assertEquals(1, classroom.traffic.size)
        assertEquals("08:10", classroom.traffic.first().outTime)
        assertEquals("08:20", classroom.traffic.first().inTime)
        assertEquals("خروج کوتاه", classroom.traffic.first().note)
        val slot = classroom.weeklySchedule.rows.first()
        assertEquals("monthly", slot.pattern)
        val firstOccurrence = Jalali.jalaliToIso(1405, 9, 1)
        val laterOccurrence = Jalali.jalaliToIso(1405, 9, 8)
        assertTrue(schedulePatternMatches(slot, firstOccurrence))
        assertFalse(schedulePatternMatches(slot, laterOccurrence))
        assertEquals(13, trafficDurationMinutes("08:10", "08:23"))
        assertEquals(0.0, trafficPenalty(7), 0.001)
        assertEquals(0.25, trafficPenalty(8), 0.001)
        assertEquals(0.25, trafficPenalty(10), 0.001)
        assertEquals(0.5, trafficPenalty(11), 0.001)
        assertEquals(0.75, trafficPenalty(14), 0.001)
    }

    @Test
    fun convertsRawScoresToEquivalent20AndContinuousBonus() {
        val classroom = ClassRoom(
            id = "class-score",
            exams = mutableListOf(
                Exam(id = "e1", title = "آزمون ۵", max = 5.0, term = "term1"),
                Exam(id = "e2", title = "آزمون ۲۰", max = 20.0, term = "term1")
            ),
            grades = mutableMapOf(
                "e1" to mutableMapOf("s1" to 4.0),
                "e2" to mutableMapOf("s1" to 10.0)
            ),
            positives = mutableMapOf("s1" to mutableMapOf("term1" to 2)),
            students = mutableListOf(Student(id = "s1", name = "فراگیر"))
        )
        assertEquals(16.0, examEquivalent20(4.0, 5.0), 0.001)
        val continuous = classroom.continuousFor("s1", "term1")
        assertEquals(13.0, continuous.average20 ?: 0.0, 0.001)
        assertEquals(2, continuous.positives)
        assertEquals(13.5, continuous.score ?: 0.0, 0.001)
        assertEquals(0.0, examEquivalent20(0.0, 5.0), 0.001)
        assertEquals(20.0, examEquivalent20(5.0, 5.0), 0.001)
    }

    @Test
    fun acceptsScheduleAsArrayAndEvenOddParity() {
        val json = """
            {
              "schools": [
                {
                  "classes": [
                    {
                      "name": "زیست",
                      "weeklySchedule": [
                        {"day": 0, "slot": 2, "className": "زیست", "pattern": "even"}
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val state = TeacherBackupIO.decode(json)
        assertNotNull(state)
        state!!
        val row = state.classes.first().weeklySchedule.rows.first()
        assertEquals(2, row.slot)
        assertEquals("even", row.pattern)
        assertEquals("زیست", row.title)
    }
}
