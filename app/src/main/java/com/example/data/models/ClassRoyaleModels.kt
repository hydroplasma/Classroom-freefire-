package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val username: String,
    val passwordHash: String,
    val role: String, // Admin, Director, Teacher, Student, Parent
    val fullname: String,
    val classroom: String,
    val status: String,
    val lastLogin: String
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val studentId: String,
    val userId: String,
    val parentUserId: String, // Relational connection to Parent
    val hp: Int = 85, // Honor Points
    val ep: Int = 90, // Ethic Points
    val cp: Int = 75, // Contribution Points
    val level: Int = 5,
    val rank: String = "Corporal", // Private, Corporal, Sergeant...
    val currentTitle: String = "ผู้พิทักษ์วินัย"
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val subjectId: String,
    val name: String,
    val code: String,
    val teacherName: String,
    val category: String
)

@Entity(tableName = "enrollments")
data class EnrollmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: String,
    val subjectId: String,
    val hpScore: Int = 0,
    val epScore: Int = 0,
    val cpScore: Int = 0,
    val expScore: Int = 0
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: String,
    val subjectId: String,
    val date: String,
    val time: String,
    val status: String, // Present, Late, Absent, Sick
    val photoUri: String?, // selfie capture saved locally
    val device: String,
    val browser: String,
    val ipAddress: String
)

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val assignmentId: String,
    val title: String,
    val description: String,
    val subjectId: String,
    val maxHp: Int,
    val maxEp: Int,
    val maxCp: Int,
    val type: String // Mission, Quest, Challenge
)

@Entity(tableName = "submissions")
data class SubmissionEntity(
    @PrimaryKey val submissionId: String,
    val assignmentId: String,
    val studentId: String,
    val status: String, // Available, Accepted, In Progress, Submitted, Reviewed, Completed, Late, Missing
    val fileUri: String?, // submission path
    val fileName: String?,
    val submittedAt: String?,
    val hpGrade: Int?, // graded core hp
    val epGrade: Int?, // graded core ep
    val cpGrade: Int?, // graded core cp
    val teacherFeedback: String?
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val cpReward: Int,
    val expReward: Int
)

@Entity(tableName = "student_achievements")
data class StudentAchievementEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: String,
    val achievementId: String,
    val unlockedAt: String
)

@Entity(tableName = "pdpa_consent")
data class PdpaConsentEntity(
    @PrimaryKey val userId: String,
    val timestamp: String,
    val ipAddress: String,
    val device: String,
    val browser: String,
    val accepted: Boolean
)

@Entity(tableName = "shop_items")
data class ShopItemEntity(
    @PrimaryKey val itemId: String,
    val title: String,
    val description: String,
    val costCp: Int,
    val iconName: String,
    val countPurchased: Int = 0
)

@Entity(tableName = "logs")
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val eventType: String, // Warning, Login, GradeCheck, QuizSubmit
    val description: String,
    val timestamp: String
)
