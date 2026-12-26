package com.liskovsoft.smartyoutubetv2.common.app.models.errors

import android.content.Context
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter

/** A section that could not be loaded. YouNew: in plain words; what went wrong exactly is in the log only. */
open class CategoryEmptyError(private val mContext: Context, private val mError: Throwable?) : ErrorFragmentData {
    /** Is it the account that has to sign in again? */
    private val isSignInNeeded: Boolean
        get() = mError != null && Helpers.startsWith(mError.message, "AuthError")

    /** Signs in, or loads the section again. */
    override fun onAction() {
        if (isSignInNeeded) {
            YTSignInPresenter.instance(mContext).start()
        } else {
            BrowsePresenter.instance(mContext).refresh()
        }
    }

    override val message: String?
        get() = mContext.getString(if (isSignInNeeded) R.string.younew_load_error_signin else R.string.younew_load_error)

    override val actionText: String?
        get() = mContext.getString(if (isSignInNeeded) R.string.action_signin else R.string.younew_try_again)
}
