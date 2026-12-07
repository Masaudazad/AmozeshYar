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
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.amozeshyar.app.license.LockManager

@Composable
fun LockSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val enabled = LockManager.enabled
    val biometricEnabled = LockManager.biometricEnabled
    val biometricStatus = BiometricAuth.status(context)
    val biometricAvailable = biometricStatus == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS

    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    fun report(ok: Boolean, text: String) {
        isError = !ok
        message = text
    }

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
                title = "قفل برنامه",
                subtitle = "رمز عبور و اثر انگشت",
                badge = if (enabled) "فعال" else "غیرفعال"
            )

            TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = 12.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("بازگشت")
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    if (!enabled) {
                        Text(
                            "با فعال‌سازی قفل، هنگام بازگشت به برنامه رمز عبور یا اثر انگشت خواسته می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        PinField("رمز عبور جدید", newPin) { newPin = it }
                        Spacer(Modifier.height(8.dp))
                        PinField("تکرار رمز عبور", confirmPin) { confirmPin = it }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                when {
                                    newPin.length < 4 -> report(false, "رمز عبور باید حداقل ۴ رقم باشد")
                                    newPin != confirmPin -> report(false, "رمز عبور و تکرار آن یکسان نیستند")
                                    LockManager.setPin(context, newPin) -> {
                                        newPin = ""
                                        confirmPin = ""
                                        report(true, "قفل فعال شد")
                                    }
                                    else -> report(false, "فعال‌سازی قفل انجام نشد")
                                }
                            },
                            enabled = newPin.isNotBlank() && confirmPin.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("فعال‌سازی قفل")
                        }
                    } else {
                        Text(
                            "برای تغییر رمز، رمز فعلی و رمز جدید را وارد کنید. برای غیرفعال‌کردن قفل، رمز فعلی کافی است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        PinField("رمز فعلی", currentPin) { currentPin = it }
                        Spacer(Modifier.height(8.dp))
                        PinField("رمز جدید (اختیاری)", newPin) { newPin = it }
                        Spacer(Modifier.height(8.dp))
                        PinField("تکرار رمز جدید", confirmPin) { confirmPin = it }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                when {
                                    !LockManager.verifyPin(context, currentPin) ->
                                        report(false, "رمز فعلی اشتباه است")
                                    newPin.isBlank() -> report(false, "برای تغییر رمز، رمز جدید را وارد کنید")
                                    newPin.length < 4 -> report(false, "رمز جدید باید حداقل ۴ رقم باشد")
                                    newPin != confirmPin -> report(false, "رمز جدید و تکرار آن یکسان نیستند")
                                    LockManager.setPin(context, newPin) -> {
                                        currentPin = ""
                                        newPin = ""
                                        confirmPin = ""
                                        report(true, "رمز عبور تغییر کرد")
                                    }
                                    else -> report(false, "تغییر رمز انجام نشد")
                                }
                            },
                            enabled = currentPin.isNotBlank() && newPin.isNotBlank() && confirmPin.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("تغییر رمز عبور")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (LockManager.disable(context, currentPin)) {
                                    currentPin = ""
                                    newPin = ""
                                    confirmPin = ""
                                    report(true, "قفل غیرفعال شد")
                                } else {
                                    report(false, "رمز فعلی اشتباه است")
                                }
                            },
                            enabled = currentPin.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("غیرفعال‌کردن قفل", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (message.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            message,
                            color = if (isError) MaterialTheme.colorScheme.error else Color(0xFF15803D),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (enabled) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "ورود با اثر انگشت",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                if (biometricEnabled && !biometricAvailable) {
                                    BiometricAuth.statusMessage(biometricStatus)
                                } else {
                                    "پس از تنظیم رمز، در صورت پشتیبانی گوشی"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (biometricEnabled && !biometricAvailable) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { on ->
                                if (on && !enabled) {
                                    report(false, "ابتدا رمز عبور را تنظیم کنید")
                                } else if (on && !biometricAvailable) {
                                    report(false, BiometricAuth.statusMessage(biometricStatus))
                                } else {
                                    LockManager.setBiometric(context, on)
                                    report(true, if (on) "ورود با اثر انگشت فعال شد" else "ورود با اثر انگشت غیرفعال شد")
                                }
                            }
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
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "در صورت فراموشی رمز، برای حفظ امنیت داد‌ه‌ها راه بازیابی خودکار وجود ندارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PinField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() }.take(12)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
    )
}
