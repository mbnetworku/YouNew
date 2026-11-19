package com.liskovsoft.smartyoutubetv2.tv.ui.common.keyhandler

import android.view.KeyEvent

open class LongClickManager {
    private var mEventRepeatNums = 0
    private var mLastEventCode = 0
    private var mLastEventTimeMs: Long = 0

    fun dispatchKeyEvent(event: KeyEvent) {
        val keyCode = event.keyCode
        val currentTimeMillis = System.currentTimeMillis()
        val sameKey = mLastEventCode == keyCode
        val withinASecond = (currentTimeMillis - mLastEventTimeMs) < 1_000
        mLastEventCode = keyCode
        mLastEventTimeMs = currentTimeMillis

        if (sameKey && withinASecond) {
            mEventRepeatNums++
        } else {
            mEventRepeatNums = 0
        }
    }

    fun isLongClick(): Boolean = mEventRepeatNums > EVENT_REPEAT_NUMS

    companion object {
        private const val EVENT_REPEAT_NUMS = 10
    }
}
