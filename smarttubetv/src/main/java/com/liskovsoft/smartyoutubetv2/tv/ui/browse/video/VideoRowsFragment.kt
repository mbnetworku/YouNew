package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter

open class VideoRowsFragment : MultipleRowsFragment() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun getMainPresenter(): VideoGroupPresenter = BrowsePresenter.instance(context)

    override fun setExpand(expand: Boolean) {
        // force expand by default
        super.setExpand(true)
    }
}
