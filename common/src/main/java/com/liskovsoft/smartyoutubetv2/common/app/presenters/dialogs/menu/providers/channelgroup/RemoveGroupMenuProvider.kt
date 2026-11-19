package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ContextMenuProvider
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil

class RemoveGroupMenuProvider(context: Context, idx: Int) : ContextMenuProvider(context, idx) {
    private val mService: ChannelGroupServiceWrapper = ChannelGroupServiceWrapper.instance(context)!!

    override fun getTitleResId(): Int = R.string.unpin_group_from_sidebar

    override fun onClicked(item: Video?, callback: VideoMenuCallback?) {
        val context = context
        AppDialogUtil.showConfirmationDialog(context, context!!.getString(R.string.unpin_group_from_sidebar)) {
            mService.removeChannelGroup(
                mService.findChannelGroupById(item!!.channelGroupId)
            )
            BrowsePresenter.instance(context).unpinItem(item)
            AppDialogPresenter.instance(context).closeDialog()
        }
    }

    override fun isEnabled(item: Video?): Boolean = item != null && item.channelGroupId != null

    override fun getMenuType(): Int = ContextMenuProvider.MENU_TYPE_SECTION
}
