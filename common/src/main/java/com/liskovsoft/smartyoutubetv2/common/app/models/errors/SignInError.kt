package com.liskovsoft.smartyoutubetv2.common.app.models.errors

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter

open class SignInError(private val mContext: Context) : ErrorFragmentData {
    override fun onAction() {
        YTSignInPresenter.instance(mContext).start()
    }

    override val message: String?
        get() = mContext.getString(R.string.younew_signin_screen_message)

    override val actionText: String?
        get() = mContext.getString(R.string.younew_signin_button)
}
