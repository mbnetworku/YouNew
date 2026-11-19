package com.liskovsoft.smartyoutubetv2.tv.adapter

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter

open class DeferredVideoGroupObjectAdapter(group: VideoGroup?, presenter: VideoCardPresenter?) :
    VideoGroupObjectAdapter(group, presenter) {
    private var prevAppendTimeMs = 0L

    override fun add(group: VideoGroup?) {
        val currentTimeMillis = System.currentTimeMillis()

        if (currentTimeMillis - prevAppendTimeMs < 3_000) {
            return
        }

        prevAppendTimeMs = currentTimeMillis

        super.add(group)
    }
}
