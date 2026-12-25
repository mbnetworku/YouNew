package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.Build
import android.text.TextUtils.TruncateAt
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Choreographer
import android.view.Choreographer.FrameCallback
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.annotation.RequiresApi
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * Note on construction order: TextView's constructor calls the overridden setters (setText, setEllipsize, ...)
 * before this class is set up. Properties below that start at false/0/null keep what those calls stored (as in Java);
 * the others get their start value after the parent constructor, also as in Java.
 */
@SuppressLint("AppCompatCustomView")
open class MarqueeTextViewCompat : TextView {
    private var fps = 60

    private var isTextFullyVisible = true

    /*
     * Create an internal TextView to ensure the actual text occupies the same space
     * as displayed in TextView. Calculating text length using paint may not match
     * the actual width when rendered in TextView, which can cause the text to be
     * truncated by a few pixels and stop scrolling.
     * YouNew: it is made when the text begins to move for the first time. Most texts never do.
     */
    private var textView: TextView? = null
    private var isReady = false // the parent constructor has finished
    private var innerAlignment = View.TEXT_ALIGNMENT_VIEW_START
    private var innerBackground = 0
    private var heightSpec = 0

    // Nullable: it is still null while the parent constructor runs
    private val frameCallback: FrameCallback? = object : FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (layoutDirection == LAYOUT_DIRECTION_RTL) {
                leftX += BASE_FPS / fps * speed
            } else {
                leftX -= BASE_FPS / fps * speed
            }

            //invalidate()
            postInvalidateOnAnimation()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private var leftX = 0f

    /**
     * Minimum spacing distance between head and tail when scrolling text
     */
    private var space = DEFAULT_SPACE

    /**
     * Text scrolling speed
     */
    private var speed = ORIGINAL_SPEED * 2

    // Focus handling vars
    private var attached = false
    private var laidOut = false
    private var isMarqueeEnabled = false

    constructor(context: Context) : super(context) {
        init(null)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        init(attrs)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        init(attrs)
    }

    private fun init(attrs: AttributeSet?) {
        if (Build.VERSION.SDK_INT <= 19) {
            //super.setHorizontallyScrolling(true) // Android 4: Broken grid layout fix
            super.setEllipsize(TruncateAt.END)
            return
        }

        if (attrs != null) {
            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.MarqueeTextViewCompat)
            space = typedArray.getDimensionPixelSize(R.styleable.MarqueeTextViewCompat_space, DEFAULT_SPACE)
            val speedDp = typedArray.getFloat(R.styleable.MarqueeTextViewCompat_speed, DEFAULT_SPEED)
            speed = dpToPx(speedDp, context)
            typedArray.recycle()
        } else {
            speed = dpToPx(DEFAULT_SPEED, context)
        }

        isReady = true

        super.setEllipsize(TruncateAt.END) // Important: disable marquee on the container view

