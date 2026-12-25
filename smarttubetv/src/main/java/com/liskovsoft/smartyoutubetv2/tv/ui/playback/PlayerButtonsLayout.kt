package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup

/**
 * YouNew: the row of buttons under the progress bar, like YouTube's TV player. Three children:
 * the channel buttons (left), Previous / Play / Next (exactly in the middle) and the other buttons (right).
 * On a narrow screen the middle moves aside, and if even that is not enough all three get a little smaller.
 */
class PlayerButtonsLayout(context: Context, attrs: AttributeSet?) : ViewGroup(context, attrs) {
    private val mGap = (12 * resources.displayMetrics.density).toInt()

    /** As wide as the screen allows, as high as the highest button. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        var height = 0
        for (i in 0 until childCount) {
            getChildAt(i).measure(free, free)
            height = Math.max(height, getChildAt(i).measuredHeight)
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height)
    }

    /** Places the three groups: left edge, middle, right edge. */
    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (childCount < 3) {
            return
        }
        val left = getChildAt(0)
        val center = getChildAt(1)
        val right = getChildAt(2)
        val needed = left.measuredWidth + center.measuredWidth + right.measuredWidth + mGap * 2
        val scale = if (needed > width && needed > 0) width / needed.toFloat() else 1f

        place(left, 0, 0f, scale)
        place(right, width - right.measuredWidth, right.measuredWidth.toFloat(), scale)

        // Middle of the screen, unless one of the other groups is in the way
        val half = center.measuredWidth / 2
        val from = (left.measuredWidth * scale + mGap * scale + half * scale).toInt()
        val to = (width - right.measuredWidth * scale - mGap * scale - half * scale).toInt()
        val middle = Math.max(from, Math.min(width / 2, Math.max(from, to)))
        place(center, middle - half, half.toFloat(), scale)
    }

    /** Puts one group at [x], in the middle of the row's height, and shrinks it around [pivot] if needed. */
    private fun place(view: View, x: Int, pivot: Float, scale: Float) {
        val top = (height - view.measuredHeight) / 2
        view.layout(x, top, x + view.measuredWidth, top + view.measuredHeight)
        view.pivotX = pivot
        view.pivotY = view.measuredHeight / 2f
        view.scaleX = scale
        view.scaleY = scale
    }

    /** Coming from the progress bar or the videos below: the focus goes to Play, as on YouTube. */
    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        if (childCount > 1 && getChildAt(1).requestFocus(direction, previouslyFocusedRect)) {
            return true
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect)
    }
}
