package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.misc.AppUpdater

/**
 * Shows boot dialogs one by one.
 *
 * YouNew: the only boot step is the update check (see AppUpdater). It looks at this app's own GitHub releases
 * (the old one asked SmartTube's servers and was removed on purpose).
 */
open class BootDialogPresenter(context: Context?) : BasePresenter<Void>(context) {
    open fun start() {
        // YouNew: look for a newer version on our own GitHub releases (at most every 12 hours, can be switched off)
        AppUpdater.checkInBackground(getContext())
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: BootDialogPresenter? = null

        @JvmStatic
        fun instance(context: Context?): BootDialogPresenter {
            if (sInstance == null) {
                sInstance = BootDialogPresenter(context)
            }

            sInstance!!.setContext(context)

            return sInstance!!
        }
    }
}
