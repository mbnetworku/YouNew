package com.liskovsoft.smartyoutubetv2.common.autoframerate

import android.app.Activity
import android.content.Context
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.autoframerate.internal.DisplaySyncHelper
import com.liskovsoft.smartyoutubetv2.common.autoframerate.internal.DisplaySyncHelper.AutoFrameRateListener
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem

class AutoFrameRateHelper private constructor(context: Context?) {
    private val mSyncHelper: DisplaySyncHelper = DisplaySyncHelper(context)
    private var mPrevCall: Long = 0
    private val mFrameRateMapping: HashMap<Float, Float> = HashMap()
    private var mIsFpsCorrectionEnabled = false
    private var mListener: AutoFrameRateListener? = null

    init {
        initFrameRateMapping()
    }

    fun apply(activity: Activity?, format: FormatItem?) {
        apply(activity, format, false)
    }

    fun isSupported(): Boolean {
        resetStats()
        return mSyncHelper.supportsDisplayModeChangeComplex()
    }

    fun isResolutionSwitchEnabled(): Boolean = mSyncHelper.isResolutionSwitchEnabled

    fun setResolutionSwitchEnabled(enabled: Boolean, force: Boolean) {
        if (force) {
            val originalMode = mSyncHelper.originalMode
            val newMode = mSyncHelper.newMode

            if (originalMode != null && newMode != null) {
                if (enabled) {
                    mSyncHelper.isResolutionSwitchEnabled = true
                    //syncMode(mCurrentFormat.first, mCurrentFormat.second);
                } else {
                    //syncMode(originalMode.getPhysicalWidth(), newMode.getRefreshRate());
                    mSyncHelper.isResolutionSwitchEnabled = false
                }
            }
        } else {
            mSyncHelper.isResolutionSwitchEnabled = enabled
        }
    }

    fun saveOriginalState(activity: Activity?) {
        setContext(activity)

        if (activity == null) {
            Log.e(TAG, "Activity in null. exiting...")
            return
        }

        if (!isSupported()) {
            return
        }

        mSyncHelper.saveOriginalState()
    }

    private fun initFrameRateMapping() {
        mFrameRateMapping[24f] = 23.97f
        mFrameRateMapping[30f] = 29.97f
        mFrameRateMapping[60f] = 59.94f
    }

    fun apply(activity: Activity?, format: FormatItem?, force: Boolean) {
        setContext(activity)

        if (activity == null) {
            Log.e(TAG, "Activity in null. exiting...")
            mListener?.onModeCancel()
            return
        }

        if (format == null) {
            Log.e(TAG, "Can't apply mode change: format is null")
            mListener?.onModeCancel()
            return
        }

        if (!isSupported()) {
            Log.e(TAG, "Autoframerate not supported. Exiting...")
            mListener?.onModeCancel()
            return
        }

        if (System.currentTimeMillis() - mPrevCall < THROTTLE_INTERVAL_MS) {
            Log.e(TAG, "Throttling afr calls...")
            mListener?.onModeCancel()
            return
        } else {
            mPrevCall = System.currentTimeMillis()
        }

        val width = format.width
        val frameRate = correctFrameRate(format.frameRate)

        Log.d(TAG, String.format("Applying mode change... Video fps: %s, width: %s, height: %s", frameRate, width, format.height))

        syncMode(activity, width, frameRate, force)
    }

    private fun syncMode(activity: Activity?, width: Int, frameRate: Float, force: Boolean) {
        if (activity == null) {
            Log.e(TAG, "Activity in null. exiting...")
            return
        }

        if (!isSupported()) {
            Log.e(TAG, "Autoframerate not supported. Exiting...")
            return
        }

        mSyncHelper.syncDisplayMode(activity.window, width, frameRate, force)
    }

    fun restoreOriginalState(activity: Activity?) {
        restoreOriginalState(activity, false)
    }

    private fun restoreOriginalState(activity: Activity?, force: Boolean) {
        if (activity == null) {
            Log.e(TAG, "activity == null")
            return
        }

        if (!isSupported()) {
            Log.d(TAG, "restoreOriginalState: autoframerate not enabled... exiting...")
            return
        }

        Log.d(TAG, "Restoring original mode...")

        val result = mSyncHelper.restoreOriginalState(activity.window, force)

        Log.d(TAG, "Restore mode result: $result")
    }

    fun setListener(listener: AutoFrameRateListener?) {
        mListener = listener
        mSyncHelper.setListener(listener)
    }

    fun isFpsCorrectionEnabled(): Boolean = mIsFpsCorrectionEnabled

    fun setFpsCorrectionEnabled(enabled: Boolean) {
        mIsFpsCorrectionEnabled = enabled
    }

    fun setDoubleRefreshRateEnabled(enabled: Boolean) {
        mSyncHelper.setDoubleRefreshRateEnabled(enabled)
    }

    fun setSkip24RateEnabled(enabled: Boolean) {
        mSyncHelper.setSkip24RateEnabled(enabled)
    }

    private fun resetStats() {
        mSyncHelper.resetStats()
    }

    private fun correctFrameRate(frameRate: Float): Float {
        if (mIsFpsCorrectionEnabled) {
            mFrameRateMapping[frameRate]?.let { return it }
        }

        return frameRate
    }

    private fun setContext(activity: Context?) {
        mSyncHelper.setContext(activity)
    }

    companion object {
        private val TAG = AutoFrameRateHelper::class.java.simpleName
        private var sInstance: AutoFrameRateHelper? = null
        private const val THROTTLE_INTERVAL_MS: Long = 5_000

        @JvmStatic
        fun instance(context: Context?): AutoFrameRateHelper {
            val instance = sInstance ?: AutoFrameRateHelper(context).also { sInstance = it }

            if (context != null) {
                instance.setContext(context)
            }

            return instance
        }
    }
}
