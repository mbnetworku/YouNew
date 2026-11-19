package com.liskovsoft.smartyoutubetv2.common.prefs.common

import com.liskovsoft.sharedutils.misc.WeakHashSet

abstract class DataChangeBase {
    fun interface OnDataChange {
        fun onDataChange()
    }

    private val mOnChangeList = WeakHashSet<OnDataChange>()

    fun setOnChange(callback: OnDataChange?) {
        mOnChangeList.add(callback)
    }

    fun removeOnChange(callback: OnDataChange?) {
        mOnChangeList.remove(callback)
    }

    fun onDataChange() {
        mOnChangeList.forEach { it.onDataChange() }
    }
}
