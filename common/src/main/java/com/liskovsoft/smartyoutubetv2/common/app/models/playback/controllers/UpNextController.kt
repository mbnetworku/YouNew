package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Playlist
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

/**
 * YouNew: in the last five seconds of a video a card shows which video comes next, counts down, and lets the user start it at once
 * or cancel it (UpNextCard). Only when the next video really starts by itself: autoplay is on, or there is a queue.
 */
class UpNextController : BasePlayerController() {
    private val mTick = Runnable { tick() }
    private var mNext: Video? = null // on the card right now
    private var mIsCancelled = false

    /** True after "Cancel": this video ends without starting the next one. */
    fun isCancelled(): Boolean = mIsCancelled

    override fun onNewVideo(item: Video?) {
        mIsCancelled = false
        stop()
    }

    override fun onPlay() {
        Utils.post(mTick)
    }

    override fun onSeekEnd() {
        Utils.post(mTick)
    }

    override fun onPlayEnd() {
        stop()
    }

    override fun onViewPaused() {
        stop()
    }

    override fun onEngineReleased() {
        stop()
    }

    override fun onFinish() {
        stop()
    }

    /** Looks how much of the video is left: shows the card and keeps its countdown right, or takes it away. */
    private fun tick() {
        val player = getPlayer() ?: return
        val leftMs = getTimeLeftMs()

        if (leftMs < 0) { // not known (yet), the next onPlay looks again
            hide()
            return
        }

        if (leftMs > SHOW_MS) {
            hide()
            mIsCancelled = false // went back in the video: ask again at the end
            if (player.isPlaying()) {
                Utils.postDelayed(mTick, Math.max(TICK_MS, Math.min(leftMs - SHOW_MS, LOOK_MS)))
            }
            return
        }

        if (mNext == null) {
            mNext = if (mIsCancelled || !willPlayNext()) null else getController(SuggestionsController::class.java)?.getNext()
        }

        val next = mNext ?: return
        player.showUpNext(next, leftMs, SHOW_MS, { playNow() }, { cancel() })
        Utils.postDelayed(mTick, TICK_MS)
    }

    /** The real time until the end, at the speed the video plays with; -1 when there is no end to wait for. */
    private fun getTimeLeftMs(): Long {
        val player = getPlayer()
        val video = getVideo()

        if (player == null || video == null || video.isLive || isEmbedPlayer() || player.isInPIPMode() || player.isEngineBlocked()) {
            return -1
        }

        val durationMs = player.getDurationMs()
        if (durationMs < SHORTEST_VIDEO_MS) {
            return -1
        }

        return (Math.max(0, durationMs - player.getPositionMs()) / Math.max(0.1f, player.getSpeed())).toLong()
    }

    /** Does the next video start by itself when this one ends? */
    private fun willPlayNext(): Boolean {
        val video = getVideo()
        val dialog = getAppDialogPresenter()

        if (video == null || video.finishOnEnded || video.belongsToShortsGroup() || (dialog != null && dialog.isDialogShown && !dialog.isOverlay)) {
            return false
        }

        val hasQueue = Playlist.instance().getNext() != null
        return when (getPlayerData()?.playbackMode) {
            PlayerConstants.PLAYBACK_MODE_ALL, PlayerConstants.PLAYBACK_MODE_SHUFFLE -> true
            PlayerConstants.PLAYBACK_MODE_LIST -> hasQueue || video.hasNextPlaylist()
            PlayerConstants.PLAYBACK_MODE_CLOSE, PlayerConstants.PLAYBACK_MODE_PAUSE ->
                hasQueue && getPlayerTweaksData()?.isQueueRespectsPlaybackMode != true
            else -> false
        }
    }

    /** "Play now". */
    private fun playNow() {
        stop()
        getController(VideoLoaderController::class.java)?.loadNext()
    }

    /** "Cancel" or Back: the video plays to its end, then the suggestions come up (see VideoLoaderController). */
    private fun cancel() {
        mIsCancelled = true
        stop()
    }

    /** No card and nothing more to look at until the video plays again. */
    private fun stop() {
        Utils.removeCallbacks(mTick)
        hide()
    }

    /** Takes the card away. */
    private fun hide() {
        if (mNext != null) {
            mNext = null
            getPlayer()?.hideUpNext()
        }
    }

    companion object {
        private const val SHOW_MS = 5_000L
        private const val LOOK_MS = 5_000L // a jump or another speed is noticed at the latest after this time
        private const val TICK_MS = 250L
        private const val SHORTEST_VIDEO_MS = 20_000L
    }
}
