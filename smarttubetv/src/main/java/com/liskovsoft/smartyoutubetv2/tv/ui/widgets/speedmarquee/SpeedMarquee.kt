package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.speedmarquee

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.ViewTreeObserver
import android.view.animation.LinearInterpolator
import android.widget.Scroller
import android.widget.TextView
import com.liskovsoft.smartyoutubetv2.tv.R

@SuppressLint("AppCompatCustomView")
class SpeedMarquee @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = android.R.attr.textViewStyle
) : TextView(context, attrs, defStyle) {
    // Nullable: TextView's constructor can call computeScroll() before this is set
    private var textScroller: Scroller? = null
    private var xPaused = 0
    private var isPaused = true
    private var scrollSpeed = 2.0f
    private var onGlobalLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null

    init {
        setSingleLine()
        ellipsize = null
        visibility = VISIBLE

        if (attrs != null) {
            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.SpeedMarquee)
            scrollSpeed = typedArray.getFloat(R.styleable.SpeedMarquee_marquee_speed, 2.0f)
            typedArray.recycle()
        }

        val listener = ViewTreeObserver.OnGlobalLayoutListener { startScroll() }
        onGlobalLayoutListener = listener
        viewTreeObserver.addOnGlobalLayoutListener(listener)
        textScroller = Scroller(getContext(), LinearInterpolator())
    }

    override fun onDetachedFromWindow() {
        removeGlobalListener()
        super.onDetachedFromWindow()
    }

    fun startScroll() {
        val needsScrolling = checkIfNeedsScrolling()
        xPaused = -1 * (width / 2)
        isPaused = true
        if (needsScrolling) {
            resumeScroll()
        } else {
            pauseScroll()
        }
        removeGlobalListener()
    }

    private fun startScrollAfterUpdate(currX: Int) {
        val needsScrolling = checkIfNeedsScrolling()
        xPaused = currX
        isPaused = true
        if (needsScrolling) {
            resumeScroll()
        } else {
            pauseScroll()
        }
        removeGlobalListener()
    }

    @Synchronized
    private fun removeGlobalListener() {
        try {
            val listener = onGlobalLayoutListener
            if (listener != null) {
                viewTreeObserver.removeOnGlobalLayoutListener(listener)
                onGlobalLayoutListener = null
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkIfNeedsScrolling(): Boolean {
        measure(0, 0)
        val textViewWidth = width
        if (textViewWidth == 0) return false
        val textWidth = getTextLength().toFloat()
        return textWidth > textViewWidth
    }

    fun resumeScroll() {
        if (!isPaused) return
        val scroller = textScroller ?: return
        setHorizontallyScrolling(true)
        setScroller(scroller)
        val scrollingLen = calculateScrollingLen()
        val distance = scrollingLen - (width + xPaused)
        val duration = (10f * distance / scrollSpeed).toInt()
        visibility = VISIBLE
        scroller.startScroll(xPaused, 0, distance, 0, duration)
        invalidate()
        isPaused = false
    }

    private fun calculateScrollingLen(): Int {
        return getTextLength() + width
    }

    private fun getTextLength(): Int {
        val rect = Rect()
        val str = text.toString()
        paint.getTextBounds(str, 0, text.length, rect)
        return rect.width()
    }

    fun pauseScroll() {
        val scroller = textScroller
        if (scroller == null || isPaused) return
        isPaused = true
        xPaused = scroller.currX
        scroller.abortAnimation()
    }

    override fun computeScroll() {
        super.computeScroll()
        val scroller = textScroller
        if (scroller != null && scroller.isFinished && !isPaused) {
            startScroll()
        }
    }

    var speed: Float
        get() = scrollSpeed
        set(value) {
            scrollSpeed = value
            startScrollAfterUpdate(textScroller?.currX ?: 0)
        }
}
