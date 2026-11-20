package com.liskovsoft.smartyoutubetv2.common.utils

import android.content.Context
import android.content.Intent
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem

object TvQuickActions {
    private const val PACKAGE = "dev.vodik7.tvquickactions"

    @JvmStatic
    fun sendStopAFR(context: Context?) {
        if (context == null) {
            return
        }

        val intent = Intent()
        intent.setPackage(PACKAGE)
        intent.action = "$PACKAGE.STOP_AFR"
        context.sendBroadcast(intent)
    }

    @JvmStatic
    fun sendStartAFR(context: Context?, videoFormat: FormatItem?) {
        if (videoFormat != null) {
            val intent = Intent()
            intent.setPackage(PACKAGE)
            intent.action = "$PACKAGE.START_AFR"
            intent.putExtra("fps", videoFormat.frameRate)
            intent.putExtra("height", videoFormat.height)
            context!!.sendBroadcast(intent)
        }
    }
}
