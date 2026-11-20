package com.liskovsoft.smartyoutubetv2.common.misc

import com.liskovsoft.sharedutils.misc.WeakHashSet
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class TickleManager private constructor() {
    private val mUpdateHandler = Runnable { updateTickle() }

    // Usually listener is a view. So use weak refs to not hold it forever.
    private val mListeners = WeakHashSet<TickleListener>()
    private var mIsEnabled = true

    interface TickleListener {
        fun onTickle()
    }

    open fun addListener(listener: TickleListener?) {
        if (mListeners.add(listener)) {
            if (mListeners.size() == 1) { // periodic callback not started yet
                updateTickle()
            } else if (isEnabled()) {
                listener?.onTickle() // first run
            }
        }
    }

    open fun removeListener(listener: TickleListener?) {
        mListeners.remove(listener)
    }

    open fun setEnabled(enabled: Boolean) {
        mIsEnabled = enabled
        updateTickle()
    }

    open fun isEnabled(): Boolean {
        return mIsEnabled
    }

    open fun clear() {
        mListeners.clear()
        updateTickle()
    }

    open fun runTask(task: Runnable?, delayMs: Long) {
        Utils.removeCallbacks(task)
        Utils.postDelayed(task, delayMs)
    }

    private fun updateTickle() {
        Utils.removeCallbacks(mUpdateHandler)

        if (isEnabled() && !mListeners.isEmpty) {
            mListeners.forEach { it.onTickle() }

            // Align tickle by clock minutes
            val timeMillis = System.currentTimeMillis()
            val delayMs = 60000 - timeMillis % 60000
            Log.d(TAG, "Updating tickle in %s ms...", delayMs)
            Utils.postDelayed(mUpdateHandler, delayMs)
        }
    }

    companion object {
        private val TAG = TickleManager::class.java.simpleName
        private var sInstance: TickleManager? = null

        @JvmStatic
        fun instance(): TickleManager {
            var instance = sInstance
            if (instance == null) {
                instance = TickleManager()
                sInstance = instance
            }

            return instance
        }
    }
}
