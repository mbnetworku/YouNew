package com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import java.io.InputStream

interface PlayerEngine : PlayerConstants {
    fun openSabr(formatInfo: MediaItemFormatInfo?)
    fun openDash(formatInfo: MediaItemFormatInfo?)
    fun openDash(dashManifest: InputStream?)
    fun openDashUrl(dashManifestUrl: String?)
    fun openHlsUrl(hlsPlaylistUrl: String?)
    fun openUrlList(urlList: List<String>?)
    fun openMerged(formatInfo: MediaItemFormatInfo?, hlsPlaylistUrl: String?)
    fun openMerged(dashManifest: InputStream?, hlsPlaylistUrl: String?)
    fun getPositionMs(): Long
    fun setPositionMs(positionMs: Long)
    fun getDurationMs(): Long
    fun setPlayWhenReady(play: Boolean)
    fun getPlayWhenReady(): Boolean
    fun isPlaying(): Boolean
    fun isLoading(): Boolean
    fun getVideoFormats(): List<FormatItem>?
    fun getAudioFormats(): List<FormatItem>?
    fun getSubtitleFormats(): List<FormatItem>?
    fun setFormat(option: FormatItem?)
    fun getVideoFormat(): FormatItem?
    fun getAudioFormat(): FormatItem?
    fun getSubtitleFormat(): FormatItem?
    fun isEngineInitialized(): Boolean
    fun restartEngine()
    fun reloadPlayback()
    fun blockEngine(block: Boolean)
    fun isEngineBlocked(): Boolean
    fun isInPIPMode(): Boolean
    fun containsMedia(): Boolean
    fun setSpeed(speed: Float)
    fun getSpeed(): Float
    fun setPitch(pitch: Float)
    fun getPitch(): Float
    fun setVolume(volume: Float)
    fun getVolume(): Float
    fun setResizeMode(mode: Int)
    fun getResizeMode(): Int
    fun setZoomPercents(percents: Int)
    fun setAspectRatio(ratio: Float)
    fun setRotationAngle(angle: Int)
    fun setVideoFlipEnabled(enabled: Boolean)
    fun setVideoGravity(gravity: Int)
}
