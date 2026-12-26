package com.liskovsoft.smartyoutubetv2.common.app.models.errors

import android.content.Context
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.misc.InternetStatus

/** YouNew: Home and the other sections without internet: plain words, the way to the Wi-Fi settings, and "Try again". */
open class NoInternetError(private val mContext: Context, private val mRetry: Runnable) : ErrorFragmentData {
    private var mIsAsked = false // "Try again" was pressed

    /** Opens Android's Wi-Fi settings. */
    override fun onAction() {
        InternetStatus.openSettings(mContext)
    }

    /** Loads the section again, or says that there is still no connection. */
    override fun onSecondAction() {
        if (InternetStatus.isMissing(mContext)) {
            MessageHelpers.showMessage(mContext, R.string.younew_still_no_internet)
        } else {
            mIsAsked = true
            mRetry.run()
        }
    }

    /** Loading has failed again while this page is on the screen: says so, but only to a user who has asked. */
    fun onStillOffline() {
        if (mIsAsked) {
            mIsAsked = false
            MessageHelpers.showMessage(mContext, R.string.younew_still_no_internet)
        }
    }

    override val message: String?
        get() = mContext.getString(R.string.younew_no_internet_title) + "\n" + mContext.getString(R.string.younew_no_internet_text)

    override val actionText: String?
        get() = mContext.getString(R.string.younew_open_wifi)

    override val secondActionText: String?
        get() = mContext.getString(R.string.younew_try_again)
}
