package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.leanback.R as LeanbackR
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter

open class VideoRowsFragment : MultipleRowsFragment() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.post { letRowsReachUnderMenu(verticalGridView, true) } // by then the page hangs in the screen
    }

    override fun onDestroyView() {
        letRowsReachUnderMenu(verticalGridView, false)
        super.onDestroyView()
    }

    /**
     * YouNew: the rows begin at the edge of the screen (style YouNewHomeRowStyle), so the videos slide under the glass side
     * menu. The boxes around them must not cut them off there. Other pages get the boxes back as they were.
     */
    private fun letRowsReachUnderMenu(list: ViewGroup?, reaches: Boolean) {
        var box: ViewGroup? = list
        while (box != null) {
            box.clipChildren = !reaches
            if (box.id == LeanbackR.id.browse_container_dock) {
                break
            }
            box = box.parent as? ViewGroup
        }
    }

    override fun getMainPresenter(): VideoGroupPresenter = BrowsePresenter.instance(context)

    override fun setExpand(expand: Boolean) {
        // force expand by default
        super.setExpand(true)
    }
}
