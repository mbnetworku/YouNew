package com.liskovsoft.smartyoutubetv2.common.misc

import android.view.KeyEvent
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import java.util.HashMap

abstract class KeyTranslator {
    private val mKeyMapping: MutableMap<Int, Int> = HashMap()
    private val mActionMapping: MutableMap<Int, Runnable> = HashMap()
    private var mIsChecked = false

    /**
     * NOTE: 'sendKey' won't work with Android 13
     */
    fun translateOld(event: KeyEvent): Boolean {
        var handled = false

        val action = mActionMapping[event.keyCode]
        if (action != null && checkEvent(event)) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                action.run()
            }
            handled = true
        }

        if (!handled) {
            val newKeyCode = mKeyMapping[event.keyCode]
            val newKeyEvent = translate(event, newKeyCode)
            if (newKeyEvent !== event && checkEvent(event)) {
                RxHelper.runAsync { Utils.sendKey(newKeyEvent) }
                handled = true
            }
        }

        return handled
    }

    /**
     * Returns null when the key was handled by an action.
     */
    fun translate(event: KeyEvent): KeyEvent? {
        val action = mActionMapping[event.keyCode]
        if (action != null && checkEvent(event)) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                action.run()
            }
            return null // handled
        }

        val newKeyCode = mKeyMapping[event.keyCode]
        val newKeyEvent = translate(event, newKeyCode)
        if (newKeyEvent !== event && checkEvent(event)) {
            return newKeyEvent
        }

        return event
    }

    private fun translate(origin: KeyEvent, newKeyCode: Int?): KeyEvent {
        if (newKeyCode == null) {
            return origin
        }

        val newKey = KeyEvent(
                origin.downTime,
                origin.eventTime,
                origin.action,
                newKeyCode,
                origin.repeatCount,
                origin.metaState,
                origin.deviceId,
                origin.scanCode,
                origin.flags,
                origin.source
        )

        Log.d(TAG, "Translating %s to %s", origin, newKey)

        return newKey
    }

    private fun checkEvent(event: KeyEvent): Boolean {
        // Fix Volume binding when UI hide
        if (event.action == KeyEvent.ACTION_UP) {
            return mIsChecked
        }

        mIsChecked = (event.keyCode != KeyEvent.KEYCODE_DPAD_UP && event.keyCode != KeyEvent.KEYCODE_DPAD_DOWN &&
                event.keyCode != KeyEvent.KEYCODE_DPAD_LEFT && event.keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) ||
                (PlaybackPresenter.instance(null).isPlaying &&
                        !PlaybackPresenter.instance(null).isOverlayShown &&
                        !AppDialogPresenter.instance(null).isDialogShown)

        return mIsChecked
    }

    protected abstract fun initKeyMapping()
    protected abstract fun initActionMapping()

    protected open fun getKeyMapping(): MutableMap<Int, Int> {
        return mKeyMapping
    }

    protected open fun getActionMapping(): MutableMap<Int, Runnable> {
        return mActionMapping
    }

    open fun apply() {
        initKeyMapping()
        initActionMapping()
    }

    companion object {
        private val TAG = KeyTranslator::class.java.simpleName
    }
}
