package com.liskovsoft.smartyoutubetv2.tv.ui.channel

import android.os.Bundle
import android.view.ViewGroup
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.SkeletonView

open class ChannelFragment : MultipleRowsFragment(), ChannelView {
    private var mChannelPresenter: ChannelPresenter? = null
    private var mProgressBarManager: ProgressBarManager? = null
    private var mIsFragmentCreated = false
    private var mCrashRestorer: CrashRestorer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // Real restore takes place in the presenter

        val context = context ?: return

        mCrashRestorer = CrashRestorer(context, savedInstanceState)
        mIsFragmentCreated = true
        val presenter = ChannelPresenter.instance(context)
        mChannelPresenter = presenter
        presenter.setView(this)

        mProgressBarManager = ProgressBarManager()
        if (MainUIData.instance(context).isChannelSearchBarEnabled) {
            addHeader(object : ChannelHeaderCallback() {
                override fun onSearchSettingsClicked() {
                    presenter.onSearchSettingsClicked()
                }

                override fun onSearchSubmit(query: String?): Boolean {
                    return presenter.onSearchSubmit(query)
                }

                override fun getChannelTitle(): String? {
                    val channel = presenter.channel
                        ?: return if (Helpers.startsWith(presenter.channelId, "@")) presenter.channelId else null

                    val author = channel.author
                    val title = channel.title
                    val subs = channel.subscriberCount

                    return Helpers.toString(YouTubeHelper.createInfo(Helpers.firstNonNull(author, title), subs))
                }
            })
        }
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
}
