package com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video

interface VideoGroupPresenter {
    fun onVideoItemSelected(item: Video?)
    fun onVideoItemClicked(item: Video?)
    fun onVideoItemLongClicked(item: Video?)
    fun onScrollEnd(item: Video?)
    fun hasPendingActions(): Boolean
}
