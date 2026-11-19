package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer

import android.content.Context
import android.util.AttributeSet
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.ui.PlayerView
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ExoPlayerController
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.ExoPlayerInitializer
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer.CustomOverridesRenderersFactory
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.RestoreTrackSelector
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import java.io.InputStream
import kotlin.math.abs

/**
 * A small muted player used for previews on cards.
 */
open class EmbedPlayerView : PlayerView, PlaybackView {
    private var exoPlayer: SimpleExoPlayer? = null
    private var playerInitializer: ExoPlayerInitializer? = null
    private var exoPlayerController: ExoPlayerController? = null
    private var playbackPresenter: PlaybackPresenter? = null
    private var currentVideo: Video? = null
    private var isMute = false
    private val showViewTask = Runnable { showView() }
    private val stopPlaybackTask = Runnable { finish() }
    private var quality = 0
    private var percentWatched = 0f

    constructor(context: Context) : super(context) {
        hideView()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        hideView()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        hideView()
    }

    private fun hideView() {
        alpha = 0f
    }

    private fun showView() {
        alpha = 1f
    }

    override fun updateSuggestions(group: VideoGroup?) {}

    override fun removeSuggestions(group: VideoGroup?) {}

    override fun getSuggestionsIndex(group: VideoGroup?): Int = 0

    override fun getSuggestionsByIndex(index: Int): VideoGroup? = null

    override fun focusSuggestedItem(index: Int) {}

    override fun focusSuggestedItem(video: Video?) {}

    override fun resetSuggestedPosition() {}

    override fun isSuggestionsEmpty(): Boolean = false

    override fun clearSuggestions() {}

    override fun showOverlay(show: Boolean) {}

    override fun isOverlayShown(): Boolean = false

    override fun showSuggestions(show: Boolean) {}

    override fun isSuggestionsShown(): Boolean = false

    override fun showControls(show: Boolean) {}

    override fun isControlsShown(): Boolean = false

    override fun getButtonState(buttonId: Int): Int = -1

    override fun setButtonState(buttonId: Int, buttonState: Int) {}

    override fun setChannelIcon(iconUrl: String?) {}

    override fun setSeekPreviewTitle(title: String?) {}

    override fun setNextTitle(nextVideo: Video?) {}

    override fun showDebugInfo(show: Boolean) {}

    override fun showSubtitles(show: Boolean) {}

    override fun loadStoryboard() {}

    override fun setTitle(title: String?) {}

    override fun showProgressBar(show: Boolean) {}

    override fun setSeekBarSegments(segments: List<SeekBarSegment>?) {}

    override fun updateEndingTime() {}

    override fun setChatReceiver(chatReceiver: ChatReceiver?) {}

    override fun setVideo(item: Video?) {
        currentVideo = item
        exoPlayerController?.setVideo(item)
    }

    override fun getVideo(): Video? = currentVideo

    override fun finish() {
        destroyPlayerObjects()
    }

    override fun finishReally() {
        finish()
    }

    override fun showBackground(url: String?) {}

    override fun showBackgroundColor(colorResId: Int) {}

    override fun resetPlayerState() {}

    override fun isEmbed(): Boolean = true

    override fun openSabr(formatInfo: MediaItemFormatInfo?) {
        exoPlayerController!!.openSabr(formatInfo)
    }

    override fun openDash(formatInfo: MediaItemFormatInfo?) {
        exoPlayerController!!.openDash(formatInfo)
    }

    override fun openDash(dashManifest: InputStream?) {
        exoPlayerController!!.openDash(dashManifest)
    }

    override fun openDashUrl(dashManifestUrl: String?) {
        exoPlayerController!!.openDashUrl(dashManifestUrl)
    }

    override fun openHlsUrl(hlsPlaylistUrl: String?) {
        exoPlayerController!!.openHlsUrl(hlsPlaylistUrl)
    }

    override fun openUrlList(urlList: List<String>?) {
        exoPlayerController!!.openUrlList(urlList)
    }

    override fun openMerged(formatInfo: MediaItemFormatInfo?, hlsPlaylistUrl: String?) {
        exoPlayerController!!.openMerged(formatInfo, hlsPlaylistUrl)
    }

    override fun openMerged(dashManifest: InputStream?, hlsPlaylistUrl: String?) {
        exoPlayerController!!.openMerged(dashManifest, hlsPlaylistUrl)
    }

    override fun getPositionMs(): Long = exoPlayerController!!.getPositionMs()

    override fun setPositionMs(positionMs: Long) {
        exoPlayerController!!.setPositionMs(positionMs)
    }

    override fun getDurationMs(): Long {
        var durationMs = exoPlayerController!!.getDurationMs()

        val liveDurationMs = currentVideo?.liveDurationMs ?: 0

        if (durationMs > Video.MAX_LIVE_DURATION_MS && liveDurationMs != 0L) {
            durationMs = liveDurationMs
        }

        return durationMs
    }

    override fun setPlayWhenReady(play: Boolean) {
        exoPlayerController!!.setPlayWhenReady(play)
    }

    override fun getPlayWhenReady(): Boolean = exoPlayerController!!.getPlayWhenReady()

    override fun isPlaying(): Boolean = exoPlayerController!!.isPlaying()

    override fun isLoading(): Boolean = exoPlayerController!!.isLoading()

    override fun getVideoFormats(): List<FormatItem>? = exoPlayerController!!.getVideoFormats()

    override fun getAudioFormats(): List<FormatItem>? = exoPlayerController!!.getAudioFormats()

    override fun getSubtitleFormats(): List<FormatItem>? = exoPlayerController!!.getSubtitleFormats()

    override fun setFormat(option: FormatItem?) {
        // NOP. Use internal selection
    }

