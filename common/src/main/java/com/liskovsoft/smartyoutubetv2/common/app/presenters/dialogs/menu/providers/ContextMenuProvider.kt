package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter.VideoMenuCallback
import java.lang.ref.WeakReference

abstract class ContextMenuProvider(context: Context?, idx: Int) {
    // NOTE: We can't use the ApplicationContext because providers often use EditDialog internally
    private val mContext: WeakReference<Context> = WeakReference(context)
    val id: Long = START_ID shl idx

    abstract fun getTitleResId(): Int
    abstract fun onClicked(item: Video?, callback: VideoMenuCallback?)
    abstract fun isEnabled(item: Video?): Boolean
    abstract fun getMenuType(): Int

    val context: Context?
        get() = mContext.get()

    companion object {
        @JvmField
        var MENU_TYPE_ANY = 0
        @JvmField
        var MENU_TYPE_VIDEO = 1
        @JvmField
        var MENU_TYPE_SECTION = 2
        private const val START_ID = 1L shl 50
    }
}
