package com.example.ui

import android.widget.Toast
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassRoyaleMainScreen(
    viewModel: ClassRoyaleViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val hasAcceptedPdpa by viewModel.hasAcceptedPdpa.collectAsState()
    val errorMsg by viewModel.uiError.collectAsState()
    val successMsg by viewModel.uiSuccess.collectAsState()
    val selectedRoleMode by viewModel.selectedRoleMode.collectAsState()
    val showPraiseMessage by viewModel.showPraiseMessage.collectAsState()
    val context = LocalContext.current

    // Observe focus events using Compose Lifecycle effects to warn student of tab-switch
    var isAppActive by remember { mutableStateOf(true) }

    // Display Alert dialogs for Errors
    if (errorMsg != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissError() },
            title = { Text("⚠️ แจ้งเตือนสมาพันธ์คลาส") },
            text = { Text(errorMsg ?: "") },
            confirmButton = {
                Button(onClick = { viewModel.dismissError() }) {
                    Text("ตกลง")
                }
            },
            containerColor = DarkSurfaceCard,
            titleContentColor = HpRed,
            textContentColor = BrightWhite
        )
    }

    // Display Alert dialogs for Success
    if (successMsg != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSuccess() },
            title = { Text("🎉 ภารกิจสำเร็จ!") },
            text = { Text(successMsg ?: "") },
            confirmButton = {
                Button(onClick = { viewModel.dismissSuccess() }, colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess)) {
                    Text("ตกลง")
                }
            },
            containerColor = DarkSurfaceCard,
            titleContentColor = EpYellow,
            textContentColor = BrightWhite
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBackground,
        topBar = {
            if (currentUser != null && hasAcceptedPdpa) {
                Column {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.WorkspacePremium,
                                    contentDescription = "Logo",
                                    tint = EpYellow,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "CLASS ROYALE ACADEMY",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrightWhite
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DarkSurface,
                            titleContentColor = BrightWhite
                        ),
                        actions = {
                            IconButton(onClick = { viewModel.logout() }) {
                                Icon(Icons.Default.ExitToApp, contentDescription = "Log out", tint = HpRed)
                            }
                        }
                    )
                    // Enterprising Simulator Segment: Instant Role switcher for review
                    RoleSimulatorSwitcher(
                        selectedRole = selectedRoleMode,
                        onRoleSelected = { viewModel.switchRoleMode(it) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                currentUser == null -> {
                    LoginScreen(viewModel = viewModel)
                }
                !hasAcceptedPdpa -> {
                    PdpaConsentScreen(
                        user = currentUser!!,
                        onAccept = { viewModel.acceptPdpaConsent() }
                    )
                }
                else -> {
                    // Loaded dashboards based on Sandbox Role Switcher
                    when (selectedRoleMode) {
                        "Student" -> StudentDashboard(viewModel = viewModel)
                        "Teacher" -> TeacherDashboard(viewModel = viewModel)
                        "Parent" -> ParentDashboard(viewModel = viewModel)
                        "Director" -> DirectorDashboard(viewModel = viewModel)
                        "Admin" -> SystemLogsDashboard(viewModel = viewModel)
                        "FreeFireWeb" -> FreeFireWebDashboard(viewModel = viewModel)
                        else -> StudentDashboard(viewModel = viewModel)
                    }
                }
            }

            // Praise floaters overlay
            if (showPraiseMessage != null) {
                PraiseOverlay(
                    message = showPraiseMessage!!,
                    onDismiss = { viewModel.dismissPraise() }
                )
            }
        }
    }
}

// --- SIMULATED ROLE BAR ---
@Composable
fun RoleSimulatorSwitcher(
    selectedRole: String,
    onRoleSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurfaceCard)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("จำลองสิทธิ์:", fontSize = 11.sp, color = MutedText, fontWeight = FontWeight.Bold)
        val roles = listOf("Student", "Teacher", "Parent", "Director", "Admin", "FreeFireWeb")
        roles.forEach { role ->
            val isSelected = selectedRole == role
            Button(
                onClick = { onRoleSelected(role) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) {
                        when (role) {
                            "Student" -> ExpIndigo
                            "Teacher" -> HpRed
                            "Parent" -> SoftSuccess
                            "Director" -> EpYellow
                            "FreeFireWeb" -> Color(0xFFFE3F02)
                            else -> CpCyan
                        }
                    } else Color.Transparent,
                    contentColor = if (isSelected) BrightWhite else MutedText
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(28.dp)
                    .border(
                        1.dp,
                        if (isSelected) Color.Transparent else DarkSurface.copy(alpha = 0.8f),
                        RoundedCornerShape(14.dp)
                    ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = when (role) {
                        "Student" -> "🧑‍🎓 ผู้เรียน"
                        "Teacher" -> "👨‍🏫 ครู"
                        "Parent" -> "👪 ผู้ปกครอง"
                        "Director" -> "👑 ผอ."
                        "FreeFireWeb" -> "🔥 เว็บแอพฟีฟาย"
                        else -> "⚙️ แอดมิน"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// --- LOGIN SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: ClassRoyaleViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackground, DarkSurface)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // RPG Crest Motif
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        Brush.radialGradient(listOf(ExpIndigo.copy(alpha = 0.5f), Color.Transparent)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.LocalActivity,
                    contentDescription = null,
                    tint = EpYellow,
                    modifier = Modifier.size(64.dp)
                )
            }

            Text(
                "CLASS ROYALE",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrightWhite,
                textAlign = TextAlign.Center
            )
            Text(
                "เปลี่ยนห้องเรียนธรรมดาเป็นมหากาพย์ RPG",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MutedText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("ชื่อบัญชีผู้ใช้ (Username)") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Purple80) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ExpIndigo,
                    unfocusedBorderColor = DarkSurfaceCard,
                    focusedLabelColor = ExpIndigo,
                    unfocusedLabelColor = MutedText,
                    focusedTextColor = BrightWhite,
                    unfocusedTextColor = BrightWhite
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("รหัสผ่าน (Password)") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Purple80) },
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ExpIndigo,
                    unfocusedBorderColor = DarkSurfaceCard,
                    focusedLabelColor = ExpIndigo,
                    unfocusedLabelColor = MutedText,
                    focusedTextColor = BrightWhite,
                    unfocusedTextColor = BrightWhite
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (username.isBlank() || password.isBlank()) {
                        return@Button
                    }
                    isLoading = true
                    viewModel.login(username, password) {
                        isLoading = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExpIndigo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("login_button"),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = BrightWhite, modifier = Modifier.size(24.dp))
                } else {
                    Text("เข้าสู่อาณาจักรศักดิ์สิทธิ์", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Demo Accounts Help Card
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("🔑 บัญชีทดสอบ (รหัสผ่าน: 123456)", style = MaterialTheme.typography.labelMedium, color = EpYellow)
                    Text("• นักเรียน M.6/1: student1", style = MaterialTheme.typography.bodySmall, color = BrightWhite)
                    Text("• บุคคลเรียนดี M.6/1: student2", style = MaterialTheme.typography.bodySmall, color = BrightWhite)
                    Text("• อาจารย์นิเทศ: teacher1", style = MaterialTheme.typography.bodySmall, color = BrightWhite)
                    Text("• ท่านผู้อำนวยการ: director1", style = MaterialTheme.typography.bodySmall, color = BrightWhite)
                }
            }
        }
    }
}

