package com.amozeshyar.app.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.amozeshyar.app.data.AppInfo
import com.amozeshyar.app.data.AppUpdates
import com.amozeshyar.app.data.Appointment
import com.amozeshyar.app.data.AttendanceRecord
import com.amozeshyar.app.data.Behavior
import com.amozeshyar.app.data.ClassRoom
import com.amozeshyar.app.data.Exam
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.PhotoStore
import com.amozeshyar.app.data.ScheduleSlot
import com.amozeshyar.app.data.School
import com.amozeshyar.app.data.Student
import com.amozeshyar.app.data.TeacherBackupIO
import com.amozeshyar.app.data.TeacherState
import com.amozeshyar.app.data.UiPrefs
import com.amozeshyar.app.data.WEEK_DAYS
import com.amozeshyar.app.data.WeeklySchedule
import com.amozeshyar.app.data.attendanceLabel
import com.amozeshyar.app.data.classesIn
import com.amozeshyar.app.data.currentClassIds
import com.amozeshyar.app.data.ensureSchools
import com.amozeshyar.app.data.isTermLocked
import com.amozeshyar.app.data.upcomingClassIds
import com.amozeshyar.app.data.schedulePatternMatches
import com.amozeshyar.app.data.statusLabel
import com.amozeshyar.app.data.uid
import com.amozeshyar.app.notify.ExamReminderScheduler
import com.amozeshyar.app.sync.CloudSync
import com.amozeshyar.app.util.Jalali
import com.amozeshyar.app.util.toFa
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private enum class TeacherOverlay { THEME, ABOUT, GUIDE, SUPPORT }

