package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerManager

interface PlaybackView : PlayerManager {
    override fun showProgressBar(show: Boolean)

    /**
     * YouNew: the card with the next video, for the last seconds of this one; call it again to keep the countdown right.
     * [leftMs] of [fromMs] are left. [onPlay]: start it now, [onCancel]: don't start it.
     */
    fun showUpNext(next: Video, leftMs: Long, fromMs: Long, onPlay: Runnable, onCancel: Runnable) {
        // NOP
    }

    /** YouNew: takes the card away. */
    fun hideUpNext() {
        // NOP
    }
}
