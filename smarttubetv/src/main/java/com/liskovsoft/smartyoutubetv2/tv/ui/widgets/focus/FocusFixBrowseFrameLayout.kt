package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.focus

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.leanback.widget.BrowseFrameLayout

class FocusFixBrowseFrameLayout : BrowseFrameLayout {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    override fun focusSearch(focused: View?, direction: Int): View? {
        return focused
    }
}
