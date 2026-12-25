package com.liskovsoft.smartyoutubetv2.common.prefs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.oauth.Account
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener
import java.util.HashMap

open class AccountsData private constructor(private val mContext: Context) : AccountChangeListener {
    private val mAppPrefs: AppPrefs = AppPrefs.instance(mContext)
    var isSelectAccountOnBootEnabled = false
        private set
    private var mIsPasswordAccepted = false
    private val mPasswords: MutableMap<String?, PasswordItem> = HashMap()

    private class PasswordItem(@JvmField var accountName: String?, @JvmField var password: String?) {
        override fun toString(): String {
            return Helpers.mergeObj(accountName, password)
        }

        companion object {
            fun fromString(specs: String?): PasswordItem {
                val split = Helpers.splitObj(specs)

                if (split == null || split.size != 2) {
                    return PasswordItem(null, null)
                }

                return PasswordItem(Helpers.parseStr(split[0]), Helpers.parseStr(split[1]))
            }
        }
    }

    init {
        MediaServiceManager.instance().addAccountListener(this)
        restoreState()
    }

    open fun selectAccountOnBoot(select: Boolean) {
        isSelectAccountOnBootEnabled = select
        persistState()
    }

    open fun setAccountPassword(password: String?) {
        mPasswords[getAccountName()] = PasswordItem(getAccountName(), password)

        persistState()
    }

    open fun getAccountPassword(): String? {
        if (getAccountName() == null) {
            return null
        }

        val passwordItem = mPasswords[getAccountName()]

        return passwordItem?.password
    }

    open fun isPasswordAccepted(): Boolean {
        return mIsPasswordAccepted || getAccountPassword() == null
    }

    open fun setPasswordAccepted(accepted: Boolean) {
        mIsPasswordAccepted = accepted
    }

    private fun restoreState() {
        val data = mAppPrefs.getData(ACCOUNTS_DATA)

        val split = Helpers.splitData(data)

        isSelectAccountOnBootEnabled = Helpers.parseBoolean(split, 0, false)
        // mIsAccountProtectedWithPassword
        // mAccountPassword
        val passwords = Helpers.parseArray(split, 3)

        if (passwords != null) {
            for (passwordSpec in passwords) {
                val item = PasswordItem.fromString(passwordSpec)
                mPasswords[item.accountName] = item
            }
        }
    }

    private fun persistState() {
        mAppPrefs.setData(ACCOUNTS_DATA, Helpers.mergeData(
                isSelectAccountOnBootEnabled, null, null, Helpers.mergeArray(*mPasswords.values.toTypedArray())
        ))
    }

    private fun getAccountName(): String? {
        val account = MediaServiceManager.instance().selectedAccount
        return account?.name
    }

    override fun onAccountChanged(account: Account?) {
        mIsPasswordAccepted = false
    }

    companion object {
        private const val ACCOUNTS_DATA = "accounts_data"
        @SuppressLint("StaticFieldLeak")
        private var sInstance: AccountsData? = null

        @JvmStatic
        fun instance(context: Context?): AccountsData {
            var instance = sInstance
            if (instance == null) {
                instance = AccountsData(context!!.applicationContext)
                sInstance = instance
            }

            return instance
        }
    }
}
