package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory

interface AppDialogView {
    fun show(categories: List<OptionCategory>?, title: CharSequence?, isExpandable: Boolean, isTransparent: Boolean, isOverlay: Boolean, id: Int)
    fun finish()
    fun goBack()
    fun clearBackstack()
    fun canGoBack(): Boolean
    fun isShown(): Boolean
    fun isTransparent(): Boolean
    fun isOverlay(): Boolean
    fun isPaused(): Boolean
    fun getViewId(): Int
}
