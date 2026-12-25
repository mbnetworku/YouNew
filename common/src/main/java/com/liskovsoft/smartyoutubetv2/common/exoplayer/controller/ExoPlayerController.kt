package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller

import android.content.Context
import android.os.Build
import android.os.Build.VERSION
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ExoPlaybackException
import com.google.android.exoplayer2.PlaybackParameters
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.MergingMediaSource
import com.google.android.exoplayer2.source.TrackGroupArray
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.trackselection.TrackSelectionArray
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.BuildConfig
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener.PlayerEventListener
import com.liskovsoft.smartyoutubetv2.common.exoplayer.ExoMediaSourceFactory
import com.liskovsoft.smartyoutubetv2.common.exoplayer.errors.TrackErrorFixer
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.VolumeBooster
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.ExoFormatItem
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackInfoFormatter2
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.MediaTrack
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.VideoTrack
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.ExoUtils
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import java.io.InputStream
import java.lang.ref.WeakReference

open class ExoPlayerController(context: Context?, eventListener: PlayerEventListener?) : Player.EventListener {
    private val mContext: Context
    private val mMediaSourceFactory: ExoMediaSourceFactory
    private val mTrackSelectorManager: TrackSelectorManager
    private val mTrackFormatter: TrackInfoFormatter2
    private val mTrackErrorFixer: TrackErrorFixer
    private var mOnSourceChanged = false
    private var mVideo: WeakReference<Video?>? = null
    private val mEventListener: PlayerEventListener? = eventListener
    private var mPlayer: SimpleExoPlayer? = null
    private var mPlayerView: PlayerView? = null
    private var mVolumeBooster: VolumeBooster? = null
    private var mIsEnded = false
    private var mOnVideoLoaded: Runnable? = null

    init {
        val ctx = context!!
        val playerTweaksData = PlayerTweaksData.instance(ctx)
        mContext = ctx.applicationContext
        mMediaSourceFactory = ExoMediaSourceFactory(ctx)
        mTrackSelectorManager = TrackSelectorManager(ctx)
        mTrackFormatter = TrackInfoFormatter2()
        mTrackFormatter.enableBitrate(PlayerTweaksData.instance(ctx).isQualityInfoBitrateEnabled)
        mTrackErrorFixer = TrackErrorFixer(mTrackSelectorManager)

        mMediaSourceFactory.setTrackErrorFixer(mTrackErrorFixer)

        applyShield720pFix()
        VideoTrack.sIsAltPresetsEnabled = playerTweaksData.isAltPresetsEnabled
        MediaTrack.setAvcOverVp9Preferred(playerTweaksData.isAvcOverVp9Preferred)
    }

    private fun applyShield720pFix() {
        val playerData = PlayerData.instance(mContext)
        mTrackSelectorManager.selectTrack(FormatItem.toMediaTrack(playerData.getFormat(FormatItem.TYPE_VIDEO)))
        mTrackSelectorManager.selectTrack(FormatItem.toMediaTrack(playerData.getFormat(FormatItem.TYPE_AUDIO)))
        mTrackSelectorManager.selectTrack(FormatItem.toMediaTrack(playerData.getFormat(FormatItem.TYPE_SUBTITLE)))
    }

    open fun openSabr(formatInfo: MediaItemFormatInfo?) {
        openMediaSource(mMediaSourceFactory.fromSabrFormatInfo(formatInfo))
    }

    open fun openDash(formatInfo: MediaItemFormatInfo?) {
        openMediaSource(mMediaSourceFactory.fromDashFormatInfo(formatInfo))
    }

    open fun openDash(dashManifest: InputStream?) {
        openMediaSource(mMediaSourceFactory.fromDashManifest(dashManifest))
    }

    open fun openDashUrl(dashManifestUrl: String?) {
        openMediaSource(mMediaSourceFactory.fromDashManifestUrl(dashManifestUrl))
    }

    open fun openHlsUrl(hlsPlaylistUrl: String?) {
        openMediaSource(mMediaSourceFactory.fromHlsPlaylist(hlsPlaylistUrl))
    }

