package com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.app.BrowseSupportFragment.MainFragmentAdapter
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoHistoryError
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoInternetError
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoSubscriptionsError
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.ErrorSupportFragment
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class ErrorDialogFragment(private val mDialogData: ErrorFragmentData?) : ErrorSupportFragment(),
    BrowseSupportFragment.MainFragmentAdapterProvider {
    private val mHandler = Handler()
    private val mMainFragmentAdapter: MainFragmentAdapter<Fragment> = object : MainFragmentAdapter<Fragment>(this) {
        override fun setEntranceTransitionState(state: Boolean) {
            //setEntranceTransitionState(state);
        }
    }

    /** YouNew: what this page says. */
    val data: ErrorFragmentData?
        get() = mDialogData

    /** YouNew: the first button gets the focus as soon as it is on the screen. */
    var takesFocus = false

    // "could not find Fragment constructor" fix
    constructor() : this(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onStart() {
        super.onStart()

        // YouNew: the main screen already shows the top bar (search button, "Search" pill, account).
        // This screen's own copy of it showed up as a second "Search" pill when the sidebar was open.
        titleView?.visibility = View.GONE

        setDialogContent()
    }

    private fun setDialogContent() {
        val dialogData = mDialogData ?: return
        val activity = activity ?: return

        // YouNew: an empty screen has its own picture in a round badge (History: clock, Subscriptions: subscriptions
        // icon, sign-in: account), not the sad cloud, and a title line over a softer text. Only an error that could not
        // load keeps the cloud.
        var icon = R.drawable.lb_ic_sad_cloud
        var badge = true
        when (dialogData) {
            is NoHistoryError -> icon = R.drawable.icon_history
            is NoInternetError -> icon = R.drawable.younew_ic_no_internet
            is NoSubscriptionsError -> icon = R.drawable.icon_subscriptions
            is SignInError -> icon = R.drawable.younew_ic_accounts
            is CategoryEmptyError -> badge = false
        }

        if (dialogData is CategoryEmptyError || dialogData is SignInError || dialogData is NoSubscriptionsError ||
            dialogData is NoHistoryError || dialogData is NoInternetError) {
            imageDrawable = ContextCompat.getDrawable(activity, icon)
        }

        message = styledMessage(dialogData.message)

        val badgeView = Helpers.getField(this, "mImageView") as ImageView?
        if (badge && badgeView != null) {
            val density = resources.displayMetrics.density
            val pad = (26 * density).toInt()
            badgeView.setBackgroundResource(R.drawable.empty_state_circle)
            badgeView.setPadding(pad, pad, pad, pad)
            val lp = badgeView.layoutParams
            if (lp != null) {
                lp.width = (104 * density).toInt()
                lp.height = (104 * density).toInt()
                badgeView.layoutParams = lp
            }
        }

        val mTextView = Helpers.getField(this, "mTextView") as TextView?
        val mImageView = Helpers.getField(this, "mImageView") as ImageView?
        if (mTextView != null && mImageView != null) {
            mTextView.textAlignment = View.TEXT_ALIGNMENT_CENTER
            mTextView.gravity = android.view.Gravity.CENTER // YouNew: the text is in the middle, under the picture
            mTextView.maxLines = if (mImageView.visibility == View.GONE) EXPANDED_MAX_LINES else NORMAL_MAX_LINES
        }

        if (dialogData.actionText != null) {
            buttonText = dialogData.actionText
            buttonClickListener = View.OnClickListener { dialogData.onAction() }

            // YouNew: after a mouse click Android is in "touch mode", where a plain button can't hold the focus.
            // Then the next remote key jumped to the first menu item (Home). Let the button keep the focus,
            // and keep one mouse click enough to press it.
            val button = Helpers.getField(this, "mButton") as Button?
            if (button != null) {
                button.isFocusableInTouchMode = true
                ViewUtil.enableSingleClick(button)
                makeGlass(button)
                showSecondButton(button, dialogData)
                if (takesFocus) {
                    takesFocus = false
                    takeFocus(button)
                }
            }
        } else {
            (Helpers.getField(this, "mButton") as Button?)?.visibility = View.GONE
        }
    }

    /**
     * YouNew: gives the button the focus now, and once more when the side menu has finished moving, because that takes the focus
     * for itself. Not when the user has pressed a key meanwhile.
     */
    private fun takeFocus(button: Button) {
        val startMs = SystemClock.uptimeMillis()
        val take = Runnable {
            val lastKeyMs = (activity as? BrowseActivity)?.lastKeyMs ?: 0
            if (isAdded && lastKeyMs <= startMs && view?.hasFocus() != true) {
                button.requestFocus()
            }
        }
        button.post(take)
        button.postDelayed(take, MENU_MOVES_MS)
    }

    /** YouNew: a glass button with the letters of the app. */
    private fun makeGlass(button: Button) {
        val density = resources.displayMetrics.density
        button.setBackgroundResource(R.drawable.empty_state_button)
        button.isAllCaps = false
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        button.typeface = AppLook.typeface(button.context, true)
        button.setPadding((28 * density).toInt(), (10 * density).toInt(), (28 * density).toInt(), (10 * density).toInt())
        button.setTextColor(ContextCompat.getColor(button.context, R.color.yn_text_strong))
    }

    /** YouNew: the second button beside the first one, when this page has one ("Open Wi-Fi settings" and "Try again"). */
    private fun showSecondButton(first: Button, dialogData: ErrorFragmentData) {
        val second = view?.findViewById<Button>(R.id.button_second) ?: return
        second.visibility = if (dialogData.secondActionText != null) View.VISIBLE else View.GONE
        if (dialogData.secondActionText == null) {
            return
        }

        second.text = dialogData.secondActionText
        second.setOnClickListener { dialogData.onSecondAction() }
        second.isFocusableInTouchMode = true
        ViewUtil.enableSingleClick(second)
        makeGlass(second)

        // Left and Right between the two: the page of the sections sends Right back to the first button by itself
        val isRtl = first.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val toSecond = if (isRtl) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val toFirst = if (isRtl) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        first.setOnKeyListener { _, key, event -> key == toSecond && (event.action != KeyEvent.ACTION_DOWN || second.requestFocus()) }
        second.setOnKeyListener { _, key, event ->
            // Up and Down stay here, as on the first button (see its nextFocus... in the layout)
            key == KeyEvent.KEYCODE_DPAD_DOWN || key == toSecond ||
                    (key == toFirst && (event.action != KeyEvent.ACTION_DOWN || first.requestFocus()))
        }
    }

    /** The first line of a message is its title (bold, larger, white); the rest is the softer text under it. */
    private fun styledMessage(message: String?): CharSequence {
        if (message == null) {
            return ""
        }

        val cut = message.indexOf('\n')
        if (cut <= 0 || cut >= message.length - 1) {
            return message
        }

        val context = activity ?: return message
        val text = SpannableStringBuilder(message)
        text.setSpan(StyleSpan(Typeface.BOLD), 0, cut, 0)
        text.setSpan(RelativeSizeSpan(1.35f), 0, cut, 0)
        text.setSpan(ForegroundColorSpan(ContextCompat.getColor(context, R.color.yn_text_strong)), 0, cut, 0)
        text.setSpan(ForegroundColorSpan(ContextCompat.getColor(context, R.color.yn_text_soft)), cut, message.length, 0)
        return text
    }

    override fun getMainFragmentAdapter(): MainFragmentAdapter<Fragment> = mMainFragmentAdapter

    companion object {
        private const val TRANSLUCENT = true
        private const val TIMER_DELAY = 1000
        private const val MENU_MOVES_MS = 700L
        // Override style value 'lb_error_message_max_lines'
        private const val NORMAL_MAX_LINES = 7
        private const val EXPANDED_MAX_LINES = 15
    }
}
