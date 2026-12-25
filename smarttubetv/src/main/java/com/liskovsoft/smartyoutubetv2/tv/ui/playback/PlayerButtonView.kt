package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import androidx.leanback.widget.PlaybackControlsRow.MultiAction
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: one button of the player, in the look of YouTube's TV player.
 *
 * Play is a big circle, Previous and Next are smaller circles, the channel is its round picture, Description and
 * Subscribe are pills with text, and all other buttons are plain icons that share one pill (drawn by ControlBar).
 * The chosen button turns white with a dark icon.
 */
class PlayerButtonView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    /** Buttons next to each other with the same number share one pill. 0 = the button stands alone. */
    var group = 0
        private set

    private var mKind = KIND_ICON

    /** Only the small icons need a name label under them; Play, Description and so on explain themselves. */
    val needsTooltip: Boolean
        get() = mKind == KIND_ICON
    private var mIsOn = false // for example: liked, subtitles on (the icon then keeps its own colour)
    private val mIcon: ImageView by lazy { findViewById<ImageView>(R.id.icon) }
    private val mLabel: TextView by lazy { findViewById<TextView>(R.id.label) }

    /** Gives the button the shape, size and text that belong to this action. */
    fun bind(action: Action) {
        val id = action.id.toInt()
        mIsOn = action is MultiAction && action.index > 0 && id != R.id.lb_control_play_pause &&
            (id != R.id.action_repeat || action.index == PlayerConstants.PLAYBACK_MODE_ONE)
        mKind = when (id) {
            R.id.lb_control_play_pause -> KIND_PLAY
            R.id.lb_control_skip_previous, R.id.lb_control_skip_next -> KIND_ROUND
            R.id.action_channel -> KIND_PICTURE
            R.id.action_info, R.id.action_subscribe -> KIND_TEXT
            else -> KIND_ICON
        }
        group = when {
            mKind != KIND_ICON -> 0
            id == R.id.action_thumbs_up || id == R.id.action_thumbs_down || id == R.id.action_chat ||
                id == R.id.action_playlist_add || id == R.id.action_share || id == R.id.action_display -> 1
            else -> 2
        }

        val isText = mKind == KIND_TEXT
        mIcon.visibility = if (isText) View.GONE else View.VISIBLE
        mLabel.visibility = if (isText) View.VISIBLE else View.GONE
        if (isText) {
            mLabel.setText(when {
                id == R.id.action_info -> R.string.younew_player_description
                mIsOn -> R.string.subscribed_to_channel
                else -> R.string.action_subscribe
            })
        }

        applySize()
        background = createBackground()
        updateColors()
    }

    /** Sets the button's width and height, and the space around its icon. */
    private fun applySize() {
        val size = dp(if (mKind == KIND_PLAY) 46 else 36)
        val width = if (mKind == KIND_TEXT) LayoutParams.WRAP_CONTENT else size
        val lp = layoutParams
        if (lp != null && (lp.width != width || lp.height != size)) {
            lp.width = width
            lp.height = size
            layoutParams = lp
        }
        val side = if (mKind == KIND_TEXT) dp(15) else 0
        setPadding(side, 0, side, 0)
        val space = dp(when (mKind) {
            KIND_PLAY -> 9
            KIND_PICTURE -> 3
            else -> 7
        })
        mIcon.setPadding(space, space, space, space)
    }

    /** Builds the button's shape for each state: chosen, under the mouse, pressed and normal. */
    private fun createBackground(): Drawable {
        val states = StateListDrawable()
        val isPicture = mKind == KIND_PICTURE
        val active = if (isPicture) pill(Color.TRANSPARENT, Color.WHITE) else pill(Color.WHITE, 0)
        states.addState(intArrayOf(android.R.attr.state_focused), active)
        states.addState(intArrayOf(android.R.attr.state_pressed), active)
        states.addState(intArrayOf(android.R.attr.state_hovered), pill(0x4DFFFFFF, 0))
        // Icons lie on a glass that they share (see ControlBar), the others are a piece of glass of their own
        states.addState(intArrayOf(), if (isPicture || mKind == KIND_ICON) pill(Color.TRANSPARENT, 0) else ContextCompat.getDrawable(context, R.drawable.younew_glass_button))
        return states
    }

    /** One fully rounded shape, with a line around it if [line] is not 0. */
    private fun pill(fill: Int, line: Int): GradientDrawable {
        val shape = GradientDrawable()
        shape.setColor(fill)
        shape.cornerRadius = dp(23).toFloat()
        if (line != 0) {
            shape.setStroke(dp(2), line)
        }
        return shape
    }

    /** Called by Android when the button gets or loses the focus, or is pressed. */
    override fun drawableStateChanged() {
        super.drawableStateChanged()
        updateColors()
    }

    /** Dark icon and text on the white chosen button, white ones otherwise. */
    private fun updateColors() {
        if (childCount == 0) {
            return // called by the parent class before the layout is read
        }
        val active = isFocused || isPressed
        mLabel.setTextColor(if (active) DARK else Color.WHITE)
        if (active && mKind != KIND_PICTURE && !mIsOn) {
            mIcon.setColorFilter(DARK, PorterDuff.Mode.SRC_IN)
        } else {
            mIcon.clearColorFilter()
        }
    }

    /** Turns dp into pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val DARK = 0xFF0F0F0F.toInt()
        private const val KIND_ICON = 0
        private const val KIND_ROUND = 1
        private const val KIND_PLAY = 2
        private const val KIND_PICTURE = 3
        private const val KIND_TEXT = 4
    }
}
