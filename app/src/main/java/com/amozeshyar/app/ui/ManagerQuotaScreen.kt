package com.amozeshyar.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.data.JsonStore
import com.amozeshyar.app.data.ManagerState
import com.amozeshyar.app.license.LegacyLicense
import com.amozeshyar.app.license.LicenseManager
import com.amozeshyar.app.util.toFa

@Composable
fun ManagerQuotaScreen(store: JsonStore<ManagerState>, onBack: () -> Unit) {
    val context = LocalContext.current
    val state = store.value
    var quotaCode by remember { mutableStateOf("") }
    var teacherDevice by remember { mutableStateOf("") }
    var lastCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val status = LicenseManager.status
    val licensed = status.isLicensed
    val teacherExpiry = when {
        status.expiresAt > now -> status.expiresAt
        licensed -> now + 3650L * 24L * 60L * 60L * 1000L
        else -> 0L
    }
    val limit = if (state.teacherQuotaLimit <= 0) 15 else state.teacherQuotaLimit
    val used = state.teacherQuotaUsed.coerceAtLeast(0)
    val remaining = (limit - used).coerceAtLeast(0)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "سهمیه و کد استاد",
                subtitle = "صدور کد فعال‌سازی برای دستگاه استاد",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (licensed) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (licensed) Icons.Filled.VerifiedUser else Icons.Filled.Key,
                                contentDescription = null
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                if (licensed) "نسخه مدیریت فعال است" else "ابتدا نسخه مدیریت را فعال کنید",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (licensed) {
                                "کدهای صادرشده تا تاریخ ${LicenseManager.expiryLabel(status.expiresAt)} معتبر خواهند بود."
                            } else {
                                "برای صدور کد استاد، ابتدا کد فعال‌سازی مدیر را از صفحه فعال‌سازی وارد کنید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (licensed) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "سهمیه: ${toFa(used)} از ${toFa(limit)} استفاده شده • ${toFa(remaining)} باقی‌مانده",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "افزایش سهمیه با کد توسعه‌دهنده",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "کد MQ-... مخصوص همین دستگاه مدیر است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = quotaCode,
                            onValueChange = { quotaCode = it; isError = false; message = "" },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("کد افزایش سهمیه (MQ-...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val (n, error) = LegacyLicense.applyQuotaCode(
                                        quotaCode,
                                        LicenseManager.deviceId(context)
                                    )
                                    if (n == null) {
                                        isError = true
                                        message = error
                                    } else {
                                        store.update { it.teacherQuotaLimit = limit + n }
                                        quotaCode = ""
                                        isError = false
                                        message = "سهمیه ${toFa(n)} کد اضافه شد"
                                    }
                                },
                                enabled = quotaCode.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("اعمال کد سهمیه")
                            }
                            OutlinedButton(
                                onClick = {
                                    copyText(
                                        context,
                                        LicenseManager.formattedDeviceId(context),
                                        "شناسه دستگاه مدیر کپی شد"
                                    )
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "شناسه دستگاه مدیر: ${LicenseManager.formattedDeviceId(context)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "صدور کد برای استاد",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "شناسه دستگاه استاد را وارد کنید. کد ساخته‌شده فقط روی همان دستگاه معتبر است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = teacherDevice,
                            onValueChange = {
                                teacherDevice = it.uppercase()
                                    .filter { ch -> ch in '0'..'9' || ch in 'A'..'F' }
                                    .take(24)
                                isError = false
                                message = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("شناسه دستگاه استاد") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                when {
                                    !licensed -> {
                                        isError = true
                                        message = "ابتدا نسخه مدیریت را فعال کنید"
                                    }
                                    teacherDevice.length < 4 -> {
                                        isError = true
                                        message = "شناسه دستگاه استاد نامعتبر است"
                                    }
                                    remaining <= 0 -> {
                                        isError = true
                                        message = "سقف سهمیه پر شده است؛ کد افزایش سهمیه وارد کنید"
                                    }
                                    else -> {
                                        val code = LegacyLicense.managerTeacherCode(teacherDevice, teacherExpiry)
                                        store.update { s ->
                                            s.teacherQuotaUsed += 1
                                            s.issuedTeacherCodes.add(
                                                0,
                                                com.amozeshyar.app.data.IssuedTeacherCode(
                                                    code = code,
                                                    teacherDeviceId = teacherDevice,
                                                    createdAt = System.currentTimeMillis(),
                                                    expiresAt = teacherExpiry
                                                )
                                            )
                                            while (s.issuedTeacherCodes.size > 40) {
                                                s.issuedTeacherCodes.removeAt(s.issuedTeacherCodes.lastIndex)
                                            }
                                        }
                                        lastCode = code
                                        isError = false
                                        message = "کد استاد صادر شد"
                                    }
                                }
                            },
                            enabled = teacherDevice.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("ساخت کد استاد")
                        }
                        if (lastCode.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        "کد ساخته‌شده",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        lastCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { copyText(context, lastCode, "کد استاد کپی شد") },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("کپی کد")
                                    }
                                }
                            }
                        }
                        if (message.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isError) MaterialTheme.colorScheme.error else Color(0xFF15803D)
                            )
                        }
                    }
                }
            }

            if (state.issuedTeacherCodes.isNotEmpty()) {
                item {
                    Text(
                        "کدهای صادرشده",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(state.issuedTeacherCodes.take(15), key = { it.code }) { issued ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(issued.code, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "دستگاه ${issued.teacherDeviceId} • انقضا ${LicenseManager.expiryLabel(issued.expiresAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
