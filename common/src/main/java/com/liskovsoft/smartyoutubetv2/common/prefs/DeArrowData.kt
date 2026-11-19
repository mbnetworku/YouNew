package com.liskovsoft.smartyoutubetv2.common.prefs

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataSaverBase

open class DeArrowData private constructor(context: Context) : DataSaverBase(context) {
    open fun isDeArrowEnabled(): Boolean {
        return getBoolean(0)
    }

    open fun setDeArrowEnabled(enable: Boolean) {
        setBoolean(0, enable)
    }

    open fun isReplaceTitlesEnabled(): Boolean {
        return getBoolean(1)
    }

    open fun setReplaceTitlesEnabled(enable: Boolean) {
        setBoolean(1, enable)
    }

    open fun isReplaceThumbnailsEnabled(): Boolean {
        return getBoolean(2)
    }

    open fun setReplaceThumbnailsEnabled(replace: Boolean) {
        setBoolean(2, replace)
    }

    companion object {
        private var sInstance: DeArrowData? = null

        @JvmStatic
        fun instance(context: Context?): DeArrowData {
            var instance = sInstance
            if (instance == null) {
                instance = DeArrowData(context!!)
                sInstance = instance
            }

            return instance
        }
    }
}
