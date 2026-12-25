package com.liskovsoft.smartyoutubetv2.tv.ui.signin

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import kotlin.math.max
import kotlin.math.min

/**
 * YouNew: a web page used with the remote of a TV. Web pages are made for a mouse or a finger: on Google's page the
 * remote's OK did nothing on "Continue", so nobody could sign in without a mouse. Here the arrows move a pointer, OK
 * clicks what is under it, and at the top or bottom of the page the pointer scrolls it.
 * It only moves and clicks. It never reads the page or what is typed there.
 */
class WebPointerLayout(context: Context) : FrameLayout(context) {
    /** The web page that is scrolled when the pointer is at its edge. */
    var page: View? = null

    private val density = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG)
    private var pointerX = 0f
    private var pointerY = 0f
    private var startXPart = 0.5f
    private var startYPart = 0.5f
    private var isPlaced = false
    private var isPointerShown = true
    private var isPressed = false
    private var isOwnClick = false
    private var directionX = 0
    private var directionY = 0
    private var heldSinceMs = 0L
    private var lastStepMs = 0L
    private val nextStep = Runnable { step() }

    init {
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 2.5f * density
        setWillNotDraw(false)
    }

    /** Where the pointer starts, as a part of the width and height (0 to 1). */
    fun startAt(xPart: Float, yPart: Float) {
        startXPart = xPart
        startYPart = yPart
        isPlaced = false
        isPointerShown = true
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)

        if (!isPlaced && width > 0) {
            isPlaced = true
            pointerX = width * startXPart
            pointerY = height * startYPart
        }
    }

    override fun onDetachedFromWindow() {
        stopMoving()
        super.onDetachedFromWindow()
    }

    // ---- keys of the remote ----

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isDown = event.action == KeyEvent.ACTION_DOWN

        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> onArrow(isDown, event.repeatCount, -1, 0)
            KeyEvent.KEYCODE_DPAD_RIGHT -> onArrow(isDown, event.repeatCount, 1, 0)
            KeyEvent.KEYCODE_DPAD_UP -> onArrow(isDown, event.repeatCount, 0, -1)
            KeyEvent.KEYCODE_DPAD_DOWN -> onArrow(isDown, event.repeatCount, 0, 1)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BUTTON_A -> onOk(isDown, event.repeatCount)
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER ->
                if (isRealKeyboard(event)) {
                    return super.dispatchKeyEvent(event) // Enter in a text field sends the form
                } else {
                    onOk(isDown, event.repeatCount)
                }
            else -> return super.dispatchKeyEvent(event)
        }

        return true
    }

    /** Some remotes send Enter instead of OK; a real keyboard keeps its Enter. */
    private fun isRealKeyboard(event: KeyEvent): Boolean =
        event.device?.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC

    /** An arrow was pressed or let go: a short press is a small hop, a held one keeps going and gets faster. */
    private fun onArrow(isDown: Boolean, repeatCount: Int, x: Int, y: Int) {
        if (!isDown) {
            stopMoving()
            return
        }
        if (repeatCount > 0) {
            return
        }

        isPointerShown = true
        directionX = x
        directionY = y
        heldSinceMs = SystemClock.uptimeMillis()
        lastStepMs = heldSinceMs
        moveBy(HOP_DP * density)
        removeCallbacks(nextStep)
        postOnAnimation(nextStep)
    }

    /** OK goes down and up again: a click on what is under the pointer. */
    private fun onOk(isDown: Boolean, repeatCount: Int) {
        if (isDown) {
            isPointerShown = true
            isPressed = isPressed || repeatCount == 0
        } else if (isPressed) {
            isPressed = false
            click()
        }
        invalidate()
    }

    private fun stopMoving() {
        directionX = 0
        directionY = 0
        removeCallbacks(nextStep)
    }

    /** One picture of the movement while an arrow is held. */
    private fun step() {
        if (directionX == 0 && directionY == 0) {
            return
        }

        val now = SystemClock.uptimeMillis()
        val seconds = min(now - lastStepMs, 50L) / 1_000f
        val held = min((now - heldSinceMs) / SPEED_UP_MS, 1f)
        lastStepMs = now

        if (now - heldSinceMs > HOLD_MS) {
            moveBy((SLOW_DP + (FAST_DP - SLOW_DP) * held) * density * seconds)
        }
        postOnAnimation(nextStep)
    }

    /** Moves the pointer, or scrolls the page when the pointer stands at its top or bottom. */
    private fun moveBy(distance: Float) {
        val page = page
        val oldY = pointerY
        val newY = min(max(pointerY + directionY * distance, 0f), height - 1f)

        pointerX = min(max(pointerX + directionX * distance, 0f), width - 1f)

        if (page != null && directionY != 0) {
            val top = topOf(page) + EDGE_DP * density
            val bottom = topOf(page) + page.height - EDGE_DP * density

            if (directionY > 0 && newY >= bottom) {
                pointerY = max(oldY, bottom)
                scroll(page, -distance)
            } else if (directionY < 0 && oldY >= top && newY < top && page.canScrollVertically(-1)) {
                pointerY = top
                scroll(page, distance)
            } else {
                pointerY = newY
            }
        } else {
            pointerY = newY
        }

        invalidate()
    }

    private fun topOf(view: View): Int {
        val here = IntArray(2)
        val there = IntArray(2)
        getLocationInWindow(here)
        view.getLocationInWindow(there)
        return there[1] - here[1]
    }

    /** Turns the wheel of a mouse over the page: this also scrolls a list inside the page. */
    private fun scroll(page: View, distance: Float) {
        val now = SystemClock.uptimeMillis()
        val properties = MotionEvent.PointerProperties()
        properties.toolType = MotionEvent.TOOL_TYPE_MOUSE
        val place = MotionEvent.PointerCoords()
        place.x = min(max(pointerX - page.left, 1f), page.width - 1f)
        place.y = page.height / 2f
        place.setAxisValue(MotionEvent.AXIS_VSCROLL, distance / (WHEEL_DP * density))

        val wheel = MotionEvent.obtain(now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(properties), arrayOf(place),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        page.dispatchGenericMotionEvent(wheel)
        wheel.recycle()
    }

    /** A short touch at the place of the pointer. */
    private fun click() {
        val downMs = SystemClock.uptimeMillis()
        val x = pointerX
        val y = pointerY

        touch(downMs, downMs, MotionEvent.ACTION_DOWN, x, y)
        postDelayed({ touch(downMs, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y) }, CLICK_MS)
    }

    private fun touch(downMs: Long, nowMs: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(downMs, nowMs, action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        isOwnClick = true
        super.dispatchTouchEvent(event)
        isOwnClick = false
        event.recycle()
    }

    // ---- a real mouse or a finger doesn't need the pointer ----

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        hidePointer()
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        hidePointer()
        return super.dispatchGenericMotionEvent(event)
    }

    private fun hidePointer() {
        if (!isOwnClick && isPointerShown) {
            isPointerShown = false
            invalidate()
        }
    }

    // ---- picture ----

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)

        if (!isPointerShown || !isPlaced) {
            return
        }

        val radius = (if (isPressed) 8f else 11f) * density
        fill.color = 0xE6E5334B.toInt()
        canvas.drawCircle(pointerX, pointerY, radius, fill)
        ring.color = Color.WHITE
        canvas.drawCircle(pointerX, pointerY, radius, ring)
        ring.color = 0x99000000.toInt() // the pointer is seen on a white page too
        canvas.drawCircle(pointerX, pointerY, radius + ring.strokeWidth, ring)
    }

    private companion object {
        const val HOP_DP = 14f
        const val SLOW_DP = 180f
        const val FAST_DP = 900f
        const val SPEED_UP_MS = 1_000f
        const val HOLD_MS = 180L
        const val CLICK_MS = 70L
        const val EDGE_DP = 14f
        const val WHEEL_DP = 64f
    }
}
