package com.liskovsoft.smartyoutubetv2.common.autoframerate

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem

class ModeSyncManager private constructor() {
    private var mFormatItem: FormatItem? = null
    private var mFrameRateHelper: AutoFrameRateHelper? = null

    fun save(formatItem: FormatItem?) {
        mFormatItem = formatItem
    }

    fun restore(activity: Activity?) {
        if (mFrameRateHelper == null) {
            return
        }

        Handler(Looper.myLooper()!!).postDelayed({ applyAfr(activity) }, 1_000)
    }

    private fun applyAfr(activity: Activity?) {
        val formatItem = mFormatItem
        if (formatItem != null) {
            mFrameRateHelper?.apply(activity, formatItem)
        } else {
            //mFrameRateHelper.restoreOriginalState(activity);
        }
    }

    fun setAfrHelper(frameRateHelper: AutoFrameRateHelper?) {
        mFrameRateHelper = frameRateHelper
    }

    companion object {
        private var sInstance: ModeSyncManager? = null

        @JvmStatic
        fun instance(): ModeSyncManager {
            return sInstance ?: ModeSyncManager().also { sInstance = it }
        }
    }
}
