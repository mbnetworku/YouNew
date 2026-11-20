package com.liskovsoft.smartyoutubetv2.common.utils

import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import java.util.regex.Pattern

object ClickbaitRemover {
    const val THUMB_QUALITY_DEFAULT = 0
    const val THUMB_QUALITY_START = 1
    const val THUMB_QUALITY_MIDDLE = 2
    const val THUMB_QUALITY_END = 3

    private val THUMB_QUALITY_PATTERN = Pattern.compile("/(hq1|hq2|hq3|hqdefault|mqdefault|sddefault|hq720)\\.")

    @JvmStatic
    fun updateThumbnail(thumbUrl: String?, thumbQuality: Int): String? {
        if (thumbUrl == null || thumbQuality == THUMB_QUALITY_DEFAULT) {
            return thumbUrl
        }

        val quality = when (thumbQuality) {
            THUMB_QUALITY_START -> "hq1"
            THUMB_QUALITY_MIDDLE -> "hq2"
            THUMB_QUALITY_END -> "hq3"
            else -> "hqdefault"
        }

        return Helpers.replace(thumbUrl, THUMB_QUALITY_PATTERN, "/$quality.")
    }

    @JvmStatic
    fun updateThumbnail(video: Video?, thumbQuality: Int): String? {
        if (video == null) {
            return null
        }

        if (video.isLive || video.isUpcoming || video.altCardImageUrl != null) { // priority to DeArrow
            return video.getCardImageUrl()
        }

        return updateThumbnail(video.getCardImageUrl(), thumbQuality)
    }
}
