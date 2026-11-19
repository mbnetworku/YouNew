package com.liskovsoft.smartyoutubetv2.common.app.models.errors

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter

/**
 * YouNew: shown on Subscriptions when you watch without a Google account and haven't subscribed to anything yet.
 * Subscriptions work without an account (they are saved on the box), so this screen explains how to add
 * a channel instead of asking you to sign in.
 * The "Search for videos" button opens Search, where you find channels to subscribe to.
 * (The screen needs a button anyway: without one, Right on the remote had nothing to go to.)
 */
open class NoSubscriptionsError(private val mContext: Context) : ErrorFragmentData {
    override fun onAction() {
        SearchPresenter.instance(mContext).startSearch(null)
    }

    override val message: String?
        get() = mContext.getString(R.string.younew_no_subscriptions)

    override val actionText: String?
        get() = mContext.getString(R.string.younew_find_channels)
}
