package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track

import com.google.android.exoplayer2.Format
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil

open class VideoTrack(rendererIndex: Int) : MediaTrack(rendererIndex) {
    @Suppress("unused")
    private fun isLive(track: MediaTrack): Boolean = track.format!!.frameRate == -1f

    override fun inBounds(track2: MediaTrack?): Int {
        val format = format ?: return -1

        // NOTE: MultiFpsFormat: 25/50, 30/60. Currently no more that 720p.
        val isMultiFpsFormat = sizeLessOrEquals(format.height, 720)

        // Detect preset by id presence
        val isPreset = format.id == null

        return if (isPreset) {
            val format2 = track2!!.format
            if (sIsAltPresetsEnabled && format2 != null && format2.bitrate > MAX_ALT_PRESET_BITRATE) {
                return -1
            }
            // Overcome non-standard aspect ratio by getting resolution label
            //boolean respectPresetsFps = !sIsNoFpsPresetsEnabled ||
            //        sizeEquals(format.height, TrackSelectorUtil.getOriginHeight(track2.format.height));
            val respectPresetsFps = !sIsAltPresetsEnabled ||
                    sizeEquals(TrackSelectorUtil.getRealHeight(format), TrackSelectorUtil.getRealHeight(format2))
            compare(track2, if (isMultiFpsFormat || respectPresetsFps) COMPARE_TYPE_IN_BOUNDS_PRESET else COMPARE_TYPE_IN_BOUNDS_PRESET_NO_FPS)
        } else {
            compare(track2, if (isMultiFpsFormat) COMPARE_TYPE_IN_BOUNDS else COMPARE_TYPE_IN_BOUNDS_NO_FPS)
        }
    }

    override fun compare(track2: MediaTrack?): Int = compare(track2, COMPARE_TYPE_NORMAL)

