package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the dark fade behind the player controls and the one behind the suggestions in a single picture, so that one
 * can softly turn into the other. Before, they were swapped at once, which looked like a flash.
 */
class PlayerBackground(private val mContext: Context) : Drawable() {
    private val mControls = ContextCompat.getDrawable(mContext, R.drawable.player_background_controls)?.mutate()
    private val mSuggestions = ContextCompat.getDrawable(mContext, R.drawable.player_background_suggestions)?.mutate()
    private var mAlpha = 255
    private var mMix = 0f // 0 = controls, 1 = suggestions
    private var mTarget = 0f
    private var mAnimator: ValueAnimator? = null

    /** Chooses the fade for the controls or for the suggestions; [animate] false changes it at once. */
    fun showSuggestions(show: Boolean, animate: Boolean) {
        val target = if (show) 1f else 0f
        if (target == mTarget && (animate || mMix == target)) {
            return
        }
        mTarget = target
        mAnimator?.cancel()

        if (!animate) {
            mMix = target
            invalidateSelf()
            return
        }

        mAnimator = ValueAnimator.ofFloat(mMix, target).apply {
            duration = realDuration(mContext, FADE_MS)
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                mMix = it.animatedValue as Float
                invalidateSelf()
            }
            start()
        }
    }

    /** Draws only what can be seen: one of the two, or both while one turns into the other. */
    override fun draw(canvas: Canvas) {
        drawPart(canvas, mControls, 1f - mMix)
        drawPart(canvas, mSuggestions, mMix)
    }

    /** Draws one of the two pictures with its share of the strength. */
    private fun drawPart(canvas: Canvas, part: Drawable?, share: Float) {
        val alpha = (mAlpha * share + 0.5f).toInt()
        if (part != null && alpha > 0) {
            part.alpha = alpha
            part.draw(canvas)
        }
    }

    override fun onBoundsChange(bounds: Rect) {
        mControls?.bounds = bounds
        mSuggestions?.bounds = bounds
    }

    /** Called by the player for every step while the controls appear or go away. */
    override fun setAlpha(alpha: Int) {
        if (mAlpha != alpha) {
            mAlpha = alpha
            invalidateSelf()
        }
    }

    override fun getAlpha(): Int = mAlpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        // not used
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        private const val FADE_MS = 240L

        /**
         * TV boxes are often set to play animations twice as fast. A slide over half the screen then has only 7 frames and
         * looks like a jump, so the time is made longer by as much. Slower or switched off animations stay as they are.
         */
        fun realDuration(context: Context, ms: Long): Long {
            val scale = if (Build.VERSION.SDK_INT >= 17) {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            } else {
                1f
            }
            return if (scale > 0.1f && scale < 1f) (ms / scale).toLong() else ms
        }
    }
}
