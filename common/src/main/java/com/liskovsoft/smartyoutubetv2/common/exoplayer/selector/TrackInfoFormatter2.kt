package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector

import com.google.android.exoplayer2.Format
import java.util.Locale

open class TrackInfoFormatter2 {
    private var mResolutionStr: String? = null
    private var mFpsStr: String? = null
    private var mCodecStr: String? = null
    private var mBitrateStr: String? = null
    private var mHdrStr: String? = null
    private var mSpeedStr: String? = null
    private var mChannelsStr: String? = null
    private var mHighBitrateStr: String? = null
    private var mEnableBitrate = false
    private var mDrcStr: String? = null

    open fun setFormat(format: Format?) {
        if (TrackSelectorUtil.isVideo(format)) {
            setVideoFormat(format)
        } else if (TrackSelectorUtil.isAudio(format)) {
            setAudioFormat(format)
        }
    }

    open fun setVideoFormat(format: Format?) {
        if (format == null) {
            return
        }

        mResolutionStr = TrackSelectorUtil.getShortResolutionLabel(format)

        val fpsNum = extractFps(format)
        mFpsStr = if (fpsNum == 0) "" else fpsNum.toString()

        val codec: String? = TrackSelectorUtil.extractCodec(format)
        mCodecStr = codec?.uppercase(Locale.getDefault()) ?: ""

        if (mEnableBitrate) {
            val bitrate: String = TrackSelectorUtil.extractBitrate(format, 0)
            mBitrateStr = if (bitrate.isEmpty()) "" else bitrate.uppercase(Locale.getDefault()) + "Mb"
        }

        mHdrStr = TrackSelectorUtil.buildHDRString(format)

        mHighBitrateStr = TrackSelectorUtil.buildHighBitrateMark(format)
    }

    open fun setAudioFormat(format: Format?) {
        if (format == null) {
            return
        }

        mChannelsStr = TrackSelectorUtil.buildChannels(format)

        mDrcStr = TrackSelectorUtil.buildDrcMark(format)
    }

    open fun setSpeed(speed: Float) {
        mSpeedStr = if (speed != 1.0f) speed.toString() + "x" else ""
    }

    open fun getQualityLabel(): String =
        combine(mResolutionStr, mFpsStr, mCodecStr, mBitrateStr, mHdrStr, mChannelsStr, mSpeedStr, mHighBitrateStr, mDrcStr)

    open fun enableBitrate(enable: Boolean) {
        mEnableBitrate = enable
    }

    companion object {
        private fun combine(vararg items: String?): String {
            val separator = "/"
            val result = StringBuilder()

            if (items.isNotEmpty()) {
                var index = 0

                for (item in items) {
                    if (item == null || item.isEmpty()) {
                        continue
                    }

                    if (index != 0) {
                        result.append(separator)
                    }

                    result.append(item)
                    index++
                }
            }

            return result.toString()
        }

        private fun extractFps(format: Format): Int =
            if (format.frameRate == Format.NO_VALUE.toFloat()) 0 else Math.round(format.frameRate)
    }
}
