package com.liskovsoft.smartyoutubetv2.tv.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import com.liskovsoft.smartyoutubetv2.common.misc.LoadingStatus
import com.liskovsoft.smartyoutubetv2.tv.R
import kotlin.math.sin

/**
 * YouNew: the loading picture (new design). A clean ring (a faint circle with a red arc turning on it) with a small
 * white play mark inside, and a line of text under it that says what is going on:
 * "Loading...", after a few seconds "Still loading... the connection may be slow", after a long wait "This is taking
 * long. Press Back to leave, or wait." The player can put its own line (for example "Trying again... (2 of 8)",
 * see [LoadingStatus]). Drawn by hand (no picture files), so it is light for the TV box and always sharp.
 */
class YouNewLoadingView(context: Context) : View(context) {
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = RectF()
    private val path = Path()
    private val density: Float = context.resources.displayMetrics.density
    private var shownSinceMs: Long = 0

    init {
        track.style = Paint.Style.STROKE
        track.strokeWidth = 4 * density
        track.color = Color.parseColor("#33FFFFFF")

        arc.style = Paint.Style.STROKE
        arc.strokeWidth = 4 * density
        arc.strokeCap = Paint.Cap.ROUND
        arc.color = RED

        mark.color = Color.WHITE

        textPaint.color = Color.WHITE
        textPaint.textSize = 16 * density
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.setShadowLayer(3 * density, 0f, density, Color.parseColor("#99000000"))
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
        val width = (300 * density).toInt()
        val height = ((72 + 14 + 28) * density).toInt()
        setMeasuredDimension(width, height)
    }

    private fun line(): String {
        val own = LoadingStatus.get()
        if (!TextUtils.isEmpty(own)) {
            return own
        }
        val waited = SystemClock.uptimeMillis() - shownSinceMs
        return when {
            waited > VERY_SLOW_AFTER_MS -> context.getString(R.string.younew_loading_very_slow)
            waited > SLOW_AFTER_MS -> context.getString(R.string.younew_loading_slow)
            else -> context.getString(R.string.younew_loading)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val ringSize = 72 * density
        val cy = ringSize / 2f + density * 2
        val stroke = arc.strokeWidth
        val ringR = ringSize / 2f - stroke

        // Ring: faint full circle plus a red arc that turns and stretches a little
        ring.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
        canvas.drawOval(ring, track)
        val t = (SystemClock.uptimeMillis() % TURN_MS.toLong()) / TURN_MS
        val start = t * 360f - 90f
        val sweep = 70f + 60f * sin(t * Math.PI * 2).toFloat()
        canvas.drawArc(ring, start, sweep, false, arc)

        // Small white play mark in the middle
        val h = ringR * 0.8f
        val w = h * 0.9f
        path.reset()
        path.moveTo(cx - w * 0.38f, cy - h / 2f)
        path.lineTo(cx + w * 0.62f, cy)
        path.lineTo(cx - w * 0.38f, cy + h / 2f)
        path.close()
        canvas.drawPath(path, mark)

        // The line under the ring
        val text = TextUtils.ellipsize(line(), TextPaint(textPaint), width - 8 * density, TextUtils.TruncateAt.END).toString()
        canvas.drawText(text, cx, ringSize + 14 * density + 16 * density, textPaint)

        postInvalidateOnAnimation() // keep turning while visible
    }

    private companion object {
        val RED = Color.parseColor("#E62117")
        const val TURN_MS = 1000f // one full turn of the ring
        const val SLOW_AFTER_MS = 7_000L
        const val VERY_SLOW_AFTER_MS = 20_000L
    }
}
