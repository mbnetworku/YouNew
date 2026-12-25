package com.liskovsoft.smartyoutubetv2.tv.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.misc.LoadingStatus
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the skeleton: grey shapes in the places where the pictures and titles will appear, with a soft light moving
 * over them. Shown inside the content area of the Home screen while a section loads for the first time, so the page
 * seems to be there at once and nothing jumps when the videos arrive.
 * Drawn by hand (no picture files, no child views), so it costs a TV box almost nothing.
 *
 * @param kind one of [ROWS] (Home, News, Live), [GRID] (History, Subscriptions...) and [SHORTS]
 */
class SkeletonView(context: Context, private val kind: Int) : View(context) {
    private val mPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mRect = RectF()
    private val mMatrix = Matrix()
    private val mBase = ContextCompat.getColor(context, R.color.yn_skeleton)
    private val mMiddle = ContextCompat.getColor(context, R.color.yn_skeleton_light)
    private val mDensity = resources.displayMetrics.density
    private val mStartMs = SystemClock.uptimeMillis()
    private var mLight: LinearGradient? = null
    private val mCardWidth = resources.getDimension(R.dimen.browse_row_card_width)
    private val mCardHeight = resources.getDimension(R.dimen.browse_row_card_height)
    private val mCardSpace = resources.getDimension(R.dimen.browse_row_horizontal_spacing)
    private val mGridCardWidth = resources.getDimension(R.dimen.card_width)
    private val mGridCardHeight = resources.getDimension(R.dimen.card_height)
    private val mRowStart = resources.getDimension(R.dimen.browse_row_start_padding)
    private val mGridStart = resources.getDimension(R.dimen.lb_browse_padding_start)

    init {
        mTextPaint.color = ContextCompat.getColor(context, R.color.yn_text_strong)
        mTextPaint.textSize = 16 * mDensity
        mTextPaint.textAlign = Paint.Align.CENTER
        mTextPaint.typeface = AppLook.typeface(context, true)
        mTextPaint.setShadowLayer(4 * mDensity, 0f, 0f, ContextCompat.getColor(context, R.color.yn_text_shadow))
        contentDescription = context.getString(R.string.younew_loading)
    }

    /** Prepares the moving light: grey, a little lighter in the middle, grey. */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0) {
            mLight = LinearGradient(0f, 0f, w * 0.6f, w * 0.12f, intArrayOf(mBase, mMiddle, mBase),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            mPaint.shader = mLight
        }
    }

    /** Draws all shapes and asks for the next picture of the animation. */
    override fun onDraw(canvas: Canvas) {
        val waited = SystemClock.uptimeMillis() - mStartMs
        val turn = (waited % LIGHT_MS) / LIGHT_MS.toFloat()
        mMatrix.setTranslate(width * (-0.7f + turn * 1.9f), 0f)
        mLight?.setLocalMatrix(mMatrix)

        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        if (rtl) { // Arabic: the same picture from right to left
            canvas.save()
            canvas.scale(-1f, 1f, width / 2f, 0f)
        }
        when (kind) {
            GRID -> drawCards(canvas, mGridStart, dp(88), mGridCardWidth, mGridCardHeight, dp(15), dp(232), 0f)
            SHORTS -> drawCards(canvas, mGridStart, dp(88), dp(127), dp(212), dp(16), dp(333), 0f)
            else -> drawCards(canvas, mRowStart, dp(105), mCardWidth, mCardHeight, mCardSpace,
                mCardHeight + dp(176), dp(30))
        }
        if (rtl) {
            canvas.restore()
        }

        drawSlowText(canvas, waited)
        postInvalidateDelayed(FRAME_MS) // about 30 pictures a second are enough for a soft light
    }

    /**
     * Draws lines of cards until the screen is full: a picture, two title lines and one smaller line under each.
     * @param left where the first card starts, seen from the content area (which moves with the sidebar)
     * @param titleSpace height kept for the name of the row above its cards; 0 = no name
     */
    private fun drawCards(canvas: Canvas, left: Float, top: Float, cardWidth: Float, cardHeight: Float,
                          space: Float, rowHeight: Float, titleSpace: Float) {
        val corner = dp(8)
        var y = top
        while (y < height) {
            if (titleSpace > 0) {
                shape(canvas, left, y - titleSpace + dp(6), dp(150), dp(13), dp(4))
            }
            var x = left
            while (x < width) {
                shape(canvas, x, y, cardWidth, cardHeight, corner)
                shape(canvas, x, y + cardHeight + dp(14), cardWidth * 0.85f, dp(12), dp(4))
                shape(canvas, x, y + cardHeight + dp(34), cardWidth * 0.55f, dp(12), dp(4))
                shape(canvas, x, y + cardHeight + dp(56), cardWidth * 0.4f, dp(9), dp(4))
                x += cardWidth + space
            }
            y += rowHeight
        }
    }

    /** Draws one grey shape with round corners. */
    private fun shape(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, corner: Float) {
        mRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(mRect, corner, corner, mPaint)
    }

    /** Only when it takes long: says so, as the old loading picture did. */
    private fun drawSlowText(canvas: Canvas, waited: Long) {
        val own = LoadingStatus.get()
        val text = when {
            !own.isNullOrEmpty() -> own
            waited > YouNewLoadingView.VERY_SLOW_AFTER_MS -> context.getString(R.string.younew_loading_very_slow)
            waited > YouNewLoadingView.SLOW_AFTER_MS -> context.getString(R.string.younew_loading_slow)
            else -> return
        }
        canvas.drawText(text, width / 2f, height * 0.62f, mTextPaint)
    }

    /** Turns dp into pixels. */
    private fun dp(value: Int): Float = value * mDensity

    companion object {
        const val NONE = 0
        const val ROWS = 1
        const val GRID = 2
        const val SHORTS = 3
        private const val FRAME_MS = 33L
        private const val LIGHT_MS = 1500L // one pass of the light
    }
}
