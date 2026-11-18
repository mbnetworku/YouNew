package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextview

import android.content.Context
import android.util.AttributeSet

/**
 * MarqueeTextView used in browse pip title
 */
class TitleMarqueeTextView : MarqueeTextView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    /**
     * Make marquee work even when the view isn't focused (e.g. browse pip title)
     */
    override fun isFocused(): Boolean {
        return true
    }
}
