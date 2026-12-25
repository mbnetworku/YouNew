package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.view.View
import android.view.ViewOutlineProvider
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView

/**
 * YouNew: one video card. It can go from one page to the next (see CardStock), so its colours come from the page it is on now.
 */
class VideoCard(context: Context) : ComplexImageCardView(context) {
    /** The page that shows the card, or null as long as it waits in the stock. */
    var look: VideoCardPresenter? = null

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setBackgroundColor(Color.TRANSPARENT)
        roundPicture()
        isActivated = true // title and channel are there from the start, so the card has its full height when it is measured
    }

    /** Cuts the picture to round corners. It is grey, like the skeleton, until the picture comes. */
    private fun roundPicture() {
        val image: View = mainImageView
        val radius = CORNER_DP * resources.displayMetrics.density
        image.setBackgroundColor(ContextCompat.getColor(context, R.color.yn_picture))
        image.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radius)
            }
        }
        image.clipToOutline = true
    }

    override fun setSelected(selected: Boolean) {
        look?.showChosen(this, selected || hasFocus())
        super.setSelected(selected)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        look?.showChosen(this, gainFocus || isSelected)
    }

    private companion object {
        const val CORNER_DP = 12
    }
}
