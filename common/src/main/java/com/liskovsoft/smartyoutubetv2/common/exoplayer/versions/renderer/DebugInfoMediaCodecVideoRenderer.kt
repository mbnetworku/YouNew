package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer

import android.content.Context
import android.os.Handler
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto
import com.google.android.exoplayer2.mediacodec.MediaCodecInfo
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector
import com.google.android.exoplayer2.video.MediaCodecVideoRenderer
import com.google.android.exoplayer2.video.VideoRendererEventListener
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.ExoUtils

/**
 * Exo 2.10, 2.11 constructor. Older and newer ExoPlayer versions use other constructors (see git history of the Java file).
 */
open class DebugInfoMediaCodecVideoRenderer(
    context: Context?, mediaCodecSelector: MediaCodecSelector?, allowedJoiningTimeMs: Long,
    drmSessionManager: DrmSessionManager<FrameworkMediaCrypto>?, playClearSamplesWithoutKeys: Boolean, enableDecoderFallback: Boolean,
    eventHandler: Handler?, eventListener: VideoRendererEventListener?, maxDroppedFramesToNotify: Int
) : MediaCodecVideoRenderer(context, mediaCodecSelector, allowedJoiningTimeMs, drmSessionManager, playClearSamplesWithoutKeys,
    enableDecoderFallback, eventHandler, eventListener, maxDroppedFramesToNotify) {
    private var mIsSetOutputSurfaceWorkaroundEnabled = false

    override fun getCodecMaxValues(codecInfo: MediaCodecInfo?, format: Format?, streamFormats: Array<Format>?): MediaCodecVideoRenderer.CodecMaxValues {
        ExoUtils.updateVideoDecoderInfo(codecInfo)

        return super.getCodecMaxValues(codecInfo, format, streamFormats)
    }

    // Measure real fps.
    // Note, that you can't accurate measure frame rate because actual frame rate is the average frame rate for the whole video track!
    // 29.97fps test: https://www.youtube.com/watch?v=LXb3EKWsInQ (Costa Rica)
    // More info: https://github.com/google/ExoPlayer/issues/4088

    override fun codecNeedsSetOutputSurfaceWorkaround(name: String?): Boolean {
        // Null surface error on Android 9 (VERSION.SDK_INT >= 28) and above (appears on background audio playback)
        // Need to be enabled on older version of ExoPlayer (e.g. 2.10.6).
        // It's because there's no tweaks for modern devices.
        return mIsSetOutputSurfaceWorkaroundEnabled || super.codecNeedsSetOutputSurfaceWorkaround(name)
    }

    /**
     * Null surface error on Android 9 (VERSION.SDK_INT >= 28) and above (appears on background audio playback)<br/>
     * Need to be enabled on older version of ExoPlayer (e.g. 2.10.6).<br/>
     * It's because there's no tweaks for modern devices.
     */
    open fun enableSetOutputSurfaceWorkaround(enable: Boolean) {
        mIsSetOutputSurfaceWorkaroundEnabled = enable
    }
}
