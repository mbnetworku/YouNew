package com.liskovsoft.smartyoutubetv2.tv.ui.common.keyhandler

import android.content.Context
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.tv.R

open class DoubleBackManager2(private val mContext: Context) {
    private var mRepeatCount = 0
    private var mMsgShownTimeMs: Long = 0

    fun enableDoubleBackExit(onDoubleBack: Runnable) {
        // Reset if the user didn't do second press within interval
        if (System.currentTimeMillis() - mMsgShownTimeMs > 5_000) {
            resetBackPressed()
        }

        mRepeatCount++

        // same event fires multiple times
        val isDoubleBackPressed = mRepeatCount >= DEFAULT_REPEAT_COUNT

        showMsg()

        if (isDoubleBackPressed) {
            onDoubleBack.run()
        }
    }

    private fun showMsg() {
        if (mRepeatCount == DEFAULT_REPEAT_COUNT - 1) {
            MessageHelpers.showMessage(mContext, R.string.msg_press_again_to_exit)
            mMsgShownTimeMs = System.currentTimeMillis()
        }
    }

    private fun resetBackPressed() {
        mRepeatCount = 0
    }

    companion object {
        private const val DEFAULT_REPEAT_COUNT = 2
    }
}
