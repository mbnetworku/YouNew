package com.liskovsoft.smartyoutubetv2.tv.ui.common.keyhandler

import android.app.Activity
import android.os.Handler
import android.view.KeyEvent
import com.liskovsoft.sharedutils.helpers.KeyHelpers
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.tv.R

open class DoubleBackManager(private val mContext: Activity) {
    private val mHandler: Handler = Handler(mContext.mainLooper)
    private var mEnableDoubleBackExit = false
    private var mDownPressed = false
    private var mIsDoubleBackPressed = false
    private var mRepeatCount = 0
    private var mOnDoubleBack: Runnable? = null
    private var mIsMsgShown = false
    private var mMsgShownTimeMs: Long = 0

    private fun checkLongPressExit(event: KeyEvent) {
        val isBack = event.keyCode == KeyEvent.KEYCODE_BACK ||
            event.keyCode == KeyEvent.KEYCODE_ESCAPE ||
            event.keyCode == KeyEvent.KEYCODE_B

        if (event.action == KeyEvent.ACTION_DOWN && isBack) {
            if (event.repeatCount == 3) { // same event fires multiple times
                mIsDoubleBackPressed = true
            }
        }

        if (!isBack) {
            resetBackPressed()
        }
    }

    fun checkDoubleBack(event: KeyEvent?) {
        // Reset if the user didn't do second press within interval
        if (System.currentTimeMillis() - mMsgShownTimeMs > 5_000) {
            resetBackPressed()
        }

        if (event == null || ignoreEvent(event)) {
            Log.d(TAG, "Oops. Seems phantom key received. Ignoring... $event")
            resetBackPressed()
            //return false;
            return
        }

        if (isReservedKey(event)) {
            Log.d(TAG, "Found globally reserved key. Ignoring...$event")
            resetBackPressed()
            //return false;
            return
        }

        checkBackPressed(event)

        if (mIsDoubleBackPressed) {
            mOnDoubleBack?.run()
        }

        //return mIsDoubleBackPressed;
    }

    fun enableDoubleBackExit(onDoubleBack: Runnable?) {
        mOnDoubleBack = onDoubleBack

        showMsg()

        if (mEnableDoubleBackExit) {
            return
        }

        resetBackPressed()
        mEnableDoubleBackExit = true
    }

    private fun checkBackPressed(event: KeyEvent) {
        if (!mEnableDoubleBackExit) {
            resetBackPressed()
            return
        }

        val isBack = event.keyCode == KeyEvent.KEYCODE_BACK ||
            event.keyCode == KeyEvent.KEYCODE_ESCAPE ||
            event.keyCode == KeyEvent.KEYCODE_B

        if (event.action == KeyEvent.ACTION_DOWN && isBack) {
            mRepeatCount++

            if (mRepeatCount >= DEFAULT_REPEAT_COUNT) { // same event fires multiple times
                mIsDoubleBackPressed = true
            }

            showMsg()
        }

        if (!isBack) {
            resetBackPressed()
        }
    }

    private fun showMsg() {
        mIsMsgShown = false
        if (mRepeatCount == DEFAULT_REPEAT_COUNT - 1) {
            MessageHelpers.showMessage(mContext, R.string.msg_press_again_to_exit)
            mIsMsgShown = true
            mMsgShownTimeMs = System.currentTimeMillis()
        }
    }

    private fun resetBackPressed() {
        mIsDoubleBackPressed = false
        mEnableDoubleBackExit = false
        mRepeatCount = 1
    }

    /**
     * Ignore unpaired ACTION_UP events<br/>
     * Ignore UNKNOWN key codes
     */
    private fun ignoreEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_UNKNOWN) {
            return true
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            mDownPressed = true
            return false
        }

        if (event.action == KeyEvent.ACTION_UP && mDownPressed) {
            mDownPressed = false
            return false
        }

        return true
    }

    private fun isReservedKey(event: KeyEvent): Boolean = KeyHelpers.isAmbilightKey(event.keyCode)

    fun isDoubleBackPressed(): Boolean = mIsDoubleBackPressed

    fun isMsgShown(): Boolean = mIsMsgShown

    companion object {
        private val TAG = DoubleBackManager::class.java.simpleName
        private const val DEFAULT_REPEAT_COUNT = 2
        private const val BACK_PRESS_DURATION_MS: Long = 1_000
    }
}
