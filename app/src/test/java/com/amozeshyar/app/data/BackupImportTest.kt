package com.amozeshyar.app.data

import org.junit.Assert.assertEquals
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
            schools = mutableListOf(school),
            classes = mutableListOf(classroom)
        )

        val restored = TeacherBackupIO.decode(TeacherBackupIO.encode(state))
        assertNotNull(restored)
        restored!!
        val student = restored.classes.first().students.first()
        assertEquals(2, student.starLevel)
        assertEquals(1, student.leaves.size)
        assertEquals("leave-rt", student.leaves.first().id)
        assertEquals("سفر", student.leaves.first().note)
        assertEquals("data:image/png;base64,CC==", student.leaves.first().certificateImage)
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
