package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video

interface DetailsView {
    fun openVideo(video: Video?)
}
