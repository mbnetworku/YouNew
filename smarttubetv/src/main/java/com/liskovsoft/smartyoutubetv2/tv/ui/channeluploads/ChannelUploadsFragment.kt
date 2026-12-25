package com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.SkeletonView

open class ChannelUploadsFragment : VideoGridFragment(), ChannelUploadsView {
    private var mProgressBarManager: ProgressBarManager? = null
    private var mChannelUploadsPresenter: ChannelUploadsPresenter? = null
    private var mIsFragmentCreated = false
    private var mRestoredItemIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // Real restore takes place in the presenter

        mRestoredItemIndex = savedInstanceState?.getInt(SELECTED_ITEM_INDEX, -1) ?: -1
        mIsFragmentCreated = true
        mChannelUploadsPresenter = ChannelUploadsPresenter.instance(context)
        mChannelUploadsPresenter?.setView(this)

        mProgressBarManager = ProgressBarManager()
    }

    override fun getMainPresenter(): VideoGroupPresenter = ChannelUploadsPresenter.instance(context)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Not robust. Because tab content often changed after reloading.
        outState.putInt(SELECTED_ITEM_INDEX, getPosition())
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        // Don't move to onCreateView
        mProgressBarManager?.setRootView(requireActivity().findViewById<View>(android.R.id.content).rootView as ViewGroup)

        mChannelUploadsPresenter?.onViewInitialized()

        // Restore state after crash
        setPosition(mRestoredItemIndex)
        mRestoredItemIndex = -1
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        removeTopPadding()
    }

    override fun onDestroy() {
        super.onDestroy()
        mChannelUploadsPresenter?.onViewDestroyed()
    }

    fun onFinish() {
        mChannelUploadsPresenter?.onFinish()
    }

    override fun onResume() {
        super.onResume()

        if (!mIsFragmentCreated) {
            mChannelUploadsPresenter?.onViewResumed()
        }

        mIsFragmentCreated = false
    }

    override fun showProgressBar(show: Boolean) {
        if (show) {
            if (isEmpty()) { // YouNew: grey shapes for the first videos; more videos come silently
                mProgressBarManager?.setSkeleton(SkeletonView.GRID, activity?.findViewById(android.R.id.content))
                mProgressBarManager?.show()
            }
        } else {
            mProgressBarManager?.hide()
        }
    }

    /**
     * https://stackoverflow.com/questions/9685658/add-padding-on-view-programmatically
     */
    private fun removeTopPadding() {
        val browseGrid = browseGrid ?: return

        browseGrid.setPadding(browseGrid.paddingLeft, browseGrid.paddingTop / 3, browseGrid.paddingRight, browseGrid.paddingBottom)
    }

    companion object {
        private const val SELECTED_ITEM_INDEX = "SelectedItemIndex"
    }
}
