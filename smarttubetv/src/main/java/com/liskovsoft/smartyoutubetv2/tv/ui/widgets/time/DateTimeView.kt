package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import com.liskovsoft.sharedutils.helpers.DateHelper
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager.TickleListener

/**
 * Note, same view is used inside player and in as global time view
 */
@SuppressLint("AppCompatCustomView")
class DateTimeView : TextView, TickleListener {
    private var tickleManager: TickleManager? = null
    private var isDateEnabled = true
    private var isTimeEnabled = true

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        tickleManager = TickleManager.instance()
        updateListener()
    }

    private fun updateListener() {
        if (visibility == View.VISIBLE) {
            tickleManager?.addListener(this)
        } else {
            tickleManager?.removeListener(this)
        }
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        updateListener()
    }

    override fun onTickle() {
        if (visibility == View.VISIBLE) {
            val time = if (isDateEnabled && !isTimeEnabled) {
                DateHelper.getCurrentDateShort()
            } else if (!isDateEnabled && isTimeEnabled) {
                DateHelper.getCurrentTimeShort()
            } else {
                DateHelper.getCurrentDateTimeShort()
            }

            // https://stackoverflow.com/questions/5437674/what-unicode-characters-represent-time/9454080
            //setText(String.format("⌚ %s", time))
            text = time
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Player has been closed
        tickleManager?.removeListener(this)
    }

    /**
     * Note, same view is used inside player and in as global time view
     */
    fun showDate(show: Boolean) {
        isDateEnabled = show
    }

    fun showTime(show: Boolean) {
        isTimeEnabled = show
    }
}
