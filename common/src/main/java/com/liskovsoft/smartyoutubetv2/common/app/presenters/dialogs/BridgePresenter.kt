package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PackageManager.NameNotFoundException
import android.net.Uri
import com.liskovsoft.appupdatechecker2.other.downloadmanager.DownloadManagerTask
import com.liskovsoft.appupdatechecker2.other.downloadmanager.DownloadManagerTask.DownloadListener
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager

internal abstract class BridgePresenter(context: Context?) : BasePresenter<Void>(context), MotherActivity.OnResult {
    private val mGeneralData: GeneralData = GeneralData.instance(context)
    private var mRemoveOldApkFirst = false
    private var mBridgePath: String? = null
    private var mForceInstall = false
    private val mListener: DownloadListener = object : DownloadListener() {
        override fun onDownloadCompleted(uri: Uri) {
            mBridgePath = uri.path

            if (mBridgePath != null) {
                if (mForceInstall) {
                    installBridgeIfNeeded()
                } else {
                    startDialog()
                }
            }
        }
    }

    open fun start() {
        if (!mGeneralData.isBridgeCheckEnabled) {
            onFinish()
            return
        }

        runBridgeInstaller(false)
    }

    private fun startDialog() {
        val settingsPresenter = AppDialogPresenter.instance(getContext())

        val updateCheckOption = UiOptionItem.from(
            getContext()!!.getString(R.string.enable_voice_search)) { _ -> installBridgeIfNeeded() }

        settingsPresenter.appendSingleSwitch(
            UiOptionItem.from(getContext()!!.getString(R.string.show_again),
                { optionItem -> mGeneralData.isBridgeCheckEnabled = optionItem.isSelected },
                mGeneralData.isBridgeCheckEnabled)
        )

        settingsPresenter.appendSingleButton(updateCheckOption)

        settingsPresenter.showDialog(getContext()!!.getString(R.string.enable_voice_search))
    }

    open fun runBridgeInstaller(force: Boolean) {
        mForceInstall = force

        if (!checkLauncher()) {
            onFinish()
            return
        }

        if (mForceInstall) {
            LoadingManager.showLoading(getContext(), true)
        }

        // Original tube installed
        mRemoveOldApkFirst = isOldApkInstalled()

        // Download apk first and start dialog when download complete
        downloadPackageFromUrl(getContext(), getPackageUrl())
    }

    private fun isOldApkInstalled(): Boolean {
        val info = getPackageSignature(getPackageName())
        @Suppress("DEPRECATION")
        return info != null && !Helpers.equalsAny(info.signatures[0].hashCode(), *getPackageSignatureHash())
    }

    @Suppress("DEPRECATION")
    private fun getPackageSignature(pkgName: String?): PackageInfo? {
        val manager = getContext()!!.packageManager
        var packageInfo: PackageInfo? = null

        try {
            packageInfo = manager.getPackageInfo(pkgName!!, PackageManager.GET_SIGNATURES)
        } catch (e: NameNotFoundException) {
            e.printStackTrace()
        }

        return packageInfo
    }

    private fun downloadPackageFromUrl(context: Context?, pkgUrl: String?) {
        Log.d(TAG, "Installing bridge apk")
        val task = DownloadManagerTask(mListener, context, pkgUrl)
        task.execute()
    }

    private fun installBridgeFromPath(context: Context?) {
        Helpers.installPackage(context, mBridgePath)
    }

    override fun onResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == Helpers.REMOVE_PACKAGE_CODE && !isOldApkInstalled()) {
            installBridgeFromPath(getContext())
        } else {
            MessageHelpers.showMessage(getContext(), "The package " + getPackageName() + " cannot be uninstalled!")
        }
    }

    private fun installBridgeIfNeeded() {
        LoadingManager.showLoading(getContext(), false)

        if (mRemoveOldApkFirst) {
            val context = getContext()
            if (context is MotherActivity) {
                context.addOnResult(this)
                Helpers.removePackageAndGetResult(context as Activity, getPackageName())
            }
        } else {
            installBridgeFromPath(getContext())
        }
    }

    protected abstract fun getPackageName(): String?
    protected abstract fun getPackageUrl(): String?
    protected abstract fun getPackageSignatureHash(): Array<Int>
    protected abstract fun checkLauncher(): Boolean

    companion object {
        private val TAG = BridgePresenter::class.java.simpleName
    }
}