    open fun openUrlList(urlList: List<String>?) {
        openMediaSource(mMediaSourceFactory.fromUrlList(urlList))
    }

    open fun openMerged(formatInfo: MediaItemFormatInfo?, hlsPlaylistUrl: String?) {
        val dashMediaSource = mMediaSourceFactory.fromDashFormatInfo(formatInfo)
        val hlsMediaSource = mMediaSourceFactory.fromHlsPlaylist(hlsPlaylistUrl)
        openMediaSource(MergingMediaSource(dashMediaSource, hlsMediaSource))
    }

    open fun openMerged(dashManifest: InputStream?, hlsPlaylistUrl: String?) {
        val dashMediaSource = mMediaSourceFactory.fromDashManifest(dashManifest)
        val hlsMediaSource = mMediaSourceFactory.fromHlsPlaylist(hlsPlaylistUrl)
        openMediaSource(MergingMediaSource(dashMediaSource, hlsMediaSource))
    }

    private fun openMediaSource(mediaSource: MediaSource?) {
        resetPlayerState() // fixes occasional video artifacts and problems with quality switching
        setQualityInfo("")

        mTrackSelectorManager.setMergedSource(mediaSource is MergingMediaSource)
        mTrackSelectorManager.invalidate()
        mOnSourceChanged = true
        mEventListener?.onSourceChanged(getVideo())
        mPlayer!!.prepare(mediaSource!!)
    }

    open fun getPositionMs(): Long {
        val player = mPlayer ?: return -1
        return player.currentPosition
    }

    /**
     * NOTE: Pos gathered from content block data may slightly exceed video duration
     * (e.g. 302200 when duration is 302000).
     */
    open fun setPositionMs(positionMs: Long) {
        // Url list videos at load stage has undefined (-1) length. So, we need to remove length check.
        val player = mPlayer
        if (player != null && positionMs >= 0 && positionMs <= getDurationMs()) {
            player.seekTo(positionMs)
        }
    }

    open fun getDurationMs(): Long {
        val player = mPlayer ?: return -1
        val duration = player.duration
        return if (duration != C.TIME_UNSET) duration else -1
    }

    open fun setPlayWhenReady(play: Boolean) {
        mPlayer?.playWhenReady = play
    }

    open fun getPlayWhenReady(): Boolean = mPlayer?.playWhenReady ?: false

    open fun isPlaying(): Boolean = ExoUtils.isPlaying(mPlayer)

    open fun isLoading(): Boolean = ExoUtils.isLoading(mPlayer)

    open fun isBuffering(): Boolean = ExoUtils.isBuffering(mPlayer)

    open fun containsMedia(): Boolean {
        val player = mPlayer ?: return false
        return player.playbackState != Player.STATE_IDLE
    }

    open fun release() {
        mTrackSelectorManager.release()
        mMediaSourceFactory.release()
        releasePlayer()
        mPlayerView = null
        // Don't destroy it (needed inside the bridge)!
        //mEventListener = null;
    }

    open fun setPlayer(player: SimpleExoPlayer?) {
        mPlayer = player
        player?.addListener(this)
    }

    open fun setPlayerView(playerView: PlayerView?) {
        mPlayerView = playerView
    }

    open fun setTrackSelector(trackSelector: DefaultTrackSelector?) {
        mTrackSelectorManager.setTrackSelector(trackSelector)

        if (trackSelector != null && PlayerTweaksData.instance(mContext).isTunneledPlaybackEnabled) {
            // Enable tunneling if supported by the current media and device configuration.
            if (VERSION.SDK_INT >= 21) {
                trackSelector.setParameters(trackSelector.buildUponParameters().setTunnelingAudioSessionId(C.generateAudioSessionIdV21(mContext)))
            }
        }
    }

    open fun setVideo(video: Video?) {
        mVideo = WeakReference(video)
    }

    open fun getVideo(): Video? = mVideo?.get()

    open fun getVideoFormats(): List<FormatItem>? = ExoFormatItem.from(mTrackSelectorManager.videoTracks)

