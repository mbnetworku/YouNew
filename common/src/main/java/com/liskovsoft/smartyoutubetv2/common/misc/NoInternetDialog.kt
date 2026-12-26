package com.liskovsoft.smartyoutubetv2.common.misc

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.R

/**
 * YouNew: "No internet connection" in plain words, on a glass card in the middle of the screen, with a button to the Wi-Fi
 * settings and one to try again. When the device is online again, the card goes away and the page goes on by itself. Used in
 * the player, on the Search page and on a channel page; Home shows the same words as a page (NoInternetError).
 */
class NoInternetDialog private constructor(private val page: MotherActivity) : Dialog(page) {
    private lateinit var mText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(dp(32), dp(26), dp(32), dp(28))
        GlassDrawable.applyTo(card)

        val picture = ImageView(context)
        picture.setImageResource(R.drawable.younew_ic_no_internet)
        card.addView(picture, LinearLayout.LayoutParams(dp(48), dp(48)))

        val title = text(R.string.younew_no_internet_title, 21f, R.color.yn_text_strong, true)
        title.setPadding(0, dp(12), 0, dp(8))
        card.addView(title)

        mText = text(R.string.younew_no_internet_text, 15f, R.color.yn_text_soft, false)
        card.addView(mText)

        val buttons = LinearLayout(context)
        buttons.gravity = Gravity.CENTER
        buttons.setPadding(0, dp(22), 0, 0)
        val settings = button(R.string.younew_open_wifi) { InternetStatus.openSettings(page) }
        buttons.addView(settings)
        val again = button(R.string.younew_try_again) { tryAgain() }
        val lp = LinearLayout.LayoutParams(-2, -2)
        lp.marginStart = dp(12)
        buttons.addView(again, lp)
        card.addView(buttons)

        val root = FrameLayout(context)
        root.addView(card, FrameLayout.LayoutParams(dp(480), -2, Gravity.CENTER))
        setContentView(root)

        window?.let {
            it.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            it.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            it.setGravity(Gravity.CENTER)
            it.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            it.setDimAmount(0.45f)
            it.decorView.systemUiVisibility = page.window.decorView.systemUiVisibility // the same full screen as the page
        }

        card.alpha = 0f
        card.animate().alpha(1f).setDuration(180).withEndAction { card.invalidate() }.start()
        settings.requestFocus()
    }

    /** "Try again": says so when there is still no connection at all. */
    private fun tryAgain() {
        if (InternetStatus.isMissing(context)) {
            mText.setText(R.string.younew_still_no_internet)
        } else {
            goOn()
        }
    }

    /** One line of text in the middle. */
    private fun text(textId: Int, size: Float, colorId: Int, bold: Boolean): TextView {
        val view = TextView(context)
        view.setText(textId)
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        view.setTextColor(ContextCompat.getColor(context, colorId))
        view.typeface = AppLook.typeface(context, bold)
        view.gravity = Gravity.CENTER
        return view
    }

    /** A glass button. */
    private fun button(textId: Int, onClick: () -> Unit): TextView {
        val view = text(textId, 16f, R.color.yn_text_strong, true)
        view.setBackgroundResource(R.drawable.younew_glass_button_states)
        view.setPadding(dp(24), dp(11), dp(24), dp(11))
        view.isFocusable = true
        view.isClickable = true
        view.setOnClickListener { onClick() }
        return view
    }

    /** dp to pixels. */
    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private var sDialog: NoInternetDialog? = null
        private var sRetry: Runnable? = null
        private val sWatch = InternetStatus.Watch { onBack() }

        /** Shows the card when this failed because the device is not online. Returns false when it was something else. */
        @JvmStatic
        fun showIfOffline(context: Context?, error: Throwable?, retry: Runnable): Boolean {
            if (!InternetStatus.isLikelyOffline(context, error)) {
                return false
            }
            show(retry)
            return true
        }

        /** Shows the card over the page in front. [retry] runs when the user asks for it or when the device is online again. */
        @JvmStatic
        fun show(retry: Runnable) {
            val page = MotherActivity.getPage()
            if (page == null || page.isFinishing) {
                return
            }

            sRetry = retry
            sWatch.start(page)
            if (sDialog?.isShowing == true && sDialog?.page === page) {
                return
            }

            close()
            sDialog = NoInternetDialog(page).also { it.show() }
        }

        /** The page is left, or plays again: nothing to wait for any more. */
        @JvmStatic
        fun stopWaiting() {
            sWatch.stop()
            sRetry = null
            close()
        }

        /** Online again: goes on, but only while the page is in front (not behind Android's settings). */
        private fun onBack() {
            val page = MotherActivity.getPage()
            if (page != null && (page.hasWindowFocus() || sDialog?.window?.decorView?.hasWindowFocus() == true)) {
                goOn()
            } else {
                sWatch.again()
            }
        }

        /** Closes the card and loads again. */
        private fun goOn() {
            val retry = sRetry
            stopWaiting()
            retry?.run()
        }

        /** Takes the card away. The page below may be gone already. */
        private fun close() {
            try {
                sDialog?.dismiss()
            } catch (e: IllegalArgumentException) {
                e.printStackTrace()
            }
            sDialog = null
        }
    }
}
