package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook

/**
 * YouNew: the YouTube-like layer over the video.
 *
 * - top: the video title and a line with channel, views and age, on a soft dark fade (as on YouTube TV);
 *   a back arrow before them only on a touch screen
 * - middle: big round Previous / Play-Pause / Next buttons: hidden (YouNew: hidden), Play is in the row under the
 *   progress bar now
 * - a small pill for gesture feedback (volume, brightness, 2x speed)
 *
 * It is shown and hidden together with the normal player controls (the progress bar and the other buttons at the
 * bottom stay as they are). It only draws and reports clicks; [Host] does the work.
 * Everything works with a finger, a mouse (hover lights a button) and a remote (the normal controls).
 */
open class PlayerOverlayView(context: Context) : FrameLayout(context) {
    interface Host {
        fun onOverlayBack()
        fun onOverlayPrevious()
        fun onOverlayNext()
        fun onOverlayPlayPause()
        fun isOverlayPlaying(): Boolean
        /** True while the Suggestions row (not the controls row) is in front. */
        fun isOverlaySuggestionsRow(): Boolean
    }

    private var mHost: Host? = null
    private val mControls: FrameLayout
    private val mBack: RoundButton
    private val mPrev: RoundButton
    private val mPlay: RoundButton
    private val mNext: RoundButton
    private val mMiddle: LinearLayout
    private val mTitle: TextView
    private val mSubtitle: TextView
    private val mPill: TextView
    private var mShown = false
    private var mCovered = false // the videos under the controls are in front

    private val mTick: Runnable = object : Runnable {
        override fun run() {
            updatePlayIcon()
            if (mShown && MIDDLE_SHOWN) { // nothing to keep up to date while the buttons are hidden
                postDelayed(this, TICK_MS.toLong())
            }
        }
    }