    open fun getAudioFormats(): List<FormatItem>? = ExoFormatItem.from(mTrackSelectorManager.audioTracks)

    open fun getSubtitleFormats(): List<FormatItem>? = ExoFormatItem.from(mTrackSelectorManager.subtitleTracks)

    open fun selectFormat(formatItem: FormatItem?) {
        val track = formatItem?.track ?: return
        val selectedFormatItem = getSelectedFormat(track.rendererIndex)
        if (formatItem != selectedFormatItem) {
            mTrackSelectorManager.selectTrack(track)
            mEventListener?.onTrackSelected(formatItem)
        }
    }

    /** YouNew: sound only (music player), or video and sound again. */
    open fun setVideoOff(isOff: Boolean) = mTrackSelectorManager.setVideoOff(isOff)

    open fun getVideoFormat(): FormatItem? = getSelectedFormat(TrackSelectorManager.RENDERER_INDEX_VIDEO)

    open fun getAudioFormat(): FormatItem? = getSelectedFormat(TrackSelectorManager.RENDERER_INDEX_AUDIO)

    open fun getSubtitleFormat(): FormatItem? = getSelectedFormat(TrackSelectorManager.RENDERER_INDEX_SUBTITLE)

    private fun getSelectedFormat(rendererIndex: Int): FormatItem? =
        ExoFormatItem.from(mTrackSelectorManager.getSelectedTrack(rendererIndex))

