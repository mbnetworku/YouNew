package com.liskovsoft.smartyoutubetv2.tv.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.tv.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * YouNew: the small loading ring for cards and lists (the loading card at the end of a list, the picture of a
 * video card while its preview loads). The same look as the big loading picture, [YouNewLoadingView]:
 * a faint circle with a red arc turning on it, but without the play mark and the text. It replaces the system
 * spinner, which looked different on every Android version. Its size is the size the layout gives it.
 */
class YouNewSpinner @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = RectF()
    private val density: Float = context.resources.displayMetrics.density

    init {
        track.style = Paint.Style.STROKE
        track.color = ContextCompat.getColor(context, R.color.yn_veil)
        arc.style = Paint.Style.STROKE
        arc.strokeCap = Paint.Cap.ROUND
        arc.color = RED
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (36 * density).toInt()
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val stroke = max(2 * density, size / 11f)
        track.strokeWidth = stroke
        arc.strokeWidth = stroke
        val cx = width / 2f
        val cy = height / 2f
        val r = size / 2f - stroke
        ring.set(cx - r, cy - r, cx + r, cy + r)
        canvas.drawOval(ring, track)
        val t = (SystemClock.uptimeMillis() % TURN_MS.toLong()) / TURN_MS
        canvas.drawArc(ring, t * 360f - 90f, 70f + 60f * sin(t * Math.PI * 2).toFloat(), false, arc)
        postInvalidateOnAnimation() // turns while visible
    }

    private companion object {
        val RED = Color.parseColor("#E62117")
        const val TURN_MS = 1000f
    }
}
