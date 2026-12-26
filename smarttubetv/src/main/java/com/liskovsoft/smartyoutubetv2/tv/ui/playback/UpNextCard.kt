package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.misc.GlassDrawable
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the glass card in the last seconds of a video: "Up next in 5", the picture, name and channel of the next video, and the
 * buttons "Play now" and "Cancel". While the player controls are hidden, Left, Right, OK and Back of the remote go to the card;
 * a mouse or a finger can always press its buttons. UpNextController decides when it shows.
 */
class UpNextCard(context: Context) : LinearLayout(context) {
    private val mPicture = ImageView(context)
    private val mCountdown = text(14f, R.color.yn_text_soft, true)
    private val mTitle = text(17f, R.color.yn_text_strong, true)
    private val mChannel = text(13f, R.color.yn_text_soft, false)
    private val mTimeLine = View(context)
    private val mPlay = button(R.string.younew_play_now) { mOnPlay?.run() }
    private val mCancel = button(R.string.younew_up_next_cancel) { mOnCancel?.run() }
    private var mOnPlay: Runnable? = null
    private var mOnCancel: Runnable? = null
    private var mVideoId: String? = null
    private var mShownSinceMs = 0L
    private var mPressedKey = 0
    private var mIsPlaySelected = true

    init {
        orientation = VERTICAL
        visibility = GONE
        isClickable = true // a click beside the buttons must not reach the player behind
        setPadding(dp(14), dp(14), dp(14), dp(14))

        val top = LinearLayout(context)
        top.gravity = Gravity.CENTER_VERTICAL
        addView(top, LayoutParams(-1, -2))

        val frame = FrameLayout(context)
        frame.background = ContextCompat.getDrawable(context, R.drawable.younew_up_next_picture)
        frame.outlineProvider = ViewOutlineProvider.BACKGROUND
        frame.clipToOutline = true
        mPicture.scaleType = ImageView.ScaleType.CENTER_CROP
        frame.addView(mPicture, FrameLayout.LayoutParams(-1, -1))
        mTimeLine.setBackgroundColor(ContextCompat.getColor(context, R.color.yn_live_badge))
        mTimeLine.pivotX = 0f
        frame.addView(mTimeLine, FrameLayout.LayoutParams(-1, dp(3), Gravity.BOTTOM))
        top.addView(frame, LayoutParams(dp(152), dp(86)))

        val texts = LinearLayout(context)
        texts.orientation = VERTICAL
        val textsLp = LayoutParams(0, -2, 1f)
        textsLp.marginStart = dp(14)
        top.addView(texts, textsLp)
        texts.addView(mCountdown)
        mTitle.maxLines = 2
        mTitle.setPadding(0, dp(3), 0, dp(3))
        texts.addView(mTitle)
        mChannel.setSingleLine(true)
        texts.addView(mChannel)

        val buttons = LinearLayout(context)
        buttons.setPadding(0, dp(12), 0, 0)
        addView(buttons, LayoutParams(-1, -2))
        buttons.addView(mPlay, LayoutParams(0, -2, 1f))
        val cancelLp = LayoutParams(0, -2, 1f)
        cancelLp.marginStart = dp(10)
        buttons.addView(mCancel, cancelLp)
    }

    /**
     * Shows the card or brings its countdown up to date.
     * [raised]: the player controls are open, so the card moves up out of their way.
     */
    fun show(next: Video, leftMs: Long, fromMs: Long, raised: Boolean, onPlay: Runnable, onCancel: Runnable) {
        mOnPlay = onPlay
        mOnCancel = onCancel

        if (visibility != VISIBLE || mVideoId != next.videoId) {
            mVideoId = next.videoId
            open(next)
            mTimeLine.scaleX = 1f - leftMs.toFloat() / fromMs
        }

        val seconds = Math.max(1, (leftMs + 999) / 1_000).toInt()
        mCountdown.text = context.getString(R.string.younew_up_next, seconds)
        val ahead = Math.max(0, leftMs - TICK_MS)
        mTimeLine.animate().scaleX(1f - ahead.toFloat() / fromMs).setDuration(TICK_MS).setInterpolator(LinearInterpolator()).start()

        val parentHeight = (parent as? View)?.height ?: 0
        val lift = if (raised && parentHeight > 0) -(parentHeight - height - 2f * dp(MARGIN_DP)) else 0f
        if (translationY != lift && tag != lift) {
            tag = lift
            animate().translationY(lift).setDuration(180).start()
        }
    }