    init {
        // Controls layer (top fade, top bar, middle buttons); hidden until the player controls show
        mControls = FrameLayout(context)
        mControls.visibility = GONE
        addView(mControls, LayoutParams(-1, -1))

        val topFade = View(context)
        val fade = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xB3000000.toInt(), 0x00000000))
        topFade.background = fade
        mControls.addView(topFade, LayoutParams(-1, dp(150), Gravity.TOP))

        val topBar = LinearLayout(context)
        topBar.orientation = LinearLayout.HORIZONTAL
        topBar.gravity = Gravity.CENTER_VERTICAL
        topBar.gravity = Gravity.TOP
        topBar.setPadding(dp(48), dp(48), dp(48), dp(12))
        mControls.addView(topBar, LayoutParams(-1, -2, Gravity.TOP))

        mBack = RoundButton(context, RoundButton.BACK)
        mBack.setOnClickListener { mHost?.onOverlayBack() }
        val backLp = LinearLayout.LayoutParams(dp(40), dp(40))
        backLp.rightMargin = dp(12)
        topBar.addView(mBack, backLp)
        // A remote has its own Back key
        mBack.visibility = if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) VISIBLE else GONE

        val titles = LinearLayout(context)
        titles.orientation = LinearLayout.VERTICAL
        topBar.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        topBar.addView(View(context), LinearLayout.LayoutParams(0, 1, 0.8f)) // long titles use about half of the width

        mTitle = TextView(context)
        mTitle.setTextColor(Color.WHITE)
        mTitle.textSize = 20f
        mTitle.typeface = AppLook.typeface(context, true)
        mTitle.maxLines = 2
        mTitle.ellipsize = TextUtils.TruncateAt.END
        mTitle.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
        titles.addView(mTitle, LinearLayout.LayoutParams(-1, -2))

        mSubtitle = TextView(context)
        mSubtitle.setTextColor(0xFFDDDDDD.toInt())
        mSubtitle.textSize = 13f
        mSubtitle.setPadding(0, dp(4), 0, 0)
        mSubtitle.setSingleLine(true)
        mSubtitle.ellipsize = TextUtils.TruncateAt.END
        mSubtitle.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
        titles.addView(mSubtitle, LinearLayout.LayoutParams(-1, -2))

        val middle = LinearLayout(context)
        mMiddle = middle
        middle.orientation = LinearLayout.HORIZONTAL
        middle.gravity = Gravity.CENTER
        middle.visibility = GONE // YouNew: hidden
        // Previous / Play / Next keep their order in Arabic too (media buttons are not mirrored, as on YouTube)
        middle.layoutDirection = View.LAYOUT_DIRECTION_LTR
        mControls.addView(middle, LayoutParams(-2, -2, Gravity.CENTER))

        mPrev = RoundButton(context, RoundButton.PREV)
        mPrev.setOnClickListener { mHost?.onOverlayPrevious() }
        middle.addView(mPrev, LinearLayout.LayoutParams(dp(46), dp(46)))

        mPlay = RoundButton(context, RoundButton.PLAY)
        mPlay.setOnClickListener {
            val host = mHost
            if (host != null) {
                host.onOverlayPlayPause()
                postDelayed({ updatePlayIcon() }, 150)
            }
        }
        val playLp = LinearLayout.LayoutParams(dp(62), dp(62))
        playLp.leftMargin = dp(26)
        playLp.rightMargin = dp(26)
        middle.addView(mPlay, playLp)

        mNext = RoundButton(context, RoundButton.NEXT)
        mNext.setOnClickListener { mHost?.onOverlayNext() }
        middle.addView(mNext, LinearLayout.LayoutParams(dp(46), dp(46)))

        // Feedback pill for swipes and the 2x hold
        mPill = TextView(context)
        mPill.setTextColor(Color.WHITE)
        mPill.textSize = 16f
        mPill.typeface = AppLook.typeface(context, true)
        mPill.gravity = Gravity.CENTER
        mPill.setPadding(dp(18), dp(9), dp(18), dp(9))
        val pillBg = GradientDrawable()
        pillBg.setColor(0xCC000000.toInt())
        pillBg.cornerRadius = dp(24).toFloat()
        mPill.background = pillBg
        mPill.visibility = GONE
        val pillLp = LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        pillLp.topMargin = dp(40)
        addView(mPill, pillLp)
    }

    private val mHidePill = Runnable { mPill.visibility = GONE }

    fun setHost(host: Host?) {
        mHost = host
    }

    fun setTitle(title: String?) {
        mTitle.text = title ?: ""
    }

    fun setSubtitle(subtitle: CharSequence?) {
        mSubtitle.text = subtitle ?: ""
        mSubtitle.visibility = if (TextUtils.isEmpty(subtitle)) GONE else VISIBLE
    }

    /** Shows or hides the layer together with the player controls. */
    fun setControlsShown(shown: Boolean) {
        if (shown == mShown && (shown == (mControls.visibility == VISIBLE))) {
            return
        }

        mShown = shown
        mControls.animate().cancel()
        removeCallbacks(mTick)

        if (shown) {
            updatePlayIcon()
            mControls.visibility = VISIBLE
            mControls.alpha = 0f
            val alpha = if (mCovered) 0f else 1f
            mControls.animate().alpha(alpha).setStartDelay(0).setDuration(FADE_MS.toLong())
                .withEndAction { mControls.alpha = alpha }.start()
            if (MIDDLE_SHOWN) {
                postDelayed(mTick, TICK_MS.toLong())
            }
        } else {
            mControls.animate().alpha(0f).setStartDelay(0).setDuration(FADE_MS.toLong()).withEndAction {
                if (!mShown) {
                    mControls.visibility = GONE
                    mControls.alpha = 1f
                }
            }.start()
        }
    }

    /** Shows the feedback pill; with autoHideMs > 0 it goes away by itself. */
    fun showPill(text: String?, autoHideMs: Long) {
        removeCallbacks(mHidePill)
        mPill.text = text
        mPill.visibility = VISIBLE
        if (autoHideMs > 0) {
            postDelayed(mHidePill, autoHideMs)
        }
    }

    fun hidePill(delayMs: Long) {
        removeCallbacks(mHidePill)
        postDelayed(mHidePill, delayMs)
    }

    /** The title fades out while the videos under the controls are in front (it would lie on top of them). */
    fun setCovered(covered: Boolean) {
        if (covered == mCovered) {
            return
        }
        mCovered = covered
        if (mShown) {
            mControls.animate().cancel()
            mControls.animate().alpha(if (covered) 0f else 1f).setStartDelay(0).setDuration(FADE_MS.toLong())
                .withEndAction(null).start()
        }
    }

    /** The big middle buttons are hidden while the Suggestions row is in front (they would cover its cards). */
    fun setMiddleVisible(visible: Boolean) {
        if (MIDDLE_SHOWN) {
            mMiddle.visibility = if (visible) VISIBLE else INVISIBLE
        }
    }

    /** True if the screen point (raw coordinates) is on one of the round buttons. */
    fun hitsControl(rawX: Float, rawY: Float): Boolean {
        if (mControls.visibility != VISIBLE) {
            return false
        }
        return hits(mBack, rawX, rawY) || (mMiddle.visibility == VISIBLE &&
                (hits(mPrev, rawX, rawY) || hits(mPlay, rawX, rawY) || hits(mNext, rawX, rawY)))
    }

    private fun hits(v: View, rawX: Float, rawY: Float): Boolean {
        val loc = IntArray(2)
        v.getLocationOnScreen(loc)
        val slop = dp(10)
        return rawX >= loc[0] - slop && rawX <= loc[0] + v.width + slop &&
                rawY >= loc[1] - slop && rawY <= loc[1] + v.height + slop
    }

    private fun updatePlayIcon() {
        val host = mHost ?: return
        // The big buttons hide as soon as the Suggestions come up (and return with the controls)
        setMiddleVisible(!host.isOverlaySuggestionsRow())
        mPlay.setKind(if (host.isOverlayPlaying()) RoundButton.PAUSE else RoundButton.PLAY)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(mTick)
        removeCallbacks(mHidePill)
        mControls.animate().cancel()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    /** A round glass button with a drawn icon. Lights up when focused, hovered by the mouse or pressed. */
    internal class RoundButton(context: Context, private var mKind: Int) : View(context) {
        private val mFill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val mRing = Paint(Paint.ANTI_ALIAS_FLAG)
        private val mGlyph = Paint(Paint.ANTI_ALIAS_FLAG)
        private val mPath = Path()

        init {
            isClickable = true
            isFocusable = false // the remote keeps using the normal player controls
            mRing.style = Paint.Style.STROKE
            mRing.strokeWidth = 2 * resources.displayMetrics.density
            mRing.color = Color.WHITE
            mGlyph.style = Paint.Style.FILL
        }

        fun setKind(kind: Int) {
            if (kind != mKind) {
                mKind = kind
                invalidate()
            }
        }

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val active = isPressed || isHovered || isFocused
            val cx = width / 2f
            val cy = height / 2f
            val r = Math.min(width, height) / 2f

            mFill.color = if (active) 0xF2FFFFFF.toInt() else 0x80000000.toInt()
            canvas.drawCircle(cx, cy, r - mRing.strokeWidth, mFill)
            if (!active) {
                mRing.alpha = 70
                canvas.drawCircle(cx, cy, r - mRing.strokeWidth, mRing)
            }

            mGlyph.color = if (active) 0xFF101018.toInt() else Color.WHITE
            val g = r * 0.42f
            mPath.reset()

            when (mKind) {
                PLAY -> {
                    mPath.moveTo(cx - g * 0.6f, cy - g)
                    mPath.lineTo(cx - g * 0.6f, cy + g)
                    mPath.lineTo(cx + g * 0.95f, cy)
                    mPath.close()
                    canvas.drawPath(mPath, mGlyph)
                }
                PAUSE -> {
                    canvas.drawRect(cx - g * 0.75f, cy - g, cx - g * 0.2f, cy + g, mGlyph)
                    canvas.drawRect(cx + g * 0.2f, cy - g, cx + g * 0.75f, cy + g, mGlyph)
                }
                NEXT -> {
                    mPath.moveTo(cx - g * 0.9f, cy - g * 0.85f)
                    mPath.lineTo(cx - g * 0.9f, cy + g * 0.85f)
                    mPath.lineTo(cx + g * 0.55f, cy)
                    mPath.close()
                    canvas.drawPath(mPath, mGlyph)
                    canvas.drawRect(cx + g * 0.7f, cy - g * 0.85f, cx + g * 0.98f, cy + g * 0.85f, mGlyph)
                }
                PREV -> {
                    mPath.moveTo(cx + g * 0.9f, cy - g * 0.85f)
                    mPath.lineTo(cx + g * 0.9f, cy + g * 0.85f)
                    mPath.lineTo(cx - g * 0.55f, cy)
                    mPath.close()
                    canvas.drawPath(mPath, mGlyph)
                    canvas.drawRect(cx - g * 0.98f, cy - g * 0.85f, cx - g * 0.7f, cy + g * 0.85f, mGlyph)
                }
                else -> {
                    val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
                    if (rtl) {
                        // Arabic: the back arrow sits on the right and points right
                        canvas.save()
                        canvas.scale(-1f, 1f, cx, cy)
                    }
                    mGlyph.style = Paint.Style.STROKE
                    mGlyph.strokeWidth = g * 0.3f
                    mGlyph.strokeCap = Paint.Cap.ROUND
                    mGlyph.strokeJoin = Paint.Join.ROUND
                    mPath.moveTo(cx + g * 0.9f, cy)
                    mPath.lineTo(cx - g * 0.8f, cy)
                    mPath.moveTo(cx - g * 0.05f, cy - g * 0.85f)
                    mPath.lineTo(cx - g * 0.9f, cy)
                    mPath.lineTo(cx - g * 0.05f, cy + g * 0.85f)
                    canvas.drawPath(mPath, mGlyph)
                    mGlyph.style = Paint.Style.FILL
                    if (rtl) {
                        canvas.restore()
                    }
                }
            }
        }

        companion object {
            const val BACK = 0
            const val PREV = 1
            const val PLAY = 2
            const val PAUSE = 3
            const val NEXT = 4
        }
    }

    companion object {
        private const val MIDDLE_SHOWN = false // YouNew: hidden, see the class description
        private const val FADE_MS = 160
        private const val TICK_MS = 150
    }
}
