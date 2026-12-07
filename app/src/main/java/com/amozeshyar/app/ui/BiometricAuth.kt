package com.amozeshyar.app.ui

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricAuth {
    const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun status(context: Context): Int {
        return BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)
    }

    fun canUse(context: Context): Boolean {
        return status(context) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun statusMessage(status: Int): String {
        return when (status) {
            BiometricManager.BIOMETRIC_SUCCESS -> "اثر انگشت آماده است"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                "این دستگاه سنسور اثر انگشت ندارد"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                "سنسور اثر انگشت فعلاً در دسترس نیست"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                "در تنظیمات گوشی هیچ اثر انگشتی ثبت نشده است"
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                "برای استفاده از اثر انگشت، امنیت گوشی را به‌روزرسانی کنید"
            BiometricManager.BIOMETRIC_STATUS_UNSUPPORTED ->
                "دستگاه از ورود بیومتریک پشتیبانی نمی‌کند"
            else -> "ورود با اثر انگشت در دسترس نیست؛ از رمز استفاده کنید"
        }
    }

    fun prompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (Int, CharSequence) -> Unit,
        onFailed: () -> Unit
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errorCode, errString)
                }

                override fun onAuthenticationFailed() {
                    onFailed()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("قفل آموزشیار")
            .setSubtitle("برای ادامه هویت خود را تأیید کنید")
            .setNegativeButtonText("استفاده از رمز")
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