    /** Fills the card and fades it in. */
    private fun open(next: Video) {
        mTitle.text = next.getTitle()
        val channel = next.getAuthor()
        mChannel.text = channel
        mChannel.visibility = if (TextUtils.isEmpty(channel)) GONE else VISIBLE
        Glide.with(context.applicationContext).asBitmap()
            .load("https://i.ytimg.com/vi/${next.videoId}/mqdefault.jpg")
            .transition(BitmapTransitionOptions.withCrossFade(150))
            .into(mPicture)

        select(true)
        mPressedKey = 0
        mShownSinceMs = SystemClock.uptimeMillis()
        GlassDrawable.applyTo(this)
        animate().cancel()
        tag = null
        translationY = 0f
        alpha = 0f
        visibility = VISIBLE
        animate().alpha(1f).setDuration(200).start()
    }

    /** Takes the card away. */
    fun hide() {
        animate().cancel()
        mTimeLine.animate().cancel()
        visibility = GONE
        background = null // the picture behind the glass is not needed any more
        mOnPlay = null
        mOnCancel = null
    }

    /** A key of the remote, while the player controls are hidden. Returns true when the card has used it. */
    fun onKey(event: KeyEvent): Boolean {
        if (visibility != VISIBLE) {
            return false
        }

        val key = event.keyCode
        val isAnswer = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                key == KeyEvent.KEYCODE_BUTTON_A || key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_ESCAPE
        val isSide = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
        if (!isAnswer && !isSide) {
            return false
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0) {
                if (SystemClock.uptimeMillis() - mShownSinceMs < TOO_EARLY_MS) {
                    return false // meant for the video: the card had only just come up
                }
                mPressedKey = key
                if (isSide) {
                    val isRtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
                    select((key == KeyEvent.KEYCODE_DPAD_LEFT) != isRtl)
                }
            }
            return mPressedKey == key
        }

        if (event.action == KeyEvent.ACTION_UP && mPressedKey == key) {
            mPressedKey = 0
            if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_ESCAPE) {
                mOnCancel?.run()
            } else if (isAnswer) {
                (if (mIsPlaySelected) mOnPlay else mOnCancel)?.run()
            }
            return true
        }

        return false
    }

    /** True if this point of the screen is on the card. */
    fun hits(rawX: Float, rawY: Float): Boolean {
        if (visibility != VISIBLE) {
            return false
        }
        val place = IntArray(2)
        getLocationOnScreen(place)
        return rawX >= place[0] && rawX <= place[0] + width && rawY >= place[1] && rawY <= place[1] + height
    }

    /** Lights the button OK would press. */
    private fun select(isPlay: Boolean) {
        mIsPlaySelected = isPlay
        mPlay.setBackgroundResource(if (isPlay) R.drawable.younew_glass_button_lit else R.drawable.younew_glass_button)
        mCancel.setBackgroundResource(if (isPlay) R.drawable.younew_glass_button else R.drawable.younew_glass_button_lit)
        for (view in arrayOf(mPlay, mCancel)) { // a new background can bring its own padding
            view.setPadding(dp(12), dp(9), dp(12), dp(9))
        }
    }

    /** A line of text. */
    private fun text(size: Float, colorId: Int, bold: Boolean): TextView {
        val view = TextView(context)
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        view.setTextColor(ContextCompat.getColor(context, colorId))
        view.typeface = AppLook.typeface(context, bold)
        view.ellipsize = TextUtils.TruncateAt.END
        return view
    }

    /** A glass button that takes no focus: the player keeps it, and [onKey] moves the light. */
    private fun button(textId: Int, onClick: () -> Unit): TextView {
        val view = text(15f, R.color.yn_text_strong, true)
        view.setText(textId)
        view.gravity = Gravity.CENTER
        view.setSingleLine(true)
        view.isFocusable = false
        view.setOnClickListener { onClick() }
        view.setOnHoverListener { v, event ->
            if (event.action == android.view.MotionEvent.ACTION_HOVER_ENTER) {
                select(v === mPlay)
            }
            false
        }
        return view
    }

    /** dp to pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        const val WIDTH_DP = 400
        const val MARGIN_DP = 40
        private const val TICK_MS = 250L // UpNextController calls this often
        private const val TOO_EARLY_MS = 400L
    }
}
