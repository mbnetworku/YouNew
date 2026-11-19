package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector

import android.text.TextUtils
import android.util.Pair
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.util.MimeTypes
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.SubtitleTrack
import java.util.HashMap
import java.util.Locale

object TrackSelectorUtil {
    private const val CODEC_PREFIX_AV1 = "av01"
    private const val CODEC_PREFIX_AVC = "avc"
    private const val CODEC_PREFIX_VP9 = "vp9"
    private const val CODEC_PREFIX_VP09 = "vp09"
    private const val CODEC_PREFIX_MP4A = "mp4a"
    private const val CODEC_PREFIX_VORBIS = "vorbis"
    private const val CODEC_PREFIX_VP9_HDR = "vp9.2"
    private const val CODEC_SUFFIX_AV1_HDR = "10.0.110.09.18.09.0"
    private const val CODEC_SUFFIX_AV1_HDR2 = "10.0.110.09.16.09.0"
    private const val CODEC_SHORT_AV1 = "av1"
    private const val HDR_PROFILE_ENDING = "hdr"
    private const val SEPARATOR = ", "
    private val mResolutionMap = HashMap<Int, Int>()

    // Unicode chars: https://symbl.cc/en/search/?q=mark
    const val HIGH_BITRATE_MARK = "💎" // diamond

    // Try to amplify resolution of aspect ratios that differ from 16:9
    init {
        mResolutionMap[256] = 144
        mResolutionMap[426] = 240
        mResolutionMap[640] = 360
        mResolutionMap[854] = 480
        mResolutionMap[1280] = 720
        mResolutionMap[1920] = 1080
        mResolutionMap[2048] = 1440 // Tom Zanetti - Didn't Know
        mResolutionMap[2560] = 1440
        mResolutionMap[3120] = 2160 // Мастерская Синдиката - Мы собрали суперкар КУВАЛДОЙ!
        mResolutionMap[3840] = 2160
        mResolutionMap[7680] = 4320
    }

    /**
     * Builds a track name for display.
     *
     * @param format [Format] of the track.
     * @return a generated name specific to the track.
     */
    @JvmStatic
    fun buildTrackNameShort(format: Format?): CharSequence {
        val f = format!!
        val trackName: String = if (MimeTypes.isVideo(f.sampleMimeType)) {
            joinWithSeparator(joinWithSeparator(joinWithSeparator(joinWithSeparator(joinWithSeparator(buildResolutionShortString(f),
                    buildFPSString(f)), buildBitrateString(f)), extractCodec(f)), buildHDRString(f)), buildHighBitrateMark(f))
        } else if (MimeTypes.isAudio(f.sampleMimeType)) {
            joinWithSeparator(joinWithSeparator(joinWithSeparator(joinWithSeparator(joinWithSeparator(buildLanguageString(f),
                    buildAudioPropertyString(f)), buildBitrateString(f)), extractCodec(f)), buildChannels(f)), buildDrcMark(f))
        } else if (MimeTypes.isText(f.sampleMimeType)) {
            buildLanguageString(f)
        } else {
            joinWithSeparator(joinWithSeparator(buildLanguageString(f), buildBitrateString(f)), extractCodec(f))
        }
        return if (trackName.isEmpty()) "unknown" else trackName
    }

    /**
     * Add high bitrate (Premium) mark
     */
    @JvmStatic
    fun buildHighBitrateMark(format: Format?): String {
        // Unicode chars: https://symbl.cc/en/search/?q=mark
        return if (isHighBitrateFormat(format)) HIGH_BITRATE_MARK else ""
    }

    @JvmStatic
    fun isHighBitrateFormat(format: Format?): Boolean {
        return format != null && Helpers.equalsAny(format.id, "15")
    }

    @JvmStatic
    fun isHlsFormat(format: Format?): Boolean {
        return format != null && format.containerMimeType == null && format.height >= 1080
    }

    @JvmStatic
    fun buildHDRString(format: Format?): String {
        if (format == null) {
            return ""
        }

        return if (isHdrFormat(format)) "HDR" else ""
    }

    private fun buildFPSString(format: Format): String {
        return if (format.frameRate == Format.NO_VALUE.toFloat()) "" else Helpers.formatFloat(format.frameRate.toDouble()) + "fps"
    }

    /**
     * Build short resolution: e.g. 720p, 1080p etc<br></br>
     * Try to amplify resolution of aspect ratios that differ from 16:9
     */
    private fun buildResolutionShortString(format: Format): String {
        return getResolutionLabel(format) ?: ""
    }

