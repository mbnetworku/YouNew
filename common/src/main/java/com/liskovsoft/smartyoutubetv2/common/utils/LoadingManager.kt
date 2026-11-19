package com.liskovsoft.smartyoutubetv2.common.utils

import android.app.Activity
import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager

object LoadingManager {
    @JvmStatic
    fun showLoading(context: Context?, show: Boolean, view: Class<*>?) {
        val topView = ViewManager.instance(context).topView
        if (topView == view) {
            showLoading(context, show)
        }
    }

    @JvmStatic
    fun showLoading(context: Context?, show: Boolean) {
        if (context !is Activity) {
            return
        }

        val topView = ViewManager.instance(context).getView(context.javaClass)

        if (topView == BrowseView::class.java) {
            BrowsePresenter.instance(context).getView()?.showProgressBar(show)
        } else if (topView == SearchView::class.java) {
            SearchPresenter.instance(context).getView()?.showProgressBar(show)
        } else if (topView == ChannelView::class.java) {
            ChannelPresenter.instance(context).getView()?.showProgressBar(show)
        } else if (topView == ChannelUploadsView::class.java) {
            ChannelUploadsPresenter.instance(context).getView()?.showProgressBar(show)
        } else if (topView == PlaybackView::class.java) {
            PlaybackPresenter.instance(context).getView()?.showProgressBar(show)
        }
    }
}