// --- PDPA CONSENT SCREEN ---
@Composable
fun PdpaConsentScreen(user: UserEntity, onAccept: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = CpCyan,
                modifier = Modifier.size(64.dp)
            )

            Text(
                "สัญญาผู้พิทักษ์ข้อมูลส่วนบุคคล (PDPA)",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BrightWhite,
                textAlign = TextAlign.Center
            )

            Text(
                "ยินยอมเข้าร่วมสมรภูมิการวิเคราะห์เรียนรู้ Class Royale Academy",
                fontSize = 14.sp,
                color = CpCyan,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )

            Divider(color = DarkSurfaceCard)

            Text(
                "เพื่อความโปร่งใสและสร้างสภาพแวดล้อมที่เท่าเทียม ระบบจำเป็นต้องขออนุมัติจัดเก็บชุดข้อมูลวิชาการของลูกศิษย์ดังนี้:\n\n" +
                        "1. ข้อมูลส่วนตัวพื้นฐาน (ชื่อเต็ม, บทบาท, ห้องเรียน, ค่า HP / EP / CP แต้มคะแนนสะสม)\n" +
                        "2. หลักฐานความปลอดภัยเชิงสาระ (ภาพถ่ายยืนยันเข้าเรียนด้วยใบหน้า, พิกัดจีพีเอส)\n" +
                        "3. สถิติความทุ่มเทระหว่างเรียน (ตรวจจับการสลับหน้าจอ, วิดีโออินเตอร์แอคทีฟ, และคะแนน Engagement)\n" +
                        "4. ล็อกเหตุการณ์ต่างๆ ที่จำเป็นสำหรับครูผู้สอนเพื่อประเมินความประพฤติ",
                fontSize = 13.sp,
                color = MutedText,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Metadata audit showcase
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("🔍 ข้อมูลเชิงเทคนิคที่จะลงตราบันทึกคู่ขนาน:", fontSize = 11.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                    Text("• รหัสประจำตัว: ${user.fullname}", fontSize = 11.sp, color = BrightWhite)
                    Text("• พิกัด IP เครื่องจำลอง: 185.22.41.109", fontSize = 11.sp, color = BrightWhite)
                    Text("• อุปกรณ์วิเศษ: Mobile ${android.os.Build.MODEL}", fontSize = 11.sp, color = BrightWhite)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("ยอมรับเงื่อนไขและลงทะเบียนเพื่อเรียนรู้!", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- STUDENT DASHBOARD ---
@Composable
fun StudentDashboard(viewModel: ClassRoyaleViewModel) {
    val studentProfile by viewModel.currentStudentProfile.collectAsState()
    val warningCount by viewModel.warningCount.collectAsState()
    val engagementScore by viewModel.engagementScore.collectAsState()
    val lessonLocked by viewModel.lessonLocked.collectAsState()
    val shopItems by viewModel.allShopItems.collectAsState()
    val logs by viewModel.allLogs.collectAsState()
    
    var activeTab by remember { mutableStateOf("Profile") } // Profile, Lessons, Quests, Shop, Records

    if (studentProfile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(color = ExpIndigo)
                Text("กำลังอัญเชิญข้อมูลฮีโร่...", color = MutedText, fontSize = 14.sp)
            }
        }
        return
    }

    val student = studentProfile!!

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick visual tab links
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("Profile" to "👤 สถานะ", "Lessons" to "🎬 เข้าเรียน", "Quests" to "🛡️ เควส/สอบ", "Shop" to "🛒 ร้านค้า", "Records" to "📜 บันทึก")
            tabs.forEach { (key, label) ->
                val isSelected = activeTab == key
                TextButton(
                    onClick = { activeTab = key },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (isSelected) ExpIndigo else MutedText
                    ),
                    modifier = Modifier.border(
                        1.dp,
                        if (isSelected) ExpIndigo.copy(alpha = 0.5f) else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    )
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Divider(color = DarkSurfaceCard, thickness = 1.dp)

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                slideInHorizontally { width -> width } + fadeIn() togetherWith
                        slideOutHorizontally { width -> -width } + fadeOut()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { tabState ->
            when (tabState) {
                "Profile" -> ProfileTab(student = student, exp = viewModel.calculateExp(student.hp, student.ep, student.cp), logs = logs)
                "Lessons" -> LessonsTab(student = student, warningCount = warningCount, engagement = engagementScore, isLocked = lessonLocked, onFocusLost = { viewModel.reportFocusLoss() }, onCheckIn = { sub, s, img -> viewModel.checkInAttendance(sub, s, img) })
                "Quests" -> QuestsAndExamsTab(student = student, viewModel = viewModel)
                "Shop" -> ShopTab(student = student, shopItems = shopItems, onBuy = { viewModel.buyShopItem(it) })
                "Records" -> RecordsTab(student = student, logs = logs)
            }
        }
    }
}

// --- TAB: STUDENT PROFILE ---
@Composable
fun ProfileTab(student: StudentEntity, exp: Int, logs: List<LogEntity>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Immersive Profile Header Card
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar Frame
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                Brush.sweepGradient(listOf(HpRed, EpYellow, CpCyan, ExpIndigo)),
                                CircleShape
                            )
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DarkSurface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "LV.${student.level}",
                                color = EpYellow,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = student.currentTitle,
                            color = EpYellow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "อัศวินประจำสมรภูมิ s001",
                            color = BrightWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ระดับยศ: ${student.rank}",
                            color = Purple80,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // EXP Bar info
                    val targetExp = 1000
                    val progressRatio = (exp.toFloat() / targetExp).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("พลังรวม EXP: $exp แต้ม", fontSize = 11.sp, color = Purple80)
                            Text("ขีดจำกัดถัดไป: $targetExp", fontSize = 11.sp, color = MutedText)
                        }
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = ExpIndigo,
                            trackColor = DarkSurface
                        )
                    }
                }
            }
        }

        item {
            Text("📊 พลังสถิติพื้นฐานอัศวิน", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
        }

        // RPG Status Bars
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusMeterCard(
                    title = "❤️ HP (Honor Point) — พลังวิชาการ",
                    subtitle = "สะสมจากคะแนนสอบ คะแนนโครงงาน ใช้คำนวณเกรดเฉลี่ย (Grade)",
                    value = student.hp,
                    maxValue = 100,
                    tint = HpRed
                )
                StatusMeterCard(
                    title = "⚡ EP (Ethic Point) — พลังคุณลักษณะอันพึงประสงค์",
                    subtitle = "สะสมจากความซื่อสัตย์ ความมีส่วนร่วม ไม่หนีเรียน ใช้แลกบัตรพิเศษ",
                    value = student.ep,
                    maxValue = 100,
                    tint = EpYellow
                )
                StatusMeterCard(
                    title = "🏅 CP (Contribution Point) — พลังการอุทิศสังคม",
                    subtitle = "สภานักเรียน จิตอาสาช่วยงานโรงงาน สามารถใช้แลกของขวัญในร้านสมาคม",
                    value = student.cp,
                    maxValue = 150,
                    tint = CpCyan
                )
            }
        }

        // Unlocked Badge Collection Showcase
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🛡️ ตู้สะสมตราสัญญาลักษณ์เกียรติภูมิ (Badges)", fontSize = 13.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BadgeItem(icon = Icons.Default.Recommend, name = "จิตพิสัยทอง", color = EpYellow)
                        BadgeItem(icon = Icons.Default.Science, name = "จิตวิญญาณฟิสิกส์", color = CpCyan)
                        BadgeItem(icon = Icons.Default.CheckCircle, name = "ผู้ปราบตรีโกณ", color = HpRed)
                        BadgeItem(icon = Icons.Default.Loyalty, name = "อัศวินวินัยล้ำ", color = SoftSuccess)
                    }
                }
            }
        }
    }
}

