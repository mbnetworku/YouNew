package com.liskovsoft.smartyoutubetv2.tv.ui.channel

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.leanback.widget.OnChildViewHolderSelectedListener
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.common.app.models.data.ChannelInfo
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelTitlePresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.SkeletonView

open class ChannelFragment : MultipleRowsFragment(), ChannelView {
    private var mChannelPresenter: ChannelPresenter? = null
    private var mProgressBarManager: ProgressBarManager? = null
    private var mIsFragmentCreated = false
    private var mCrashRestorer: CrashRestorer? = null
    private var mTitle: ChannelTitlePresenter.Title? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // Real restore takes place in the presenter

        val context = context ?: return

        mCrashRestorer = CrashRestorer(context, savedInstanceState)
        mIsFragmentCreated = true
        val presenter = ChannelPresenter.instance(context)
        mChannelPresenter = presenter
        presenter.setView(this)

        mProgressBarManager = ProgressBarManager()
        val title = object : ChannelTitlePresenter.Title() {
            override fun getInfo(): ChannelInfo = presenter.info

            override fun onSubscribe() = presenter.onSubscribeClicked()

            override fun onSearch() = presenter.onSearchClicked()

            override fun onSort() = presenter.onSearchSettingsClicked()
        }
        mTitle = title
        addHeader(title)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val grid = verticalGridView ?: return
        val density = resources.displayMetrics.density
        val title = resources.getDimensionPixelSize(R.dimen.channel_title_height)
        setAlignment(((TOP_DP + ROW_TITLE_DP) * density).toInt() + title)

        // The top of the page stays in sight on the first row of videos; further down a row stands at the top
        grid.addOnChildViewHolderSelectedListener(object : OnChildViewHolderSelectedListener() {
            override fun onChildViewHolderSelected(parent: RecyclerView, child: RecyclerView.ViewHolder?, position: Int, subposition: Int) {
                val top = when (position) {
                    0 -> (TOP_DP * density).toInt()
                    1 -> ((TOP_DP + ROW_TITLE_DP) * density).toInt() + title
                    else -> (ROW_TOP_DP * density).toInt()
                }

                if (grid.windowAlignmentOffset != top) {
                    grid.windowAlignmentOffset = top
                }
            }
        })
    }

    override fun update(videoGroup: VideoGroup?) {
        super.update(videoGroup)

        // The videos come after the page: nothing had the focus, and the first press of a key was lost
        view?.post {
            if (activity?.currentFocus == null) {
                verticalGridView?.requestFocus()
            }
        }
    }

    override fun updateChannelInfo() {
        mTitle?.update()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Called when the activity is paused
        mCrashRestorer?.persistHeaderIndex(outState, getPosition())
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        val activity = activity ?: return

        // Don't move to onCreateView
        mProgressBarManager?.setRootView(activity.findViewById<android.view.View>(android.R.id.content).rootView as ViewGroup)

        mChannelPresenter?.onViewInitialized()

        // Restore state after crash
        mCrashRestorer?.restoreHeader { idx, _ -> setPosition(idx) }
        mCrashRestorer?.restorePlayback()
    }

    override fun getMainPresenter(): VideoGroupPresenter = ChannelPresenter.instance(context)

    override fun onDestroy() {
        super.onDestroy()
        mChannelPresenter?.onViewDestroyed()
    }

    fun onFinish() {
        mChannelPresenter?.onFinish()
    }

    override fun onResume() {
        super.onResume()

        if (!mIsFragmentCreated) {
            mChannelPresenter?.onViewResumed()
        }

        mIsFragmentCreated = false
    }

    override fun showProgressBar(show: Boolean) {
        if (show) {
            if (!hasVideoRows()) { // YouNew: grey shapes for the first videos; more videos come silently
                mProgressBarManager?.setSkeleton(SkeletonView.ROWS, activity?.findViewById(android.R.id.content))
                mProgressBarManager?.show()
            }
        } else {
            mProgressBarManager?.hide()
        }
    }

    private companion object {
        const val TOP_DP = 28
        const val ROW_TITLE_DP = 27
        const val ROW_TOP_DP = 46
    }
}
