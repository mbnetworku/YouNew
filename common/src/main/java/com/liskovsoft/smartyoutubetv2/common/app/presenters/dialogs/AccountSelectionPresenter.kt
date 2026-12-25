package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.text.TextUtils
import com.liskovsoft.mediaserviceinterfaces.SignInService
import com.liskovsoft.mediaserviceinterfaces.oauth.Account
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.AccountChooserActivity
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.prefs.AccountsData
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager

open class AccountSelectionPresenter(context: Context?) : BasePresenter<Void>(context) {
    private val mSignInService: SignInService = YouTubeServiceManager.instance().signInService

    open fun show() {
        show(false)
    }

    open fun show(force: Boolean) {
        if (!AccountsData.instance(getContext()).isSelectAccountOnBootEnabled && !force) {
            // user don't want to see selection dialog
            return
        }

        val accounts: List<Account>? = mSignInService.accounts

        if ((accounts == null || accounts.size <= 1) && !force) {
            return // nothing to choose
        }

        openChooser()
    }

    /**
     * YouNew: the account button opens the full-screen "Who's watching?" chooser (YouTube TV style)
     * instead of silently switching to the next account.
     */
    open fun nextAccountOrDialog() {
        MediaServiceManager.instance().loadAccounts { accounts ->
            if (accounts.isNullOrEmpty()) {
                YTSignInPresenter.instance(getContext()).start() // nothing to choose yet: sign in at once
            } else {
                openChooser()
            }
        }
    }

    /**
     * YouNew: the sign-in is done. With one account there is nothing to choose: it is used at once, and a short message
     * says what is there now. A Google account with more than one channel shows the chooser.
     */
    open fun onSignedIn() {
        val accounts: List<Account>? = mSignInService.accounts

        if (accounts != null && accounts.size == 1) {
            selectAccount(accounts[0])
            MessageHelpers.showLongMessage(getContext(), R.string.younew_signed_in)
        } else {
            openChooser()
        }
    }

    private fun openChooser() {
        val context = getContext() ?: return

        val intent = Intent(context, AccountChooserActivity::class.java)

        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }

    open fun unhold() {
        sInstance = null
    }

    @Suppress("unused")
    private fun createAndShowDialog(accounts: List<Account>, icons: List<Drawable?>, force: Boolean) {
        if (accounts.size <= 1 && !force) {
            return
        }

        val dialogPresenter = AppDialogPresenter.instance(getContext())

        appendAccountSelection(accounts, icons, dialogPresenter)

        dialogPresenter.showDialog(getContext()!!.getString(R.string.settings_accounts)) { unhold() }
    }

    private fun appendAccountSelection(accounts: List<Account>, icons: List<Drawable?>, settingsPresenter: AppDialogPresenter) {
        val optionItems: MutableList<OptionItem> = ArrayList()

        optionItems.add(UiOptionItem.from(
            getContext()!!.getString(R.string.dialog_account_none), { _ ->
                selectAccount(null)
                settingsPresenter.closeDialog()
            }, accounts.none { it.isSelected } // YouNew: "None" is the chosen one only while no account is in use
        ))

        var index = -1

        for (account in accounts) {
            index++
            val icon = Utils.icon(if (accounts.size == icons.size) icons[index] else null)
            optionItems.add(UiOptionItem.from(
                TextUtils.concat(icon, " ", formatAccount(account)), { _ ->
                    selectAccount(account)
                    settingsPresenter.closeDialog()
                }, account.isSelected
            ))
        }

        settingsPresenter.appendRadioCategory(getContext()!!.getString(R.string.dialog_account_list), optionItems)
    }

    @Suppress("unused")
    private fun nextAccountOrDialog(accounts: List<Account>?) {
        if (accounts == null || accounts.isEmpty()) {
            AccountSettingsPresenter.instance(getContext()).show()
            return
        }

        var current: Account? = null

        for (account in accounts) {
            if (account.isSelected) {
                current = account
                break
            }
        }

        val index = accounts.indexOf(current)
        val nextIndex = index + 1

        // null == 'without account'
        selectAccount(if (nextIndex == accounts.size) null else accounts[nextIndex])
    }

    open fun selectAccount(account: Account?) {
        mSignInService.selectAccount(account)
        Utils.updateChannels(getContext())

        // Account history might be turned off (common issue).
        val generalData = GeneralData.instance(getContext())
        val historyState = generalData.historyState
        if (historyState != GeneralData.HISTORY_AUTO) {
            MediaServiceManager.instance().enableHistory(historyState != GeneralData.HISTORY_DISABLED)
        }
    }

    private fun formatAccount(account: Account): String? {
        return if (account.email != null) {
            String.format("%s (%s)", account.name, account.email)
        } else {
            account.name
        }
    }

    companion object {
        private val TAG = AccountSelectionPresenter::class.java.simpleName

        @SuppressLint("StaticFieldLeak")
        private var sInstance: AccountSelectionPresenter? = null

        @JvmStatic
        fun instance(context: Context?): AccountSelectionPresenter {
            if (sInstance == null) {
                sInstance = AccountSelectionPresenter(context)
            }

            sInstance!!.setContext(context)

            return sInstance!!
        }
    }
}
