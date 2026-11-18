package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextview

import android.content.Context
import android.util.AttributeSet
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * MarqueeTextView used in browse section headers
 */
class HeaderMarqueeTextView : MarqueeTextView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        ViewUtil.applyMarqueeRtlParams(this, true)
    }
}
