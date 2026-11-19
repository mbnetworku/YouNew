package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup

import android.content.Context
import android.net.Uri
import com.liskovsoft.mediaserviceinterfaces.data.ItemGroup
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ContextMenuProvider
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog

class ChannelGroupMenuProvider(context: Context, idx: Int) : ContextMenuProvider(context, idx) {
    private val mService: ChannelGroupServiceWrapper = ChannelGroupServiceWrapper.instance(context)!!

    override fun getTitleResId(): Int = R.string.add_to_subscriptions_group

    override fun onClicked(item: Video?, callback: VideoMenuCallback?) {
        showGroupDialogAndFetchChannel(item!!, callback)
    }

    override fun isEnabled(item: Video?): Boolean = item != null && (item.channelId != null || item.videoId != null)

    override fun getMenuType(): Int = ContextMenuProvider.MENU_TYPE_VIDEO

    private fun showGroupDialogAndFetchChannel(item: Video, callback: VideoMenuCallback?) {
        if (item.hasChannel()) {
            showGroupDialog(item, callback)
        } else {
            MessageHelpers.showMessage(context, R.string.wait_data_loading)

            MediaServiceManager.instance().loadMetadata(item) { metadata ->
                item.sync(metadata)
                showGroupDialog(item, callback)
            }
        }
    }

    private fun showGroupDialog(item: Video?, callback: VideoMenuCallback?) {
        if (item == null || item.channelId == null) {
            return
        }

        val context = context!!
        val dialogPresenter = AppDialogPresenter.instance(context)

        val groups = mService.getChannelGroups()

        val options: MutableList<OptionItem> = ArrayList()

        // Create new group or enter url
        val editDialogTitle = context.getString(R.string.new_subscriptions_group)
        options.add(UiOptionItem.from(editDialogTitle, { _ ->
            dialogPresenter.closeDialog()
            SimpleEditDialog.show(context, editDialogTitle, null) { value ->
                var newValue = value
                if (mService.findChannelGroupByTitle(newValue) != null) {
                    return@show false
                }

                if (Helpers.contains(newValue, "/") && !Helpers.startsWith(newValue, "http")) {
                    newValue = String.format("https://%s", newValue)
                }

                if (Helpers.startsWith(newValue, "http")) {
                    RxHelper.execute(mService.importGroupsObserve(Uri.parse(newValue)),
                        { newGroups: List<ItemGroup> -> pinGroups(newGroups) },
                        { error: Throwable -> MessageHelpers.showLongMessage(context, error.message) })
                } else {
                    val group = mService.createChannelGroup(newValue, null,
                        listOf(mService.createChannel(item.getAuthor(), item.cardImageUrl, item.channelId)))
                    mService.addChannelGroup(group)
                    BrowsePresenter.instance(context).pinItem(Video.from(group))
                    MessageHelpers.showMessage(context, context.getString(R.string.pinned_to_sidebar))
                }
                true
            }
        }, false))

        for (group in groups) {
            options.add(UiOptionItem.from(group.title, { optionItem ->
                val presenter = BrowsePresenter.instance(context)

                if (optionItem.isSelected) {
                    group.add(mService.createChannel(item.getAuthor(), item.cardImageUrl, item.channelId))
                } else {
                    group.remove(item.channelId)
                    val data = if (presenter.currentSection != null) presenter.currentSection.data else null
                    if (callback != null && data is Video && Helpers.equals(data.channelGroupId, group.id)) {
                        callback.onItemAction(item, VideoMenuCallback.ACTION_REMOVE_AUTHOR)
                    }
                }

                if (!group.isEmpty) {
                    mService.addChannelGroup(group)
                    presenter.pinItem(Video.from(group))
                } else {
                    mService.removeChannelGroup(group)
                    presenter.unpinItem(Video.from(group))
                }
            }, group.contains(item.channelId)))
        }

        dialogPresenter.appendCheckedCategory(context.getString(getTitleResId()), options)
        dialogPresenter.showDialog(context.getString(getTitleResId()))
    }

    private fun pinGroups(newGroups: List<ItemGroup>) {
        if (newGroups.isEmpty()) {
            return
        }

        for (group in newGroups) {
            BrowsePresenter.instance(context).pinItem(Video.from(group))
        }
        MessageHelpers.showMessage(context, context!!.getString(R.string.pinned_to_sidebar))
    }
}
