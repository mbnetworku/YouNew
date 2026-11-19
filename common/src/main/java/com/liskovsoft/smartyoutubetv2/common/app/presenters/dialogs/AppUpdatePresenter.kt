package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.appupdatechecker2.AppUpdateChecker
import com.liskovsoft.appupdatechecker2.AppUpdateCheckerListener
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class AppUpdatePresenter(context: Context) : BasePresenter<Void>(context), AppUpdateCheckerListener {
    private val mUpdateChecker: AppUpdateChecker = AppUpdateChecker(context, this)
    private val mSettingsPresenter: AppDialogPresenter = AppDialogPresenter.instance(context)
    private val mUpdateManifestUrls: Array<String> = context.resources.getStringArray(R.array.update_urls)
    private var mIsForceCheck = false

    open fun start(forceCheck: Boolean) {
        mIsForceCheck = forceCheck

        if (forceCheck) {
            LoadingManager.showLoading(getContext(), true)
            mUpdateChecker.forceCheckForUpdates(mUpdateManifestUrls)
        } else {
            mUpdateChecker.checkForUpdates(mUpdateManifestUrls)
        }
    }

    override fun onUpdateFound(versionName: String?, changelog: List<String>?, apkPath: String?) {
        if (mIsForceCheck) {
            LoadingManager.showLoading(getContext(), false)
            showUpdateDialog(versionName, changelog, apkPath)
        } else if (GeneralData.instance(getContext()).isOldUpdateNotificationsEnabled) {
            showUpdateDialog(versionName, changelog, apkPath)
        } else {
            pinUpdateSection(versionName, changelog, apkPath)
        }
    }

    override fun onUpdateError(error: Exception?) {
        if (mIsForceCheck) {
            LoadingManager.showLoading(getContext(), false)

            if (AppUpdateCheckerListener.LATEST_VERSION == error!!.message) {
                MessageHelpers.showMessage(getContext(), R.string.update_not_found)
            } else {
                MessageHelpers.showMessage(getContext(), String.format("%s: %s", getContext()!!.getString(R.string.update_error),
                    if (error.cause != null) error.cause!!.message else error.message))
            }
        }

        onFinish()
    }

    private fun showUpdateDialog(versionName: String?, changelog: List<String>?, apkPath: String?) {
        // Don't show update dialog if the player opened or the app is collapsed
        val context = getContext()
        if (context == null || getViewManager()!!.isPlayerInForeground || !Utils.isAppInForegroundFixed()) {
            return
        }

        mSettingsPresenter.appendSingleButton(
            UiOptionItem.from(context.getString(R.string.install_update), { _ ->
                GeneralData.instance(getContext()).setChangelog(changelog)
                mUpdateChecker.installUpdate()
            }, false))

        mSettingsPresenter.appendStringsCategory(context.getString(R.string.update_changelog), createChangelogOptions(changelog!!))

        mSettingsPresenter.showDialog(String.format("%s %s", context.getString(R.string.app_name), versionName)) { unhold() }
    }

    private fun pinUpdateSection(versionName: String?, changelog: List<String>?, apkPath: String?) {
        // Don't show update dialog if the player opened or the app is collapsed
        if (getContext() == null) {
            return
        }

        BrowsePresenter.instance(getContext()).pinItem(getContext()!!.getString(R.string.update_found), R.drawable.action_info, object : ErrorFragmentData {
            override fun onAction() {
                GeneralData.instance(getContext()).setChangelog(changelog)
                mUpdateChecker.installUpdate()
            }

            override val message: String
                get() = String.format("%s %s", getContext()!!.getString(R.string.app_name), versionName) + " " +
                        getContext()!!.getString(R.string.update_changelog) + ":\n" +
                        createChangelog(changelog!!)

            override val actionText: String
                get() = getContext()!!.getString(R.string.install_update)
        })
    }

    private fun createChangelogOptions(changelog: List<String>): List<OptionItem> {
        val options: MutableList<OptionItem> = ArrayList()

        for (change in changelog) {
            options.add(UiOptionItem.from(change))
        }

        return options
    }

    private fun createChangelog(changelog: List<String>): String {
        val builder = StringBuilder()
        val maxLines = 30
        var lineNum = 0

        for (change in changelog) {
            if (lineNum > maxLines) {
                break
            }

            builder.append("- ")
            builder.append(change)
            builder.append("\n")
            lineNum++
        }

        return builder.toString()
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: AppUpdatePresenter? = null

        @JvmStatic
        fun instance(context: Context?): AppUpdatePresenter {
            if (sInstance == null) {
                sInstance = AppUpdatePresenter(context!!)
            }

            sInstance!!.setContext(context)

            return sInstance!!
        }

        @JvmStatic
        fun unhold() {
            sInstance = null
        }
    }
}
