package com.amozeshyar.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.license.LicenseManager
import com.amozeshyar.app.license.LockManager
import com.amozeshyar.app.license.SecurityCheck

@Composable
fun AppRoot(activity: FragmentActivity) {
    val context = LocalContext.current
    val status = LicenseManager.status
    val locked = LockManager.locked
    val tampered = remember { !SecurityCheck.signatureValid(context) }
    val securityWarning = remember { SecurityCheck.warning() }

    var role by rememberSaveable { mutableStateOf<String?>(null) }
    var showActivation by rememberSaveable { mutableStateOf(false) }
    var showLock by rememberSaveable { mutableStateOf(false) }

    val teacherStore = remember { JsonStore.teacher(context) }
    val managerStore = remember { JsonStore.manager(context) }
    val trialAvailable = remember(status.state) { LicenseManager.trialAvailable(context) }

    if (tampered) {
        TamperedScreen()
        return
    }

    BackHandler(enabled = showActivation) { showActivation = false }
    BackHandler(enabled = showLock) { showLock = false }
    BackHandler(enabled = role != null && !showActivation && !showLock) { role = null }

    when {
        locked -> LockScreen(
            activity = activity,
            biometricEnabled = LockManager.biometricEnabled,
            onUnlocked = { LockManager.unlock() }
        )

        showActivation -> ActivationScreen(
            status = status,
            deviceId = LicenseManager.formattedDeviceId(context),
            trialAvailable = trialAvailable,
            onActivate = { code -> LicenseManager.activate(context, code) },
            onStartTrial = { LicenseManager.startTrial(context) },
            onRefresh = { LicenseManager.refresh(context) },
            onBack = { showActivation = false },
            securityWarning = securityWarning
        )

        showLock -> LockSettingsScreen(onBack = { showLock = false })

        !status.isActive -> ActivationScreen(
            status = status,
            deviceId = LicenseManager.formattedDeviceId(context),
            trialAvailable = trialAvailable,
            onActivate = { code -> LicenseManager.activate(context, code) },
            onStartTrial = { LicenseManager.startTrial(context) },
            onRefresh = { LicenseManager.refresh(context) },
            onBack = null,
            securityWarning = securityWarning
        )

        role == "teacher" -> TeacherApp(
            store = teacherStore,
            onSwitchRole = { role = null },
            onOpenActivation = { showActivation = true },
            onOpenLock = { showLock = true }
        )

        role == "manager" -> ManagerApp(
            store = managerStore,
            onSwitchRole = { role = null },
            onOpenActivation = { showActivation = true },
            onOpenLock = { showLock = true }
        )

        else -> RolePicker(
            status = status,
            onSelectTeacher = { role = "teacher" },
            onSelectManager = { role = "manager" },
            onOpenActivation = { showActivation = true },
            onOpenLock = { showLock = true }
        )
    }
}

@Composable
private fun TamperedScreen() {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(42.dp)
                )
            }
            Text(
                "نسخه دستکاری‌شده",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "امضای دیجیتال برنامه با نسخه رسمی مطابقت ندارد. برای حفظ امنیت، اجرا متوقف شد.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