    override fun getVideoFormat(): FormatItem? = exoPlayerController!!.getVideoFormat()

    override fun getAudioFormat(): FormatItem? = exoPlayerController!!.getAudioFormat()

    override fun getSubtitleFormat(): FormatItem? = exoPlayerController!!.getSubtitleFormat()

    override fun isEngineInitialized(): Boolean = exoPlayer != null

    override fun restartEngine() {}

    override fun reloadPlayback() {}

    override fun blockEngine(block: Boolean) {}

    override fun isEngineBlocked(): Boolean = false

    override fun isInPIPMode(): Boolean = false

    override fun containsMedia(): Boolean = exoPlayerController?.containsMedia() ?: false

    override fun setSpeed(speed: Float) {
        exoPlayerController?.setSpeed(speed)
    }

    override fun getSpeed(): Float = exoPlayerController?.getSpeed() ?: 1f

    override fun setPitch(pitch: Float) {
        exoPlayerController?.setPitch(pitch)
    }

    override fun getPitch(): Float = exoPlayerController?.getPitch() ?: 1f

    override fun setVolume(volume: Float) {
        if (!isMute) {
            exoPlayerController?.setVolume(volume)
        }
    }

    override fun getVolume(): Float = exoPlayerController?.getVolume() ?: 1f

    override fun setZoomPercents(percents: Int) {}

    override fun setAspectRatio(ratio: Float) {}

    override fun setRotationAngle(angle: Int) {}

    override fun setVideoFlipEnabled(enabled: Boolean) {}

    override fun setVideoGravity(gravity: Int) {}

    protected fun finalize() {
        finish()
    }

    fun setQuality(quality: Int) {
        this.quality = quality
    }

    fun openVideo(videoId: String?) {
        openVideo(Video.from(videoId))
    }

    fun openVideo(video: Video?) {
        video ?: return

        val presenter = playbackPresenter ?: getPlaybackPresenter().also { playbackPresenter = it }

        // Fullscreen playback is running. Skipping
        // Fix Android TV 12 playing on Home (top view check)
        val view = presenter.getView()
        if (view == null || view is EmbedPlayerView ||
            (!presenter.isEngineInitialized && getViewManager().topView != PlaybackView::class.java)) {
            initPlayer()
            createPlayerObjects()
            presenter.onNewVideo(video)
            percentWatched = video.percentWatched
        }
    }

    private fun initPlayer() {
        val presenter = playbackPresenter!!

        if (isEngineInitialized()) {
            presenter.setView(this)
            return
        }

        playerInitializer = ExoPlayerInitializer(context)
        presenter.setView(this)
        val controller = ExoPlayerController(context, presenter)
        exoPlayerController = controller
        controller.setOnVideoLoaded { onVideoLoaded() }
        presenter.onViewInitialized() // init all controllers

        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM // Fix unfilled borders
    }

    private fun createPlayerObjects() {
        if (isEngineInitialized()) {
            player = exoPlayer
            return
        }

        val controller = exoPlayerController!!

        // Use default or pass your bandwidthMeter here
        val trackSelector = RestoreTrackSelector(AdaptiveTrackSelection.Factory())
        controller.setTrackSelector(trackSelector)

        val renderersFactory = CustomOverridesRenderersFactory(context)
        val newPlayer = playerInitializer!!.createPlayer(context, renderersFactory, trackSelector)
        exoPlayer = newPlayer
        newPlayer.playWhenReady = true

        controller.setPlayer(newPlayer)
        controller.selectFormat(if (quality == QUALITY_LOW) FormatItem.VIDEO_SUB_SD_AVC_30 else FormatItem.VIDEO_SD_AVC_30)
        // Don't use subs! Not efficient. High cpu load. Cause input lags.
        controller.selectFormat(FormatItem.SUBTITLE_NONE)
        if (isMute) {
            controller.setVolume(0f)
        }

        player = newPlayer

        playbackPresenter!!.onEngineInitialized() // start playback
    }

    private fun destroyPlayerObjects() {
        if (isEngineInitialized()) {
            Utils.removeCallbacks(showViewTask)
            Utils.removeCallbacks(stopPlaybackTask)
            val presenter = playbackPresenter!!
            // Don't replace main player!
            if (presenter.getView() == null || presenter.getView() === this) {
                presenter.onEngineReleased()
            }
            playerInitializer!!.release()
            val controller = exoPlayerController!!
            controller.setOnVideoLoaded(null)
            // Fix access calls when player isn't initialized
            controller.release()
            exoPlayer = null
            player = null
            hideView()
            syncPositionIfNeeded()
        }
    }

    private fun syncPositionIfNeeded() {
        if (!isMute && isPositionChanged()) {
            getViewManager().topPresenter?.syncItem(currentVideo)
        }
    }

    private fun isPositionChanged(): Boolean {
        val video = currentVideo ?: return false
        return abs(percentWatched - video.percentWatched) > 20
    }

    private fun onVideoLoaded() {
        // Fix the screen becomes black for a moment
        Utils.postDelayed(showViewTask, 1_000)
        if (isMute) { // Save bandwidth if the previews are muted
            Utils.postDelayed(stopPlaybackTask, 5 * 60 * 1_000L)
        }
    }

    fun setMute(mute: Boolean) {
        isMute = mute
        exoPlayerController?.setVolume(if (mute) 0f else 1f)
    }

    private fun getViewManager(): ViewManager = ViewManager.instance(context)

    private fun getPlaybackPresenter(): PlaybackPresenter = PlaybackPresenter.instance(context)

    companion object {
        const val QUALITY_LOW = 0
        const val QUALITY_NORMAL = 1
    }
}
