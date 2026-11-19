package com.liskovsoft.smartyoutubetv2.common.misc

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup

interface BrowseProcessor {
    fun interface OnItemReady {
        fun onItemReady(video: Video?)
    }

    fun process(videoGroup: VideoGroup?)
    fun dispose()
}
