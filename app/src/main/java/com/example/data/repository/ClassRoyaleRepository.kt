package com.example.data.repository

import com.example.data.local.ClassRoyaleDao
import com.example.data.models.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClassRoyaleRepository(private val dao: ClassRoyaleDao) {

    // Exposure of data streams (Flows)
    val allUsers: Flow<List<UserEntity>> = dao.getAllUsers()
    val allStudents: Flow<List<StudentEntity>> = dao.getAllStudents()
    val allSubjects: Flow<List<SubjectEntity>> = dao.getAllSubjects()
    val allAssignments: Flow<List<AssignmentEntity>> = dao.getAllAssignments()
    val allSubmissions: Flow<List<SubmissionEntity>> = dao.getAllSubmissions()
    val allAchievements: Flow<List<AchievementEntity>> = dao.getAllAchievements()
    val allShopItems: Flow<List<ShopItemEntity>> = dao.getAllShopItems()
    val allLogs: Flow<List<LogEntity>> = dao.getAllLogs()

    // Query filters
    fun getStudentEnrollments(studentId: String): Flow<List<EnrollmentEntity>> =
        dao.getEnrollmentsByStudent(studentId)

    fun getStudentAttendance(studentId: String): Flow<List<AttendanceEntity>> =
        dao.getAttendanceByStudent(studentId)

    fun getStudentSubmissions(studentId: String): Flow<List<SubmissionEntity>> =
        dao.getSubmissionsByStudent(studentId)

    fun getStudentAchievements(studentId: String): Flow<List<StudentAchievementEntity>> =
        dao.getUnlockedAchievements(studentId)

    fun getLogsByUser(userId: String): Flow<List<LogEntity>> =
        dao.getLogsByUser(userId)

    // Auth methods
    suspend fun authenticate(username: String, passwordHash: String): UserEntity? {
        val user = dao.getUserByUsername(username)
        return if (user != null && user.passwordHash == passwordHash) {
            // Update last login
            val currentStamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            val updatedUser = user.copy(lastLogin = currentStamp)
            dao.updateUser(updatedUser)
            updatedUser
        } else null
    }

    suspend fun getStudentProfile(userId: String): StudentEntity? {
        return dao.getStudentByUserId(userId)
    }

    suspend fun getStudentProfileByStudentId(studentId: String): StudentEntity? {
        return dao.getStudentByStudentId(studentId)
    }

    suspend fun getUserProfile(userId: String): UserEntity? {
        return dao.getUserById(userId)
    }

    // --- ENGINES & FORMULAS ---

    // EXP Engine: EXP = HP + (EP * 1.5) + (CP * 2.0)
    fun calculateExp(hp: Int, ep: Int, cp: Int): Int {
        val epBonus = (ep * 1.5).toInt()
        val cpBonus = (cp * 2.0).toInt()
        return hp + epBonus + cpBonus
    }

    // Rank evaluation based on accumulated EXP
    fun getRankName(exp: Int): String {
        return when {
            exp >= 1500 -> "Immortal"
            exp >= 1200 -> "Mythic"
            exp >= 1000 -> "Legend"
            exp >= 800 -> "Grandmaster"
            exp >= 650 -> "Master"
            exp >= 500 -> "Diamond"
            exp >= 400 -> "Colonel"
            exp >= 300 -> "Major"
            exp >= 200 -> "Captain"
            exp >= 120 -> "Lieutenant"
            exp >= 80 -> "Sergeant"
            exp >= 50 -> "Corporal"
            exp >= 25 -> "Private"
            else -> "Recruit"
        }
    }

    // Grades calculation using HP score only
    fun calculateGrade(hpPercent: Int): String {
        return when {
            hpPercent >= 80 -> "4 (ดีเยี่ยม)"
            hpPercent >= 75 -> "3.5 (ดีมาก)"
            hpPercent >= 70 -> "3 (ดี)"
            hpPercent >= 65 -> "2.5 (ค่อนข้างดี)"
            hpPercent >= 60 -> "2 (ปานกลาง)"
            hpPercent >= 55 -> "1.5 (พอใช้)"
            hpPercent >= 50 -> "1 (ผ่านเกณฑ์ขั้นต่ำ)"
            hpPercent >= 40 -> "มส (หมดสิทธิ์สอบ)"
            hpPercent >= 30 -> "ร (รอการแก้ตัว)"
            else -> "0 (ไม่ผ่านเกณฑ์)"
        }
    }

    // Check GPA approximation
    fun estimateGpa(hpScore: Int): Double {
        return when {
            hpScore >= 80 -> 4.0
            hpScore >= 75 -> 3.5
            hpScore >= 70 -> 3.0
            hpScore >= 65 -> 2.5
            hpScore >= 60 -> 2.0
            hpScore >= 55 -> 1.5
            hpScore >= 50 -> 1.0
            else -> 0.0
        }
    }

    // --- DATA UPDATES / SYSTEM TRIGGERS ---

    suspend fun savePdpaConsent(userId: String, ipAddress: String, device: String, browser: String) {
        val currentStamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        dao.insertConsent(
            PdpaConsentEntity(
                userId = userId,
                timestamp = currentStamp,
                ipAddress = ipAddress,
                device = device,
                browser = browser,
                accepted = true
            )
        )
        addLog(userId, "PDPA_Consent", "ยอมรับข้อตกลงความเป็นส่วนตัว PDPA", currentStamp)
    }

    suspend fun verifyPdpaConsent(userId: String): Boolean {
        return dao.getConsentByUserId(userId)?.accepted ?: false
    }

    suspend fun recordAttendance(
        studentId: String,
        subjectId: String,
        status: String,
        photoUri: String?,
        device: String = "Mobile Android",
        browser: String = "App Preview Native",
        ipAddress: String = "192.168.1.132"
    ) {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sdfTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateStr = sdfDate.format(Date())
        val timeStr = sdfTime.format(Date())

        dao.insertAttendance(
            AttendanceEntity(
                studentId = studentId,
                subjectId = subjectId,
                date = dateStr,
                time = timeStr,
                status = status,
                photoUri = photoUri,
                device = device,
                browser = browser,
                ipAddress = ipAddress
            )
        )

        // Award CP & EXP for presence!
        val student = dao.getStudentByStudentId(studentId)
        if (student != null) {
            val cpReward = if (status == "Present") 10 else 5
            val updatedCp = student.cp + cpReward
            val updatedEp = student.ep + 1 // discipline bonus
            
            val totalExp = calculateExp(student.hp, updatedEp, updatedCp)
            val computedRank = getRankName(totalExp)

            dao.updateStudent(
                student.copy(
                    cp = updatedCp,
                    ep = updatedEp,
                    rank = computedRank
                )
            )

            // Update Enrollment EXP for this subject specifically
            val enrollments = dao.getEnrollmentsByStudent(studentId)
            // Note: Since Flow represents a continuous stream, we can extract details in transactions
            // For mock ease, we update student global HP/EP/CP/EXP stats directly.
        }

        val logTime = "$dateStr $timeStr"
        val subjectName = if (subjectId == "sub001") "วิทยาศาสตร์กายภาพ" else "คณิตศาสตร์เพิ่มเติม"
        val userProfile = dao.getStudentByStudentId(studentId)?.userId ?: studentId
        addLog(userProfile, "Attendance", "เช็คชื่อเข้าเรียน $subjectName สถานะ: $status (เช็คผ่านกล้อง)", logTime)
    }

    suspend fun purchaseShopItem(studentId: String, itemId: String, cost: Int): Boolean {
        val student = dao.getStudentByStudentId(studentId) ?: return false
        if (student.cp < cost) return false // insufficient contribution coins

        // Deduct CP
        val updatedStudent = student.copy(cp = student.cp - cost)
        dao.updateStudent(updatedStudent)

        // Increment purchase counter on shop item
        // Just logs it as transaction
        val logTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        addLog(student.userId, "ShopPurchase", "แลกซื้อไอเทมรหัส $itemId สูญเสีย CP -$cost แต้ม", logTime)
        return true
    }

    suspend fun submitAssignment(
        submissionId: String,
        assignmentId: String,
        studentId: String,
        fileName: String,
        fileUri: String
    ) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val submission = SubmissionEntity(
            submissionId = submissionId,
            assignmentId = assignmentId,
            studentId = studentId,
            status = "Submitted",
            fileName = fileName,
            fileUri = fileUri,
            submittedAt = timestamp,
            hpGrade = null,
            epGrade = null,
            cpGrade = null,
            teacherFeedback = null
        )
        dao.insertSubmission(submission)

        val student = dao.getStudentByStudentId(studentId)
        if (student != null) {
            addLog(student.userId, "AssignmentSubmit", "ส่งภารกิจ Quest/Challenge ไฟล์: $fileName", timestamp)
        }
    }

    suspend fun gradeSubmission(
        submissionId: String,
        hpGained: Int,
        epGained: Int,
        cpGained: Int,
        feedback: String
    ) {
        val submission = dao.getSubmissionById(submissionId) ?: return
        val updatedSub = submission.copy(
            status = "Completed",
            hpGrade = hpGained,
            epGrade = epGained,
            cpGrade = cpGained,
            teacherFeedback = feedback
        )
        dao.updateSubmission(updatedSub)

        // Credit to Student Profile Stats!
        val student = dao.getStudentByStudentId(submission.studentId)
        if (student != null) {
            val updatedHp = student.hp + hpGained
            val updatedEp = student.ep + epGained
            val updatedCp = student.cp + cpGained
            val totalExp = calculateExp(updatedHp, updatedEp, updatedCp)
            val computedRank = getRankName(totalExp)

            dao.updateStudent(
                student.copy(
                    hp = updatedHp,
                    ep = updatedEp,
                    cp = updatedCp,
                    rank = computedRank
                )
            )

            val logTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            addLog(
                student.userId,
                "QuestGraded",
                "ได้รับการยืนยันและให้คะแนนเควส $submissionId (HP +$hpGained, EP +$epGained, CP +$cpGained)",
                logTime
            )
        }
    }

    suspend fun triggerPraiseAlert(studentId: String, text: String) {
        val student = dao.getStudentByStudentId(studentId) ?: return
        val currentStamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        addLog(student.userId, "Praise", "🎉 $text", currentStamp)
    }

    suspend fun recordIntegrityWarning(userId: String, penaltyExp: Int = 5) {
        val currentStamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        addLog(userId, "Warning", "⚠️ ระบบรักษากติกา: หลุดหน้าต่างเรียน/ย่อความโปรเจกต์!", currentStamp)

        // Deduct EP or CP gently
        val student = dao.getStudentByUserId(userId)
        if (student != null) {
            val updatedEp = (student.ep - 2).coerceAtLeast(0) // lose 2 ethic points for skipping boundaries
            val totalExp = calculateExp(student.hp, updatedEp, student.cp)
            dao.updateStudent(
                student.copy(
                    ep = updatedEp,
                    rank = getRankName(totalExp)
                )
            )
        }
    }

    suspend fun addLog(userId: String, eventType: String, description: String, timestamp: String) {
        dao.insertLog(
            LogEntity(
                userId = userId,
                eventType = eventType,
                description = description,
                timestamp = timestamp
            )
        )
    }
}