    private fun buildAudioPropertyString(format: Format): String {
        return if (format.channelCount == Format.NO_VALUE || format.sampleRate == Format.NO_VALUE) "" else
            format.channelCount.toString() + "ch, " + format.sampleRate + "Hz"
    }

    private fun buildLanguageString(format: Format): String {
        return if (TextUtils.isEmpty(format.language) || "und" == format.language) "" else SubtitleTrack.trimIfAuto(format.language) ?: ""
    }

    private fun buildBitrateString(format: Format): String {
        val bitrateMB = Helpers.round((format.bitrate / 1000000f).toDouble(), 2)
        return if (format.bitrate == Format.NO_VALUE || bitrateMB == 0.0) "" else String.format("%sMbps", Helpers.formatFloat(bitrateMB))
    }

    private fun joinWithSeparator(first: String, second: String): String {
        return if (first.isEmpty()) second else if (second.isEmpty()) first else first + SEPARATOR + second
    }

    /**
     * Add html color tag
     */
    private fun color(input: String, color: String): String {
        return String.format("<font color=\"%s\">%s</font>", color, input)
    }

    @JvmStatic
    fun isHdrFormat(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        return isHdrFormat(format.id, format.codecs)
    }

    @JvmStatic
    fun isHdrFormat(id: String?, codecs: String?): Boolean {
        return if (id != null) isHdrId(id) else isHdrCodec(codecs)
    }

    private fun isHdrCodec(codec: String?): Boolean {
        if (codec == null) {
            return false
        }

        return codec == CODEC_PREFIX_VP9_HDR || Helpers.endsWithAny(codec, CODEC_SUFFIX_AV1_HDR, CODEC_SUFFIX_AV1_HDR2, HDR_PROFILE_ENDING)
    }

    private fun isHdrId(id: String?): Boolean {
        if (id == null) {
            return false
        }

        // webm hdr range: 330-337
        // mp4 hdr range: 694-701

        val parsed = Helpers.parseInt(id)

        return (parsed in 330..337) || (parsed in 694..701)
    }

    @JvmStatic
    fun extractCodec(format: Format?): String {
        val codecs = format!!.codecs ?: return ""

        return codecNameShort(codecs) ?: ""
    }

    @JvmStatic
    fun extractBitrate(format: Format?, places: Int): String {
        val f = format!!
        val bitrateMB = Helpers.round((f.bitrate / 1000000f).toDouble(), places)
        return if (f.bitrate == Format.NO_VALUE || bitrateMB == 0.0) "" else Helpers.formatFloat(bitrateMB)
    }

    @JvmStatic
    fun codecNameShort(codecNameFull: String?): String? {
        if (codecNameFull == null) {
            return null
        }

        val codec = codecNameFull.lowercase(Locale.getDefault())

        val codecNames = arrayOf(CODEC_PREFIX_AV1, CODEC_PREFIX_AVC, CODEC_PREFIX_VP9, CODEC_PREFIX_VP09, CODEC_PREFIX_MP4A, CODEC_PREFIX_VORBIS)

        for (codecName in codecNames) {
            if (codec.contains(codecName)) {
                return fixShortCodecName(codecName)
            }
        }

        return codec
    }

    private fun fixShortCodecName(shortCodecName: String?): String? {
        if (shortCodecName == null) {
            return null
        }

        when (shortCodecName) {
            CODEC_PREFIX_AV1 -> return CODEC_SHORT_AV1
            CODEC_PREFIX_VP09 -> return CODEC_PREFIX_VP9
        }

        return shortCodecName
    }

    @JvmStatic
    fun buildChannels(format: Format?): String {
        return if (is51Audio(format)) "5.1" else ""
    }

    @JvmStatic
    fun buildDrcMark(format: Format?): String {
        return if (isDrc(format)) "DRC" else ""
    }

    @JvmStatic
    fun isDrc(format: Format?): Boolean {
        return format != null && (Helpers.endsWithAny(format.id, "drc") || format.isDrc)
    }

    @JvmStatic
    fun is51Audio(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        return format.bitrate > 300000
    }

    @JvmStatic
    fun is48KAudio(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        return format.sampleRate >= 48000
    }

    @JvmStatic
    fun isVideo(format: Format?): Boolean {
        return MimeTypes.isVideo(format!!.sampleMimeType)
    }

    @JvmStatic
    fun isAudio(format: Format?): Boolean {
        return MimeTypes.isAudio(format!!.sampleMimeType)
    }

