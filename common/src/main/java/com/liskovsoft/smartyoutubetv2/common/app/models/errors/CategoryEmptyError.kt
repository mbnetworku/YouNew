package com.liskovsoft.smartyoutubetv2.common.app.models.errors

import android.content.Context
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class CategoryEmptyError(private val mContext: Context, private val mError: Throwable?) : ErrorFragmentData {
    override fun onAction() {
        YTSignInPresenter.instance(mContext).start()
    }

    override val message: String?
        get() {
            var result = mContext.getString(R.string.msg_cant_load_content)

            if (mError != null && !Helpers.containsAny(mError.message, "fromNullable result is null")) {
                val className = mError.javaClass.simpleName
                result = String.format("%s: %s", className, Utils.getStackTraceAsString(mError))
                //result = mError.getMessage();
            }

            return result
        }

    override val actionText: String?
        get() = if (mError != null && Helpers.startsWith(mError.message, "AuthError")) mContext.getString(R.string.action_signin) else null
}