@Composable
fun StatusMeterCard(
    title: String,
    subtitle: String,
    value: Int,
    maxValue: Int,
    tint: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tint)
            Text(subtitle, fontSize = 10.sp, color = MutedText)
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val ratio = (value.toFloat() / maxValue).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = tint,
                    trackColor = DarkSurface
                )
                Text("$value / $maxValue", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = BrightWhite)
            }
        }
    }
}

@Composable
fun BadgeItem(icon: ImageVector, name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(75.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color.copy(alpha = 0.15f), CircleShape)
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = name, tint = color, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(name, fontSize = 10.sp, maxLines = 1, color = BrightWhite, textAlign = TextAlign.Center)
    }
}

// --- TAB: ONLINE LEARNING ---
@Composable
fun LessonsTab(
    student: StudentEntity,
    warningCount: Int,
    engagement: Int,
    isLocked: Boolean,
    onFocusLost: () -> Unit,
    onCheckIn: (String, String, String?) -> Unit
) {
    var isCheckingIn by remember { mutableStateOf(false) }
    var selectedSubjectToCheckName by remember { mutableStateOf("") }
    var selectedSubjectId by remember { mutableStateOf("") }
    
    // Live interactive video states
    var isVideoPlaying by remember { mutableStateOf(false) }
    var videoProgressSeconds by remember { mutableStateOf(0) }
    var showInteractiveQuizTriggered by remember { mutableStateOf(false) }
    var videoStatusText by remember { mutableStateOf("พร้อมเข้าลุยบทเรียนวิดีโอปราบมังกรอสูร") }

    val scope = rememberCoroutineScope()

    if (isCheckingIn) {
        // Face Verification Capture Screen Simulation
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "🔐 ประตูด่านวิญญาณ: สแกนใบหน้าเข้าเรียน",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = EpYellow
                )
                Text(
                    "วิชา: $selectedSubjectToCheckName (รหัส: $selectedSubjectId)",
                    fontSize = 13.sp,
                    color = MutedText
                )

                // Simulated live camera view with rotating matrix effect
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .background(Color.Black, RoundedCornerShape(12.dp))
                        .border(2.dp, CpCyan, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Face,
                        contentDescription = "Face Detect",
                        tint = CpCyan.copy(alpha = 0.7f),
                        modifier = Modifier.size(100.dp)
                    )
                    
                    // Rotating scanning line animation representation
                    Divider(
                        color = CpCyan,
                        thickness = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .align(Alignment.Center)
                    )
                }

                Text(
                    "📱 ยืนยันพิกัดจีพีเอสโรงเรียนไทย และรหัสอุปกรณ์มือถือเรียบร้อยแล้ว",
                    fontSize = 11.sp,
                    color = SoftSuccess,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { isCheckingIn = false },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HpRed),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ยกเลิก")
                    }

                    Button(
                        onClick = {
                            onCheckIn(selectedSubjectId, "Present", "scanned_face_gittipong.png")
                            isCheckingIn = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ถ่ายรูป & เช็คเรียน")
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Attendance Scanner Quick Launcher
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("🔴 แผงปุ่มเช็คชื่อด่วน (Attendance QR/GPS)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EpYellow)
                    Text("ก่อนร่วมต่อสู้ ต้องลงทะเบียนภาพถ่ายเซลฟีส่งต่อ Google Sheets ประทับเวลาตรง", fontSize = 11.sp, color = MutedText)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedSubjectId = "sub001"
                                selectedSubjectToCheckName = "วิทยาศาสตร์กายภาพ"
                                isCheckingIn = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CpCyan),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("เช็คชื่อ ฟิสิกส์ 🧑‍🔬", fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                selectedSubjectId = "sub002"
                                selectedSubjectToCheckName = "คณิตศาสตร์เพิ่มเติม"
                                isCheckingIn = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ExpIndigo),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("เช็คชื่อ เลข 📐", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Learning Integrity Monitoring Stats
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🚨 ระบบเฝ้าระวังความซื่อสัตย์ในการเรียน", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HpRed)
                        Text(if (isLocked) "🔒 ปิดบทเรียนชั่วคราว" else "🔓 ปลอดภัย", fontSize = 11.sp, color = if (isLocked) HpRed else SoftSuccess)
                    }
                    
                    Text("หากคุณหลุดย่อจอ เปลี่ยนแท็บ หรือยกเลิกหน้าเรียนไปแชท ระบบจะปรับหัก EP และล็อควิดีโอ", fontSize = 10.sp, color = MutedText)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("⚠️ ใบเตือนเหลือง: $warningCount / 3 ครั้ง", fontSize = 11.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                        Text("คะแนนจิตพิสัย: $engagement / 100", fontSize = 11.sp, color = CpCyan, fontWeight = FontWeight.Bold)
                    }

                    // Dummy button to trigger simulated focus lost
                    Button(
                        onClick = onFocusLost,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🚨 จำลองพฤติกรรม สลับจอไปแชท LINE ล่าช้า", fontSize = 11.sp, color = HpRed)
                    }
                }
            }
        }

        // Live Interactive Video Player Component
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("📺 วิดีโอบทเรียนอินเตอร์แอคทีฟ (Interactive Video)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
                    
                    if (isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(Color.Black.copy(alpha = 0.8f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("❌ วิดีโอถูกแช่แข็ง!\nติดโทษแบนเนื่องจากขาดการความมีส่วนร่วม กรุณาแจ้งแก้โทษกับคุณครู", color = HpRed, fontSize = 12.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Interactive Mock Up Player screen
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showInteractiveQuizTriggered) {
                                // Dynamic checkpoint quiz
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(DarkSurfaceCard.copy(alpha = 0.95f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("🎯 คำถาม Checkpoint: ด่านกลางพายุ!", fontSize = 12.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                                    Text("สูตรความชื้นดาวเคราะห์ ฟอสเฟต มีสถานะอย่างไร?", fontSize = 11.sp, color = BrightWhite, textAlign = TextAlign.Center)
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                showInteractiveQuizTriggered = false
                                                videoStatusText = "เก่งมาก! ตอบถูกต้อง เควสทะลุ EXP +20"
                                                videoProgressSeconds = 60
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("ของแข็งแก๊ส", fontSize = 9.sp)
                                        }

                                        Button(
                                            onClick = {
                                                showInteractiveQuizTriggered = false
                                                videoStatusText = "คำตอบคลาดเคลื่อน วิดีโอไหลต่อเพื่อพิจารณาความจำ"
                                                videoProgressSeconds = 60
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = HpRed),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("ของเหลวตากแห้ง", fontSize = 9.sp)
                                        }
                                    }
                                }
                            } else {
                                if (isVideoPlaying) {
                                    // Progress bar mockup ticking
                                    LaunchedEffect(Unit) {
                                        while (isVideoPlaying && videoProgressSeconds < 100) {
                                            delay(1000)
                                            videoProgressSeconds += 10
                                            if (videoProgressSeconds == 40) {
                                                showInteractiveQuizTriggered = true
                                                isVideoPlaying = false
                                            }
                                        }
                                    }
                                    
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SoftSuccess, modifier = Modifier.size(48.dp))
                                        Text("กำลังเล่นวิดีโอสมรภูมิกายภาพ: $videoProgressSeconds%", color = BrightWhite, fontSize = 12.sp)
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(onClick = { isVideoPlaying = true }) {
                                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = EpYellow, modifier = Modifier.size(64.dp))
                                        }
                                        Text("กดเพื่อเล่นสื่อปราบ Boss ทฤษฎีดวงดาว", color = BrightWhite, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Status notes
                    Text(videoStatusText, fontSize = 11.sp, color = Purple80, fontWeight = FontWeight.Bold)
                    
                    // Anti-Skip restriction label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🛡️ Anti-Skip: เปิดใช้งานห้ามดึงเวลารวมลัด", fontSize = 10.sp, color = SoftSuccess)
                        Text("ความยาววิดีโอ: 1.30 นาที", fontSize = 10.sp, color = MutedText)
                    }
                }
            }
        }
    }
}

