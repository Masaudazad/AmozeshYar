package com.amozeshyar.app.license

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.amozeshyar.app.util.Jalali
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class LicenseState { UNKNOWN, TRIAL, LICENSED, EXPIRED, INVALID, TAMPERED }

data class LicenseStatus(
    val state: LicenseState = LicenseState.UNKNOWN,
    val name: String = "",
    val expiresAt: Long = 0L,
    val trialEndsAt: Long = 0L,
    val reason: String = ""
) {
    val isActive: Boolean
        get() = state == LicenseState.LICENSED || state == LicenseState.TRIAL

    val isLicensed: Boolean
        get() = state == LicenseState.LICENSED

    val daysLeft: Long
        get() {
            val end = if (state == LicenseState.LICENSED) expiresAt else trialEndsAt
            if (state == LicenseState.LICENSED && end <= 0L) return -1
            if (end <= 0L) return 0
            val ms = end - System.currentTimeMillis()
            if (ms <= 0L) return 0
            return (ms + DAY_MS - 1) / DAY_MS
        }

    companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}

object LicenseManager {
    private const val K_LICENSE = "license_v1"
    private const val K_TRIAL_START = "trial_start_v1"
    private const val K_TRIAL_DONE = "trial_done_v1"
    private const val K_MAX_SEEN = "max_seen_v1"

    private const val TRIAL_DAYS = 7L
    private const val ROLLBACK_TOLERANCE = 12L * 60L * 60L * 1000L

    var status by mutableStateOf(LicenseStatus())
        private set

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (!initialized) initialized = true
        refresh(context)
    }

    fun deviceId(context: Context): String = LicenseCrypto.deviceId(context)

    fun formattedDeviceId(context: Context): String =
        LicenseCrypto.formatDeviceId(deviceId(context))

    fun refresh(context: Context) {
        val now = System.currentTimeMillis()

        val storedLicense = SecureStore.get(context, K_LICENSE)
        if (!storedLicense.isNullOrBlank()) {
            val (data, error) = LicenseCrypto.verify(storedLicense, deviceId(context))
            if (data != null) {
                if (data.expiresAt > 0L) {
                    val maxSeen = SecureStore.get(context, K_MAX_SEEN)?.toLongOrNull() ?: 0L
                    if (maxSeen > 0L && now < maxSeen - ROLLBACK_TOLERANCE) {
                        status = LicenseStatus(
                            state = LicenseState.TAMPERED,
                            name = data.name,
                            expiresAt = data.expiresAt,
                            reason = "ساعت دستگاه به عقب برگشته است. زمان را درست کنید و دوباره تلاش کنید."
                        )
                        return
                    }
                    if (now > maxSeen) {
                        SecureStore.put(context, K_MAX_SEEN, now.toString())
                    }
                    if (now > data.expiresAt) {
                        status = LicenseStatus(
                            state = LicenseState.EXPIRED,
                            name = data.name,
                            expiresAt = data.expiresAt,
                            reason = "اعتبار لایسنس به پایان رسیده است"
                        )
                        return
                    }
                }
                status = LicenseStatus(
                    state = LicenseState.LICENSED,
                    name = data.name,
                    expiresAt = data.expiresAt
                )
                return
            }
            status = LicenseStatus(
                state = LicenseState.INVALID,
                reason = if (error.isNotBlank()) error else "لایسنس ذخیره‌شده معتبر نیست"
            )
            return
        }

        val trialStart = SecureStore.get(context, K_TRIAL_START)?.toLongOrNull()
        val trialDone = SecureStore.get(context, K_TRIAL_DONE) == "1"
        if (trialStart != null && !trialDone) {
            val maxSeen = SecureStore.get(context, K_MAX_SEEN)?.toLongOrNull() ?: 0L
            if (maxSeen > 0L && now < maxSeen - ROLLBACK_TOLERANCE) {
                status = LicenseStatus(
                    state = LicenseState.TAMPERED,
                    reason = "ساعت دستگاه به عقب برگشته است. زمان را درست کنید و دوباره تلاش کنید."
                )
                return
            }
            if (now > maxSeen) {
                SecureStore.put(context, K_MAX_SEEN, now.toString())
            }
            val endsAt = trialStart + TRIAL_DAYS * LicenseStatus.DAY_MS
            if (now < endsAt) {
                status = LicenseStatus(state = LicenseState.TRIAL, trialEndsAt = endsAt)
            } else {
                SecureStore.put(context, K_TRIAL_DONE, "1")
                status = LicenseStatus(
                    state = LicenseState.EXPIRED,
                    trialEndsAt = endsAt,
                    reason = "دوره آزمایشی ۷ روزه به پایان رسید"
                )
            }
            return
        }

        status = LicenseStatus(state = LicenseState.INVALID)
    }

    fun activate(context: Context, license: String): Pair<Boolean, String> {
        val (data, error) = LicenseCrypto.verify(license, deviceId(context))
        if (data == null) return false to error
        if (data.expiresAt > 0L && System.currentTimeMillis() > data.expiresAt) {
            return false to "این لایسنس منقضی شده است"
        }
        SecureStore.put(context, K_LICENSE, license.trim())
        refresh(context)
        return true to ""
    }

    fun startTrial(context: Context): Boolean {
        if (status.state == LicenseState.LICENSED) return false
        if (status.state == LicenseState.TAMPERED) return false
        if (SecureStore.get(context, K_TRIAL_START) != null) return false
        if (SecureStore.get(context, K_TRIAL_DONE) == "1") return false
        val now = System.currentTimeMillis()
        SecureStore.put(context, K_TRIAL_START, now.toString())
        SecureStore.put(context, K_MAX_SEEN, now.toString())
        refresh(context)
        return true
    }

    fun trialAvailable(context: Context): Boolean {
        if (status.state == LicenseState.LICENSED) return false
        if (status.state == LicenseState.TAMPERED) return false
        if (SecureStore.get(context, K_TRIAL_START) != null) return false
        if (SecureStore.get(context, K_TRIAL_DONE) == "1") return false
        return true
    }

    fun statusLabel(value: LicenseStatus? = null): String {
        val current = value ?: status
        return when (current.state) {
            LicenseState.LICENSED -> if (current.expiresAt <= 0L) {
                "فعال • همیشگی"
            } else {
                "فعال • ${current.daysLeft} روز مانده"
            }
            LicenseState.TRIAL -> "دوره آزمایشی • ${current.daysLeft} روز مانده"
            LicenseState.EXPIRED -> "منقضی شده"
            LicenseState.TAMPERED -> "خطای امنیتی"
            LicenseState.INVALID -> "فعال نشده"
            LicenseState.UNKNOWN -> "در حال بررسی"
        }
    }

    fun expiryLabel(millis: Long): String {
        if (millis <= 0L) return "نامحدود"
        return runCatching {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            Jalali.faJalali(formatter.format(Date(millis)))
        }.getOrDefault("—")
    }

    fun trialDaysLeftLabel(value: LicenseStatus): String {
        if (value.state == LicenseState.LICENSED && value.expiresAt <= 0L) return "نامحدود"
        val days = value.daysLeft
        return if (days < 0) "—" else "$days روز"
    }

    fun remainingHours(value: LicenseStatus): Long {
        val end = if (value.state == LicenseState.LICENSED) value.expiresAt else value.trialEndsAt
        if (end <= 0L) return -1L
        val ms = end - System.currentTimeMillis()
        if (ms <= 0L) return 0L
        return TimeUnit.MILLISECONDS.toHours(ms)
    }
}
