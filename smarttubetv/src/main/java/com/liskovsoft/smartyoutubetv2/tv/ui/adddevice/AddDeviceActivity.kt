package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice

import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

open class AddDeviceActivity : LeanbackActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            GuidedStepSupportFragment.addAsRoot(this, AddDeviceFragment(), android.R.id.content)
        }
    }

    override fun finish() {
        super.finish()

        finishReally()
    }
}
