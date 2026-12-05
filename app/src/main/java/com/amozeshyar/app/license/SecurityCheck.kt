package com.amozeshyar.app.license

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.amozeshyar.app.BuildConfig
import java.io.File
import java.security.MessageDigest

object SecurityCheck {
    private const val EXPECTED_SHA256 =
        "A44399DB046FDE1E75AB39778BCC70182BC4F947ADF2171A69A8D078B551510F"

    fun signatureValid(context: Context): Boolean {
        if (BuildConfig.DEBUG) return true
        val packageManager = context.packageManager
        val certificate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            )
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return false

        val digest = MessageDigest.getInstance("SHA-256").digest(certificate)
        val hex = digest.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        return hex.equals(EXPECTED_SHA256, ignoreCase = true)
    }

    fun debuggerAttached(): Boolean = android.os.Debug.isDebuggerConnected()

    fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk_google") ||
            Build.PRODUCT.contains("google_sdk") ||
            Build.PRODUCT.contains("sdk") ||
            Build.PRODUCT.contains("sdk_x86") ||
            Build.PRODUCT.contains("vbox86p") ||
            Build.PRODUCT.contains("emulator")
    }

    fun isRooted(): Boolean {
        val paths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su",
            "/magisk/.core/bin/su"
        )
        return paths.any { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
    }

    fun warning(): String? {
        val issues = mutableListOf<String>()
        if (debuggerAttached()) issues.add("دیباگر متصل است")
        if (isRooted()) issues.add("دسترسی روت شناسایی شد")
        if (isEmulator()) issues.add("شبیه‌ساز شناسایی شد")
        return if (issues.isEmpty()) null else issues.joinToString(" • ")
    }
}