    private fun compare(track2: MediaTrack?, type: Int): Int {
        val format = format ?: return -1
        val format2 = track2?.format ?: return 1

        // MOD: Mimic official behavior (handle low res shorts etc)
        //size1 = TrackSelectorUtil.isWideScreen(format) || exceedHeightLimit(format) ? format.height : format.width;
        //size2 = TrackSelectorUtil.isWideScreen(track2.format) || exceedHeightLimit(track2.format) ? track2.format.height : track2.format.width;
        val size1 = TrackSelectorUtil.getRealHeight(format)
        val size2 = TrackSelectorUtil.getRealHeight(format2)

        val id1 = format.id
        val id2 = format2.id
        // Low fps (e.g. 8fps) on original track could break whole comparison
        val frameRate1 = if (format.frameRate < LOW_FPS_THRESHOLD) 30f else format.frameRate
        val frameRate2 = if (format2.frameRate < LOW_FPS_THRESHOLD) 30f else format2.frameRate
        val codecs1 = format.codecs
        val codecs2 = format2.codecs
        val bitrate1 = format.bitrate
        val bitrate2 = format2.bitrate

        return when (type) {
            COMPARE_TYPE_IN_BOUNDS -> inBounds(id1, id2, size1, size2, frameRate1, frameRate2, codecs1, codecs2, bitrate1, bitrate2)
            COMPARE_TYPE_IN_BOUNDS_NO_FPS -> inBounds(id1, id2, size1, size2, -1f, -1f, codecs1, codecs2, bitrate1, bitrate2)
            COMPARE_TYPE_IN_BOUNDS_PRESET -> inBoundsPreset(id1, id2, size1, size2, frameRate1, frameRate2, codecs1, codecs2)
            COMPARE_TYPE_IN_BOUNDS_PRESET_NO_FPS -> inBoundsPreset(id1, id2, size1, size2, -1f, -1f, codecs1, codecs2)
            else -> compare(id1, id2, size1, size2, frameRate1, frameRate2, codecs1, codecs2, bitrate1, bitrate2)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun inBounds(id1: String?, id2: String?, size1: Int, size2: Int, frameRate1: Float, frameRate2: Float,
                         codecs1: String?, codecs2: String?, bitrate1: Int, bitrate2: Int): Int {
        var result = -1

        // Fix same id between normal videos and shorts
        if (Helpers.equals(id1, id2) && size1 == size2) {
            result = 0
        //} else if (sizeLessOrEquals(size2, size1) && fpsLessOrEquals(frameRate2, frameRate1) && bitrateLessOrEquals(bitrate2, bitrate1)) {
        } else if (sizeLessOrEquals(size2, size1) && fpsLessOrEquals(frameRate2, frameRate1)) { // NOTE: Removed bitrate check to fix shorts?
            if (TrackSelectorUtil.isHdrFormat(id1, codecs1) == TrackSelectorUtil.isHdrFormat(id2, codecs2)) {
                result = 1
            } else if (TrackSelectorUtil.isHdrFormat(id1, codecs1)) {
                result = 1
            }
        }

        return result
    }

    private fun inBoundsPreset(id1: String?, id2: String?, size1: Int, size2: Int, frameRate1: Float, frameRate2: Float,
                               codecs1: String?, codecs2: String?): Int {
        // Fix same id between normal videos and shorts
        if (Helpers.equals(id1, id2) && size1 == size2) {
            return 0
        }

        if (!TrackSelectorUtil.isHdrFormat(id1, codecs1) && TrackSelectorUtil.isHdrFormat(id2, codecs2)) {
            return -1
        }

        if (fpsLess(frameRate1, frameRate2)) {
            return -1
        }

        if (sizeLess(size1, size2)) {
            return -1
        }

        return 1
    }

    // The older variants of inBoundsPreset() and compare() are in the git history of the Java file.

    private fun compare(id1: String?, id2: String?, size1: Int, size2: Int, frameRate1: Float, frameRate2: Float,
                        codecs1: String?, codecs2: String?, bitrate1: Int, bitrate2: Int): Int {
        if (Helpers.equals(id1, id2)) {
            return 0
        }

        var leftScore = 0
        var rightScore = 0

        if (TrackSelectorUtil.isHdrFormat(id1, codecs1) && !TrackSelectorUtil.isHdrFormat(id2, codecs2)) {
            leftScore += 3
        } else if (TrackSelectorUtil.isHdrFormat(id2, codecs2) && !TrackSelectorUtil.isHdrFormat(id1, codecs1)) {
            rightScore += 3
        }

        if (fpsLess(frameRate1, frameRate2)) {
            rightScore += 2
        } else if (fpsLess(frameRate2, frameRate1)) {
            leftScore += 2
        }

        if (sizeLess(size1, size2)) {
            rightScore += 1
        } else if (sizeLess(size2, size1)) {
            leftScore += 1
        }

        val result = leftScore - rightScore
        return if (result == 0 && TrackSelectorUtil.codecNameShort(codecs1) == TrackSelectorUtil.codecNameShort(codecs2)) bitrate1 - bitrate2 else result
    }

    // Shorts fix
    @Suppress("unused")
    private fun exceedHeightLimit(format: Format): Boolean = format.height > 1080

    companion object {
        private const val LOW_FPS_THRESHOLD = 10f
        private const val SIZE_EQUITY_THRESHOLD_PERCENT = 5 // was 15 before
        private const val COMPARE_TYPE_IN_BOUNDS = 0
        private const val COMPARE_TYPE_IN_BOUNDS_NO_FPS = 4
        private const val COMPARE_TYPE_IN_BOUNDS_PRESET = 1
        private const val COMPARE_TYPE_IN_BOUNDS_PRESET_NO_FPS = 3
        private const val COMPARE_TYPE_NORMAL = 2
        private const val MAX_ALT_PRESET_BITRATE = 120_000_000 // 120 Mbit
        @JvmField
        var sIsAltPresetsEnabled = false

        @JvmStatic
        fun sizeEquals(size1: Int, size2: Int): Boolean = sizeEquals(size1, size2, SIZE_EQUITY_THRESHOLD_PERCENT)

        @JvmStatic
        fun sizeEquals(size1: Int, size2: Int, diffPercents: Int): Boolean {
            if (size1 == -1 || size2 == -1) {
                return false
            }

            val threshold = size1 / 100 * diffPercents

            return Math.abs(size1 - size2) < threshold
        }

        private fun sizeLessOrEquals(size1: Int, size2: Int): Boolean {
            if (size1 == -1 || size2 == -1) {
                return false
            }

            return size1 <= size2 || sizeEquals(size1, size2)
        }

        private fun sizeLess(size1: Int, size2: Int): Boolean {
            if (size1 == -1 || size2 == -1) {
                return false
            }

            return !sizeEquals(size1, size2) && size1 < size2
        }

        private fun fpsEquals(fps1: Float, fps2: Float): Boolean {
            if (fps1 == -1f || fps2 == -1f) {
                return true // probably LIVE translation
            }

            val threshold = 10

            return Math.abs(fps1 - fps2) < threshold
        }

        private fun fpsLessOrEquals(fps1: Float, fps2: Float): Boolean {
            if (fps1 == -1f || fps2 == -1f) {
                return true // probably LIVE translation
            }

            return fps1 <= fps2 || fpsEquals(fps1, fps2)
        }

        private fun fpsLess(fps1: Float, fps2: Float): Boolean {
            // NOTE: commented out after no fps fix option
            //if (fps1 == -1 || fps2 == -1) {
            //    return true; // probably LIVE translation
            //}

            if (fps1 == -1f && fps2 == -1f) {
                return false
            }

            return !fpsEquals(fps1, fps2) && fps1 < fps2
        }
    }
}
