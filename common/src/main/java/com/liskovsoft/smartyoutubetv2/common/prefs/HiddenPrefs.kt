package com.liskovsoft.smartyoutubetv2.common.prefs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.sharedutils.prefs.SharedPreferencesBase

open class HiddenPrefs private constructor(context: Context) : SharedPreferencesBase(context, SHARED_PREFERENCES_NAME) {
    open fun getUniqueId(): String? {
        return getString(UNIQUE_ID, null)
    }

    open fun setUniqueId(id: String?) {
        putString(UNIQUE_ID, id)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: HiddenPrefs? = null
        @JvmField
        val SHARED_PREFERENCES_NAME: String = HiddenPrefs::class.java.name
        private const val UNIQUE_ID = "unique_id"

        @JvmStatic
        fun instance(context: Context?): HiddenPrefs {
            var instance = sInstance
            if (instance == null) {
                instance = HiddenPrefs(context!!.applicationContext)
                sInstance = instance
            }

            return instance
        }
    }
}
