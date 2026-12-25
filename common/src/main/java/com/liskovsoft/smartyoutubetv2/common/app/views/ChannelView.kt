package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup

interface ChannelView {
    fun update(videoGroup: VideoGroup?)
    fun setPosition(index: Int)
    fun showProgressBar(show: Boolean)
    fun clear()

    /** YouNew: the name, picture or subscription of the channel is known now, or has changed. */
    fun updateChannelInfo()
}
