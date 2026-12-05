package com.amozeshyar.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.amozeshyar.app.data.UiPrefs
import com.amozeshyar.app.license.LicenseManager
import com.amozeshyar.app.license.LockManager
import com.amozeshyar.app.ui.AmoozeshyarTheme
import com.amozeshyar.app.ui.AppRoot

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiPrefs.init(this)
        LicenseManager.init(this)
        LockManager.init(this)
        setContent {
            AmoozeshyarTheme {
                AppRoot(this)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        LicenseManager.refresh(this)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            LockManager.lock()
        }
    }
}
