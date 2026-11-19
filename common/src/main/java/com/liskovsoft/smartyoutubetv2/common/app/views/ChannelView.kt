package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup

interface ChannelView {
    fun update(videoGroup: VideoGroup?)
    fun setPosition(index: Int)
    fun showProgressBar(show: Boolean)
    fun clear()
}
