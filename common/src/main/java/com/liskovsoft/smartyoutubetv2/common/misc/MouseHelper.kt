package com.liskovsoft.smartyoutubetv2.common.misc

import android.app.Activity
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.common.R
import kotlin.math.abs

/**
 * YouNew: the whole app with a mouse. The thing under the pointer lights up, a row gets an arrow at each end that can
 * still move (a click moves it by almost one screen), and the right button opens the menu of a video or goes back.
 * It draws above the screen and never moves the focus: a focused card would slide away under the pointer.
 */
class MouseHelper(private val mActivity: Activity, private val mIsWheelForLists: Boolean) {
    private var mLastWheelMs = 0L
    private val mDensity = mActivity.resources.displayMetrics.density
    private val mLightColor = ContextCompat.getColor(mActivity, R.color.yn_mouse_light)
    private val mPicture = HoverPicture()
    private var mIsPictureAdded = false
    private var mIsTouchUsed = false
    private var mQuietUntilMs = 0L // after a click things move: no light until they stand still
    private val mShowAgain = Runnable { showHover(mClickX, mClickY) }
    private var mClickX = 0
    private var mClickY = 0
    private var mLastX = -1f
    private var mLastY = -1f

    /** Mouse moves and the wheel. Returns true if the wheel was used here. */
    fun onGenericMotion(event: MotionEvent): Boolean {
        if (!isMouse(event)) {
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE ->
                if (abs(event.x - mLastX) + abs(event.y - mLastY) >= 2 * mDensity) {
                    mLastX = event.x
                    mLastY = event.y
                    mClickX = event.x.toInt()
                    mClickY = event.y.toInt()
                    showHover(event.x.toInt(), event.y.toInt())
                }
            MotionEvent.ACTION_HOVER_EXIT -> clear()
            MotionEvent.ACTION_SCROLL -> {
                clear()
                return mIsWheelForLists && turnWheel(event)
            }
        }
        return false
    }

    /**
     * The wheel moves the list under the pointer by one line. The lists of a TV app always return to the chosen card
     * when they are moved by pixels, so on Home the wheel did nothing. Other lists keep their own way.
     */
    private fun turnWheel(event: MotionEvent): Boolean {
        val root = mActivity.window.decorView
        val list = find(root, event.x.toInt(), event.y.toInt()) {
            it is RecyclerView && it.width > root.width / 3 && it.layoutManager !is LinearLayoutManager &&
                it.layoutManager?.canScrollVertically() == true
        } as? RecyclerView ?: return false

        val now = SystemClock.uptimeMillis()
        val wheel = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
        if (wheel == 0f || now - mLastWheelMs < WHEEL_MS) {
            return true
        }
        mLastWheelMs = now

        val cards = (0 until list.childCount).map { list.getChildAt(it) }
        val current = list.focusedChild ?: cards.filter { it.top >= 0 }.minByOrNull { it.top } ?: return true
        val line = if (wheel < 0) {
            cards.filter { it.top > current.top + LINE_PX }.minByOrNull { it.top }
        } else {
            cards.filter { it.top < current.top - LINE_PX }.maxByOrNull { it.top }
        }
        // in a grid: the card straight above or below
        val target = cards.filter { line != null && abs(it.top - line.top) <= LINE_PX }.minByOrNull { abs(it.left - current.left) }
        val position = list.getChildAdapterPosition(target ?: current) + (if (target != null) 0 else if (wheel < 0) 1 else -1)
        list.smoothScrollToPosition(position.coerceIn(0, maxOf((list.adapter?.itemCount ?: 0) - 1, 0)))
        return true
    }

