package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerManager

interface PlaybackView : PlayerManager {
    fun showProgressBar(show: Boolean)
}
