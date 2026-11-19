package com.liskovsoft.smartyoutubetv2.common.misc

import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class BufferingDetector(private val mCallback: OnLongBuffering) {
    private var mBeginTimeMs: Long = 0
    private var mStartTimeMs: Long = 0
    private var mTotalDurationMs: Long = 0
    private val mOnLongBuffering = Runnable { onLongBuffering() }
    private var mIsPlayable = false

    fun interface OnLongBuffering {
        fun onLongBuffering()
    }

    open fun onStartBuffering() {
        val currentTimeMs = System.currentTimeMillis()
        if (currentTimeMs - mBeginTimeMs > BUFFERING_WINDOW_MS) {
            mBeginTimeMs = currentTimeMs
            mTotalDurationMs = 0
        }
        mStartTimeMs = currentTimeMs
        Utils.postDelayed(mOnLongBuffering, Math.max(0, BUFFERING_DURATION_MS - mTotalDurationMs))
    }

    open fun onStopBuffering() {
        Utils.removeCallbacks(mOnLongBuffering)
        if (mStartTimeMs > 0) {
            val stopTimeMs = System.currentTimeMillis()
            mTotalDurationMs += (stopTimeMs - mStartTimeMs)
            mStartTimeMs = 0
        }
        mIsPlayable = true
    }

    open fun start() {
        mIsPlayable = false
        reset()
    }

    /**
     * Reset buffering stats
     */
    open fun reset() {
        mBeginTimeMs = 0
        mStartTimeMs = 0
        mTotalDurationMs = 0
        Utils.removeCallbacks(mOnLongBuffering)
    }

    open fun isPlayable(): Boolean {
        return mIsPlayable
    }

    private fun onLongBuffering() {
        reset()
        mCallback.onLongBuffering()
    }

    companion object {
        private const val BUFFERING_WINDOW_MS: Long = 60000
        private const val BUFFERING_DURATION_MS: Long = 20000
    }
}