        ViewUtil.fixApi28BrokenGridNavigation(this)
    }

    /** Makes the text that moves through this view: the same letters, but all in one line. */
    private fun createInner(): TextView {
        val inner = TextView(context)
        inner.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        inner.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        inner.maxLines = 1
        inner.maxWidth = Int.MAX_VALUE
        inner.textAlignment = innerAlignment
        inner.ellipsize = TruncateAt.END
        inner.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
        inner.typeface = typeface
        inner.paintFlags = paintFlags
        inner.letterSpacing = letterSpacing
        inner.setTextColor(textColors)
        inner.setBackgroundColor(innerBackground)
        inner.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
        inner.includeFontPadding = includeFontPadding
        if (Build.VERSION.SDK_INT >= 28) {
            inner.isFallbackLineSpacing = isFallbackLineSpacing
        }
        inner.gravity = gravity
        inner.layoutDirection = layoutDirection
        inner.textDirection = textDirection
        inner.text = text

        return inner
    }

    /** Has the moving text ready, in its full length. */
    private fun prepareInner() {
        if (textView == null) {
            val inner = createInner()
            inner.measure(MeasureSpec.UNSPECIFIED, heightSpec)
            inner.layout(left, top, left + inner.measuredWidth, bottom)
            textView = inner
        }
    }

    override fun setText(text: CharSequence?, type: BufferType?) {
        super.setText(text, type)
        // When executing the parent constructor, if AttributeSet contains text,
        // setText will be called first, and this class is not initialized yet
        textView?.text = text
        if (isReady) {
            if (!isLayoutRequested) {
                requestLayout()
            }
        }
    }

    override fun setTextSize(unit: Int, size: Float) {
        super.setTextSize(unit, size)
        // When executing the parent constructor, if AttributeSet contains textSize,
        // setTextSize will be called first, and this class is not initialized yet
        textView?.setTextSize(unit, size)
        if (isReady) {
            if (!isLayoutRequested) {
                requestLayout()
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        heightSpec = heightMeasureSpec
        textView?.measure(MeasureSpec.UNSPECIFIED, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        textView?.let { it.layout(left, top, left + it.measuredWidth, bottom) }

        if (isReady) {
            laidOut = true

            updateTextFullyVisible()
            updateMarquee()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val inner = textView
        if (isStaticMode() || inner == null) {
            // When text width is smaller than view width, do not scroll
            super.onDraw(canvas)
        } else if (layoutDirection == LAYOUT_DIRECTION_RTL) {
            onDrawRTL(canvas, inner)
        } else {
            onDrawLTR(canvas, inner)
        }
    }

    private fun onDrawLTR(canvas: Canvas, inner: TextView) {
        // When left shift exceeds actual text length + space, reset leftX to create loop scrolling
        if (leftX < -inner.measuredWidth - space) {
            leftX += (inner.measuredWidth + space).toFloat()
        }

        val save = canvas.save()
        canvas.translate(leftX, 0f)
        inner.draw(canvas)
        canvas.restoreToCount(save)

        // When text is fully displayed, draw second copy on the right side of visible area
        // to create continuous scrolling effect
        if (leftX + (inner.measuredWidth - width) < 0) {
            val save2 = canvas.save()
            canvas.translate(inner.measuredWidth + leftX + space, 0f)
            inner.draw(canvas)
            canvas.restoreToCount(save2)
        }
    }

    private fun onDrawRTL(canvas: Canvas, inner: TextView) {
        // When right shift exceeds actual text length + space, reset leftX to create loop scrolling
        if (leftX > inner.measuredWidth + space) {
            leftX -= (inner.measuredWidth + space).toFloat()
        }

        val save = canvas.save()
        canvas.translate(-(inner.measuredWidth - width) + leftX, 0f)
        inner.draw(canvas)
        canvas.restoreToCount(save)

        // When text is fully displayed, draw second copy on the left side of visible area
        // to create continuous scrolling effect
        if (leftX - (inner.measuredWidth - width) > 0) {
            val save2 = canvas.save()
            canvas.translate(-inner.measuredWidth - space + leftX - (inner.measuredWidth - width), 0f)
            inner.draw(canvas)
            canvas.restoreToCount(save2)
        }
    }

    private fun updateFps() {
        fps = if (Build.VERSION.SDK_INT >= 30) {
            context.display!!.refreshRate.toInt()
        } else {
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.refreshRate.toInt()
        }
    }

    private fun updateTextFullyVisible() {
        isTextFullyVisible = true

        // Android 4: Broken grid layout fix
        if (Build.VERSION.SDK_INT <= 19) return

        val layout = layout ?: return

        for (i in 0 until layout.lineCount) {
            if (layout.getEllipsisCount(i) > 0) {
                isTextFullyVisible = false
                break
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()

        attached = false
        stopScroll()
    }

    override fun setBackgroundColor(color: Int) {
        super.setBackgroundColor(color)
        innerBackground = color
        textView?.setBackgroundColor(color)
    }

    override fun setTextColor(color: Int) {
        super.setTextColor(color)
        textView?.setTextColor(color)
    }

    override fun setLayoutDirection(layoutDirection: Int) {
        super.setLayoutDirection(layoutDirection)
        textView?.layoutDirection = layoutDirection
    }

    override fun setTextDirection(textDirection: Int) {
        super.setTextDirection(textDirection)
        textView?.textDirection = textDirection
    }

    override fun setTextAlignment(textAlignment: Int) {
        super.setTextAlignment(textAlignment)
        innerAlignment = textAlignment
        textView?.textAlignment = textAlignment
    }

    override fun setGravity(gravity: Int) {
        super.setGravity(gravity)
        textView?.gravity = gravity
    }

    @RequiresApi(28)
    override fun setFallbackLineSpacing(enabled: Boolean) {
        super.setFallbackLineSpacing(enabled)
        textView?.isFallbackLineSpacing = enabled
    }

    override fun setIncludeFontPadding(includepad: Boolean) {
        super.setIncludeFontPadding(includepad)
        textView?.includeFontPadding = includepad
    }

    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        textView?.setPadding(left, top, right, bottom)
    }

    override fun setEllipsize(where: TruncateAt?) {
        if (Build.VERSION.SDK_INT <= 19) return

        isMarqueeEnabled = where == TruncateAt.MARQUEE

        updateMarquee()
    }

    override fun setMarqueeRepeatLimit(marqueeLimit: Int) {
        // NOP
    }

    override fun setHorizontallyScrolling(whether: Boolean) {
        // Android 4: Broken grid layout fix
        if (Build.VERSION.SDK_INT <= 19) super.setHorizontallyScrolling(whether)
        // NOP
    }

    fun setMarqueeSpeedFactor(factor: Float) {
        speed = dpToPx(ORIGINAL_SPEED * factor, context)
    }

    private fun stopScroll() {
        frameCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }
    }

    private fun startScroll() {
        frameCallback?.let { Choreographer.getInstance().postFrameCallback(it) }
    }

    private fun restartScroll() {
        stopScroll()
        startScroll()
    }

    // Convert dp value to px value
    private fun dpToPx(dp: Float, context: Context): Float {
        val density = context.resources.displayMetrics.density
        return dp * density
    }

    private fun isStaticMode(): Boolean {
        return !isMarqueeEnabled ||
                isTextFullyVisible ||
                !(isFocused || isSelected) ||
                (!attached || !laidOut || !isShown)
    }

    protected open fun updateMarquee() {
        if (isStaticMode()) {
            leftX = 0f
            stopScroll()
        } else {
            prepareInner()
            updateFps()
            restartScroll()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
    }

    override fun setSelected(selected: Boolean) {
        val old = isSelected
        super.setSelected(selected)
        if (old != selected) {
            updateMarquee()
        }
    }

    private companion object {
        /**
         * Unit: PX
         */
        const val DEFAULT_SPACE = 100

        /**
         * Unit: DP
         */
        const val ORIGINAL_SPEED = 0.5f // Don't change. The original marquee speed.
        const val DEFAULT_SPEED = ORIGINAL_SPEED * 2
        const val BASE_FPS = 60f
    }
}
