package com.liskovsoft.smartyoutubetv2.common.prefs.common

import android.content.Context
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

abstract class DataSaverBase @JvmOverloads constructor(context: Context, private val mPersistImmediately: Boolean = false) :
    DataChangeBase() {
    private val mAppPrefs: AppPrefs = AppPrefs.instance(context)
    private val mDataKey: String = javaClass.simpleName
    private val mValues: MutableList<Any?> = ArrayList()
    private val mPersistStateInt = Runnable { persistStateInt() }

    private fun interface Converter {
        fun convert(input: String): Any?
    }

    init {
        restoreState()
    }

    protected fun getBoolean(index: Int): Boolean = getBoolean(index, false)

    protected fun getBoolean(index: Int, defaultValue: Boolean): Boolean =
        getValue(index, defaultValue, Converter { Helpers.parseBoolean(it) })

    protected fun setBoolean(index: Int, value: Boolean) {
        setValue(index, value)
    }

    protected fun getInt(index: Int): Int = getInt(index, -1)

    protected fun getInt(index: Int, defaultValue: Int): Int =
        getValue(index, defaultValue, Converter { Helpers.parseInt(it) })

    protected fun setInt(index: Int, value: Int) {
        setValue(index, value)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getValue(index: Int, defaultValue: T, converter: Converter): T {
        if (index >= mValues.size || mValues[index] == null) {
            return defaultValue
        }

        val rawValue = mValues[index]
        return if (rawValue is String) {
            val value = converter.convert(rawValue)
            mValues[index] = value
            value as T
        } else {
            rawValue as T
        }
    }

    private fun <T> setValue(index: Int, value: T) {
        checkCapacity(index)
        mValues[index] = value
        persistState()
    }

    private fun checkCapacity(index: Int) {
        val size = mValues.size
        if (size <= index) { // fill with nulls
            for (i in size..index) {
                mValues.add(null)
            }
        }
    }

    private fun restoreState() {
        val data = mAppPrefs.getData(mDataKey)

        val split = Helpers.splitData(data)

        if (split != null) {
            mValues.addAll(split)
        }
    }

    fun persistNow() {
        Utils.post(mPersistStateInt)
    }

    private fun persistState() {
        onDataChange()

        if (mPersistImmediately) {
            Utils.post(mPersistStateInt)
        } else {
            Utils.postDelayed(mPersistStateInt, Utils.SETTINGS_SAVE_DELAY_MS)
        }
    }

    private fun persistStateInt() {
        mAppPrefs.setData(mDataKey, Helpers.mergeData(*mValues.toTypedArray()))
    }
}
