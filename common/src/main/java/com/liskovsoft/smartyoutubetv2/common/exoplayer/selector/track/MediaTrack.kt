package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track

import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.source.TrackGroupArray
import com.google.android.exoplayer2.trackselection.TrackSelection.Definition
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil
import java.util.Locale

abstract class MediaTrack(@JvmField var rendererIndex: Int) {
    @JvmField var format: Format? = null
    @JvmField var groupIndex = -1
    @JvmField var trackIndex = -1
    @JvmField var isSelected = false
    @JvmField var isSaved = false
    @JvmField var isPreset = false

    abstract fun compare(track2: MediaTrack?): Int
    abstract fun inBounds(track2: MediaTrack?): Int

    open fun isVP9Codec(): Boolean = format != null && isVP9Codec(format!!.codecs)

    open fun isAV1Codec(): Boolean = format != null && isAV1Codec(format!!.codecs)

    open fun isMP4ACodec(): Boolean = format != null && isMP4ACodec(format!!.codecs)

    open fun isEmpty(): Boolean = groupIndex == -1 && trackIndex == -1

    open fun getWidth(): Int = format?.width ?: -1

    open fun getHeight(): Int = format?.height ?: -1

    companion object {
        private const val BITRATE_DIFF_PERCENTS = 7
        private const val VP9_WEIGHT = 31
        private const val AVC_WEIGHT = 28
        private const val AV1_WEIGHT = 14
        private var sVP9Weight = VP9_WEIGHT
        private var sAVCWeight = AVC_WEIGHT
        private var sAV1Weight = AV1_WEIGHT

        @JvmStatic
        fun from(rendererIndex: Int, groups: TrackGroupArray?, definition: Definition?): MediaTrack? {
            val mediaTrack = forRendererIndex(rendererIndex)

            if (mediaTrack == null || groups == null || definition == null || definition.tracks == null) {
                return null
            }

            mediaTrack.groupIndex = groups.indexOf(definition.group)
            mediaTrack.trackIndex = definition.tracks[0]

            return mediaTrack
        }

        @JvmStatic
        fun forRendererIndex(rendererIndex: Int): MediaTrack? {
            when (rendererIndex) {
                TrackSelectorManager.RENDERER_INDEX_VIDEO -> return VideoTrack(rendererIndex)
                TrackSelectorManager.RENDERER_INDEX_AUDIO -> return AudioTrack(rendererIndex)
                TrackSelectorManager.RENDERER_INDEX_SUBTITLE -> return SubtitleTrack(rendererIndex)
            }

            return null
        }

        @JvmStatic
        protected fun bitrateLessOrEquals(bitrate1: Int, bitrate2: Int): Boolean {
            if (bitrate1 == -1 || bitrate2 == -1) {
                return true
            }

            return bitrate1 <= bitrate2 || bitrateAlmostEquals(bitrate1, bitrate2)
        }

        private fun codecEquals(codecs1: String?, codecs2: String?): Boolean {
            if (codecs1 == null || codecs2 == null) {
                return false
            }

            return Helpers.equals(TrackSelectorUtil.codecNameShort(codecs1), TrackSelectorUtil.codecNameShort(codecs2))
        }

        private fun codecEquals(format1: Format?, format2: Format?): Boolean {
            if (format1 == null || format2 == null) {
                return false
            }

            return codecEquals(format1.codecs, format2.codecs)
        }

        private fun bitrateEquals(format1: Format?, format2: Format?): Boolean {
            if (format1 == null || format2 == null) {
                return false
            }

            return format1.bitrate == format2.bitrate
        }

        private fun bitrateAlmostEquals(bitrate1: Int, bitrate2: Int): Boolean {
            return bitrate1 == bitrate2 || Math.abs(bitrate2 - bitrate1) < (bitrate2 / 100 * BITRATE_DIFF_PERCENTS)
        }

        private fun preferByBitrate(format1: Format?, format2: Format?): Boolean {
            if (format1 == null) {
                return false
            }

            if (format2 == null) {
                return true
            }

            if (!codecEquals(format1, format2)) {
                return true
            }

            return format1.bitrate > format2.bitrate
        }

        @JvmStatic
        fun codecEquals(track1: MediaTrack?, track2: MediaTrack?): Boolean {
            if (track1 == null || track2 == null) {
                return false
            }

            return codecEquals(track1.format, track2.format)
        }

        @JvmStatic
        fun bitrateEquals(track1: MediaTrack?, track2: MediaTrack?): Boolean {
            if (track1 == null || track2 == null) {
                return false
            }

            return bitrateEquals(track1.format, track2.format)
        }

        @JvmStatic
        fun preferByBitrate(track1: MediaTrack?, track2: MediaTrack?): Boolean {
            if (track1 == null || track2 == null) {
                return false
            }

            return preferByBitrate(track1.format, track2.format)
        }

        @JvmStatic
        fun getCodecWeight(track: MediaTrack?): Int {
            val format = track?.format ?: return 0

            return getCodecWeight(format.codecs)
        }

        @JvmStatic
        fun getCodecWeight(codec: String?): Int {
            return if (isVP9Codec(codec)) sVP9Weight else if (isAVCCodec(codec)) sAVCWeight else if (isAV1Codec(codec)) sAV1Weight else 0
        }

        @JvmStatic
        fun setAvcOverVp9Preferred(prefer: Boolean) {
            sAVCWeight = if (prefer) VP9_WEIGHT else AVC_WEIGHT
            sVP9Weight = if (prefer) AVC_WEIGHT else VP9_WEIGHT
        }

        @JvmStatic
        fun preferByCodec(prevTrack: MediaTrack?, nextTrack: MediaTrack?): Boolean {
            return getCodecWeight(prevTrack) - getCodecWeight(nextTrack) > 0
        }

        @JvmStatic
        fun preferByDrc(origin: MediaTrack?, prevTrack: MediaTrack?, nextTrack: MediaTrack?): Boolean {
            if (origin !is AudioTrack) {
                return true
            }

            val isDrcOrigin = TrackSelectorUtil.isDrc(origin.format)
            val isDrcPrev = TrackSelectorUtil.isDrc(prevTrack!!.format)
            val isDrcNext = TrackSelectorUtil.isDrc(nextTrack!!.format)
            return (isDrcOrigin == isDrcNext) || (isDrcPrev == isDrcNext)
        }

        // Same as Java's String.toLowerCase() (uses the device language)
        private fun lower(codec: String): String = codec.lowercase(Locale.getDefault())

        private fun isVP9Codec(codec: String?): Boolean {
            if (codec == null) {
                return false
            }

            return Helpers.containsAny(lower(codec), "vp9", "vp09")
        }

        private fun isAVCCodec(codec: String?): Boolean {
            if (codec == null) {
                return false
            }

            return lower(codec).contains("avc")
        }

        private fun isAV1Codec(codec: String?): Boolean {
            if (codec == null) {
                return false
            }

            return lower(codec).contains("av01")
        }

        private fun isMP4ACodec(codec: String?): Boolean {
            if (codec == null) {
                return false
            }

            return lower(codec).contains("mp4a")
        }
    }
}
