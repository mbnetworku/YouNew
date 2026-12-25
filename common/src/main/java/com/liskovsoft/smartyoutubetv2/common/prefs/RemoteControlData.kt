package com.liskovsoft.smartyoutubetv2.common.prefs

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase

open class RemoteControlData private constructor(private val mContext: Context) : DataChangeBase() {
    private val mAppPrefs: AppPrefs = AppPrefs.instance(mContext)
    private var mIsDeviceLinkEnabled = false
    private var mIsRunInBackgroundEnabled = false
    private var mIsFinishOnDisconnectEnabled = false
    private var mIsConnectMessagesEnabled = false
    private var mIsRemoteHistoryDisabled = false
    private var mLastVideo: Video? = null
    private var mIsConnectedBefore = false

    init {
        restoreState()
    }

    open fun enableDeviceLink(select: Boolean) {
        mIsDeviceLinkEnabled = select
        persistState()
    }

    open fun isDeviceLinkEnabled(): Boolean {
        // Merge device link and background service (saves memory)
        return mIsDeviceLinkEnabled
    }

    open fun enableFinishOnDisconnect(enable: Boolean) {
        mIsFinishOnDisconnectEnabled = enable
        persistState()
    }

    open fun isFinishOnDisconnectEnabled(): Boolean {
        return mIsFinishOnDisconnectEnabled
    }

    open fun enableConnectMessages(enable: Boolean) {
        mIsConnectMessagesEnabled = enable
        persistState()
    }

    open fun isConnectMessagesEnabled(): Boolean {
        return mIsConnectMessagesEnabled
    }

    open fun disableRemoteHistory(disable: Boolean) {
        mIsRemoteHistoryDisabled = disable
        persistState()
    }

    open fun isRemoteHistoryDisabled(): Boolean {
        return mIsRemoteHistoryDisabled
    }

    open fun getLastVideo(): Video? {
        return mLastVideo
    }

    open fun setLastVideo(video: Video?) {
        mLastVideo = video
        persistState()
    }

    open fun setConnectedBefore(connected: Boolean) {
        mIsConnectedBefore = connected
        persistState()
    }

    open fun isConnectedBefore(): Boolean {
        return mIsConnectedBefore
    }

    private fun restoreState() {
        val data = mAppPrefs.getData(DEVICE_LINK_DATA)

        val split = Helpers.splitData(data)

        // null
        // null
        mIsDeviceLinkEnabled = Helpers.parseBoolean(split, 2, false)
        mIsFinishOnDisconnectEnabled = Helpers.parseBoolean(split, 3, false)
        mIsConnectMessagesEnabled = Helpers.parseBoolean(split, 4, false)
        mIsRemoteHistoryDisabled = Helpers.parseBoolean(split, 5, false)
        mLastVideo = Helpers.parseItem(split, 6) { Video.fromString(it) }
        mIsConnectedBefore = Helpers.parseBoolean(split, 7, false)
    }

    private fun persistState() {
        mAppPrefs.setData(DEVICE_LINK_DATA, Helpers.mergeData(
                null, null, mIsDeviceLinkEnabled, mIsFinishOnDisconnectEnabled, mIsConnectMessagesEnabled,
                mIsRemoteHistoryDisabled, mLastVideo, mIsConnectedBefore
        ))

        onDataChange()
    }

    companion object {
        private const val DEVICE_LINK_DATA = "device_link_data"
        @SuppressLint("StaticFieldLeak")
        private var sInstance: RemoteControlData? = null

        @JvmStatic
        fun instance(context: Context?): RemoteControlData {
            var instance = sInstance
            if (instance == null) {
                instance = RemoteControlData(context!!.applicationContext)
                sInstance = instance
            }

            return instance
        }
    }
}
