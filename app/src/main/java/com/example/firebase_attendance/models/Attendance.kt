package com.example.firebase_attendance.models

data class Attendance(
    val id: String? = null,
    val studentId: String? = null,
    val studentName: String? = null,
    val date: String? = null,
    val status: String? = "Present" // "Present" or "Absent"
)
