package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.models.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        StudentEntity::class,
        SubjectEntity::class,
        EnrollmentEntity::class,
        AttendanceEntity::class,
        AssignmentEntity::class,
        SubmissionEntity::class,
        AchievementEntity::class,
        StudentAchievementEntity::class,
        PdpaConsentEntity::class,
        ShopItemEntity::class,
        LogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ClassRoyaleDatabase : RoomDatabase() {

    abstract fun classRoyaleDao(): ClassRoyaleDao

    companion object {
        @Volatile
        private var INSTANCE: ClassRoyaleDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): ClassRoyaleDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ClassRoyaleDatabase::class.java,
                    "class_royale_db"
                )
                .addCallback(ClassRoyaleDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class ClassRoyaleDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDb(database.classRoyaleDao())
                }
            }
        }

        suspend fun populateDb(dao: ClassRoyaleDao) {
            // 1. Initial Users (Admin, Director, Teacher, Student, Parent)
            val users = listOf(
                UserEntity("u001", "student1", "123456", "Student", "กิตติพงษ์ แก้ววิจิตร (กิต)", "M.6/1", "Active", "2026-06-08 08:30"),
                UserEntity("u002", "student2", "123456", "Student", "กัญญา พรหมโสภา (หวาน)", "M.6/1", "Active", "2026-06-08 08:15"),
                UserEntity("u003", "student3", "123456", "Student", "สมชาย ชนะศึก (เข้ม)", "M.6/2", "Active", "2026-06-07 15:40"),
                UserEntity("u004", "teacher1", "123456", "Teacher", "ครูสมศรี ดีเลิศ (Somsri)", "M.6", "Active", "2026-06-08 08:00"),
                UserEntity("u005", "teacher2", "123456", "Teacher", "ครูวิชัย แกร่งกล้า (Wichai)", "M.6", "Active", "2026-06-08 07:45"),
                UserEntity("u006", "parent1", "123456", "Parent", "นายสมบัติ แก้ววิจิตร (พ่อกิต)", "M.6/1", "Active", "2026-06-08 08:25"),
                UserEntity("u007", "director1", "123456", "Director", "ผอ.ดร. มานะ ศักดิ์ศรี (Mana)", "All", "Active", "2026-06-08 09:00"),
                UserEntity("u008", "admin", "123456", "Admin", "ผู้ดูแลระบบ แอดมิน (System)", "All", "Active", "2026-06-08 09:10")
            )
            users.forEach { dao.insertUser(it) }

            // 2. Initial Students Corresponding to Student Users
            val students = listOf(
                StudentEntity("s001", "u001", "u006", hp = 82, ep = 95, cp = 120, level = 12, rank = "Sergeant", currentTitle = "ผู้พิชิตวิธิวิทยาศาสตร์"),
                StudentEntity("s002", "u002", "u006", hp = 94, ep = 98, cp = 80, level = 18, rank = "Lieutenant", currentTitle = "ราชาแห่งวิทยาศาสตร์"),
                StudentEntity("s003", "u003", "", hp = 45, ep = 50, cp = 40, level = 3, rank = "Private", currentTitle = "นักสู้ฝ่าฟัน")
            )
            students.forEach { dao.insertStudent(it) }

            // 3. Initial Subjects
            val subjects = listOf(
                SubjectEntity("sub001", "วิทยาศาสตร์กายภาพ (Physical Science)", "SCI311", "ครูสมศรี ดีเลิศ", "Science"),
                SubjectEntity("sub002", "คณิตศาสตร์เพิ่มเติม (Advanced Math)", "MATH311", "ครูวิชัย แกร่งกล้า", "Mathematics"),
                SubjectEntity("sub003", "ภาษาไทยพื้นฐาน (Thai Language)", "THAI311", "ครูสมศรี ดีเลิศ", "Language"),
                SubjectEntity("sub004", "สังคมศึกษา (Social Studies)", "SOC311", "ครูวิชัย แกร่งกล้า", "Social")
            )
            subjects.forEach { dao.insertSubject(it) }

            // 4. Initial Enrollments
            val enrollments = listOf(
                // Student 1 (Kittipong)
                EnrollmentEntity(1, "s001", "sub001", hpScore = 85, epScore = 92, cpScore = 80, expScore = 185),
                EnrollmentEntity(2, "s001", "sub002", hpScore = 78, epScore = 85, cpScore = 90, expScore = 168),
                EnrollmentEntity(3, "s001", "sub003", hpScore = 88, epScore = 96, cpScore = 110, expScore = 204),
                // Student 2 (Kanya)
                EnrollmentEntity(4, "s002", "sub001", hpScore = 95, epScore = 98, cpScore = 75, expScore = 188),
                EnrollmentEntity(5, "s002", "sub002", hpScore = 92, epScore = 100, cpScore = 85, expScore = 197),
                // Student 3 (Somchai - Struggling)
                EnrollmentEntity(6, "s003", "sub001", hpScore = 48, epScore = 45, cpScore = 30, expScore = 83),
                EnrollmentEntity(7, "s003", "sub002", hpScore = 42, epScore = 52, cpScore = 40, expScore = 88)
            )
            enrollments.forEach { dao.insertEnrollment(it) }

            // 5. Initial Quests/Assignments (Missions)
            val assignments = listOf(
                AssignmentEntity("asg001", "Elite Boss: สอบกลางภาค วิทยาศาสตร์ดาวเคราะห์", "สยบจักรวาลด้วยฟิสิกส์ มาร่วมปะทะความรู้เพื่อเก็บเกี่ยวกุญแจวิญญาณแห่งดวงดาว", "sub001", maxHp = 30, maxEp = 5, maxCp = 5, "Elite Boss"),
                AssignmentEntity("asg002", "Quest: สรุปหัวข้อ คลื่นแม่เหล็กไฟฟ้า", "เขียนพังความคิดความยาวไม่เกิน 1 หน้ากระดาษ พร้อมตกแต่งรูปนักรบอวกาศแสนเท่ห์", "sub001", maxHp = 15, maxEp = 10, maxCp = 10, "Quest"),
                AssignmentEntity("asg003", "Mini Boss: ทดสอบสูตรตรีโกณมิติ", "ตอบคำถามสู้ท้าทายกับทาสอสูรตรีโกณทั้งหมด 10 ข้อ มีเวลาจำกัด 5 นาที", "sub002", maxHp = 20, maxEp = 5, maxCp = 5, "Mini Boss"),
                AssignmentEntity("asg004", "Mission: พัฒนาบอร์ดเกมคณิตศาสตร์แก้เหงา", "งานกลุ่มวิชาพละคณิตศาสตร์ ออกแบบบอร์ดเกมประชันระดับห้องเรียน", "sub002", maxHp = 40, maxEp = 25, maxCp = 30, "Mission")
            )
            assignments.forEach { dao.insertAssignment(it) }

            // 6. Submissions for Demo Statuses
            val submissions = listOf(
                SubmissionEntity("subm001", "asg001", "s001", "Submitted", "drive_f12345", "midterm_exam_gittipong.pdf", "2026-06-08 08:15", hpGrade = null, epGrade = null, cpGrade = null, null),
                SubmissionEntity("subm002", "asg002", "s001", "Completed", "drive_f67890", "electromagnetic_summary.png", "2026-06-07 14:00", hpGrade = 14, epGrade = 10, cpGrade = 8, "สรุปสาระสำคัญได้ดีเยี่ยม ลายมือสวยงามสร้างสรรค์มาก!"),
                SubmissionEntity("subm003", "asg003", "s001", "Accepted", null, null, null, null, null, null, null),
                SubmissionEntity("subm004", "asg001", "s002", "Completed", "drive_f54321", "midterm_kanya_physics.pdf", "2026-06-07 19:30", hpGrade = 29, epGrade = 5, cpGrade = 5, "คะแนนเกือบเต็ม ยอดเยี่ยมมากน้องหวาน สมกับรางวัลราชาพวงบุษบา"),
                SubmissionEntity("subm005", "asg002", "s002", "Submitted", "drive_f99999", "kanya_waves.pdf", "2026-06-08 08:31", hpGrade = null, epGrade = null, cpGrade = null, null)
            )
            submissions.forEach { dao.insertSubmission(it) }

            // 7. Initial Shop Items
            val shopItems = listOf(
                ShopItemEntity("it001", "เกียรติบัตรเกียรติยศ (Royal Certificate)", "บัตรเชิดชูเกียรติเรียนดีและอุทิศตนแก่สถาบันดาวรุ่ง (PDF ลงตราประทับเสมือน)", 40, "military_tech"),
                ShopItemEntity("it002", "สิทธิ์ลายแทงส่งงานช้า (Homework Grace Scroll)", "ใบผ่านทางวิญญาณเพื่อยืดสิทธิ์ส่ง Quests ล่าช้าได้ไม่เกิน 48 ชั่วโมง (ห้ามใช้สอบ)", 60, "history_edu"),
                ShopItemEntity("it003", "เข็มกลัดอัศวินมีวินัย (Knight’s Duty Badge)", "เปลี่ยน Badge รูปหัวกะโหลกติดตาวิบวับโชว์ในห้องโถงวิญญาณแห่งเกียรติยศ", 20, "workspace_premium"),
                ShopItemEntity("it004", "สิทธิ์คุยกัปตัน (Lunch with Director)", "บัตรทองนัดพบท่านผู้อำนวยการทานข้าวกลางวันหรูระบายความในใจเรื่องการศึกษา", 150, "stars")
            )
            shopItems.forEach { dao.insertShopItem(it) }

            // 8. Achievements List
            val achievements = listOf(
                AchievementEntity("ach001", "Perfect Attendance (ผู้มาเรียน100%)", "นักรบผู้สัตย์ซื่อไม่เคยเคาะเช็คชื่อสายหรือขาดตลอดซีซั่น", "verified", 20, 100),
                AchievementEntity("ach002", "Exam Hero (จิตวิญญาณแห่งด่านบอส)", "ปราบ Elite Boss หรือ Final Boss ได้คะแนนร้อยละ 90 ขึ้นไปในบทเรียนแรก", "military_tech", 30, 150),
                AchievementEntity("ach003", "Science Warrior (นักล่าดาวเคราะห์)", "ทำภารกิจวิชาวิทยาศาสตร์กายภาพระดับยากพิเศษบรรลุระดับคะแนนสูงสุด", "science", 25, 120),
                AchievementEntity("ach004", "Volunteer Hero (หัวใจสะพานบุญ)", "สะสมค่า CP (Contribution) ทะลุเกินกว่า 100 แต้มจากการอุทิศสถาวรร่วมกัน", "volunteer_activism", 40, 200)
            )
            achievements.forEach { dao.insertAchievement(it) }

            // 9. Unlocked Achievements for s001
            dao.unlockAchievement(StudentAchievementEntity(0, "s001", "ach003", "2026-06-07 14:02"))
            dao.unlockAchievement(StudentAchievementEntity(0, "s001", "ach004", "2026-06-07 18:30"))
            dao.unlockAchievement(StudentAchievementEntity(0, "s002", "ach002", "2026-06-07 19:35"))

            // 10. Initial Logs / Activity Notifications
            val logs = listOf(
                LogEntity(0, "u001", "Login", "เข้าสู่ระบบสำรวจสมรภูมิวิชาการประจำวัน", "2026-06-08 08:30"),
                LogEntity(0, "u001", "Warning", "⚠️ ระบบจับพฤติกรรม: หลุดโฟกัสจากบทเรียนวิดีโอ (เปลี่ยนแท็บสังเกตได้)", "2026-06-07 14:15"),
                LogEntity(0, "u001", "QuizSubmit", "ทำ Challenge เก็บเกี่ยว HP สำเร็จ วิชาฟิสิกส์ดาวเคราะห์", "2026-06-07 14:00"),
                LogEntity(0, "u002", "Login", "เข้าสู่ระบบล่าขุมทรัพย์คำถามแชมเปี้ยน", "2026-06-08 08:15")
            )
            logs.forEach { dao.insertLog(it) }
        }
    }
}