    /** Clicks on the arrows and the right button. Returns true if the click was used here. */
    fun onTouch(event: MotionEvent): Boolean {
        if (!isMouse(event)) {
            clear()
            return false
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            val x = event.x.toInt()
            val y = event.y.toInt()
            mIsTouchUsed = if (event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) rightClick(x, y) else clickArrow(x, y)
            clear()
            mClickX = x
            mClickY = y
            mQuietUntilMs = SystemClock.uptimeMillis() + QUIET_MS
            mActivity.window.decorView.let {
                it.removeCallbacks(mShowAgain)
                it.postDelayed(mShowAgain, QUIET_MS)
            }
        }
        return mIsTouchUsed
    }

    /** Takes the light and the arrows away (the remote is used, or the screen moves). */
    fun clear() {
        mLastX = -1f
        mActivity.window.decorView.removeCallbacks(mShowAgain)
        if (mPicture.isEmpty()) {
            return
        }
        mPicture.set(null, null, null)
    }

    private fun isMouse(event: MotionEvent) = event.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE

    /** Lights up what is under the pointer and shows the arrows of the row. */
    private fun showHover(x: Int, y: Int) {
        val root = mActivity.window.decorView as? ViewGroup ?: return
        if (SystemClock.uptimeMillis() < mQuietUntilMs) {
            return
        }
        val target = find(root, x, y) { it.isClickable && it.isEnabled }
        // a very large thing (the video itself) doesn't light up
        val rect = target?.takeIf { it.width < root.width * 0.7f && it.height < root.height * 0.7f && !it.isFocused }?.let { visibleRect(it) }
        val row = findRow(root, x, y)

        if (!mIsPictureAdded) {
            mIsPictureAdded = true
            root.overlay.add(mPicture)
        }
        mPicture.setBounds(0, 0, root.width, root.height)
        mPicture.set(rect, row?.let { arrowRect(it, false) }, row?.let { arrowRect(it, true) })
    }

    /** The right button: the menu of the video under the pointer, or one step back. */
    private fun rightClick(x: Int, y: Int): Boolean {
        val root = mActivity.window.decorView
        if (find(root, x, y) { it.isLongClickable && it.isEnabled }?.performLongClick() != true) {
            mActivity.onBackPressed()
        }
        return true
    }

    /** Moves the row if one of its arrows was clicked. */
    private fun clickArrow(x: Int, y: Int): Boolean {
        val row = findRow(mActivity.window.decorView, x, y) ?: return false
        val isRight = when {
            isOn(arrowRect(row, false), x, y) -> false
            isOn(arrowRect(row, true), x, y) -> true
            else -> return false
        }
        turnPage(row, isRight)
        return true
    }

    /** Is the pointer on this arrow, or so close that the arrow was meant? */
    private fun isOn(arrow: Rect?, x: Int, y: Int): Boolean {
        val near = (-10 * mDensity).toInt()
        return arrow?.apply { inset(near, near) }?.contains(x, y) == true
    }

    /**
     * Moves a row by the cards that are completely visible: the first one that is cut off now comes to the front. It
     * goes by cards, because these rows always return to a card when they are moved by pixels.
     */
    private fun turnPage(row: RecyclerView, isRight: Boolean) {
        val whole = (0 until row.childCount).map { row.getChildAt(it) }
            .filter { it.left >= 0 && it.right <= row.width }
            .map { row.getChildAdapterPosition(it) }.filter { it >= 0 }
        val first = whole.minOrNull() ?: return
        val last = whole.maxOrNull() ?: return
        val isForward = isRight != (row.layoutDirection == View.LAYOUT_DIRECTION_RTL)
        val end = (row.adapter?.itemCount ?: 0) - 1
        val target = if (isForward) last + 1 else first - (last - first + 1)
        row.smoothScrollToPosition(target.coerceIn(0, maxOf(end, 0)))
    }

    /** The row (a list that moves sideways) under the pointer. */
    private fun findRow(root: View, x: Int, y: Int): RecyclerView? = find(root, x, y) {
        it is RecyclerView && it.width > root.width / 3 && it.layoutManager?.canScrollHorizontally() == true
    } as? RecyclerView

