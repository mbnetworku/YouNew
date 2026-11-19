package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer

import android.annotation.TargetApi
import android.content.Context
import android.media.MediaCodec
import android.os.Handler
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto
import com.google.android.exoplayer2.mediacodec.MediaCodecInfo
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector
import com.google.android.exoplayer2.video.MediaCodecVideoRenderer
import com.google.android.exoplayer2.video.VideoRendererEventListener
import com.liskovsoft.sharedutils.mylogger.Log

/**
 * Exo 2.10, 2.11 constructor. Older and newer ExoPlayer versions use other constructors (see git history of the Java file).
 */
open class TweaksMediaCodecVideoRenderer(
    context: Context?, mediaCodecSelector: MediaCodecSelector?, allowedJoiningTimeMs: Long,
    drmSessionManager: DrmSessionManager<FrameworkMediaCrypto>?, playClearSamplesWithoutKeys: Boolean, enableDecoderFallback: Boolean,
    eventHandler: Handler?, eventListener: VideoRendererEventListener?, maxDroppedFramesToNotify: Int
) : DebugInfoMediaCodecVideoRenderer(context, mediaCodecSelector, allowedJoiningTimeMs, drmSessionManager, playClearSamplesWithoutKeys,
    enableDecoderFallback, eventHandler, eventListener, maxDroppedFramesToNotify) {
    private var mIsFrameDropFixEnabled = false
    private var mIsFrameDropSonyFixEnabled = false
    private var mIsAmlogicFixEnabled = false

    // EXO: 2.10, 2.11, 2.12
    @TargetApi(21)
    override fun renderOutputBufferV21(codec: MediaCodec?, index: Int, presentationTimeUs: Long, releaseTimeNs: Long) {
        // Fix frame drops on SurfaceView
        // https://github.com/google/ExoPlayer/issues/6348
        // https://developer.android.com/reference/android/media/MediaCodec#releaseOutputBuffer(int,%20long)
        super.renderOutputBufferV21(codec, index, presentationTimeUs, if (mIsFrameDropFixEnabled) 0 else releaseTimeNs)
    }

    override fun getCodecMaxValues(codecInfo: MediaCodecInfo?, format: Format?, streamFormats: Array<Format>?): MediaCodecVideoRenderer.CodecMaxValues {
        val maxValues = super.getCodecMaxValues(codecInfo, format, streamFormats)

        if (mIsAmlogicFixEnabled) {
            if (maxValues.width < 1920 || maxValues.height < 1089) {
                Log.d(TAG, "Applying Amlogic fix...")
                return MediaCodecVideoRenderer.CodecMaxValues(
                    Math.max(maxValues.width, 1920),
                    Math.max(maxValues.height, 1089),
                    maxValues.inputSize)
            }
        }

        return maxValues
    }

    /**
     * Frame drop fixes on Sony Bravia<br/>
     * https://github.com/google/ExoPlayer/issues/6348#issuecomment-718986083
     */
    override fun isBufferLate(earlyUs: Long): Boolean {
        if (mIsFrameDropSonyFixEnabled) {
            return earlyUs < -1000000
        }

        return super.isBufferLate(earlyUs)
    }

    /**
     * Frame drop fixes on Sony Bravia<br/>
     * https://github.com/google/ExoPlayer/issues/6348#issuecomment-718986083
     */
    override fun isBufferVeryLate(earlyUs: Long): Boolean {
        if (mIsFrameDropSonyFixEnabled) {
            return earlyUs < -1500000
        }

        return super.isBufferVeryLate(earlyUs)
    }

    open fun enableFrameDropFix(enabled: Boolean) {
        mIsFrameDropFixEnabled = enabled
    }

    open fun enableFrameDropSonyFix(enabled: Boolean) {
        mIsFrameDropSonyFixEnabled = enabled
    }

    open fun enableAmlogicFix(enabled: Boolean) {
        mIsAmlogicFixEnabled = enabled
    }

    companion object {
        private val TAG = TweaksMediaCodecVideoRenderer::class.java.simpleName
    }
}