// --- TAB: QUESTS & EXAMS (BOSS BATTLES) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestsAndExamsTab(student: StudentEntity, viewModel: ClassRoyaleViewModel) {
    val assignments by viewModel.allAssignments.collectAsState()
    val submissions by viewModel.allSubmissions.collectAsState()
    
    var showSubmitDialogAssignmentId by remember { mutableStateOf<String?>(null) }
    var submitFileName by remember { mutableStateOf("") }
    
    // Quiz/Boss Fight Simulation
    var activeBossQuizId by remember { mutableStateOf<String?>(null) }
    var quizStep by remember { mutableStateOf(0) }
    var quizHpScore by remember { mutableStateOf(100) } // boss hp
    var playerHpScore by remember { mutableStateOf(100) } // student hp

    if (activeBossQuizId != null) {
        // Immersive Quiz Battle (Boss Boss Battle representation!)
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🛡️ ด่านปะทะ: $activeBossQuizId", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EpYellow)
                    Text("ขอนไม้ดึกดำบรรพ์ (Stage 1/2)", fontSize = 11.sp, color = MutedText)
                }

                // Battle Visual Bars
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("👹 พลังชั่วร้ายคณิตศาสตร์ (Boss HP): $quizHpScore%", fontSize = 11.sp, color = HpRed)
                    LinearProgressIndicator(
                        progress = { quizHpScore / 100f },
                        color = HpRed,
                        trackColor = DarkSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )

                    Text("❤️ พลังความรู้ของคุณ (Player HP): $playerHpScore%", fontSize = 11.sp, color = SoftSuccess)
                    LinearProgressIndicator(
                        progress = { playerHpScore / 100f },
                        color = SoftSuccess,
                        trackColor = DarkSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (quizStep == 0) {
                    // Question 1
                    Text("ถาม: จงหาค่าของ sin(30°) + cos(60°) เท่ากับเท่าใด?", fontSize = 14.sp, color = BrightWhite, fontWeight = FontWeight.Bold)
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                quizHpScore -= 50
                                quizStep = 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceCard),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("1.0 (ผ่าฟันดาบยักษ์ฟิสิกส์)", fontSize = 12.sp, color = BrightWhite)
                        }

                        Button(
                            onClick = {
                                playerHpScore -= 30
                                quizStep = 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceCard),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("0.5 (โดนพิษฟอสฟอรัสกระเด็น)", fontSize = 12.sp, color = BrightWhite)
                        }
                    }
                } else {
                    // Win state or battle finish
                    Text(
                        if (quizHpScore <= 50) "🏆 มีชัยชนะเหนือฟอร์มตรีโกณมิติ!" else "😢 คุณสูญเสียวินัยในการโจมตีเล็กน้อย",
                        color = if (quizHpScore <= 50) EpYellow else HpRed,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("ได้รับเกราะคุ้มกันภารกิจ HP +10 เกรดเบื้องต้นสะพัด", fontSize = 12.sp, color = MutedText)

                    Button(
                        onClick = {
                            activeBossQuizId = null
                            quizStep = 0
                            viewModel.applySubmissionGrade("subm003", 10, 5, 5, "ชนะบอส Challenge ด้วยสมาธิตรีโกณ!")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("เก็บเกี่ยวแต้มดาบเกียรติภูมิ")
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("🏹 เควสและด่านต่อสู้บอส (Quests & Boss Battle Arena)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
        }

        items(assignments) { assignment ->
            val submission = submissions.find { it.assignmentId == assignment.assignmentId }
            val status = submission?.status ?: "Available"

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = assignment.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (assignment.type.contains("Boss")) EpYellow else Purple80
                        )
                        
                        // Status styling representation
                        Text(
                            text = when (status) {
                                "Available" -> "🟢 ว่างรับทำ"
                                "Submitted" -> "⏳ รอตรวจคะแนน"
                                "Completed" -> "🏆 สำเร็จเกราะแก้ว"
                                else -> "🛡️ ดำเนินการ"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (status) {
                                "Available" -> SoftSuccess
                                "Submitted" -> EpYellow
                                "Completed" -> CpCyan
                                else -> BrightWhite
                            }
                        )
                    }

                    Text(assignment.description, fontSize = 11.sp, color = MutedText)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ค่าตอบแทนเควส: HP +${assignment.maxHp}, EP +${assignment.maxEp}, CP +${assignment.maxCp}",
                            fontSize = 10.sp,
                            color = EpYellow,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (submission?.teacherFeedback != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "💬 ความเห็นครูSomsri: ${submission.teacherFeedback}",
                                modifier = Modifier.padding(8.dp),
                                fontSize = 10.sp,
                                color = SoftSuccess
                            )
                        }
                    }

                    // Action elements
                    if (status == "Available") {
                        Button(
                            onClick = {
                                if (assignment.type.contains("Boss")) {
                                    activeBossQuizId = assignment.assignmentId
                                } else {
                                    showSubmitDialogAssignmentId = assignment.assignmentId
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (assignment.type.contains("Boss")) HpRed else ExpIndigo
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (assignment.type.contains("Boss")) "⚔️ เข้าสู่ลานประลอง BOSS BATTLE" else "🛡️ ยอมรับ Quest สู่ฐานส่งไฟล์บอร์ด"
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal dialogue popup for manual uploading simulation
    if (showSubmitDialogAssignmentId != null) {
        val targetId = showSubmitDialogAssignmentId!!
        AlertDialog(
            onDismissRequest = { showSubmitDialogAssignmentId = null },
            title = { Text("🚀 ฐานส่งงานวิชาการ (Auto Drive Folder)", color = BrightWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ระบบจะจำลองการวางโครงสร้างบน Google Drive ของคุณครู:\n" +
                            "[ปีการศึกษา 2569] -> [เทอม 1] -> [ฟิสิกส์] -> [s001-Kittipong] อัตโนมัติ", fontSize = 11.sp, color = MutedText)
                    OutlinedTextField(
                        value = submitFileName,
                        onValueChange = { submitFileName = it },
                        label = { Text("ชื่อไฟล์ เช่น summary_physics.pdf") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = BrightWhite,
                            unfocusedTextColor = BrightWhite
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fileNameReady = if (submitFileName.isBlank()) "quest_accomplish_science.pdf" else submitFileName
                        viewModel.handleFileUploadAndSubmission(targetId, fileNameReady)
                        showSubmitDialogAssignmentId = null
                        submitFileName = ""
                    }
                ) {
                    Text("ยืนยันอัปโหลดฝากชีท Sheets")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialogAssignmentId = null }) {
                    Text("ยกเลิก")
                }
            },
            containerColor = DarkSurfaceCard
        )
    }
}

// --- TAB: SCHOOL SHOP ---
@Composable
fun ShopTab(
    student: StudentEntity,
    shopItems: List<ShopItemEntity>,
    onBuy: (ShopItemEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("🛒 ร้านค้าสมาพันธ์วิชาภาคทัณฑ์ (School Shop)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EpYellow)
                        Text("ใช้ Contribution Points (CP) แลกความวิเศษหรือเกียรติคุณ", fontSize = 11.sp, color = MutedText)
                    }
                    
                    Box(
                        modifier = Modifier
                            .background(CpCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .border(1.dp, CpCyan, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("แต้มสะสม: ${student.cp} CP", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CpCyan)
                    }
                }
            }
        }

        items(shopItems) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(EpYellow.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (item.iconName) {
                                "military_tech" -> Icons.Default.MilitaryTech
                                "history_edu" -> Icons.Default.HistoryEdu
                                "workspace_premium" -> Icons.Default.WorkspacePremium
                                else -> Icons.Default.Stars
                            },
                            contentDescription = null,
                            tint = EpYellow,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
                        Text(item.description, fontSize = 11.sp, color = MutedText)
                    }

                    Button(
                        onClick = { onBuy(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = CpCyan),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("-${item.costCp} CP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- TAB: HISTORIC RECORDS ---
@Composable
fun RecordsTab(student: StudentEntity, logs: List<LogEntity>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("📜 โถงอดีตวิญญาณ: สถิติเรียนจริงรายวิชา", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
        }

        // Subject GPA Grades Overview card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("เกรดเฉลี่ยปัจจุบัน (Current Subject Scorecard):", fontSize = 13.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                    
                    SubjectGradeRow("วิทยาศาสตร์กายภาพ (SCI311)", score = student.hp + 5, grade = "4.0")
                    SubjectGradeRow("คณิตศาสตร์เพิ่มเติม (MATH311)", score = student.hp - 10, grade = "3.0")
                    SubjectGradeRow("ภาษาไทยพื้นฐาน (THAI311)", score = student.hp, grade = "3.5")
                }
            }
        }

        item {
            Text("บันทึกเหรียญกระทำความดี (Personal Activity Logs):", fontSize = 12.sp, color = MutedText, fontWeight = FontWeight.Bold)
        }

        val personalLogs = logs.filter { it.userId == "u001" || it.userId == student.studentId }
        items(personalLogs) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = log.eventType,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (log.eventType) {
                                "Warning" -> HpRed
                                "Praise" -> EpYellow
                                "Attendance" -> SoftSuccess
                                else -> Purple80
                            }
                        )
                        Text(log.timestamp, fontSize = 9.sp, color = MutedText)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(log.description, fontSize = 11.sp, color = BrightWhite)
                }
            }
        }
    }
}

