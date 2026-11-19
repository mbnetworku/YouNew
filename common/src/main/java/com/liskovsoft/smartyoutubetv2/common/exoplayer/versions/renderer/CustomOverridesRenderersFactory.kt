package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer

import android.content.Context
import android.os.Handler
import com.google.android.exoplayer2.Renderer
import com.google.android.exoplayer2.audio.AudioCapabilities
import com.google.android.exoplayer2.audio.AudioProcessor
import com.google.android.exoplayer2.audio.AudioRendererEventListener
import com.google.android.exoplayer2.audio.DefaultAudioSink
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector
import com.google.android.exoplayer2.util.AmazonQuirks
import com.google.android.exoplayer2.video.VideoRendererEventListener
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.BlacklistMediaCodecSelector
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData

/**
 * Main intent: override audio delay.<br/>
 * Written for ExoPlayer 2.9–2.11 (the app uses 2.10). The variants for other ExoPlayer versions are in the git history of the Java file.
 */
open class CustomOverridesRenderersFactory(activity: Context?) : CustomRenderersFactoryBase(activity) {
    private val mPlayerData: PlayerData = PlayerData.instance(activity)
    private val mPlayerTweaksData: PlayerTweaksData = PlayerTweaksData.instance(activity)

    init {
        setExtensionRendererMode(EXTENSION_RENDERER_MODE_ON)
        // setEnableDecoderFallback(true); // Exo 2.10 and up

        if (mPlayerTweaksData.isSWDecoderForced) {
            setMediaCodecSelector(BlacklistMediaCodecSelector())
        }

        AmazonQuirks.disableSnappingToVsync(mPlayerTweaksData.isSnappingToVsyncDisabled)
        AmazonQuirks.skipProfileLevelCheck(mPlayerTweaksData.isProfileLevelCheckSkipped)
    }

    // 2.10, 2.11
    override fun buildAudioRenderers(context: Context?, extensionRendererMode: Int, mediaCodecSelector: MediaCodecSelector?,
                                     drmSessionManager: DrmSessionManager<FrameworkMediaCrypto>?, playClearSamplesWithoutKeys: Boolean,
                                     enableDecoderFallback: Boolean, audioProcessors: Array<AudioProcessor>?, eventHandler: Handler?,
                                     eventListener: AudioRendererEventListener?, out: ArrayList<Renderer>?) {
        super.buildAudioRenderers(context, extensionRendererMode, mediaCodecSelector, drmSessionManager, playClearSamplesWithoutKeys,
                enableDecoderFallback, audioProcessors, eventHandler, eventListener, out)

        if ((mPlayerData.audioDelayMs == 0 || !mPlayerData.isAudioDelayEnabled) && !mPlayerTweaksData.isAudioSyncFixEnabled) {
            // Improve performance a bit by eliminating calculations presented in custom renderer.

            return
        }

        val audioRenderer = DelayMediaCodecAudioRenderer(context, mediaCodecSelector, drmSessionManager, playClearSamplesWithoutKeys, enableDecoderFallback,
                eventHandler, eventListener, DefaultAudioSink(AudioCapabilities.getCapabilities(context), audioProcessors))

        audioRenderer.setAudioDelayMs(if (mPlayerData.isAudioDelayEnabled) mPlayerData.audioDelayMs else 0)
        audioRenderer.enableAudioSyncFix(mPlayerTweaksData.isAudioSyncFixEnabled)

        replaceAudioRenderer(out, audioRenderer)
    }

    // 2.10, 2.11
    override fun buildVideoRenderers(context: Context?, extensionRendererMode: Int, mediaCodecSelector: MediaCodecSelector?,
                                     drmSessionManager: DrmSessionManager<FrameworkMediaCrypto>?, playClearSamplesWithoutKeys: Boolean,
                                     enableDecoderFallback: Boolean, eventHandler: Handler?, eventListener: VideoRendererEventListener?,
                                     allowedVideoJoiningTimeMs: Long, out: ArrayList<Renderer>?) {
        super.buildVideoRenderers(context, extensionRendererMode, mediaCodecSelector, drmSessionManager, playClearSamplesWithoutKeys,
                enableDecoderFallback, eventHandler, eventListener, allowedVideoJoiningTimeMs, out)

        if (!mPlayerTweaksData.isAmazonFrameDropFixEnabled && !mPlayerTweaksData.isSonyFrameDropFixEnabled && !mPlayerTweaksData.isAmlogicFixEnabled) {
            // Improve performance a bit by eliminating some if conditions presented in tweaks.
            // But we need to obtain codec real name somehow. So use interceptor below.

            val videoRenderer = DebugInfoMediaCodecVideoRenderer(context, mediaCodecSelector, allowedVideoJoiningTimeMs, drmSessionManager,
                    playClearSamplesWithoutKeys, enableDecoderFallback, eventHandler, eventListener, MAX_DROPPED_VIDEO_FRAME_COUNT_TO_NOTIFY)

            videoRenderer.enableSetOutputSurfaceWorkaround(true) // Force enable?

            replaceVideoRenderer(out, videoRenderer)

            return
        }

        val videoRenderer = TweaksMediaCodecVideoRenderer(context, mediaCodecSelector, allowedVideoJoiningTimeMs, drmSessionManager,
                playClearSamplesWithoutKeys, enableDecoderFallback, eventHandler, eventListener, MAX_DROPPED_VIDEO_FRAME_COUNT_TO_NOTIFY)

        videoRenderer.enableFrameDropFix(mPlayerTweaksData.isAmazonFrameDropFixEnabled)
        videoRenderer.enableFrameDropSonyFix(mPlayerTweaksData.isSonyFrameDropFixEnabled)
        videoRenderer.enableAmlogicFix(mPlayerTweaksData.isAmlogicFixEnabled)
        videoRenderer.enableSetOutputSurfaceWorkaround(true) // Force enable?

        replaceVideoRenderer(out, videoRenderer)
    }

    companion object {
        @Suppress("unused")
        private val FRAME_DROP_FIX_LIST = arrayOf(
                "T95ZPLUS (q201_3GB)",
                "UGOOS (UGOOS)",
                "55UC30G (ctl_iptv_mrvl)" // Kivi 55uc30g
        )
    }
}
