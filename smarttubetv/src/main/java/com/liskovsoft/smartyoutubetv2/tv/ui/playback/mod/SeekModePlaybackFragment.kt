package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod

import android.os.Bundle
import android.os.Handler
import androidx.leanback.widget.PlaybackSeekDataProvider
import androidx.leanback.widget.PlaybackSeekUi
import com.liskovsoft.sharedutils.helpers.Helpers

/**
 * Disables this behavior when seeking: *Show or hide other rows other than PlaybackRow.*
 */
open class SeekModePlaybackFragment : EventsOverridePlaybackFragment() {
    private var mSeekUiClient2: PlaybackSeekUi.Client? = null
    private var mInSeek = false

    private val mChainedClient2: PlaybackSeekUi.Client = object : PlaybackSeekUi.Client() {
        override fun isSeekEnabled(): Boolean = mSeekUiClient2?.isSeekEnabled ?: false

        override fun onSeekStarted() {
            mSeekUiClient2?.onSeekStarted()
            setSeekMode(true)
        }

        override fun getPlaybackSeekDataProvider(): PlaybackSeekDataProvider? = mSeekUiClient2?.playbackSeekDataProvider

        override fun onSeekPositionChanged(positionMs: Long) {
            mSeekUiClient2?.onSeekPositionChanged(positionMs)
            this@SeekModePlaybackFragment.onSeekPositionChanged(positionMs)
        }

        override fun onSeekFinished(cancelled: Boolean) {
            mSeekUiClient2?.onSeekFinished(cancelled)
            setSeekMode(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val chainedClient = Helpers.getField(this, "mChainedClient")

        if (chainedClient != null) {
            Helpers.setField(this, "mChainedClient", mChainedClient2 as Any)
        }
    }

    /**
     * Interface to be implemented by UI widget to support PlaybackSeekUi.
     */
    override fun setPlaybackSeekUiClient(client: PlaybackSeekUi.Client?) {
        mSeekUiClient2 = client
    }

    protected open fun onSeekPositionChanged(positionMs: Long) {}

    /**
     * NOTE: MOD version. Removed part: hiding rows.<br/>
     * Show or hide other rows other than PlaybackRow.
     * @param inSeek True to make other rows visible, false to make other rows invisible.
     */
    private fun setSeekMode(inSeek: Boolean) {
        if (mInSeek == inSeek) {
            return
        }
        mInSeek = inSeek
        if (mInSeek) {
            stopFadeTimer()
            // Show UI while seeking with FastForward/Rewind keys
            showControlsOverlay(false)
        }
    }

    private fun stopFadeTimer() {
        (Helpers.getField(this, "mHandler") as Handler?)?.removeMessages(START_FADE_OUT)
    }

    companion object {
        private const val START_FADE_OUT = 1
    }
}
