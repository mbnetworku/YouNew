package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup

interface ChannelUploadsView {
    fun update(videoGroup: VideoGroup?)
    fun showProgressBar(show: Boolean)
    fun clear()
}