    @JvmStatic
    fun stateToString(playbackState: Int): String {
        return if (playbackState == Player.STATE_BUFFERING) "STATE_BUFFERING" else
            if (playbackState == Player.STATE_READY) "STATE_READY" else
                if (playbackState == Player.STATE_IDLE) "STATE_IDLE" else
                    "STATE_ENDED"
    }

    /**
     * Check widescreen: 16:9, 16:8, 16:7 etc<br></br>
     */
    @JvmStatic
    fun isWideScreenOld(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        return format.width / format.height.toFloat() >= 1.77
    }

    /**
     * MOD: Mimic official behavior (handle low res shorts etc)
     */
    @JvmStatic
    fun isWideScreen(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        return format.width / format.height.toFloat() > 1
    }

    @JvmStatic
    fun is4to3Screen(format: Format?): Boolean {
        if (format == null) {
            return false
        }

        val ratio = format.width / format.height.toFloat()
        val targetRatio = 4 / 3.toFloat()

        return Math.abs(ratio - targetRatio) < 0.2
    }

    @JvmStatic
    fun getResolutionLabel(format: Format?): String? {
        val labels = getResolutionPrefixAndHeight(format) ?: return null

        val prefix = if (labels.first != null) "(" + labels.first + ") " else ""

        return prefix + labels.second + "p"
    }

    @JvmStatic
    fun getShortResolutionLabel(format: Format?): String? {
        val labels = getResolutionPrefixAndHeight(format) ?: return null

        return if (labels.first != null) labels.first else labels.second
    }

    private fun getOriginHeight(height: Int): Int {
        var originHeight = height

        // Non-regular examples
        // Мастерская Синдиката - Мы собрали суперкар КУВАЛДОЙ! - 2560x1182
        // [AMATORY] ALL STARS: LIVE IN MOSCOW 2021 - 2560x1088
        // Dream Theater - Night Terror (Official Video) - 2560x1066

        if (height < 160) { // 256x144
            originHeight = 144
        } else if (height < 260) { // 426x240
            originHeight = 240
        } else if (height < 380) { // 640x360
            originHeight = 360
        } else if (height < 500) { // 854x480
            originHeight = 480
        } else if (height < 750) { // 1280x720
            originHeight = 720
        } else if (height < 1085) { // 1920x1080
            originHeight = 1080
        } else if (height < 1500) { // 2560x1440
            originHeight = 1440
        } else if (height < 2200) { // 3840x2160
            originHeight = 2160
        } else if (height < 4400) { // 7680x4320
            originHeight = 4320
        }

        return originHeight
    }

    private fun getHeightByWidth(width: Int): Int {
        var originHeight = -1

        if (width < 280) { // 256x144
            originHeight = 144
        } else if (width < 440) { // 426x240
            originHeight = 240
        } else if (width < 650) { // 640x360
            originHeight = 360
        } else if (width < 870) { // 854x480
            originHeight = 480
        } else if (width < 1300) { // 1280x720
            originHeight = 720
        } else if (width < 2000) { // 1920x1080
            originHeight = 1080
        } else if (width < 2600) { // 2560x1440
            originHeight = 1440
        } else if (width < 3900) { // 3840x2160
            originHeight = 2160
        } else if (width < 7700) { // 7680x4320
            originHeight = 4320
        }

        return originHeight
    }

    /**
     * Get the height in terms like it's understandable by the codec.
     */
    @JvmStatic
    fun getRealHeight(format: Format?): Int {
        if (format == null) {
            return -1
        }

        val height = format.height
        val width = format.width

        if (width == Format.NO_VALUE || height == Format.NO_VALUE) {
            return -1
        }

        // Make resolution calculation of the vertical videos more closer to the official app.
        //boolean isUltraWide = (float) width/height >= 2.1; // maybe 2.3???
        //int originHeight = isUltraWide ? getHeightByWidth(width) : getOriginHeight(Math.min(height, width));
        val isUltraWide = width.toFloat() / height >= 2 // maybe 2.1

        return if (isUltraWide) getHeightByWidth(width) else getOriginHeight(height)
    }

    private fun getResolutionPrefix(originHeight: Int): String? {
        var prefix: String? = null

        if (originHeight == 1440) {
            prefix = "2K"
        } else if (originHeight == 2160) {
            prefix = "4K"
        } else if (originHeight == 4320) {
            prefix = "8K"
        }

        return prefix
    }

    private fun getResolutionPrefixAndHeight(format: Format?): Pair<String?, String>? {
        val originHeight = getRealHeight(format)

        if (originHeight == -1) {
            return null
        }

        val prefix = getResolutionPrefix(originHeight)

        return Pair(prefix, originHeight.toString())
    }
}
