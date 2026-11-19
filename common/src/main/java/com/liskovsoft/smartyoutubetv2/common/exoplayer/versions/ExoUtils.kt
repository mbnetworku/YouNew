package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions

import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.mediacodec.MediaCodecInfo
import com.google.android.exoplayer2.mediacodec.MediaCodecUtil
import com.google.android.exoplayer2.mediacodec.MediaCodecUtil.DecoderQueryException

open class ExoUtils {
    companion object {
        private var sVideoDecoderName: String? = null

        @JvmStatic
        fun isPlaying(player: ExoPlayer?): Boolean {
            // Exo 2.10 and up
            return player?.isPlaying ?: false
        }

        @JvmStatic
        fun isLoading(player: ExoPlayer?): Boolean {
            return player?.isLoading ?: false
        }

        @JvmStatic
        fun isBuffering(player: ExoPlayer?): Boolean {
            return player != null && player.playbackState == Player.STATE_BUFFERING
        }

        @JvmStatic
        fun getCapsDecoderInfo(mimeType: String?): MediaCodecInfo? {
            var info: MediaCodecInfo? = null

            try {
                // Exo 2.10 and up
                info = MediaCodecUtil.getDecoderInfo(mimeType, false, false)
            } catch (e: DecoderQueryException) {
                e.printStackTrace()
            }

            return info
        }

        @JvmStatic
        fun updateVideoDecoderInfo(codecInfo: MediaCodecInfo?) {
            if (codecInfo == null) {
                return
            }

            sVideoDecoderName = codecInfo.name
        }

        @JvmStatic
        fun getVideoDecoderName(): String? = sVideoDecoderName
    }
}