    override fun onTracksChanged(trackGroups: TrackGroupArray, trackSelections: TrackSelectionArray) {
        Log.d(TAG, "onTracksChanged: start: groups length: " + trackGroups.length)

        if (trackGroups.length == 0) {
            Log.i(TAG, "onTracksChanged: Hmm. Strange. Received empty groups, no selections. Why is this happens only on next/prev videos?")
            return
        }

        notifyOnVideoLoad()

        for (selection in trackSelections.all) {
            if (selection != null) {
                // EXO: 2.12.1
                //Format format = selection.getSelectedFormat();

                // EXO: 2.13.1
                val format = selection.getFormat(0)

                mEventListener?.onTrackChanged(ExoFormatItem.from(format))

                mTrackFormatter.setFormat(format)
            }
        }

        setQualityInfo(mTrackFormatter.getQualityLabel())

        // Manage audio focus. E.g. use Spotify when audio is disabled. (NOT NEEDED!!!)
        //MediaTrack audioTrack = mTrackSelectorManager.getAudioTrack();
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, audioTrack != null && !audioTrack.isEmpty());
    }

    private fun notifyOnVideoLoad() {
        if (mOnSourceChanged) {
            mOnSourceChanged = false

            mEventListener?.onVideoLoaded(getVideo())

            mOnVideoLoaded?.run()

            // Produce thread sync problems
            // Attempt to read from field 'java.util.TreeMap$Node java.util.TreeMap$Node.left' on a null object reference
            //mTrackSelectorManager.fixTracksSelection();
        }
    }

    override fun onPlayerError(error: ExoPlaybackException) {
        Log.e(TAG, "onPlayerError: $error")

        // NOTE: Player is released at this point. So, there is no sense to restore the playback here.

        val nested: Throwable = error.cause ?: error

        mEventListener?.onEngineError(error.type, error.rendererIndex, nested)
    }

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "onPlayerStateChanged: " + TrackSelectorUtil.stateToString(playbackState))
        }

        val isPlayPressed = Player.STATE_READY == playbackState && playWhenReady
        val isPausePressed = Player.STATE_READY == playbackState && !playWhenReady
        val isPlaybackEnded = Player.STATE_ENDED == playbackState && playWhenReady
        val isBuffering = Player.STATE_BUFFERING == playbackState && playWhenReady

        // Fix chapters (seek and play) after playback ends
        if (isPlaybackEnded && mIsEnded) {
            return
        }

        if (isPlayPressed) {
            mEventListener?.onPlay()
        } else if (isPausePressed) {
            mEventListener?.onPause()
        } else if (isPlaybackEnded) {
            mEventListener?.onPlayEnd()
            mIsEnded = true
        } else if (isBuffering) {
            mEventListener?.onBuffering()
        }

        if (getPositionMs() < getDurationMs()) {
            mIsEnded = false
        }
    }

    override fun onPositionDiscontinuity(reason: Int) {
        Log.e(TAG, "onPositionDiscontinuity")

        // Fix video loop on 480p with legacy codes enabled
        if (reason == Player.DISCONTINUITY_REASON_PERIOD_TRANSITION) {
            mPlayer?.stop()
            mEventListener?.onPlayEnd()
        }
    }

    override fun onSeekProcessed() {
        mEventListener?.onSeekEnd()
    }

    open fun getSpeed(): Float = mPlayer?.playbackParameters?.speed ?: -1f

    open fun setSpeed(speed: Float) {
        val player = mPlayer
        if (player != null && speed > 0) {
            if (PlayerTweaksData.instance(mContext).isAudioTimeStretchingEnabled) {
                player.setPlaybackParameters(PlaybackParameters(speed, player.playbackParameters.pitch))
            } else {
                player.setPlaybackParameters(PlaybackParameters(speed, speed))
            }

            mTrackFormatter.setSpeed(speed)
            setQualityInfo(mTrackFormatter.getQualityLabel())
            mEventListener?.onSpeedChanged(speed)
        }
    }

    open fun getPitch(): Float = mPlayer?.playbackParameters?.pitch ?: -1f

    open fun setPitch(pitch: Float) {
        val player = mPlayer
        if (player != null && pitch > 0) {
            player.setPlaybackParameters(PlaybackParameters(player.playbackParameters.speed, pitch))
        }
    }

    open fun setVolume(volume: Float) {
        val player = mPlayer
        if (player != null && volume >= 0) {
            player.volume = Math.min(volume, 1f)

            //applyVolumeBoost(volume);
        }
    }

    open fun getVolume(): Float = mPlayer?.volume ?: 1f

    /**
     * Fixes video artifacts when switching to the next video.<br/>
     * Also could help with memory leaks(??)<br/>
     * Without this also you'll have problems with track quality switching(??).
     */
    open fun resetPlayerState() {
        if (containsMedia()) {
            mPlayer?.stop(true)
        }
    }

    open fun setOnVideoLoaded(onVideoLoaded: Runnable?) {
        mOnVideoLoaded = onVideoLoaded
    }

    private fun setQualityInfo(qualityInfoStr: String?) {
        if (qualityInfoStr != null) {
            mPlayerView?.setQualityInfo(qualityInfoStr)
        }
    }

    @Suppress("unused")
    private fun applyVolumeBoost(volume: Float) {
        val player = mPlayer ?: return

        mVolumeBooster?.let {
            player.removeAudioListener(it)
            mVolumeBooster = null
        }

        // 5.1 audio cannot be boosted (format isn't supported error)
        // also, other 2.0 tracks in 5.1 group is already too loud. so cancel them too.
        if (volume > 1f && !contains51Audio() && Build.VERSION.SDK_INT >= 19) {
            val booster = VolumeBooster(true, volume, null)
            mVolumeBooster = booster
            player.addAudioListener(booster)
        }
    }

    private fun contains51Audio(): Boolean {
        val audioTracks = mTrackSelectorManager.audioTracks ?: return false

        for (track in audioTracks) {
            if (TrackSelectorUtil.is51Audio(track.format)) {
                return true
            }
        }

        return false
    }

    private fun releasePlayer() {
        val player = mPlayer ?: return

        try {
            player.removeListener(this)
            player.stop(true) // Cause input lags due to high cpu load?
            player.clearVideoSurface()
            player.release()
        } catch (e: ArrayIndexOutOfBoundsException) { // thrown on stop()
            e.printStackTrace()
        } finally {
            mPlayer = null
        }
    }

    companion object {
        private val TAG = ExoPlayerController::class.java.simpleName
    }
}