@Composable
fun TeacherApp(
    store: JsonStore<TeacherState>,
    onSwitchRole: () -> Unit = {},
    onOpenActivation: () -> Unit = {},
    onOpenLock: () -> Unit = {}
) {
    val state = store.value
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var openClassId by remember { mutableStateOf<String?>(null) }
    var classDetailTab by remember { mutableStateOf(0) }
    var showClassDialog by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<ClassRoom?>(null) }
    var deletingClass by remember { mutableStateOf<ClassRoom?>(null) }
    var classSchoolId by remember { mutableStateOf("") }
    var showSchoolDialog by remember { mutableStateOf(false) }
    var editingSchool by remember { mutableStateOf<School?>(null) }
    var deletingSchool by remember { mutableStateOf<School?>(null) }
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf<TeacherOverlay?>(null) }
    var showWhatsNew by remember { mutableStateOf(AppUpdates.shouldShow(context)) }
    var showExitDialog by remember { mutableStateOf(false) }
    var pendingExitAfterBackup by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val online = CloudSync.isValidCode(state.connectCode)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, "اجازه اعلان داده نشد؛ یادآوری آزمون در نوار اعلان نمایش داده نمی‌شود", Toast.LENGTH_LONG).show()
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        store.update { it.ensureSchools() }
        ExamReminderScheduler.ensureChannel(context)
        ExamReminderScheduler.rescheduleSaved(context)
        runCatching { com.amozeshyar.app.data.HolidayRepo.ensureYear(context, Jalali.todayIso()) }
        if (store.value.classes.any { it.exams.isNotEmpty() }) {
            requestNotificationPermissionIfNeeded()
        }
    }

    LaunchedEffect(state.connectCode) {
        val code = state.connectCode
        if (CloudSync.isValidCode(code)) {
            while (true) {
                try {
                    val result = CloudSync.fetch(code, store.value.lastSync)
                    if (result.appointments.isNotEmpty() || result.newestSeconds > store.value.lastSync) {
                        store.update { s ->
                            CloudSync.mergeInto(s.appointments, result.appointments)
                            if (result.newestSeconds > s.lastSync) s.lastSync = result.newestSeconds
                        }
                    }
                } catch (_: Exception) {
                }
                delay(12000L)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(TeacherBackupIO.encode(store.value).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "پشتیبان استاد ذخیره شد", Toast.LENGTH_SHORT).show()
                if (pendingExitAfterBackup) {
                    pendingExitAfterBackup = false
                    (context as? Activity)?.finish()
                }
            }.onFailure {
                Toast.makeText(context, "خطا در ذخیره پشتیبان", Toast.LENGTH_SHORT).show()
                pendingExitAfterBackup = false
            }
        } else {
            pendingExitAfterBackup = false
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val parsed = text?.let { TeacherBackupIO.decode(it, context) } ?: error("invalid")
                store.set(parsed)
            }.onSuccess {
                Toast.makeText(context, "پشتیبان بازگردانی شد", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "فایل معتبر نیست", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun openOverlay(value: TeacherOverlay) {
        overlay = value
        closeDrawer()
    }

    BackHandler(enabled = true) {
        when {
            showExitDialog -> showExitDialog = false
            showWhatsNew -> showWhatsNew = false
            overlay != null -> overlay = null
            pickerMode != null -> pickerMode = null
            openClassId != null -> openClassId = null
            drawerState.isOpen -> closeDrawer()
            tab != 0 -> tab = 0
            else -> showExitDialog = true
        }
    }

    if (showExitDialog) {
        ExitDialog(
            onDismiss = { showExitDialog = false },
            onBackupAndExit = {
                showExitDialog = false
                pendingExitAfterBackup = true
                exportLauncher.launch(TeacherBackupIO.fileName(store.value))
            },
            onExit = {
                showExitDialog = false
                (context as? Activity)?.finish()
            }
        )
    }

    if (showWhatsNew) {
        WhatsNewDialog(onDismiss = { showWhatsNew = false })
    }

    if (overlay != null) {
        when (overlay) {
            TeacherOverlay.THEME -> ThemeSettingsScreen { overlay = null }
            TeacherOverlay.ABOUT -> AboutDeveloperScreen { overlay = null }
            TeacherOverlay.GUIDE -> GuideScreen(
                onBack = { overlay = null },
                onOpenWhatsNew = { showWhatsNew = true }
            )
            TeacherOverlay.SUPPORT -> SupportScreen { overlay = null }
            null -> {}
        }
        return
    }

    val currentPicker = pickerMode
    if (currentPicker != null) {
        ClassPickerScreen(
            state = state,
            title = if (currentPicker == "behaviors") "گزارش رفتار" else "آزمون‌ها و نمرات",
            subtitle = if (currentPicker == "behaviors") {
                "یک کلاس را برای ثبت رفتار انتخاب کنید"
            } else {
                "یک کلاس را برای آزمون و نمره انتخاب کنید"
            },
            onSelect = { id ->
                classDetailTab = if (currentPicker == "behaviors") 8 else 5
                openClassId = id
                pickerMode = null
            },
            onBack = { pickerMode = null }
        )
        return
    }

    val currentClassId = openClassId
    if (currentClassId != null) {
        ClassDetailScreen(
            store = store,
            classId = currentClassId,
            initialTab = classDetailTab,
            onBack = { openClassId = null },
            onNeedNotificationPermission = { requestNotificationPermissionIfNeeded() }
        )
        return
    }

    val title = when (tab) {
        1 -> "آموزشگاه‌ها"
        2 -> "برنامه هفتگی"
        3 -> "قرارها و هماهنگی"
        4 -> "تنظیمات"
        else -> "خانه"
    }
    val subtitle = when (tab) {
        0 -> Jalali.faJalali(Jalali.todayIso())
        1 -> "آموزشگاه، کلاس و فراگیر"
        2 -> "برنامه درسی هفتگی"
        3 -> "هماهنگی آنلاین و قرارها"
        else -> "پشتیبان‌گیری و امنیت"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            TeacherDrawer(
                state = state,
                statusLabel = com.amozeshyar.app.license.LicenseManager.statusLabel(),
                onProfile = { tab = 4; closeDrawer() },
                onClasses = { tab = 1; closeDrawer() },
                onAppointments = { tab = 3; closeDrawer() },
                onSettings = { tab = 4; closeDrawer() },
                onTheme = { openOverlay(TeacherOverlay.THEME) },
                onGuide = { openOverlay(TeacherOverlay.GUIDE) },
                onWhatsNew = { closeDrawer(); showWhatsNew = true },
                onQuickBackup = {
                    closeDrawer()
                    exportLauncher.launch(TeacherBackupIO.fileName(store.value))
                },
                onAbout = { openOverlay(TeacherOverlay.ABOUT) },
                onSupport = { openOverlay(TeacherOverlay.SUPPORT) },
                onSwitchRole = { closeDrawer(); onSwitchRole() },
                onActivation = { closeDrawer(); onOpenActivation() },
                onLock = { closeDrawer(); onOpenLock() }
            )
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = title,
                    subtitle = subtitle,
                    online = online,
                    onMenu = { scope.launch { drawerState.open() } }
                )
            },
            floatingActionButton = {
                if (tab == 1) {
                    FloatingActionButton(
                        onClick = {
                            editingClass = null
                            classSchoolId = state.schools.firstOrNull()?.id.orEmpty()
                            showClassDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "کلاس جدید")
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                when (tab) {
                    0 -> TeacherHome(
                        state = state,
                        onOpenClasses = { tab = 1 },
                        onOpenClass = { openClassId = it },
                        onOpenSchedule = { tab = 2 },
                        onOpenAppointments = { tab = 3 },
                        onOpenBehaviors = { pickerMode = "behaviors" },
                        onOpenExams = { pickerMode = "exams" },
                        onOpenExamClass = { id ->
                            classDetailTab = 9
                            openClassId = id
                        }
                    )
                    1 -> TeacherClasses(
                        state = state,
                        onOpenClass = { openClassId = it },
                        onAddClass = { schoolId ->
                            editingClass = null
                            classSchoolId = schoolId
                            showClassDialog = true
                        },
                        onEditClass = {
                            editingClass = it
                            classSchoolId = it.schoolId
                            showClassDialog = true
                        },
                        onDeleteClass = { deletingClass = it },
                        onMoveClass = { classroom, direction ->
                            store.update { s ->
                                val siblings = s.classes.withIndex().filter { it.value.schoolId == classroom.schoolId }
                                val local = siblings.indexOfFirst { it.value.id == classroom.id }
                                val target = siblings.getOrNull(local + direction) ?: return@update
                                val current = s.classes.indexOfFirst { it.id == siblings[local].value.id }
                                val other = s.classes.indexOfFirst { it.id == target.value.id }
                                if (current >= 0 && other >= 0) {
                                    val temp = s.classes[current]
                                    s.classes[current] = s.classes[other]
                                    s.classes[other] = temp
                                }
                            }
                        },
                        onAddSchool = {
                            editingSchool = null
                            showSchoolDialog = true
                        },
                        onEditSchool = {
                            editingSchool = it
                            showSchoolDialog = true
                        },
                        onDeleteSchool = { deletingSchool = it },
                        onMoveSchool = { school, direction ->
                            store.update { s ->
                                val index = s.schools.indexOfFirst { it.id == school.id }
                                val target = index + direction
                                if (index >= 0 && target in s.schools.indices) {
                                    val temp = s.schools[index]
                                    s.schools[index] = s.schools[target]
                                    s.schools[target] = temp
                                }
                            }
                        }
                    )
                    2 -> TeacherSchedule(store, state)
                    3 -> AppointmentsScreen(
                        role = "teacher",
                        myName = state.teacherName,
                        appointments = state.appointments.toList(),
                        connectCode = state.connectCode,
                        lastSync = state.lastSync,
                        onSetCode = { code ->
                            store.update { it.connectCode = code; it.lastSync = 0L }
                        },
                        onUpsert = { appointment ->
                            store.update { s ->
                                val index = s.appointments.indexOfFirst { it.id == appointment.id }
                                if (appointment.deleted) {
                                    if (index >= 0) s.appointments.removeAt(index)
                                } else if (index >= 0) {
                                    s.appointments[index] = appointment
                                } else {
                                    s.appointments.add(appointment)
                                }
                            }
                        },
                        onMergeRemote = { remote, newest ->
                            store.update { s ->
                                CloudSync.mergeInto(s.appointments, remote)
                                if (newest > s.lastSync) s.lastSync = newest
                            }
                        }
                    )
                    else -> TeacherMore(
                        store = store,
                        state = state,
                        onOpenAppointments = { tab = 3 },
                        onSwitchRole = onSwitchRole,
                        onOpenActivation = onOpenActivation,
                        onOpenLock = onOpenLock,
                        onExport = { exportLauncher.launch(TeacherBackupIO.fileName(store.value)) },
                        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        onOpenTheme = { overlay = TeacherOverlay.THEME },
                        onOpenGuide = { overlay = TeacherOverlay.GUIDE },
                        onOpenWhatsNew = { showWhatsNew = true },
                        onOpenAbout = { overlay = TeacherOverlay.ABOUT }
                    )
                }
            }
        }
    }

    if (showClassDialog) {
        ClassFormDialog(
            existing = editingClass,
            schoolId = classSchoolId,
            onDismiss = { showClassDialog = false },
            onSave = { newClass ->
                store.update { s ->
                    val index = s.classes.indexOfFirst { it.id == newClass.id }
                    if (index >= 0) s.classes[index] = newClass else s.classes.add(newClass)
                }
                showClassDialog = false
            }
        )
    }

    if (showSchoolDialog) {
        SchoolFormDialog(
            existing = editingSchool,
            onDismiss = { showSchoolDialog = false },
            onSave = { school ->
                store.update { s ->
                    val index = s.schools.indexOfFirst { it.id == school.id }
                    if (index >= 0) s.schools[index] = school else s.schools.add(school)
                    if (s.schoolName.isBlank()) s.schoolName = school.name
                }
                showSchoolDialog = false
            }
        )
    }

    val deleteClass = deletingClass
    if (deleteClass != null) {
        ConfirmDialog(
            title = "حذف کلاس",
            message = "کلاس «${deleteClass.name}» و همه اطلاعات آن حذف شود؟",
            onConfirm = {
                store.update { s -> s.classes.removeAll { it.id == deleteClass.id } }
            },
            onDismiss = { deletingClass = null }
        )
    }

    val deleteSchool = deletingSchool
    if (deleteSchool != null) {
        ConfirmDialog(
            title = "حذف آموزشگاه",
            message = "آموزشگاه «${deleteSchool.name}» همراه همه کلاس‌های آن حذف شود؟",
            onConfirm = {
                store.update { s ->
                    if (s.schools.size > 1) {
                        s.classes.removeAll { it.schoolId == deleteSchool.id }
                        s.schools.removeAll { it.id == deleteSchool.id }
                    }
                }
                deletingSchool = null
            },
            onDismiss = { deletingSchool = null }
        )
    }
}

@Composable
private fun TeacherDrawer(
    state: TeacherState,
    statusLabel: String,
    onProfile: () -> Unit,
    onClasses: () -> Unit,
    onAppointments: () -> Unit,
    onSettings: () -> Unit,
    onTheme: () -> Unit,
    onGuide: () -> Unit,
    onWhatsNew: () -> Unit,
    onQuickBackup: () -> Unit,
    onAbout: () -> Unit,
    onSupport: () -> Unit,
    onSwitchRole: () -> Unit,
    onActivation: () -> Unit,
    onLock: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(20.dp)) {
                Avatar(state.teacherName.ifBlank { "استاد" }, 64.dp, state.teacherPhotoPath)
                Spacer(Modifier.height(10.dp))
                Text(
                    state.teacherName.ifBlank { "نام استاد" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    state.schoolName.ifBlank { "آموزشگاه ثبت نشده" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Pill(statusLabel, MaterialTheme.colorScheme.primary)
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item { DrawerItem(Icons.Filled.Person, "پروفایل استاد", onProfile) }
                item { DrawerItem(Icons.Filled.List, "کلاس‌ها", onClasses) }
                item { DrawerItem(Icons.Filled.Notifications, "قرارها و هماهنگی", onAppointments) }
                item { DrawerItem(Icons.Filled.Settings, "تنظیمات", onSettings) }
                item { DrawerItem(Icons.Filled.Palette, "تم و رنگ", onTheme) }
                item { DrawerItem(Icons.Filled.MenuBook, "راهنما", onGuide) }
                item { DrawerItem(Icons.Filled.Info, "چه چیزی جدید است؟", onWhatsNew) }
                item { DrawerItem(Icons.Filled.Refresh, "پشتیبان‌گیری سریع", onQuickBackup) }
                item { DrawerItem(Icons.Filled.Info, "درباره توسعه‌دهنده", onAbout) }
                item { DrawerItem(Icons.Filled.SupportAgent, "پشتیبانی", onSupport) }
                item { DrawerItem(Icons.Filled.VerifiedUser, "وضعیت فعال‌سازی", onActivation) }
                item { DrawerItem(Icons.Filled.Lock, "قفل برنامه", onLock) }
                item {
                    Text(
                        AppInfo.label,
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(title) },
        icon = { Icon(icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
    )
}

@Composable
private fun OldTeacherBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(86.dp)
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarItem(Icons.Filled.Home, "آموزشگاه", selected == 0) { onSelect(0) }
                BottomBarItem(Icons.Filled.DateRange, "برنامه", selected == 2) { onSelect(2) }
                Spacer(Modifier.width(56.dp))
                BottomBarItem(Icons.Filled.Mood, "رفتار", selected == 5) { onSelect(5) }
                BottomBarItem(Icons.Filled.Assignment, "آزمون‌ها", selected == 6) { onSelect(6) }
            }
        }
        FloatingActionButton(
            onClick = { onSelect(1) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .size(56.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp)
        ) {
            Icon(Icons.Filled.School, contentDescription = "آموزشگاه‌ها")
        }
    }
}

@Composable
private fun BottomBarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(24.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun ClassPickerScreen(
    state: TeacherState,
    title: String,
    subtitle: String,
    onSelect: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = title,
                subtitle = subtitle,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.classes.isEmpty()) {
                item {
                    EmptyState(
                        "🏫",
                        "کلاسی ثبت نشده",
                        "ابتدا از بخش آموزشگاه یک کلاس بسازید."
                    )
                }
            } else {
                val currentIds = state.currentClassIds(Jalali.todayIso(), currentClockText())
                val upcomingIds = state.upcomingClassIds(Jalali.todayIso(), currentClockText())
                items(state.classes, key = { it.id }) { classroom ->
                    TeacherClassCard(
                        classroom = classroom,
                        onClick = { onSelect(classroom.id) },
                        highlight = classroom.id in currentIds,
                        upcoming = classroom.id in upcomingIds
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherHome(
    state: TeacherState,
    onOpenClasses: () -> Unit,
    onOpenClass: (String) -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenAppointments: () -> Unit,
    onOpenBehaviors: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenExamClass: (String) -> Unit
) {
    val classes = state.classes.toList()
    val studentsCount = classes.sumOf { it.students.size }
    val pending = state.appointments.count { it.status == "pending" }
    val today = Jalali.todayIso()
    val currentIds = state.currentClassIds(today, currentClockText())
    val upcomingIds = state.upcomingClassIds(today, currentClockText())
    val todayAppointments = state.appointments.filter { it.date == today }
    val upcoming = state.appointments
        .filter { it.date >= today }
        .sortedWith(compareBy({ it.date }, { it.time }))
        .take(3)
    val todaySlots = (state.classes.flatMap { classroom ->
        classroom.weeklySchedule.rows.map { row ->
            row.copy(title = row.title.ifBlank { classroom.name }, classId = classroom.id)
        }
    } + state.schedule)
        .filter { it.day == currentWeekdayIndex() && schedulePatternMatches(it, today) }
        .sortedBy { it.start }
    val upcomingExams = state.classes
        .flatMap { classroom -> classroom.exams.map { classroom to it } }
        .filter { it.second.date >= today }
        .sortedBy { it.second.date }
        .take(4)
    val schoolSummary = state.schools.map { school ->
        val count = state.classes.count { it.schoolId == school.id }
        "${school.name}: ${toFa(count)} کلاس"
    }.filter { !it.contains(": ۰ کلاس") }.ifEmpty {
        listOf("بدون آموزشگاه: ${toFa(state.classes.count { it.schoolId.isBlank() })} کلاس")
            .filter { state.classes.any { it.schoolId.isBlank() } }
    }
    val studentSummary = classes.map { classroom ->
        val prefix = classroom.subject.trim().firstOrNull()?.toString() ?: classroom.name.trim().firstOrNull()?.toString() ?: "ک"
        val code = classroom.name.trim().split(" ").lastOrNull().orEmpty().ifBlank { classroom.name.takeLast(4) }
        "$prefix ${code}: ${toFa(classroom.students.size)}نفر"
    }
    val examSummary = upcomingExams.map { (classroom, exam) ->
        val prefix = classroom.subject.trim().firstOrNull()?.toString() ?: classroom.name.trim().firstOrNull()?.toString() ?: "ک"
        val code = classroom.name.trim().split(" ").lastOrNull().orEmpty().ifBlank { classroom.name.takeLast(4) }
        "$prefix ${code} • ${Jalali.faJalali(exam.date)}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GradientHeader(
                title = "سلام، ${state.teacherName.ifBlank { "استاد" }} 👋",
                subtitle = Jalali.faJalali(today) + " • " + Jalali.faWeekday(today),
                badge = state.schoolName.ifBlank { null }
            )
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlipStatCard(
                        frontValue = toFa(classes.size),
                        frontLabel = "کلاس",
                        icon = Icons.Filled.School,
                        gradient = listOf(Color(0xFF7A1F2B), Color(0xFFD65A5A)),
                        backLines = schoolSummary.ifEmpty { listOf("آموزشگاهی ثبت نشده") },
                        modifier = Modifier.weight(1f)
                    )
                    FlipStatCard(
                        frontValue = toFa(studentsCount),
                        frontLabel = "فراگیر",
                        icon = Icons.Filled.Person,
                        gradient = listOf(Color(0xFF0F766E), Color(0xFF34D399)),
                        backLines = studentSummary.ifEmpty { listOf("فراگیری ثبت نشده") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlipStatCard(
                        frontValue = toFa(upcomingExams.size),
                        frontLabel = "آزمون‌های نزدیک",
                        icon = Icons.Filled.Assignment,
                        gradient = listOf(Color(0xFFB45309), Color(0xFFF59E0B)),
                        backLines = examSummary.ifEmpty { listOf("آزمون نزدیکی ثبت نشده") },
                        modifier = Modifier.weight(1f)
                    )
                    FlipStatCard(
                        frontValue = toFa(todayAppointments.size),
                        frontLabel = "قرار امروز",
                        icon = Icons.Filled.DateRange,
                        gradient = listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8)),
                        backLines = listOf("به‌زودی"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("دسترسی سریع")
                ThinActionRow("مدیریت کلاس‌ها", "مدیریت آموزشگاه‌ها و کلاس‌ها", "📚", onOpenClasses)
                ThinActionRow("برنامه هفتگی", "مشاهده و ویرایش زنگ‌ها", "🗓", onOpenSchedule)
                ThinActionRow("گزارش رفتار", "ثبت و بررسی رفتار فراگیران", "📝", onOpenBehaviors)
                ThinActionRow("آزمون‌ها", "ورود آزمون و نمره‌دهی", "📊", onOpenExams)
                ThinActionRow("قرارها / قرار جدید", "هماهنگی و قرارهای ثبت‌شده", "📅", onOpenAppointments)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle("آزمون‌های نزدیک") {
                    TextButton(onClick = onOpenExams) { Text("همه") }
                }
            }
        }
        if (upcomingExams.isEmpty()) {
            item {
                EmptyState("📊", "آزمون نزدیکی ثبت نشده", "با ثبت آزمون، یادآوری در نوار اعلان و همین بخش نمایش داده می‌شود.")
            }
        } else {
            items(upcomingExams, key = { "upcoming-exam-${it.second.id}" }) { (classroom, exam) ->
                UpcomingExamCard(
                    className = classroom.name,
                    exam = exam,
                    onClick = { onOpenExamClass(classroom.id) }
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle("برنامه امروز") {
                    Text(
                        "${toFa(todaySlots.size)} زنگ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (todaySlots.isEmpty()) {
            item {
                EmptyState("☕", "امروز کلاسی در برنامه نیست", "می‌توانید از تب «برنامه» زنگ‌های هفتگی را اضافه کنید.")
            }
        } else {
            items(todaySlots, key = { it.id }) { slot ->
                ScheduleRow(slot = slot, onEdit = null, onDelete = null)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle("قرارهای پیش رو") {
                    TextButton(onClick = onOpenAppointments) { Text("همه") }
                }
            }
        }
        if (upcoming.isEmpty()) {
            item { EmptyState("🗓", "قرار پیش رو ندارید", "برای هماهنگی با مدیر یک قرار بسازید.") }
        } else {
            items(upcoming, key = { it.id }) { appointment ->
                MiniAppointmentCard(appointment)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle("کلاس‌های من") {
                    TextButton(onClick = onOpenClasses) { Text("مدیریت") }
                }
            }
        }
        if (classes.isEmpty()) {
            item {
                EmptyState("📚", "اولین کلاس را بسازید", "از تب کلاس‌ها با دکمه + یک کلاس اضافه کنید.")
            }
        } else {
            items(classes, key = { it.id }) { classroom ->
                TeacherClassCard(
                    classroom = classroom,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = { onOpenClass(classroom.id) },
                    highlight = classroom.id in currentIds,
                    upcoming = classroom.id in upcomingIds
                )
            }
        }
    }
}

@Composable
private fun FlipStatCard(
    frontValue: String,
    frontLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: List<Color>,
    backLines: List<String>,
    modifier: Modifier = Modifier
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 380),
        label = "flip-$frontLabel"
    )
    Card(
        modifier = modifier
            .height(132.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable { flipped = !flipped },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradient))
                .padding(12.dp)
        ) {
            if (rotation <= 90f) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(frontValue, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
                    Text(frontLabel, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.95f), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text("برای جزئیات لمس کنید", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), textAlign = TextAlign.Center)
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(frontLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    backLines.take(4).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinActionRow(title: String, subtitle: String, emoji: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Right)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Right, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 180f })
        }
    }
}

@Composable
private fun HomeStatCard(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuickAction(
    title: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpcomingExamCard(className: String, exam: Exam, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEDE9FE)),
                contentAlignment = Alignment.Center
            ) {
                Text("📊", fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    exam.title.ifBlank { "آزمون" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    className + " • " + Jalali.faJalali(exam.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Pill("نزدیک", Color(0xFF7C3AED))
        }
    }
}

@Composable
private fun TeacherClasses(
    state: TeacherState,
    onOpenClass: (String) -> Unit,
    onAddClass: (String) -> Unit,
    onEditClass: (ClassRoom) -> Unit,
    onDeleteClass: (ClassRoom) -> Unit,
    onMoveClass: (ClassRoom, Int) -> Unit,
    onAddSchool: () -> Unit,
    onEditSchool: (School) -> Unit,
    onDeleteSchool: (School) -> Unit,
    onMoveSchool: (School, Int) -> Unit
) {
    val schools = state.schools.toList()
    val currentIds = state.currentClassIds(Jalali.todayIso(), currentClockText())
    val upcomingIds = state.upcomingClassIds(Jalali.todayIso(), currentClockText())
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("آموزشگاه‌های من", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${toFa(schools.size)} آموزشگاه • ${toFa(state.classes.size)} کلاس • ${toFa(state.classes.sumOf { it.students.size })} فراگیر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onAddSchool, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("آموزشگاه")
                }
            }
        }
        if (schools.isEmpty()) {
            item {
                EmptyState("🏫", "آموزشگاهی وجود ندارد", "با دکمه + اولین آموزشگاه خود را بسازید.")
            }
        } else {
            schools.forEachIndexed { schoolIndex, school ->
                val classes = state.classes.filter { it.schoolId == school.id }
                val schoolHighlight = classes.any { it.id in currentIds }
                item(key = "school-${school.id}") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (schoolHighlight) Color(0xFFDCFCE7)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        border = if (schoolHighlight) BorderStroke(2.dp, Color(0xFF39FF14)) else null
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            EntityIcon(school.icon, 34.dp, 24.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(school.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${toFa(classes.size)} کلاس • ${toFa(classes.sumOf { it.students.size })} فراگیر",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onAddClass(school.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "کلاس جدید", modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = { onMoveSchool(school, -1) },
                                enabled = schoolIndex > 0,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveSchool(school, 1) },
                                enabled = schoolIndex < schools.lastIndex,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onEditSchool(school) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteSchool(school) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (classes.isEmpty()) {
                    item(key = "empty-${school.id}") {
                        TextButton(onClick = { onAddClass(school.id) }) {
                            Text("اولین کلاس این آموزشگاه را بسازید")
                        }
                    }
                } else {
                    items(classes, key = { it.id }) { classroom ->
                        val classIndex = classes.indexOfFirst { it.id == classroom.id }
                        TeacherClassCard(
                            classroom = classroom,
                            onClick = { onOpenClass(classroom.id) },
                            onEdit = { onEditClass(classroom) },
                            onDelete = { onDeleteClass(classroom) },
                            onMoveUp = if (classIndex > 0) ({ onMoveClass(classroom, -1) }) else null,
                            onMoveDown = if (classIndex < classes.lastIndex) ({ onMoveClass(classroom, 1) }) else null,
                            highlight = classroom.id in currentIds,
                            upcoming = classroom.id in upcomingIds
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherClassCard(
    classroom: ClassRoom,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    highlight: Boolean = false,
    upcoming: Boolean = false
) {
    Card(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) Color(0xFFDCFCE7) else if (upcoming) Color(0xFFFFF7ED) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlight) 4.dp else 1.dp),
        border = if (highlight) BorderStroke(2.dp, Color(0xFF39FF14)) else if (upcoming) BorderStroke(1.dp, Color(0xFFF59E0B)) else null
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                EntityIcon(classroom.icon, 44.dp, 26.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    classroom.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOf(classroom.subject, classroom.grade).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "کلاس آموزشی" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("${toFa(classroom.students.size)} فراگیر", Color(0xFF4F46E5))
                    Pill("${toFa(classroom.exams.size)} آزمون", Color(0xFF0891B2))
                    if (upcoming) Pill("به‌زودی", Color(0xFFF59E0B))
                }
            }
            if (onMoveUp != null || onMoveDown != null) {
                Column {
                    if (onMoveUp != null) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onMoveDown != null) {
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniAppointmentCard(appointment: Appointment) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFEF3C7)),
                contentAlignment = Alignment.Center
            ) {
                Text("🗓", fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    appointment.title.ifBlank { "قرار" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    Jalali.faJalali(appointment.date) + " • " + toFa(appointment.time),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val color = when (appointment.status) {
                "accepted" -> Color(0xFF15803D)
                "declined" -> Color(0xFFB91C1C)
                else -> Color(0xFFB45309)
            }
            Pill(statusLabel(appointment.status), color)
        }
    }
}

@Composable
private fun ClassFormDialog(
    existing: ClassRoom?,
    schoolId: String,
    onDismiss: () -> Unit,
    onSave: (ClassRoom) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.classCode ?: "") }
    var subject by remember { mutableStateOf(existing?.subject ?: "") }
    var grade by remember { mutableStateOf(existing?.grade ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "📚") }
    var units by remember { mutableStateOf((existing?.weeklyUnits ?: 1).toString()) }
    var baseDate by remember { mutableStateOf(existing?.baseDate?.ifBlank { null } ?: com.amozeshyar.app.data.defaultAcademicBaseDate()) }
    var weeklySchedule by remember { mutableStateOf(existing?.weeklySchedule ?: WeeklySchedule()) }
    val icons = listOf("📚", "🧮", "🧪", "🌍", "🎨", "💻", "📖", "🎵", "⚽", "🧠")
    val context = LocalContext.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bitmap = PhotoStore.loadBitmap(context, uri)
            val path = bitmap?.let { PhotoStore.saveBitmap(context, it, "class-icon") }
            if (path != null) icon = path
        }
    }
    val activeRows = weeklySchedule.rows.count { it.title.isNotBlank() }
    val targetUnits = units.toIntOrNull()?.coerceAtLeast(1) ?: 1

    FormDialog(
        title = if (existing == null) "کلاس جدید" else "ویرایش کلاس",
        confirmText = if (existing == null) "ساخت کلاس" else "ذخیره",
        confirmEnabled = name.trim().isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: ClassRoom(id = uid(), createdAt = System.currentTimeMillis())
            onSave(
                base.copy(
                    name = name.trim(),
                    classCode = code.trim(),
                    subject = subject.trim(),
                    grade = grade.trim(),
                    icon = icon,
                    schoolId = base.schoolId.ifBlank { schoolId },
                    weeklySchedule = weeklySchedule,
                    weeklyUnits = targetUnits,
                    baseDate = baseDate
                )
            )
        }
    ) {
        AppTextField(name, { name = it }, "نام کلاس")
        Spacer(Modifier.height(10.dp))
        AppTextField(code, { code = it }, "کد کلاس")
        Spacer(Modifier.height(10.dp))
        AppTextField(subject, { subject = it }, "درس")
        Spacer(Modifier.height(10.dp))
        AppTextField(grade, { grade = it }, "پایه / گروه")
        Spacer(Modifier.height(10.dp))
        JalaliDateField("تاریخ شروع سال / اولین جلسه", baseDate, { baseDate = it })
        Spacer(Modifier.height(10.dp))
        AppTextField(
            units,
            { units = it.filter { ch -> ch.isDigit() }.take(2) },
            "تعداد واحد / جلسات هفتگی موردنیاز",
            keyboardType = KeyboardType.Number
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            EntityIcon(icon, 42.dp, 24.sp)
            Spacer(Modifier.width(8.dp))
            Text("آیکون کلاس", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { gallery.launch("image/*") }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("از گالری")
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icons.forEach { item ->
                FilterChip(
                    selected = icon == item,
                    onClick = { icon = item },
                    label = { Text(item, fontSize = 20.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "تعداد واحد: ${toFa(targetUnits)} • ردیف‌های فعال برنامه: ${toFa(activeRows)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (activeRows != targetUnits) {
            Text(
                "تعداد ردیف‌های فعال با تعداد واحد برابر نیست؛ فقط یک هشدار است و ساعت‌ها آزاد می‌مانند.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB45309)
            )
        }
        Spacer(Modifier.height(14.dp))
        WeeklyScheduleEditor(
            schedule = weeklySchedule,
            defaultTitle = name,
            onChange = { weeklySchedule = it }
        )
    }
}

@Composable
private fun SchoolFormDialog(
    existing: School?,
    onDismiss: () -> Unit,
    onSave: (School) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "🏫") }
    val icons = listOf("🏫", "🏢", "🎓", "📚", "🧪", "💻", "🎨", "🌍")
    val context = LocalContext.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bitmap = PhotoStore.loadBitmap(context, uri)
            val path = bitmap?.let { PhotoStore.saveBitmap(context, it, "school-icon") }
            if (path != null) icon = path
        }
    }

    FormDialog(
        title = if (existing == null) "آموزشگاه جدید" else "ویرایش آموزشگاه",
        confirmEnabled = name.trim().isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: School(id = uid())
            onSave(base.copy(name = name.trim(), icon = icon))
        }
    ) {
        AppTextField(name, { name = it }, "نام آموزشگاه")
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            EntityIcon(icon, 42.dp, 24.sp)
            Spacer(Modifier.width(8.dp))
            Text("آیکون آموزشگاه", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { gallery.launch("image/*") }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("از گالری")
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icons.forEach { item ->
                FilterChip(
                    selected = icon == item,
                    onClick = { icon = item },
                    label = { Text(item, fontSize = 20.sp) }
                )
            }
        }
    }
}

@Composable
private fun ClassDetailScreen(
    store: JsonStore<TeacherState>,
    classId: String,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onNeedNotificationPermission: () -> Unit = {}
) {
    val context = LocalContext.current
    val state = store.value
    val classroom = state.classes.find { it.id == classId }
    if (classroom == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("کلاس پیدا نشد")
                Spacer(Modifier.height(8.dp))
                Button(onClick = onBack) { Text("بازگشت") }
            }
        }
        return
    }

    var tab by remember { mutableStateOf(initialTab.coerceIn(0, 9)) }
    var showStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var deletingStudent by remember { mutableStateOf<Student?>(null) }
    var showExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<Exam?>(null) }
    var showBehaviorDialog by remember { mutableStateOf(false) }
    var editingBehavior by remember { mutableStateOf<Behavior?>(null) }
    var deletingBehavior by remember { mutableStateOf<Behavior?>(null) }
    var attendanceSessionId by remember { mutableStateOf<String?>(null) }
    var gradesExamId by remember { mutableStateOf<String?>(null) }
    var profileStudentId by remember { mutableStateOf<String?>(null) }

    val openProfileId = profileStudentId
    if (openProfileId != null) {
        StudentProfileScreen(
            store = store,
            classroom = classroom,
            studentId = openProfileId,
            onBack = { profileStudentId = null }
        )
        return
    }

    BackHandler { onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت")
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    EntityIcon(classroom.icon, 38.dp, 22.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        classroom.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        listOf(classroom.subject, classroom.grade).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "کلاس آموزشی" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Pill("${toFa(classroom.students.size)} نفر", Color(0xFF4F46E5))
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                val titles = listOf(
                    "فراگیران", "گروه‌ها", "جلسات", "حضور و غیاب", "تردد کلاسی",
                    "دفتر نمره", "آمار", "نوبت‌ها", "رفتار", "آزمون‌ها"
                )
                titles.forEachIndexed { index, title ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(title) }
                    )
                }
            }
            when (tab) {
                0 -> StudentsTab(
                    classroom = classroom,
                    onOpen = { profileStudentId = it.id },
                    onAdd = {
                        editingStudent = null
                        showStudentDialog = true
                    },
                    onEdit = {
                        editingStudent = it
                        showStudentDialog = true
                    },
                    onDelete = { deletingStudent = it },
                    onMove = { student, direction ->
                        store.update { s ->
                            val cc = s.classes.find { it.id == classroom.id } ?: return@update
                            val index = cc.students.indexOfFirst { it.id == student.id }
                            val target = index + direction
                            if (index >= 0 && target in cc.students.indices) {
                                val temp = cc.students[index]
                                cc.students[index] = cc.students[target]
                                cc.students[target] = temp
                            }
                        }
                    }
                )
                1 -> GroupsTab(store, classroom)
                2 -> SessionsTab(store, classroom) { sessionId ->
                    attendanceSessionId = sessionId
                    tab = 3
                }
                3 -> AttendanceTabV2(
                    store = store,
                    classroom = classroom,
                    initialSessionId = attendanceSessionId,
                    onOpenSessions = { tab = 2 }
                )
                4 -> TrafficTab(store, classroom)
                5 -> GradesTab(
                    store = store,
                    classroom = classroom,
                    onAddExam = {
                        if (!classroom.term1Locked || !classroom.term2Locked) {
                            editingExam = null
                            showExamDialog = true
                        }
                    },
                    initialExamId = gradesExamId
                )
                6 -> ClassStatsTab(store, classroom)
                7 -> TermsTab(store, classroom) { exam ->
                    gradesExamId = exam.id
                    tab = 5
                }
                8 -> BehaviorsTab(
                    classroom = classroom,
                    onAdd = {
                        editingBehavior = null
                        showBehaviorDialog = true
                    },
                    onEdit = {
                        editingBehavior = it
                        showBehaviorDialog = true
                    },
                    onDelete = { deletingBehavior = it }
                )
                else -> ExamsTab(
                    store = store,
                    classroom = classroom,
                    onAdd = {
                        if (!classroom.term1Locked || !classroom.term2Locked) {
                            editingExam = null
                            showExamDialog = true
                        }
                    },
                    onEdit = {
                        if (!classroom.isTermLocked(it.term)) {
                            editingExam = it
                            showExamDialog = true
                        }
                    },
                    onDelete = { exam ->
                        store.update { s ->
                            s.classes.find { it.id == classId }?.let { cc ->
                                cc.exams.removeAll { it.id == exam.id }
                                cc.grades.remove(exam.id)
                            }
                        }
                        ExamReminderScheduler.cancel(context, exam.id)
                    },
                    onOpenGrades = { exam ->
                        gradesExamId = exam.id
                        tab = 5
                    }
                )
            }
        }
    }

    if (showStudentDialog) {
        StudentFormDialog(
            existing = editingStudent,
            onDismiss = { showStudentDialog = false },
            onSave = { student ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classId } ?: return@update
                    val index = cc.students.indexOfFirst { it.id == student.id }
                    if (index >= 0) cc.students[index] = student else cc.students.add(student)
                }
                showStudentDialog = false
            }
        )
    }

    val deleteStudent = deletingStudent
    if (deleteStudent != null) {
        ConfirmDialog(
            title = "حذف فراگیر",
            message = "«${deleteStudent.name}» از این کلاس حذف شود؟",
            onConfirm = {
                store.update { s ->
                    val cc = s.classes.find { it.id == classId } ?: return@update
                    cc.students.removeAll { it.id == deleteStudent.id }
                    cc.attendance.removeAll { it.studentId == deleteStudent.id }
                    cc.behaviors.removeAll { it.studentId == deleteStudent.id }
                }
            },
            onDismiss = { deletingStudent = null }
        )
    }

    if (showExamDialog) {
        ExamFormDialog(
            existing = editingExam,
            term1Locked = classroom.term1Locked,
            term2Locked = classroom.term2Locked,
            onDismiss = { showExamDialog = false },
            onSave = { exam ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classId } ?: return@update
                    if (cc.isTermLocked(exam.term)) return@update
                    val index = cc.exams.indexOfFirst { it.id == exam.id }
                    if (index >= 0) cc.exams[index] = exam else cc.exams.add(exam)
                }
                val scheduled = ExamReminderScheduler.schedule(context, exam, classroom.name)
                if (exam.date.isNotBlank() && !scheduled) {
                    Toast.makeText(
                        context,
                        "یادآوری ثبت نشد: تاریخ آزمون گذشته است یا دسترسی زمان‌بندی آلارم در دسترس نیست",
                        Toast.LENGTH_LONG
                    ).show()
                }
                onNeedNotificationPermission()
                showExamDialog = false
            }
        )
    }

    if (showBehaviorDialog) {
        BehaviorFormDialog(
            students = classroom.students.toList(),
            existing = editingBehavior,
            onDismiss = {
                showBehaviorDialog = false
                editingBehavior = null
            },
            onSave = { behavior ->
                store.update { s ->
                    val cc = s.classes.find { it.id == classId } ?: return@update
                    val index = cc.behaviors.indexOfFirst { it.id == behavior.id }
                    if (index >= 0) cc.behaviors[index] = behavior else cc.behaviors.add(behavior)
                }
                showBehaviorDialog = false
                editingBehavior = null
            }
        )
    }

    val deleteBehavior = deletingBehavior
    if (deleteBehavior != null) {
        ConfirmDialog(
            title = "حذف رفتار",
            message = "این مورد رفتاری حذف شود؟",
            onConfirm = {
                store.update { s ->
                    s.classes.find { it.id == classId }?.behaviors?.removeAll { it.id == deleteBehavior.id }
                }
                deletingBehavior = null
            },
            onDismiss = { deletingBehavior = null }
        )
    }
}

