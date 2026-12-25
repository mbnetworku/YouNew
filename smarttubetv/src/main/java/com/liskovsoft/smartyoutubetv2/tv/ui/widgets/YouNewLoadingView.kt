package com.liskovsoft.smartyoutubetv2.tv.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.misc.LoadingStatus
import com.liskovsoft.smartyoutubetv2.tv.R
import kotlin.math.cos
import kotlin.math.sin

/**
 * YouNew: the loading picture, like the one of YouTube TV: eight dots in a ring, the light runs around them.
 * A line of text comes under it only when there is something to say: after a few seconds "Still loading... the
 * connection may be slow", after a long wait "This is taking long. Press Back to leave, or wait."
 * The player can put its own line (for example "Trying again... (2 of 8)",
 * see [LoadingStatus]). Drawn by hand (no picture files), so it is light for the TV box and always sharp.
 */
class YouNewLoadingView(context: Context) : View(context) {
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density: Float = context.resources.displayMetrics.density
    private var shownSinceMs: Long = 0

    init {
        id = R.id.younew_loading
        dot.color = ContextCompat.getColor(context, R.color.yn_text_strong)

        textPaint.color = ContextCompat.getColor(context, R.color.yn_text_strong)
        textPaint.textSize = 16 * density
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = AppLook.typeface(context, true)
        textPaint.setShadowLayer(3 * density, 0f, density, ContextCompat.getColor(context, R.color.yn_text_shadow_soft))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        shownSinceMs = SystemClock.uptimeMillis()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) {
            shownSinceMs = SystemClock.uptimeMillis() // the wait starts again each time the picture comes back
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = (560 * density).toInt()
        val height = ((72 + 14 + 28) * density).toInt()
        setMeasuredDimension(width, height)
    }

    /** What to write under the dots; empty = nothing. */
    private fun line(): String {
        val own = LoadingStatus.get()
        if (!own.isNullOrEmpty()) {
            return own
        }
        val waited = SystemClock.uptimeMillis() - shownSinceMs
        return when {
            waited > VERY_SLOW_AFTER_MS -> context.getString(R.string.younew_loading_very_slow)
            waited > SLOW_AFTER_MS -> context.getString(R.string.younew_loading_slow)
            else -> ""
        }
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val ringSize = 72 * density
        val cy = ringSize / 2f + density * 2
        val radius = 25 * density

        // The brightest dot moves one place at a time; the dots behind it get darker and darker
        val first = (SystemClock.uptimeMillis() / DOT_MS % DOTS).toInt()
        for (i in 0 until DOTS) {
            val age = (first - i + DOTS) % DOTS
            dot.alpha = Math.max(25, 235 - age * 34)
            val angle = Math.PI * 2 * i / DOTS - Math.PI / 2
            canvas.drawCircle(cx + radius * cos(angle).toFloat(), cy + radius * sin(angle).toFloat(), 6.5f * density, dot)
        }

        // The line under the ring
        val text = TextUtils.ellipsize(line(), TextPaint(textPaint), width - 8 * density, TextUtils.TruncateAt.END).toString()
        canvas.drawText(text, cx, ringSize + 14 * density + 16 * density, textPaint)

        postInvalidateDelayed(DOT_MS / 2) // keep turning while visible
    }

    companion object {
        private const val DOTS = 8
        private const val DOT_MS = 110L // how long the light stays on one dot
        const val SLOW_AFTER_MS = 7_000L
        const val VERY_SLOW_AFTER_MS = 20_000L
    }
}
