package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextview

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build.VERSION
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import com.liskovsoft.sharedutils.helpers.Helpers

@SuppressLint("AppCompatCustomView")
open class MarqueeTextView : TextView, View.OnLayoutChangeListener {
    private var defaultMarqueeSpeed = 0f

    var marqueeSpeedFactor = 2.0f
        set(factor) {
            if (factor > 0) {
                field = factor
            }
        }

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        addOnLayoutChangeListener(this)
    }

    private fun updateMarqueeSpeed() {
        val marquee = Helpers.getField(this, "mMarquee") ?: return

        if (defaultMarqueeSpeed == 0f) {
            val speed = Helpers.getField(marquee, speedFieldName)
            if (speed != null) {
                defaultMarqueeSpeed = speed as Float
            }
        }

        if (marqueeSpeedFactor > 0) {
            Helpers.setField(marquee, speedFieldName, (defaultMarqueeSpeed * marqueeSpeedFactor) as Any)
        }
    }

    private val speedFieldName: String
        get() = when {
            VERSION.SDK_INT > 27 -> "mPixelsPerMs"
            VERSION.SDK_INT > 21 -> "mPixelsPerSecond"
            else -> "mScrollUnit"
        }

    override fun onLayoutChange(v: View?, left: Int, top: Int, right: Int, bottom: Int,
                                oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int) {
        updateMarqueeSpeed()
    }
}