    /** Is there more of the row behind this end? (The rows of a TV app don't answer canScrollHorizontally.) */
    private fun hasMore(row: RecyclerView, isRight: Boolean): Boolean {
        val cards = (0 until row.childCount).map { row.getChildAt(it) }
        val card = (if (isRight) cards.maxByOrNull { it.right } else cards.minByOrNull { it.left }) ?: return false
        val isCutOff = if (isRight) card.right > row.width else card.left < 0
        val position = row.getChildAdapterPosition(card)
        val isOutermost = position == 0 || position == (row.adapter?.itemCount ?: 0) - 1
        return isCutOff || !isOutermost
    }

    /** Where the arrow of a row is; null if the row can't move that way. */
    private fun arrowRect(row: RecyclerView, isRight: Boolean): Rect? {
        if (!hasMore(row, isRight)) {
            return null
        }
        val rect = visibleRect(row) ?: return null
        val half = (ARROW_DP / 2 * mDensity).toInt()
        val margin = (10 * mDensity).toInt()
        val middle = if (isRight) rect.right - margin - half else rect.left + margin + half
        return Rect(middle - half, rect.centerY() - half, middle + half, rect.centerY() + half)
    }

    private fun visibleRect(view: View): Rect? = Rect().takeIf { view.getGlobalVisibleRect(it) }

    /** The innermost view at this place that passes the check; what is drawn on top comes first. */
    private fun find(view: View, x: Int, y: Int, check: (View) -> Boolean): View? {
        if (view.visibility != View.VISIBLE || view.alpha == 0f || visibleRect(view)?.contains(x, y) != true) {
            return null
        }
        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                find(view.getChildAt(i), x, y, check)?.let { return it }
            }
        }
        return view.takeIf(check)
    }

    /** Draws the light and the arrows above the whole screen. */
    private inner class HoverPicture : Drawable() {
        private val mPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var mLight: Rect? = null
        private var mLeft: Rect? = null
        private var mRight: Rect? = null

        fun isEmpty() = mLight == null && mLeft == null && mRight == null

        fun set(light: Rect?, left: Rect?, right: Rect?) {
            if (light == mLight && left == mLeft && right == mRight) {
                return
            }
            mLight = light
            mLeft = left
            mRight = right
            invalidateSelf()
        }

        override fun draw(canvas: Canvas) {
            mLight?.let {
                mPaint.style = Paint.Style.FILL
                mPaint.color = mLightColor
                val radius = 10 * mDensity
                canvas.drawRoundRect(it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat(), radius, radius, mPaint)
            }
            mLeft?.let { drawArrow(canvas, it, -1) }
            mRight?.let { drawArrow(canvas, it, 1) }
        }

        /** A white circle with a dark arrow in it. */
        private fun drawArrow(canvas: Canvas, rect: Rect, direction: Int) {
            val x = rect.exactCenterX()
            val y = rect.exactCenterY()
            val size = 6 * mDensity
            mPaint.style = Paint.Style.FILL
            mPaint.color = 0xF2F1F1F1.toInt()
            canvas.drawCircle(x, y, rect.width() / 2f, mPaint)
            mPaint.style = Paint.Style.STROKE
            mPaint.strokeWidth = 2.5f * mDensity
            mPaint.strokeCap = Paint.Cap.ROUND
            mPaint.color = 0xFF0F0F0F.toInt()
            canvas.drawLine(x - direction * size / 2, y - size, x + direction * size / 2, y, mPaint)
            canvas.drawLine(x - direction * size / 2, y + size, x + direction * size / 2, y, mPaint)
        }

        override fun setAlpha(alpha: Int) {
            // not used
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            // not used
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private companion object {
        const val ARROW_DP = 40
        const val QUIET_MS = 700L
        const val WHEEL_MS = 120L // a fast wheel doesn't run away
        const val LINE_PX = 20 // cards on one line differ a little (the chosen one is larger)
    }
}
