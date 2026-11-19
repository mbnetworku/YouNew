package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer

import android.content.Context
import android.media.MediaCodec
import android.os.Handler
import com.google.android.exoplayer2.ExoPlaybackException
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.audio.AudioRendererEventListener
import com.google.android.exoplayer2.audio.AudioSink
import com.google.android.exoplayer2.audio.MediaCodecAudioRenderer
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector
import com.liskovsoft.sharedutils.helpers.Helpers
import java.nio.ByteBuffer

/**
 * Exo 2.10, 2.11 constructor. Older and newer ExoPlayer versions use other constructors (see git history of the Java file).
 */
open class DelayMediaCodecAudioRenderer(
    context: Context?, mediaCodecSelector: MediaCodecSelector?,
    drmSessionManager: DrmSessionManager<FrameworkMediaCrypto>?,
    playClearSamplesWithoutKeys: Boolean, enableDecoderFallback: Boolean, eventHandler: Handler?,
    eventListener: AudioRendererEventListener?, audioSink: AudioSink?
) : MediaCodecAudioRenderer(context, mediaCodecSelector, drmSessionManager, playClearSamplesWithoutKeys, enableDecoderFallback,
    eventHandler, eventListener, audioSink) {
    private var mDelayUs = 0
    private var mIsAudioSyncFixEnabled = false
    private var mIsAudioSyncFixChanged = false

    override fun getPositionUs(): Long = super.getPositionUs() + mDelayUs

    open fun setAudioDelayMs(delayMs: Int) {
        mDelayUs = delayMs * 1_000
    }

    open fun getAudioDelayMs(): Int = mDelayUs / 1_000

    @Throws(ExoPlaybackException::class)
    override fun processOutputBuffer(positionUs: Long, elapsedRealtimeUs: Long, codec: MediaCodec?, buffer: ByteBuffer?, bufferIndex: Int,
                                     bufferFlags: Int, bufferPresentationTimeUs: Long, isDecodeOnlyBuffer: Boolean, isLastBuffer: Boolean,
                                     format: Format?): Boolean {
        val result = super.processOutputBuffer(
            positionUs, elapsedRealtimeUs, codec, buffer, bufferIndex, bufferFlags,
            bufferPresentationTimeUs, isDecodeOnlyBuffer, isLastBuffer, format
        )

        // Disable the use of AudioTrack.getTimestamp and force ExoPlayer to go through the legacy path of using
        // AudioTrack.getPlaybackHeadPosition instead, which might help if the first one drifts but the second one doesn't.
        if (mIsAudioSyncFixEnabled && mIsAudioSyncFixChanged) {
            val audioSink = Helpers.getField(this, "audioSink")
            if (audioSink != null) {
                val audioTrackPositionTracker = Helpers.getField(audioSink, "audioTrackPositionTracker")
                if (audioTrackPositionTracker != null) {
                    val audioTimestampPoller = Helpers.getField(audioTrackPositionTracker, "audioTimestampPoller")
                    if (audioTimestampPoller != null) {
                        Helpers.setField(audioTimestampPoller, "audioTimestamp", null)
                        Helpers.setField(audioTimestampPoller, "state", 3)
                        mIsAudioSyncFixChanged = false
                    }
                }
            }
        }

        return result
    }

    open fun enableAudioSyncFix(enable: Boolean) {
        if (mIsAudioSyncFixEnabled == enable) {
            return
        }

        mIsAudioSyncFixEnabled = enable
        mIsAudioSyncFixChanged = true
    }

    open fun isAudioSyncFixEnabled(): Boolean = mIsAudioSyncFixEnabled
}