@Composable
private fun StudentsTab(
    classroom: ClassRoom,
    onOpen: (Student) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Student) -> Unit,
    onDelete: (Student) -> Unit,
    onMove: (Student, Int) -> Unit
) {
    val students = classroom.students.toList()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${toFa(students.size)} فراگیر",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن")
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("🧑‍🎓", "فراگیر ثبت نشده", "با دکمه افزودن، لیست کلاس را کامل کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(student) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(student.name, 42.dp, student.photoPath)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    student.name,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (student.starLevel > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    StudentStars(student.starLevel, size = 13)
                                }
                            }
                            Text(
                                listOf(
                                    if (student.code.isNotBlank()) "کد: ${toFa(student.code)}" else "بدون کد",
                                    if (student.phone.isNotBlank()) toFa(student.phone) else ""
                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val index = students.indexOfFirst { it.id == student.id }
                        if (index > 0) {
                            IconButton(onClick = { onMove(student, -1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (index >= 0 && index < students.lastIndex) {
                            IconButton(onClick = { onMove(student, 1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { onEdit(student) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDelete(student) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentFormDialog(
    existing: Student?,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    FormDialog(
        title = if (existing == null) "فراگیر جدید" else "ویرایش فراگیر",
        confirmEnabled = name.trim().isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: Student(id = uid())
            onSave(base.copy(name = name.trim(), code = code.trim(), phone = phone.trim(), note = note.trim()))
        }
    ) {
        AppTextField(name, { name = it }, "نام و نام خانوادگی")
        Spacer(Modifier.height(10.dp))
        AppTextField(code, { code = it }, "کد فراگیر")
        Spacer(Modifier.height(10.dp))
        AppTextField(phone, { phone = it }, "شماره تماس", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(10.dp))
        AppTextField(note, { note = it }, "یادداشت", singleLine = false)
    }
}

@Composable
private fun AttendanceTab(store: JsonStore<TeacherState>, classroom: ClassRoom) {
    var date by remember { mutableStateOf(Jalali.todayIso()) }
    val students = classroom.students.toList()
    val records = classroom.attendance.filter { it.date == date }
    val present = records.count { it.status == "present" }
    val absent = records.count { it.status == "absent" }
    val late = records.count { it.status == "late" }

    fun setStatus(studentId: String, status: String) {
        store.update { s ->
            val cc = s.classes.find { it.id == classroom.id } ?: return@update
            cc.attendance.removeAll { it.date == date && it.studentId == studentId }
            cc.attendance.add(AttendanceRecord(studentId = studentId, status = status, date = date))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    JalaliDateField("تاریخ حضور", date, { date = it })
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("${toFa(present)} حاضر", Color(0xFF15803D))
                        Pill("${toFa(absent)} غایب", Color(0xFFB91C1C))
                        Pill("${toFa(late)} تأخیر", Color(0xFFB45309))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            store.update { s ->
                                val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                cc.attendance.removeAll { it.date == date }
                                cc.students.forEach {
                                    cc.attendance.add(AttendanceRecord(studentId = it.id, status = "present", date = date))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("همه حاضر")
                    }
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("🧑‍🎓", "فراگیر نیست", "ابتدا از تب فراگیران، افراد کلاس را اضافه کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                val status = records.find { it.studentId == student.id }?.status ?: "present"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(student.name, 38.dp, student.photoPath)
                            Spacer(Modifier.width(10.dp))
                            Text(student.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Pill(attendanceLabel(status), when (status) {
                                "absent" -> Color(0xFFB91C1C)
                                "late" -> Color(0xFFB45309)
                                else -> Color(0xFF15803D)
                            })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("present" to "حاضر", "absent" to "غایب", "late" to "تأخیر", "excused" to "مرخصی").forEach { (key, label) ->
                                FilterChip(
                                    selected = status == key,
                                    onClick = { setStatus(student.id, key) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradesTab(
    store: JsonStore<TeacherState>,
    classroom: ClassRoom,
    onAddExam: () -> Unit,
    initialExamId: String? = null
) {
    val context = LocalContext.current
    val state = store.value
    val exams = classroom.exams.toList()
    var selectedExamId by remember(exams.size, initialExamId) {
        mutableStateOf(initialExamId ?: exams.firstOrNull()?.id ?: "")
    }
    val exam = exams.find { it.id == selectedExamId } ?: exams.firstOrNull()
    val students = classroom.students.toList()
    val scores = if (exam != null) classroom.grades[exam.id] ?: emptyMap() else emptyMap()
    val filled = scores.values.count { it > 0 }
    val locked = exam?.let { classroom.isTermLocked(it.term) } == true

    if (exam == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyState("📝", "آزمونی ثبت نشده", "برای ثبت نمره، ابتدا یک آزمون بسازید.")
            Button(onClick = onAddExam, shape = RoundedCornerShape(14.dp)) { Text("ساخت آزمون") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    DropdownSelector(
                        label = "آزمون",
                        options = exams,
                        selected = exam,
                        display = { it.title + " (از ${toFa(formatScore(it.max))})" },
                        onSelect = { selectedExamId = it.id }
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill("${toFa(filled)} از ${toFa(students.size)} نمره", Color(0xFF0891B2))
                        Spacer(Modifier.weight(1f))
                        if (locked) {
                            Pill("قفل نوبت", Color(0xFFB45309))
                        } else {
                            TextButton(onClick = onAddExam) { Text("آزمون جدید") }
                        }
                    }
                    if (locked) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "این نوبت نهایی شده است؛ برای ویرایش، از تب نوبت‌ها آن را با رمز یا اثر انگشت باز کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB45309)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val stats = computeClassStats(classroom, exam.id)
                            val bitmap = ClassReportImage.renderClass(classReportData(classroom, state, exam.id, stats))
                            ClassReportImage.shareBitmap(
                                context,
                                bitmap,
                                ClassReportImage.classFileName(classroom.name, exam.title)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("تصویر لیست نمرات این آزمون")
                    }
                }
            }
        }
        if (students.isEmpty()) {
            item { EmptyState("🧑‍🎓", "فراگیر نیست", "ابتدا فراگیران کلاس را اضافه کنید.") }
        } else {
            items(students, key = { it.id }) { student ->
                val value = scores[student.id]
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(student.name, 38.dp, student.photoPath)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(student.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (value != null) {
                                Text(
                                    scoreEquivalentText(value, exam.max),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedTextField(
                            value = if (value == null) "" else formatScore(value),
                            onValueChange = { raw ->
                                if (!locked) {
                                    store.update { s ->
                                        val cc = s.classes.find { it.id == classroom.id } ?: return@update
                                        val map = cc.grades.getOrPut(exam.id) { mutableMapOf() }
                                        val number = raw.replace("٫", ".").toDoubleOrNull()
                                        if (number == null || raw.isBlank()) map.remove(student.id) else map[student.id] = number.coerceIn(0.0, exam.max)
                                    }
                                }
                            },
                            enabled = !locked,
                            modifier = Modifier.width(92.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("/ ${toFa(formatScore(exam.max))}") }
                        )
                    }
                }
            }
        }
    }
}

private fun formatScore(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)
}

@Composable
private fun ExamFormDialog(
    existing: Exam? = null,
    term1Locked: Boolean = false,
    term2Locked: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Exam) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var max by remember { mutableStateOf(existing?.max?.let { formatScore(it) } ?: "20") }
    var date by remember { mutableStateOf(existing?.date ?: Jalali.todayIso()) }
    var term by remember {
        mutableStateOf(
            existing?.term ?: if (term1Locked && !term2Locked) "term2" else "term1"
        )
    }

    FormDialog(
        title = if (existing == null) "آزمون جدید" else "ویرایش آزمون",
        confirmEnabled = title.trim().isNotEmpty() &&
            !((term == "term1" && term1Locked) || (term == "term2" && term2Locked)),
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                (existing ?: Exam(id = uid())).copy(
                    title = title.trim(),
                    max = max.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 20.0,
                    date = date,
                    term = term
                )
            )
        }
    ) {
        AppTextField(title, { title = it }, "عنوان آزمون")
        Spacer(Modifier.height(10.dp))
        AppTextField(max, { max = it }, "نمره کل", keyboardType = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        JalaliDateField("تاریخ آزمون", date, { date = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = term == "term1",
                onClick = { if (!term1Locked) term = "term1" },
                enabled = !term1Locked,
                label = { Text(if (term1Locked) "نوبت اول (قفل)" else "نوبت اول") }
            )
            FilterChip(
                selected = term == "term2",
                onClick = { if (!term2Locked) term = "term2" },
                enabled = !term2Locked,
                label = { Text(if (term2Locked) "نوبت دوم (قفل)" else "نوبت دوم") }
            )
        }
    }
}

@Composable
private fun BehaviorStatCard(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BehaviorsTab(
    classroom: ClassRoom,
    onAdd: () -> Unit,
    onEdit: (Behavior) -> Unit,
    onDelete: (Behavior) -> Unit
) {
    val behaviors = classroom.behaviors.sortedWith(compareByDescending<Behavior> { it.date }.thenByDescending { it.time }).toList()
    val positiveCount = behaviors.count { it.kind == "positive" }
    val negativeCount = behaviors.count { it.kind == "negative" }
    val noteCount = behaviors.count { it.kind != "positive" && it.kind != "negative" }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BehaviorStatCard(toFa(positiveCount), "مثبت", Color(0xFF059669), Modifier.weight(1f))
                BehaviorStatCard(toFa(negativeCount), "منفی", Color(0xFFDC2626), Modifier.weight(1f))
                BehaviorStatCard(toFa(noteCount), "یادداشت", Color(0xFF475569), Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${toFa(behaviors.size)} مورد ثبت‌شده",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ثبت رفتار")
                }
            }
        }
        if (behaviors.isEmpty()) {
            item { EmptyState("🌟", "رفتاری ثبت نشده", "تشویق، تذکر یا یادداشت‌های کلاس را اینجا ثبت کنید.") }
        } else {
            items(behaviors, key = { it.id }) { behavior ->
                val studentName = classroom.students.find { it.id == behavior.studentId }?.name ?: "فراگیر"
                val positive = behavior.kind == "positive"
                val negative = behavior.kind == "negative"
                val background = when {
                    positive -> Color(0xFFDCFCE7)
                    negative -> Color(0xFFFEE2E2)
                    else -> Color(0xFFE2E8F0)
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(background),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (positive) "🌟" else if (negative) "⚠️" else "📝", fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(studentName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (positive || negative) {
                                    Pill(
                                        if (positive) "+${toFa(behavior.points)}" else "-${toFa(behavior.points)}",
                                        if (positive) Color(0xFF15803D) else Color(0xFFB91C1C)
                                    )
                                } else {
                                    Pill("یادداشت", Color(0xFF475569))
                                }
                            }
                            if (behavior.title.isNotBlank()) {
                                Text(behavior.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            if (behavior.note.isNotBlank()) {
                                Text(behavior.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                Jalali.faJalali(behavior.date) + " • " + toFa(behavior.time),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            IconButton(onClick = { onEdit(behavior) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDelete(behavior) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BehaviorFormDialog(
    students: List<Student>,
    existing: Behavior? = null,
    onDismiss: () -> Unit,
    onSave: (Behavior) -> Unit
) {
    var studentId by remember { mutableStateOf(existing?.studentId?.takeIf { id -> students.any { it.id == id } } ?: students.firstOrNull()?.id ?: "") }
    var kind by remember { mutableStateOf(existing?.kind ?: "positive") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var points by remember { mutableStateOf(existing?.points?.toString() ?: "1") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    val now = Calendar.getInstance()
    var date by remember { mutableStateOf(existing?.date ?: Jalali.todayIso()) }
    var time by remember {
        mutableStateOf(
            existing?.time ?: String.format("%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        )
    }

    FormDialog(
        title = if (existing == null) "ثبت رفتار" else "ویرایش رفتار",
        confirmEnabled = students.isNotEmpty() && studentId.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                (existing ?: Behavior(id = uid())).copy(
                    studentId = studentId,
                    kind = kind,
                    title = title.trim(),
                    points = if (kind == "note") 0 else points.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    note = note.trim(),
                    date = date,
                    time = time
                )
            )
        }
    ) {
        if (students.isEmpty()) {
            Text("ابتدا فراگیر اضافه کنید.", color = MaterialTheme.colorScheme.error)
        } else {
            DropdownSelector(
                label = "فراگیر",
                options = students.map { it.id },
                selected = studentId,
                display = { id -> students.find { it.id == id }?.name ?: "" },
                onSelect = { studentId = it }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == "positive",
                    onClick = { kind = "positive" },
                    label = { Text("تشویق 🌟") }
                )
                FilterChip(
                    selected = kind == "negative",
                    onClick = { kind = "negative" },
                    label = { Text("تذکر ⚠️") }
                )
                FilterChip(
                    selected = kind == "note",
                    onClick = { kind = "note" },
                    label = { Text("یادداشت 📝") }
                )
            }
            Spacer(Modifier.height(10.dp))
            AppTextField(title, { title = it }, "عنوان (اختیاری)")
            if (kind != "note") {
                Spacer(Modifier.height(10.dp))
                AppTextField(points, { points = it }, "امتیاز", keyboardType = KeyboardType.Number)
            }
            Spacer(Modifier.height(10.dp))
            AppTextField(note, { note = it }, "توضیح", singleLine = false)
            Spacer(Modifier.height(10.dp))
            JalaliDateField("تاریخ رفتار", date, { date = it })
            Spacer(Modifier.height(10.dp))
            TimeField("ساعت رفتار", time, { time = it })
        }
    }
}

@Composable
private fun TeacherSchedule(store: JsonStore<TeacherState>, state: TeacherState) {
    var showSlotDialog by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<ScheduleSlot?>(null) }
    var deletingSlot by remember { mutableStateOf<ScheduleSlot?>(null) }
    val globalIds = state.schedule.map { it.id }.toSet()
    val classSlots = state.classes.flatMap { classroom ->
        classroom.weeklySchedule.rows.map { row ->
            row.copy(title = row.title.ifBlank { classroom.name }, classId = classroom.id)
        }
    }
    val slots = classSlots + state.schedule
    val today = Jalali.todayIso()
    val todayIndex = currentWeekdayIndex()
    val now = String.format(
        "%02d:%02d",
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        Calendar.getInstance().get(Calendar.MINUTE)
    )
    val currentSlotIds = slots.filter {
        it.day == todayIndex && schedulePatternMatches(it, today) && it.start <= now && now <= it.end
    }.map { it.id }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("برنامه هفتگی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${toFa(slots.size)} زنگ ثبت‌شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingSlot = null
                        showSlotDialog = true
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("زنگ")
                }
            }
        }
        items(WEEK_DAYS.indices.toList(), key = { it }) { day ->
            val daySlots = slots.filter { it.day == day }.sortedBy { it.start }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            WEEK_DAYS[day],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (daySlots.isEmpty()) "خالی" else "${toFa(daySlots.size)} زنگ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (daySlots.isEmpty()) {
                        Text(
                            "برای این روز کلاسی ثبت نشده.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    } else {
                        daySlots.forEach { slot ->
                            val isGlobal = slot.id in globalIds
                            ScheduleRow(
                                slot = slot,
                                highlight = slot.id in currentSlotIds,
                                onEdit = if (isGlobal) {
                                    {
                                        editingSlot = slot
                                        showSlotDialog = true
                                    }
                                } else {
                                    null
                                },
                                onDelete = if (isGlobal) {
                                    { deletingSlot = slot }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSlotDialog) {
        ScheduleFormDialog(
            existing = editingSlot,
            onDismiss = { showSlotDialog = false },
            onSave = { slot ->
                store.update { s ->
                    val index = s.schedule.indexOfFirst { it.id == slot.id }
                    if (index >= 0) s.schedule[index] = slot else s.schedule.add(slot)
                }
                showSlotDialog = false
            }
        )
    }

    val deleteSlot = deletingSlot
    if (deleteSlot != null) {
        ConfirmDialog(
            title = "حذف زنگ",
            message = "زنگ «${deleteSlot.title}» از برنامه حذف شود؟",
            onConfirm = {
                store.update { s -> s.schedule.removeAll { it.id == deleteSlot.id } }
            },
            onDismiss = { deletingSlot = null }
        )
    }
}

@Composable
fun ScheduleRow(
    slot: ScheduleSlot,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    highlight: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(
                if (highlight) Color(0xFF39FF14).copy(alpha = 0.22f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (highlight) Color(0xFF39FF14) else MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                toFa(slot.start) + " - " + toFa(slot.end),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(slot.title.ifBlank { "زنگ" }, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (slot.room.isNotBlank()) {
                Text(slot.room, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "ویرایش", modifier = Modifier.size(18.dp))
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ScheduleFormDialog(
    existing: ScheduleSlot?,
    onDismiss: () -> Unit,
    onSave: (ScheduleSlot) -> Unit
) {
    var day by remember { mutableStateOf(existing?.day ?: 0) }
    var start by remember { mutableStateOf(existing?.start ?: "08:00") }
    var end by remember { mutableStateOf(existing?.end ?: "09:30") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var room by remember { mutableStateOf(existing?.room ?: "") }

    FormDialog(
        title = if (existing == null) "زنگ جدید" else "ویرایش زنگ",
        confirmEnabled = title.trim().isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = {
            val base = existing ?: ScheduleSlot(id = uid())
            onSave(
                base.copy(
                    day = day,
                    start = start,
                    end = end,
                    title = title.trim(),
                    room = room.trim()
                )
            )
        }
    ) {
        DropdownSelector(
            label = "روز",
            options = WEEK_DAYS.indices.toList(),
            selected = day,
            display = { WEEK_DAYS[it] },
            onSelect = { day = it }
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField("شروع", start, { start = it }, Modifier.weight(1f))
            TimeField("پایان", end, { end = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(title, { title = it }, "عنوان کلاس")
        Spacer(Modifier.height(10.dp))
        AppTextField(room, { room = it }, "کلاس / مکان")
    }
}

@Composable
private fun TeacherMore(
    store: JsonStore<TeacherState>,
    state: TeacherState,
    onOpenAppointments: () -> Unit,
    onSwitchRole: () -> Unit,
    onOpenActivation: () -> Unit,
    onOpenLock: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenAbout: () -> Unit
) {
    var showProfile by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(state.teacherName.ifBlank { "استاد" }, 56.dp, state.teacherPhotoPath)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.teacherName.ifBlank { "نام استاد" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            state.schoolName.ifBlank { "نام آموزشگاه ثبت نشده" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showProfile = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش پروفایل")
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    MoreRow(
                        Icons.Filled.Person,
                        "پروفایل استاد",
                        "ویرایش نام و نام آموزشگاه",
                        { showProfile = true }
                    )
                    MoreRow(
                        Icons.Filled.Notifications,
                        "اتصال آنلاین و قرارها",
                        if (CloudSync.isValidCode(state.connectCode)) "کد: ${state.connectCode}" else "هنوز وصل نشده",
                        onOpenAppointments
                    )
                    MoreRow(
                        Icons.Filled.Refresh,
                        "پشتیبان‌گیری از اطلاعات",
                        "ذخیره فایل JSON برای نسخه مدیر",
                        onExport
                    )
                    MoreRow(
                        Icons.Filled.Email,
                        "بازگردانی پشتیبان",
                        "انتخاب فایل JSON",
                        onImport
                    )
                    MoreRow(
                        Icons.Filled.Palette,
                        "تم و رنگ",
                        "حالت روشن/تیره و رنگ اصلی برنامه",
                        onOpenTheme
                    )
                    MoreRow(
                        Icons.Filled.MenuBook,
                        "راهنمای برنامه",
                        "آموزش سریع بخش‌های مختلف",
                        onOpenGuide
                    )
                    MoreRow(
                        Icons.Filled.Info,
                        "چه چیزی جدید است؟",
                        "تغییرات نسخه ${toFa(AppInfo.versionName)}",
                        onOpenWhatsNew
                    )
                    MoreRow(
                        Icons.Filled.Info,
                        "درباره سازنده",
                        "محمدحسین فهیمی‌آزاد • دبیر شیمی",
                        onOpenAbout
                    )
                    MoreRow(
                        Icons.Filled.VerifiedUser,
                        "وضعیت فعال‌سازی",
                        com.amozeshyar.app.license.LicenseManager.statusLabel(),
                        onOpenActivation
                    )
                    MoreRow(
                        Icons.Filled.Lock,
                        "قفل برنامه",
                        if (com.amozeshyar.app.license.LockManager.enabled) "فعال" else "غیرفعال",
                        onOpenLock
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "رهنمود سریع",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "برای هماهنگی آنلاین، همان کد اتصال را در نسخه «آموزشیار مدیر» وارد کنید. "
                            + "قرارها روی یک کانال رمزنگاری‌شده همگام می‌شوند و نیازی به سرور اختصاصی ندارید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    if (showProfile) {
        ProfileDialog(
            name = state.teacherName,
            school = state.schoolName,
            photoPath = state.teacherPhotoPath,
            onPhotoChange = { path -> store.update { it.teacherPhotoPath = path } },
            onDismiss = { showProfile = false },
            onSave = { name, school ->
                store.update {
                    it.teacherName = name
                    it.schoolName = school
                }
                showProfile = false
            }
        )
    }
}

@Composable
fun ProfileDialog(
    name: String,
    school: String,
    photoPath: String = "",
    onPhotoChange: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val context = LocalContext.current
    var nameValue by remember { mutableStateOf(name) }
    var schoolValue by remember { mutableStateOf(school) }
    var photoValue by remember(photoPath) { mutableStateOf(photoPath) }
    var cropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) cropSource = bitmap
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bitmap = PhotoStore.loadBitmap(context, uri)
            if (bitmap != null) cropSource = bitmap
        }
    }

    FormDialog(
        title = "پروفایل",
        onDismiss = onDismiss,
        onConfirm = { onSave(nameValue.trim(), schoolValue.trim()) }
    ) {
        if (onPhotoChange != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(nameValue.ifBlank { "استاد" }, 78.dp, photoValue)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { gallery.launch("image/*") }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("از گالری")
                    }
                    OutlinedButton(onClick = { camera.launch(null) }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("دوربین")
                    }
                }
            }
            if (photoValue.isNotBlank()) {
                TextButton(
                    onClick = {
                        photoValue = ""
                        onPhotoChange("")
                    }
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حذف عکس پروفایل", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        AppTextField(nameValue, { nameValue = it }, "نام و نام خانوادگی")
        Spacer(Modifier.height(10.dp))
        AppTextField(schoolValue, { schoolValue = it }, "نام آموزشگاه")
    }

    cropSource?.let { source ->
        CropPhotoDialog(
            bitmap = source,
            onDismiss = { cropSource = null },
            onCropped = { cropped ->
                val path = PhotoStore.saveBitmap(context, cropped, "teacher")
                if (path != null) {
                    photoValue = path
                    onPhotoChange?.invoke(path)
                }
                cropSource = null
            }
        )
    }
}

private fun currentClockText(): String {
    val now = Calendar.getInstance()
    return String.format("%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
}

private fun currentWeekdayIndex(): Int {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        else -> 6
    }
}
