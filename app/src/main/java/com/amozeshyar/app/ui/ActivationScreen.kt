package com.amozeshyar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.license.LicenseManager
import com.amozeshyar.app.license.LicenseState
import com.amozeshyar.app.license.LicenseStatus

@Composable
fun ActivationScreen(
    status: LicenseStatus,
    deviceId: String,
    trialAvailable: Boolean,
    onActivate: (String) -> Pair<Boolean, String>,
    onStartTrial: () -> Boolean,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null,
    securityWarning: String? = null
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GradientHeader(
                title = "فعال‌سازی آموزشیار",
                subtitle = "نسخه Native • قفل دستگاه‌محور",
                badge = LicenseManager.statusLabel(status)
            )

            if (onBack != null) {
                TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("بازگشت به برنامه")
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "شناسه دستگاه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "این شناسه یکتا مخصوص همین گوشی است. برای دریافت کد فعال‌سازی، آن را برای پشتیبانی ارسال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            deviceId,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { copyText(context, deviceId, "شناسه دستگاه کپی شد") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("کپی شناسه دستگاه")
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (status.state) {
                        LicenseState.LICENSED, LicenseState.TRIAL ->
                            MaterialTheme.colorScheme.primaryContainer
                        LicenseState.TAMPERED, LicenseState.EXPIRED ->
                            MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (status.isActive) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            LicenseManager.statusLabel(status),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (status.name.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("صادرشده برای: ${status.name}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (status.isLicensed) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "انقضا: ${LicenseManager.expiryLabel(status.expiresAt)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (status.state == LicenseState.TRIAL) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "پایان دوره آزمایشی: ${LicenseManager.expiryLabel(status.trialEndsAt)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (status.reason.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            status.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (!status.isLicensed) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "کد فعال‌سازی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "کد دریافتی را کامل و بدون فاصله وارد کنید؛ کدهای کدساز (مثل M6-XXXXXX) و کدهای امن جدید (AMZ1...) پشتیبانی می‌شوند و به شناسه دستگاه بالا گره خورده‌اند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = code,
                            onValueChange = {
                                code = it
                                isError = false
                                message = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("کد فعال‌سازی (M6-XXXXXX یا AMZ1...)") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val (ok, text) = onActivate(code)
                                isError = !ok
                                message = if (ok) "فعال‌سازی با موفقیت انجام شد" else text
                                if (ok) code = ""
                            },
                            enabled = code.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("فعال‌سازی")
                        }
                        if (message.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                message,
                                color = if (isError) MaterialTheme.colorScheme.error else Color(0xFF15803D),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (trialAvailable) {
                OutlinedButton(
                    onClick = {
                        val ok = onStartTrial()
                        isError = !ok
                        message = if (ok) "دوره آزمایشی فعال شد" else "دوره آزمایشی قابل استفاده نیست"
                        onRefresh()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("شروع دوره آزمایشی ۷ روزه")
                }
            }

            if (securityWarning != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "هشدار امنیتی: $securityWarning",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "فعال‌سازی چگونه کار می‌کند؟",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "هر گوشی شناسه یکتا دارد. کد فعال‌سازی با کلید خصوصی صاحب برنامه امضا می‌شود و فقط روی همان گوشی معتبر است. "
                            + "برای گوشی جدید، شناسه جدید را ارسال کنید تا کد تازه صادر شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
