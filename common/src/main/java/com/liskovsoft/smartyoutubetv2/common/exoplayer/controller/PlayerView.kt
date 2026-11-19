package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video

interface PlayerView {
    fun setQualityInfo(info: String?)
    fun setVideo(video: Video?)
}
