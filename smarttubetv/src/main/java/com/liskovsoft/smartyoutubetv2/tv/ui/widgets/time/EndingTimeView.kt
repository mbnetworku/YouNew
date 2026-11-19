package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time

import android.annotation.SuppressLint
import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.sharedutils.helpers.DateHelper
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager.TickleListener
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange
import com.liskovsoft.smartyoutubetv2.tv.R

@SuppressLint("AppCompatCustomView")
class EndingTimeView : TextView, TickleListener, OnDataChange {
    private var tickleManager: TickleManager? = null
    private var playerData: PlayerData? = null
    private var iconIsSet = false

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        tickleManager = TickleManager.instance()
        playerData = PlayerData.instance(context)
        updateListener()
    }

    @Suppress("unused")
    private fun setIcon() {
        val drawable = ContextCompat.getDrawable(context, R.drawable.icon_hourglass_bottom)
        if (drawable != null) {
            drawable.setBounds(3, 3, lineHeight, lineHeight) // add bounds to align vertically
            setCompoundDrawables(drawable, null, null, null)
            iconIsSet = true
        }
    }

    private fun updateListener() {
        if (visibility == View.VISIBLE) {
            tickleManager?.addListener(this)
            playerData?.setOnChange(this)
        } else {
            tickleManager?.removeListener(this)
            playerData?.removeOnChange(this)
        }
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        updateListener()
    }

    override fun onDataChange() {
        update()
    }

    override fun onTickle() {
        update()
    }

    fun update() {
        if (visibility == View.VISIBLE) {
            val endingTime = getEndingTime()
            text = if (!TextUtils.isEmpty(endingTime)) String.format("%s %s", Helpers.HOURGLASS, endingTime) else null
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Player has been closed
        tickleManager?.removeListener(this)
    }

    private fun getEndingTime(): String? {
        val playbackView = PlaybackPresenter.instance(context).getView()
        var remainingTimeMs: Long = 0

        val video = playbackView?.getVideo()
        if (playbackView != null && video != null && !video.isLive) {
            remainingTimeMs = playbackView.getDurationMs() - playbackView.getPositionMs()
            remainingTimeMs = applySpeedCorrection(remainingTimeMs)
        }

        if (remainingTimeMs == 0L) {
            return null
        }

        return DateHelper.toShortTime(System.currentTimeMillis() + remainingTimeMs)
    }

    private fun applySpeedCorrection(timeMs: Long): Long {
        val speed = playerData?.speed ?: 1.0f
        val corrected = (timeMs / speed).toLong()
        return if (corrected >= 0) corrected else 0
    }
}
