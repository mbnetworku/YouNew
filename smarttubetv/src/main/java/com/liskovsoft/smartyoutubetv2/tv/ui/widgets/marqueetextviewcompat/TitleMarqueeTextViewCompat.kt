package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat

import android.content.Context
import android.util.AttributeSet
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

/**
 * MarqueeTextView used in browse pip title, dialog headers and more
 */
class TitleMarqueeTextViewCompat : MarqueeTextViewCompat {
    private val updateMarqueeTask = Runnable { super.updateMarquee() }

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        val maxWidth = maxWidth
        if (maxWidth != -1) {
            val uiScale = MainUIData.instance(context).uiScale
            if (!Helpers.floatEquals(uiScale, 1.0f)) {
                setMaxWidth((maxWidth / uiScale / uiScale).toInt())
            }
        }
    }

    /**
     * Make marquee work even when the view isn't focused (e.g. browse pip title)
     */
    override fun isFocused(): Boolean {
        return true
    }

    override fun updateMarquee() {
        Utils.postDelayed(updateMarqueeTask, 1_000)
    }
}
