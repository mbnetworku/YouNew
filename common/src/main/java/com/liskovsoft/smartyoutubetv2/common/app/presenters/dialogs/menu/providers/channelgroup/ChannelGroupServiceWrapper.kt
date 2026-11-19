package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import com.liskovsoft.mediaserviceinterfaces.ChannelGroupService
import com.liskovsoft.mediaserviceinterfaces.data.ItemGroup
import com.liskovsoft.mediaserviceinterfaces.data.ItemGroup.Item
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs.ProfileChangeListener
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.Observable
import java.io.File

class ChannelGroupServiceWrapper private constructor(context: Context) : ProfileChangeListener {
    private val mPrefs: AppPrefs = AppPrefs.instance(context)
    private var mService: ChannelGroupService? = null

    init {
        mPrefs.addListener(this)
        restoreState()
    }

    fun getChannelGroups(): List<ItemGroup> = getService().channelGroups

    fun addChannelGroup(group: ItemGroup?) = getService().addChannelGroup(group)

    fun removeChannelGroup(group: ItemGroup?) = getService().removeChannelGroup(group)

    fun findChannelIdsForGroup(channelGroupId: String?): Array<String>? = getService().findChannelIdsForGroup(channelGroupId)

    fun findChannelGroupById(channelGroupId: String?): ItemGroup? = getService().findChannelGroupById(channelGroupId)

    fun findChannelGroupByTitle(title: String?): ItemGroup? = getService().findChannelGroupByTitle(title)

    fun createChannelGroup(title: String?, iconUrl: String?, channels: List<Item>?): ItemGroup =
        getService().createChannelGroup(title, iconUrl, channels)

    fun createChannel(title: String?, iconUrl: String?, channelId: String?): Item =
        getService().createChannel(channelId, title, iconUrl)

    fun renameChannelGroup(channelGroup: ItemGroup?, title: String?) = getService().renameChannelGroup(channelGroup, title)

    fun importGroupsObserve(uri: Uri?): Observable<List<ItemGroup>> = getService().importGroupsObserve(uri)

    fun importGroupsObserve(file: File?): Observable<List<ItemGroup>> = getService().importGroupsObserve(file)

    fun isEmpty(): Boolean = getService().isEmpty

    private fun restoreState() {
        val data = mPrefs.channelGroupData
        if (data != null) {
            mPrefs.channelGroupData = null
            getService().exportData(data)
        }
    }

    override fun onProfileChanged() {
        restoreState()
    }

    private fun getService(): ChannelGroupService {
        if (mService == null) {
            mService = YouTubeServiceManager.instance().channelGroupService
        }

        return mService!!
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: ChannelGroupServiceWrapper? = null

        @JvmStatic
        fun instance(context: Context?): ChannelGroupServiceWrapper? {
            if (sInstance == null && context != null) {
                sInstance = ChannelGroupServiceWrapper(context.applicationContext)
            }

            return sInstance
        }
    }
}
