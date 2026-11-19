package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup.ChannelGroupMenuProvider
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup.RemoveGroupMenuProvider
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.channelgroup.RenameGroupMenuProvider
import java.util.Collections

open class ContextMenuManager(context: Context) {
    // NOTE: don't change idx after release
    private val mProviders: ArrayList<ContextMenuProvider> = arrayListOf(
        ChannelGroupMenuProvider(context, 0),
        RemoveGroupMenuProvider(context, 1),
        RenameGroupMenuProvider(context, 2)
    )

    fun getProviders(): List<ContextMenuProvider> = Collections.unmodifiableList(mProviders)
}
