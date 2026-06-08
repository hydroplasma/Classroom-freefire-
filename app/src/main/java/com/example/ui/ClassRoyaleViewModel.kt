package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ClassRoyaleApplication
import com.example.data.models.*
import com.example.data.repository.ClassRoyaleRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ClassRoyaleViewModel(
    application: Application,
    private val repository: ClassRoyaleRepository
) : AndroidViewModel(application) {

    // Main Reactive Streams
    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<StudentEntity>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAssignments: StateFlow<List<AssignmentEntity>> = repository.allAssignments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubmissions: StateFlow<List<SubmissionEntity>> = repository.allSubmissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAchievements: StateFlow<List<AchievementEntity>> = repository.allAchievements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allShopItems: StateFlow<List<ShopItemEntity>> = repository.allShopItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // App Log stream
    val allLogs: StateFlow<List<LogEntity>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- STATE SEGMENTS ---

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _currentStudentProfile = MutableStateFlow<StudentEntity?>(null)
    val currentStudentProfile: StateFlow<StudentEntity?> = _currentStudentProfile.asStateFlow()

    private val _selectedRoleMode = MutableStateFlow<String>("Student") // Quick simulation switcher
    val selectedRoleMode: StateFlow<String> = _selectedRoleMode.asStateFlow()

    private val _hasAcceptedPdpa = MutableStateFlow<Boolean>(false)
    val hasAcceptedPdpa: StateFlow<Boolean> = _hasAcceptedPdpa.asStateFlow()

    // --- INTEGRITY & INTERACTIVE STATES ---
    private val _warningCount = MutableStateFlow<Int>(0)
    val warningCount: StateFlow<Int> = _warningCount.asStateFlow()

    private val _engagementScore = MutableStateFlow<Int>(100)
    val engagementScore: StateFlow<Int> = _engagementScore.asStateFlow()

    private val _lessonLocked = MutableStateFlow<Boolean>(false)
    val lessonLocked: StateFlow<Boolean> = _lessonLocked.asStateFlow()

    // Screen Notification States
    private val _showPraiseMessage = MutableStateFlow<String?>(null)
    val showPraiseMessage: StateFlow<String?> = _showPraiseMessage.asStateFlow()

    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    private val _uiSuccess = MutableStateFlow<String?>(null)
    val uiSuccess: StateFlow<String?> = _uiSuccess.asStateFlow()


    init {
        // Automatically fetch logged files or set mock user for quick review after launch
        viewModelScope.launch {
            // Set first launch state optionally
            val defaultStudent = allUsers.value.find { it.username == "student1" }
            if (defaultStudent != null) {
                setLoggedInUser(defaultStudent)
            }
        }
    }

    fun setLoggedInUser(user: UserEntity) {
        viewModelScope.launch {
            _currentUser.value = user
            _selectedRoleMode.value = user.role
            
            // Fetch student profile if applicable
            if (user.role == "Student" || user.role == "Parent") {
                val student = repository.getStudentProfile(user.userId) ?: 
                              repository.getStudentProfileByStudentId("s001") // fallback
                _currentStudentProfile.value = student
            } else {
                _currentStudentProfile.value = null
            }

            // Verify PDPA
            val pdpaAccepted = repository.verifyPdpaConsent(user.userId)
            _hasAcceptedPdpa.value = pdpaAccepted

            // Reset warnings on change
            _warningCount.value = 0
            _engagementScore.value = 100
            _lessonLocked.value = false
        }
    }

    fun switchRoleMode(role: String) {
        _selectedRoleMode.value = role
        // Load appropriate mock profile
        viewModelScope.launch {
            if (role == "Student" || role == "FreeFireWeb") {
                val student = repository.getStudentProfileByStudentId("s001")
                _currentStudentProfile.value = student
            } else if (role == "Parent") {
                val studentForParent = repository.getStudentProfileByStudentId("s001")
                _currentStudentProfile.value = studentForParent
            } else {
                _currentStudentProfile.value = null
            }
        }
    }

    // --- AUTH ACTIONS ---
    fun login(usernameInput: String, passwordInput: String, onCompleted: (Boolean) -> Unit) {
        viewModelScope.launch {
            val user = repository.authenticate(usernameInput, passwordInput)
            if (user != null) {
                setLoggedInUser(user)
                onCompleted(true)
            } else {
                _uiError.value = "รหัสผ่านไม่ถูกต้อง หรือไม่พบผู้ใช้ใน Google Sheets Database!"
                onCompleted(false)
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _currentStudentProfile.value = null
        _hasAcceptedPdpa.value = false
        _warningCount.value = 0
        _engagementScore.value = 100
        _lessonLocked.value = false
    }

    // --- PDPA CONSENT ---
    fun acceptPdpaConsent() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.savePdpaConsent(
                userId = user.userId,
                ipAddress = "185.22.41.109",
                device = "Mobile " + android.os.Build.MODEL,
                browser = "Android Native Build API SDK " + android.os.Build.VERSION.SDK_INT
            )
            _hasAcceptedPdpa.value = true
            _uiSuccess.value = "บันทึกความยินยอม PDPA ลงบนคลาวด์ Sheets สำเร็จเรียบร้อย!"
        }
    }

    // --- ATTENDANCE CHECK-IN ---
    fun checkInAttendance(subjectId: String, status: String, tempPhotoUri: String?) {
        val student = _currentStudentProfile.value ?: return
        viewModelScope.launch {
            repository.recordAttendance(
                studentId = student.studentId,
                subjectId = subjectId,
                status = status,
                photoUri = tempPhotoUri ?: "local_avatar_scandone.png"
            )
            // Re-fetch profile
            val updatedStudent = repository.getStudentProfileByStudentId(student.studentId)
            _currentStudentProfile.value = updatedStudent
            _uiSuccess.value = "เช็คชื่อเข้าเรียนเสร็จสิ้น! ได้รับ EXP โบนัสวิชาการ"
        }
    }

    // --- LOGS & INTEGRITY TRACKER ---
    fun reportFocusLoss() {
        val user = _currentUser.value ?: return
        if (_lessonLocked.value) return

        viewModelScope.launch {
            val nextWarning = _warningCount.value + 1
            _warningCount.value = nextWarning
            
            val nextScore = (_engagementScore.value - 15).coerceAtLeast(0)
            _engagementScore.value = nextScore

            if (nextWarning >= 3) {
                _lessonLocked.value = true
                repository.recordIntegrityWarning(user.userId, penaltyExp = 15)
                _uiError.value = "⚠️ ตรวจจับพบสลับหน้าจอบ่อยครั้ง! หน้าบทเรียนถูกปิดล็อกเพื่อตรวจสอบความซื่อสัตย์"
            } else {
                repository.recordIntegrityWarning(user.userId, penaltyExp = 5)
                _showPraiseMessage.value = "⚠️ เตือนครั้งที่ $nextWarning/3: ตรวจพบการละทิ้งหน้าจอหลักสูตร!"
            }

            // Sync updated student ep / rank
            _currentStudentProfile.value?.let {
                val updatedProf = repository.getStudentProfileByStudentId(it.studentId)
                _currentStudentProfile.value = updatedProf
            }
        }
    }

    // --- QUEST CENTER ACTIVITIES ---
    fun handleFileUploadAndSubmission(assignmentId: String, filename: String) {
        val student = _currentStudentProfile.value ?: return
        viewModelScope.launch {
            val randomId = "subm_" + UUID.randomUUID().toString().take(6)
            repository.submitAssignment(
                submissionId = randomId,
                assignmentId = assignmentId,
                studentId = student.studentId,
                fileName = filename,
                fileUri = "google_drive_folder_auto/academic_2026/term1/$filename"
            )
            // Success alert
            _uiSuccess.value = "อัปโหลดฟินิช! สร้าง Folder ส่งงานย่อยบน Google Drive ของห้อง ${student.currentTitle} สำเร็จ"
        }
    }

    // --- GRADING OPERATIONS (Teacher Roles) ---
    fun applySubmissionGrade(submissionId: String, hp: Int, ep: Int, cp: Int, comments: String) {
        viewModelScope.launch {
            repository.gradeSubmission(submissionId, hp, ep, cp, comments)
            _uiSuccess.value = "ตรวจเกรด HP, EP, CP สำเร็จ! คะแนนถูกส่งสู่คลังเกราะอัปเวทของอัศวินและ Google Sheets"
        }
    }

    // --- PRAISE OR BROADCAST (Teacher Roles) ---
    fun sendDirectPraise(studId: String, praiseText: String) {
        viewModelScope.launch {
            repository.triggerPraiseAlert(studId, praiseText)
            _uiSuccess.value = "ส่งสัญญาณชื่นชมกู่ก้องสำเร็จ! อัศวินจะบันทึก Log เกียรติยศนี้"
        }
    }

    // --- SCHOOL SHOP PURCHASES ---
    fun buyShopItem(item: ShopItemEntity) {
        val student = _currentStudentProfile.value
        if (student == null) {
            _uiError.value = "คุณต้องการโปรไฟล์อัศวินในการซื้อไอเทม!"
            return
        }
        if (student.cp < item.costCp) {
            _uiError.value = " Contribution Points (CP) ไม่เพียงพอ! ออกแรงช่วยเหลือโรงเรียนเพิ่มอีกสักหน่อย"
            return
        }

        viewModelScope.launch {
            val success = repository.purchaseShopItem(student.studentId, item.itemId, item.costCp)
            if (success) {
                // Refresh
                val updatedStudent = repository.getStudentProfileByStudentId(student.studentId)
                _currentStudentProfile.value = updatedStudent
                _uiSuccess.value = "แลกอาวุธสมรภูมิ ${item.title} สำเร็จ! ไปตรวจสอบที่แกลเลอรีรางวัล"
            } else {
                _uiError.value = "การสั่งซื้อล้มเหลว!"
            }
        }
    }

    fun dismissPraise() {
        _showPraiseMessage.value = null
    }

    fun dismissError() {
        _uiError.value = null
    }

    fun dismissSuccess() {
        _uiSuccess.value = null
    }

    fun calculateExp(hp: Int, ep: Int, cp: Int): Int {
        return repository.calculateExp(hp, ep, cp)
    }

    fun calculateGrade(hpPercent: Int): String {
        return repository.calculateGrade(hpPercent)
    }
}

class ClassRoyaleViewModelFactory(
    private val application: Application,
    private val repository: ClassRoyaleRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClassRoyaleViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ClassRoyaleViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
