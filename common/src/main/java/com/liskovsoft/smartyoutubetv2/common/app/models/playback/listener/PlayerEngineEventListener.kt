package com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener

import com.google.android.exoplayer2.ExoPlaybackException
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorManager

interface PlayerEngineEventListener {
    fun onPlay()
    fun onPause()
    fun onPlayEnd()
    fun onBuffering()
    fun onSeekEnd()
    fun onSeekPositionChanged(positionMs: Long)
    fun onSpeedChanged(speed: Float)
    fun onSourceChanged(item: Video?)
    fun onVideoLoaded(item: Video?)
    fun onEngineInitialized()
    fun onEngineReleased()
    fun onEngineError(type: Int, rendererIndex: Int, error: Throwable?)
    fun onTrackChanged(track: FormatItem?)
    fun onTrackSelected(track: FormatItem?)

    companion object {
        /** The error occurred loading data */
        const val ERROR_TYPE_SOURCE = ExoPlaybackException.TYPE_SOURCE
        /** The error occurred in a renderer. */
        const val ERROR_TYPE_RENDERER = ExoPlaybackException.TYPE_RENDERER
        /** The error was an unexpected */
        const val ERROR_TYPE_UNEXPECTED = ExoPlaybackException.TYPE_UNEXPECTED
        /** The error occurred in a remote component. */
        const val ERROR_TYPE_REMOTE = ExoPlaybackException.TYPE_REMOTE
        /** The error was an [OutOfMemoryError]. */
        const val ERROR_TYPE_OUT_OF_MEMORY = ExoPlaybackException.TYPE_OUT_OF_MEMORY
        const val RENDERER_INDEX_UNKNOWN = TrackSelectorManager.RENDERER_INDEX_UNKNOWN
        const val RENDERER_INDEX_VIDEO = TrackSelectorManager.RENDERER_INDEX_VIDEO
        const val RENDERER_INDEX_AUDIO = TrackSelectorManager.RENDERER_INDEX_AUDIO
        const val RENDERER_INDEX_SUBTITLE = TrackSelectorManager.RENDERER_INDEX_SUBTITLE
    }
}
