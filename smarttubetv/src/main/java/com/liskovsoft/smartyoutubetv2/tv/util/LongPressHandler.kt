package com.liskovsoft.smartyoutubetv2.tv.util

import android.view.KeyEvent
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

class LongPressHandler {
    // Long press handler
    private var keyTimeMs: Long = 0
    private var keyCode = 0
    private var keyRepeatTimes = 0

    private val onKeyUpShortPress = Runnable {
        val result = onKeyUpShortPress(keyCode)
        if (!result) {
            //Utils.sendKey(this, keyCode)
        }
    }

    fun updateLongPressHandler(event: KeyEvent) {
        val keyCode = event.keyCode
        val currentTimeMs = System.currentTimeMillis()

        if (this.keyCode == keyCode && currentTimeMs - keyTimeMs < 100) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                Utils.removeCallbacks(onKeyUpShortPress)
                keyRepeatTimes++
            }

            if (keyRepeatTimes > 3 && event.action == KeyEvent.ACTION_UP) {
                onKeyUpLongPress(keyCode)
            }
        } else {
            keyRepeatTimes = 0
            Utils.postDelayed(onKeyUpShortPress, 500)
        }

        keyTimeMs = currentTimeMs
        this.keyCode = keyCode
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onKeyUpShortPress(keyCode: Int): Boolean {
        return false
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onKeyUpLongPress(keyCode: Int) {
        // run callback
    }
}
