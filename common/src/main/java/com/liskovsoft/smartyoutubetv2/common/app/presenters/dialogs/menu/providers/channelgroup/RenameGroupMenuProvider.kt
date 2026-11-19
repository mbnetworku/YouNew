package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ContextMenuProvider
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog

class RenameGroupMenuProvider(context: Context, idx: Int) : ContextMenuProvider(context, idx) {
    private val mService: ChannelGroupServiceWrapper = ChannelGroupServiceWrapper.instance(context)!!

    override fun getTitleResId(): Int = R.string.rename_group

    override fun onClicked(item: Video?, callback: VideoMenuCallback?) {
        val context = context
        AppDialogPresenter.instance(context).closeDialog()
        SimpleEditDialog.show(
            context,
            context!!.getString(R.string.rename_group),
            item!!.title
        ) { newValue ->
            item.title = newValue
            BrowsePresenter.instance(context).renameSection(item)

            val channelGroup = mService.findChannelGroupById(item.channelGroupId)

            if (channelGroup != null) {
                mService.renameChannelGroup(channelGroup, newValue)
            }

            true
        }
    }

    override fun isEnabled(item: Video?): Boolean = item != null && item.channelGroupId != null

    override fun getMenuType(): Int = ContextMenuProvider.MENU_TYPE_SECTION
}
