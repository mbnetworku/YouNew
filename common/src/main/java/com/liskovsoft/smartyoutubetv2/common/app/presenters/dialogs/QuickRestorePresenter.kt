package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.misc.BackupAndRestoreManager
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class QuickRestorePresenter(context: Context?) : BasePresenter<Void>(context) {
    open fun unhold() {
        sInstance = null
    }

    open fun start() {
        val backupManager = BackupAndRestoreManager(getContext())

        // NOTE: we don't have storage permission yet
        if (Utils.isFirstRun(getContext()) && backupManager.hasBackup()) {
            AppDialogUtil.showConfirmationDialog(getContext(), getContext()!!.getString(R.string.app_restore), {
                backupManager.checkPermAndRestore()
                MessageHelpers.showMessage(getContext(), R.string.msg_done)
            }, { onFinish() })
        } else {
            onFinish()
        }
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: QuickRestorePresenter? = null

        @JvmStatic
        fun instance(context: Context?): QuickRestorePresenter {
            if (sInstance == null) {
                sInstance = QuickRestorePresenter(context)
            }

            sInstance!!.setContext(context)

            return sInstance!!
        }
    }
}