@Composable
fun SubjectGradeRow(subject: String, score: Int, grade: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(subject, fontSize = 11.sp, color = BrightWhite, modifier = Modifier.weight(1f))
        Text("HP: $score/100", fontSize = 11.sp, color = Purple80, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
        Text("เกรด: $grade", fontSize = 11.sp, color = EpYellow, modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

// --- TEACHER DASHBOARD ---
@Composable
fun TeacherDashboard(viewModel: ClassRoyaleViewModel) {
    val submissions by viewModel.allSubmissions.collectAsState()
    val students by viewModel.allStudents.collectAsState()
    val logs by viewModel.allLogs.collectAsState()

    var selectedActionTab by remember { mutableStateOf("Grade") } // Grade, Praise, Students
    var selectedSubmissionToReviewId by remember { mutableStateOf<String?>(null) }
    
    // Grading states
    var addedHp by remember { mutableStateOf("15") }
    var addedEp by remember { mutableStateOf("5") }
    var addedCp by remember { mutableStateOf("5") }
    var feedbackText by remember { mutableStateOf("") }

    // Direct announcement broadcast
    var selectedStudentIdForPraise by remember { mutableStateOf("s001") }
    var praiseMessageText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Teacher Navigation selector
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val sections = listOf("Grade" to "👨‍🎓 ประเมินสมรภูมิ", "Praise" to "📣 มอบรางวัลพรสมาน", "Students" to "📈 มอนิเตอร์สถิติห้อง")
            sections.forEach { (tabKey, title) ->
                val isSel = selectedActionTab == tabKey
                Button(
                    onClick = { selectedActionTab = tabKey },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSel) HpRed else DarkSurfaceCard
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Divider(color = DarkSurfaceCard)

        when (selectedActionTab) {
            "Grade" -> {
                Text("📋 รายการรอตรวจ เควสรวบส่งคลาวด์ Google Sheets", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
                
                val pendingSubmissions = submissions.filter { it.status == "Submitted" }
                if (pendingSubmissions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("ไม่มีส่งเควสค้างคาเลย! ยอดเยี่ยมมากอัศวินผู้ประสานงาน", color = SoftSuccess, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        items(pendingSubmissions) { sub ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("นักเรียนรหัส: ${sub.studentId}", fontSize = 12.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                                        Text(sub.submittedAt ?: "", fontSize = 10.sp, color = MutedText)
                                    }
                                    
                                    Text("ผลงานส่ง: ${sub.fileName}", fontSize = 12.sp, color = BrightWhite)
                                    Text("ลิงก์บันทึก Drive: ${sub.fileUri}", fontSize = 10.sp, color = CpCyan)

                                    Button(
                                        onClick = { selectedSubmissionToReviewId = sub.submissionId },
                                        colors = ButtonDefaults.buttonColors(containerColor = HpRed),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("ให้คะแนน (HP/EP/CP Review)", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Praise" -> {
                // Praise system launcher
                Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("🎉 เครื่องมือกระจายความปีติ (Interactive Praise Broadcast)", fontSize = 13.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                        Text("เลือกเป้าหมายอัศวินเพื่อกระจายสารพรูพริ้วลอยดิ่ง บนหน้าจอเมื่อล็อกอิน", fontSize = 11.sp, color = MutedText)

                        OutlinedTextField(
                            value = selectedStudentIdForPraise,
                            onValueChange = { selectedStudentIdForPraise = it },
                            label = { Text("รแัศวิน เช่น s001") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                        )

                        OutlinedTextField(
                            value = praiseMessageText,
                            onValueChange = { praiseMessageText = it },
                            label = { Text("ข้อความยกย่อง เช่น 'ภารกิจลับสำเร็จ EXP +20 สระดีก้าวหน้า!'") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                        )

                        Button(
                            onClick = {
                                if (praiseMessageText.isNotBlank()) {
                                    viewModel.sendDirectPraise(selectedStudentIdForPraise, praiseMessageText)
                                    praiseMessageText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SoftSuccess),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("เป่าความปีติออกหน้าจอ!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            "Students" -> {
                // Interactive statistics analyzer for teacher
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(students) { stud ->
                        Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.5f))) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("อัศวิน: ${stud.studentId} (${stud.currentTitle})", fontSize = 12.sp, color = BrightWhite, fontWeight = FontWeight.Bold)
                                    Text("เกรดประมาณการ: ${viewModel.calculateGrade(stud.hp)}", fontSize = 10.sp, color = MutedText)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IndicatorValueBox("HP: ${stud.hp}", tint = HpRed)
                                    IndicatorValueBox("EP: ${stud.ep}", tint = EpYellow)
                                    IndicatorValueBox("CP: ${stud.cp}", tint = CpCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal view for Review
    if (selectedSubmissionToReviewId != null) {
        val activeReviewId = selectedSubmissionToReviewId!!

        AlertDialog(
            onDismissRequest = { selectedSubmissionToReviewId = null },
            title = { Text("ให้เกรดคำนวณ HP & วินัย EP", color = BrightWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = addedHp,
                        onValueChange = { addedHp = it },
                        label = { Text("คะแนนความเชี่ยวชาญ (HP) สูงสุด 30") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                    )

                    OutlinedTextField(
                        value = addedEp,
                        onValueChange = { addedEp = it },
                        label = { Text("คะแนนจิตพิสัย (EP) สูงสุด 10") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                    )

                    OutlinedTextField(
                        value = addedCp,
                        onValueChange = { addedCp = it },
                        label = { Text("แต้มอุทิศช่วยงาน (CP) สูงสุด 10") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                    )

                    OutlinedTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        label = { Text("คำชื่นชมแคมเปญ") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = BrightWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val hpVal = addedHp.toIntOrNull() ?: 15
                        val epVal = addedEp.toIntOrNull() ?: 5
                        val cpVal = addedCp.toIntOrNull() ?: 5
                        viewModel.applySubmissionGrade(activeReviewId, hpVal, epVal, cpVal, feedbackText)
                        selectedSubmissionToReviewId = null
                        feedbackText = ""
                    }
                ) {
                    Text("อนุมัติส่งคะแนน")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSubmissionToReviewId = null }) {
                    Text("ปิด")
                }
            },
            containerColor = DarkSurfaceCard
        )
    }
}

@Composable
fun IndicatorValueBox(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .background(tint.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tint)
    }
}

// --- PARENT DASHBOARD ---
@Composable
fun ParentDashboard(viewModel: ClassRoyaleViewModel) {
    val studentProfile by viewModel.currentStudentProfile.collectAsState()
    val logs by viewModel.allLogs.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("👪 หน้าต่างสำหรับผู้ปกครอง (Parent Console)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SoftSuccess)
                    Text("คอยสังเกตการณ์ สภาพความก้าวหน้าและการรักษาวินัยแบบเรียลไทม์", fontSize = 11.sp, color = MutedText)
                }
            }
        }

        if (studentProfile == null) {
            item {
                Text("ไม่พบโปรไฟล์บุตรหลานที่เชื่อมโยง!", color = HpRed, fontSize = 12.sp)
            }
        } else {
            val student = studentProfile!!
            val totalExp = viewModel.calculateExp(student.hp, student.ep, student.cp)

            item {
                Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🧸 สรุปสถานะบุตรหลาน: นาย กิตติพงษ์ แก้ววิจิตร", fontSize = 13.sp, color = EpYellow, fontWeight = FontWeight.Bold)
                        Text("ระดับสระสะพรั่งวิทยา: เลเวล ${student.level} (${student.rank})", fontSize = 11.sp, color = BrightWhite)
                        
                        Divider(color = DarkSurface, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("❤️ คะแนนวิชาการ HP: ${student.hp}/100", fontSize = 11.sp, color = HpRed)
                            Text("⚡ คะแนนความประพฤติ EP: ${student.ep}/100", fontSize = 11.sp, color = EpYellow)
                        }

                        Text("✨ สรุปเกรดเฉลี่ยทางการโดยรวม: เกรด ${viewModel.calculateGrade(student.hp)}", fontSize = 11.sp, color = SoftSuccess, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Real Selfie Attendance Records for assurance
            item {
                Text("📸 ประมวลภาพถ่ายเข้าห้องเรียน (Face Verification Logs)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrightWhite)
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(Color.Black, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Face, contentDescription = null, tint = SoftSuccess)
                            }
                            Column {
                                Text("เช็คเรียน: 08:31:02 วันนี้", fontSize = 11.sp, color = BrightWhite, fontWeight = FontWeight.Bold)
                                Text("ภาพสแกนใบหน้าได้รับการยืนยันบันทึกสำเร็จ", fontSize = 10.sp, color = MutedText)
                            }
                        }
                    }
                }
            }

            item {
                Text("💬 ล็อกความพฤติล่าสุด", fontSize = 12.sp, color = MutedText, fontWeight = FontWeight.Bold)
            }

            val parentLogs = logs.filter { it.userId == "u001" || it.userId == student.studentId }
            items(parentLogs) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.3f))) {
                    Row(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.description, fontSize = 11.sp, color = BrightWhite, modifier = Modifier.weight(1f))
                        Text(log.eventType, fontSize = 10.sp, color = EpYellow)
                    }
                }
            }
        }
    }
}

// --- DIRECTOR DASHBOARD ---
@Composable
fun DirectorDashboard(viewModel: ClassRoyaleViewModel) {
    val students by viewModel.allStudents.collectAsState()
    val logs by viewModel.allLogs.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("👑 วิสัยทัศน์ผู้บริหารระดับประเทศ (Director KPIs)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EpYellow)
                    Text("ตรวจสอบสุขภาพองค์รวมรายวันและสัดส่วนนักเรียนกลุ่มเสี่ยงวิชาการ", fontSize = 11.sp, color = MutedText)
                }
            }
        }

        // Executive high level analytic cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(modifier = Modifier.weight(1f).height(90.dp), colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.Center) {
                        Text("ค่าเฉลี่ยสิทธิเรียน", fontSize = 11.sp, color = MutedText)
                        Text("96.2%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = SoftSuccess)
                        Text("เข้าเรียนตรงตาม GPS", fontSize = 9.sp, color = SoftSuccess)
                    }
                }

                Card(modifier = Modifier.weight(1f).height(90.dp), colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.Center) {
                        Text("เฉลี่ยเลเวลบุกเบิก", fontSize = 11.sp, color = MutedText)
                        Text("LV. 11.60", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = EpYellow)
                        Text("เป้าหมายทั้งสมรภูมิคือ LV.15", fontSize = 9.sp, color = MutedText)
                    }
                }
            }
        }

        // Outstanding high status students
        item {
            Text("🎗️ เกียรติยศสูงสุด: ผู้เป็นแบบอย่างอัศวิน (Outstanding Stars)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EpYellow)
        }

        val starStudents = students.filter { it.hp >= 80 }
        items(starStudents) { stud ->
            Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.5f))) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("รหัส: ${stud.studentId} — ${stud.currentTitle}", fontSize = 11.sp, color = BrightWhite, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .background(EpYellow.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("HP: ${stud.hp}", color = EpYellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Outstanding struggling risk students (HP < 50) - ร / มส
        item {
            Text("⚠️ เฝ้าระวัง: กลุ่มเสี่ยงวิชาการติด มส / ร (Struggling Candidates)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HpRed)
        }

        val strugglingStudents = students.filter { it.hp < 50 }
        if (strugglingStudents.isEmpty()) {
            item {
                Text("ไม่มีนักเรียนต่ำกว่าเกณฑ์ความถนัดในปัจจุบัน", color = SoftSuccess, fontSize = 11.sp)
            }
        } else {
            items(strugglingStudents) { stud ->
                Card(colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("รหัส: ${stud.studentId} — พลัง HP ${stud.hp}", fontSize = 11.sp, color = BrightWhite, fontWeight = FontWeight.Bold)
                            Text("เสี่ยงต่อการสอบคลาดเลื่อน ร / มส", fontSize = 9.sp, color = HpRed)
                        }
                        
                        Button(
                            onClick = { /* trigger notification simulation */ },
                            colors = ButtonDefaults.buttonColors(containerColor = HpRed),
                            modifier = Modifier.height(28.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("พบบุคลากร", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// --- SYSTEM LOGS SCREEN (ADMIN) ---
@Composable
fun SystemLogsDashboard(viewModel: ClassRoyaleViewModel) {
    val logs by viewModel.allLogs.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("⚙️ บันทึกระบบคลาวด์สังฆสัญจร (Live Sheet Log Monitor)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Purple80)
                Text("ตรวจสอบทุก Events ทั่วแผนก (HP, EP, CP Updates, PDPA, Warnings)", fontSize = 11.sp, color = MutedText)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(logs) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "ผู้กระทำ: " + log.userId,
                                fontSize = 10.sp,
                                color = EpYellow,
                                fontWeight = FontWeight.Bold
                            )
                            Text(log.timestamp, fontSize = 9.sp, color = MutedText)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(log.description, fontSize = 11.sp, color = BrightWhite)
                        
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("เหตุการณ์ประเภท: ${log.eventType}", fontSize = 9.sp, color = CpCyan)
                    }
                }
            }
        }
    }
}

// --- OVERLAY GREETING FLOATER ---
@Composable
fun PraiseOverlay(message: String, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            delay(3500)
            onDismiss()
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
            border = BorderStroke(2.dp, EpYellow),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clickable { onDismiss() },
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    Icons.Default.Celebration,
                    contentDescription = null,
                    tint = EpYellow,
                    modifier = Modifier.size(56.dp)
                )

                Text(
                    message,
                    color = BrightWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    "แตะเพื่อกลับสู่หอธรรมศาสตร์วิทยาศาสตร์",
                    fontSize = 11.sp,
                    color = MutedText
                )
            }
        }
    }
}

@Composable
fun FreeFireWebDashboard(viewModel: ClassRoyaleViewModel) {
    val student by viewModel.currentStudentProfile.collectAsState()
    val user by viewModel.currentUser.collectAsState()

    val context = LocalContext.current
    val studentName = student?.let { s -> user?.fullname ?: "ปฏิธาน อัศวเวช" } ?: "ปฏิธาน อัศวเวช"
    val classroom = user?.classroom ?: "ม.5/1"
    val hp = student?.hp ?: 85
    val ep = student?.ep ?: 90
    val cp = student?.cp ?: 75
    val level = student?.level ?: 5
    val title = student?.currentTitle ?: "นักรบคุณธรรม"

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            // Inject actual Room Database parameters into the HTML5 Free fire web client
                            val script = "javascript:if(typeof updateFromAndroid === 'function') { updateFromAndroid('$studentName', '$classroom', $hp, $ep, $cp, $level, '$title'); }"
                            view?.evaluateJavascript(script, null)
                        }
                    }
                    loadUrl("file:///android_asset/freefire_web/index.html")
                }
            },
            update = { webView ->
                val script = "javascript:if(typeof updateFromAndroid === 'function') { updateFromAndroid('$studentName', '$classroom', $hp, $ep, $cp, $level, '$title'); }"
                webView.evaluateJavascript(script, null)
            }
        )
    }
}
