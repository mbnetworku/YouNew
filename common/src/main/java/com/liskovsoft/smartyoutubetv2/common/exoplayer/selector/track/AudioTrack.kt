package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track

import com.google.android.exoplayer2.Format
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil

open class AudioTrack(rendererIndex: Int) : MediaTrack(rendererIndex) {
    override fun inBounds(track2: MediaTrack?): Int {
        val format = format ?: return -1
        val format2 = track2?.format ?: return 1

        var result = -1

        val id1 = format.id
        val id2 = format2.id
        val bitrate1 = format.bitrate
        val bitrate2 = format2.bitrate

        // Compare by language isn't robust since language set may not contain target language
        val language1 = format.language
        val language2 = format2.language
        @Suppress("UNUSED_VARIABLE")
        val sameLanguage = sameLanguage(language1, language2)

        if (Helpers.equals(id1, id2)) {
            result = 0
        } else if (bitrate1 != -1 && bitrateLessOrEquals(bitrate2, bitrate1)) {
            result = 1
        } else if (bitrate1 == -1 && (TrackSelectorUtil.is51Audio(format) || !TrackSelectorUtil.is51Audio(format2))) {
            result = 1
        }

        return result
    }

    override fun compare(track2: MediaTrack?): Int {
        val format = format ?: return -1
        val format2 = track2?.format ?: return 1

        var result = -1

        if (format.id == null && format.language == null && format.bitrate == -1 && codecEquals(this, track2)) {
            result = 0
        } else if (Helpers.equals(format.id, format2.id) && drcEquals(format, format2)) {
            result = 1
        } else if (!codecEquals(this, track2) || !drcEquals(format, format2) || bitrateLessOrEquals(format2.bitrate, format.bitrate)) {
            result = 0
        }

        return result
    }

    private fun sameLanguage(language1: String?, language2: String?): Boolean {
        return Helpers.equals(language1, language2) || (language1 == null || language2 == null)
    }

    companion object {
        private fun drcEquals(format1: Format?, format2: Format?): Boolean {
            if (format1 == null || format2 == null) {
                return false
            }

            return TrackSelectorUtil.isDrc(format1) == TrackSelectorUtil.isDrc(format2)
        }
    }
}
