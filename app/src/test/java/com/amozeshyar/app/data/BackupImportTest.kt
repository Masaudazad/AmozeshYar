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
                          {"id": "student-1", "name": "علی رضایی", "photo": "data:image/png;base64,AA=="}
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
