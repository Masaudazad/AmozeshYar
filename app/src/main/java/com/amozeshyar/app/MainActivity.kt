package com.amozeshyar.app

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.amozeshyar.app.data.UiPrefs
import com.amozeshyar.app.license.LicenseManager
import com.amozeshyar.app.license.LockManager
import com.amozeshyar.app.ui.AmoozeshyarTheme
import com.amozeshyar.app.ui.AppRoot

class MainActivity : FragmentActivity() {
    private var deviceWasLocked = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (LockManager.enabled && km?.isDeviceSecure == true) {
                        deviceWasLocked = true
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    if (LockManager.enabled && deviceWasLocked) {
                        LockManager.lock()
                    }
                    deviceWasLocked = false
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiPrefs.init(this)
        LicenseManager.init(this)
        LockManager.init(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
        setContent {
            AmoozeshyarTheme {
                AppRoot(this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        LicenseManager.refresh(this)
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (LockManager.enabled && deviceWasLocked && km?.isKeyguardLocked == false) {
            LockManager.lock()
            deviceWasLocked = false
        }
    }

    override fun onPause() {
        if (!isChangingConfigurations) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (LockManager.enabled && km?.isKeyguardLocked == true) {
                deviceWasLocked = true
            }
        }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (LockManager.enabled && km?.isKeyguardLocked == true) {
                deviceWasLocked = true
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }
}
