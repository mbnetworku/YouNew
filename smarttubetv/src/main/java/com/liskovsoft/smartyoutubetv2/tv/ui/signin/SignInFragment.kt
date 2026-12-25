package com.liskovsoft.smartyoutubetv2.tv.ui.signin

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import java.util.EnumMap

/**
 * YouNew: one sign-in screen (before: a Leanback guided step with a tiny QR and three odd buttons).
 * Left: the QR code and the code. Right: rounded buttons. "Type your email and password" shows Google's own page INSIDE
 * this screen (a layer over the card, with a Back button and a pointer for the remote). If the device has a browser
 * such as Chrome, a button opens the page there, with the account that is already signed in.
 * The app never sees the password: it is typed on Google's page.
 */
open class SignInFragment : Fragment(), SignInView {
    private var mSignInPresenter: SignInPresenter? = null
    private var mUserCode: String? = null
    private var mSignInUrl: String? = null
    private var mFullSignInUrl: String? = null

    private var mCodeView: TextView? = null
    private var mHintView: TextView? = null
    private var mQrView: ImageView? = null
    private var mWebLayer: WebPointerLayout? = null
    private var mWebProgress: View? = null
    private var mWebHolder: FrameLayout? = null
    private var mWebView: WebView? = null
    private var mSignInButton: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mSignInPresenter = SignInPresenter.instance(context)
        mSignInPresenter?.setView(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val context = requireContext()
        val root = FrameLayout(context)
        root.setBackgroundColor(ContextCompat.getColor(context, R.color.yn_signin_back))

        val scroll = ScrollView(context)
        scroll.isFillViewport = true
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))

        val center = FrameLayout(context)
        scroll.addView(center, ViewGroup.LayoutParams(-1, -1))

        val wide = resources.configuration.screenWidthDp >= 600

        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.background = round(ContextCompat.getColor(context, R.color.yn_signin_card), 28)
        card.setPadding(dp(28), dp(24), dp(28), dp(24))
        val cardLp = FrameLayout.LayoutParams(if (wide) dp(820) else -1, -2, Gravity.CENTER)
        cardLp.setMargins(dp(16), dp(16), dp(16), dp(16))
        center.addView(card, cardLp)

        val title = text(getString(R.string.younew_signin_title), 26, ContextCompat.getColor(context, R.color.yn_text_strong), true)
        card.addView(title)
        val subtitle = text(getString(R.string.younew_signin_subtitle), 16, ContextCompat.getColor(context, R.color.yn_signin_soft), false)
        subtitle.setPadding(0, dp(4), 0, dp(18))
        card.addView(subtitle)

        val body = LinearLayout(context)
        body.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        card.addView(body, LinearLayout.LayoutParams(-1, -2))

        // Left: QR + code
        val left = LinearLayout(context)
        left.orientation = LinearLayout.VERTICAL
        left.gravity = Gravity.CENTER_HORIZONTAL
        body.addView(left, if (wide) LinearLayout.LayoutParams(dp(250), -2) else LinearLayout.LayoutParams(-1, -2))

        val qrFrame = FrameLayout(context)
        qrFrame.background = round(Color.WHITE, 20)
        qrFrame.setPadding(dp(8), dp(8), dp(8), dp(8))
        val qrView = ImageView(context)
        qrView.scaleType = ImageView.ScaleType.FIT_CENTER
        mQrView = qrView
        qrFrame.addView(qrView, FrameLayout.LayoutParams(dp(QR_SIZE_DP), dp(QR_SIZE_DP)))
        left.addView(qrFrame, LinearLayout.LayoutParams(-2, -2))

        val codeView = text(getString(R.string.signin_view_title), 24, ContextCompat.getColor(context, R.color.yn_text_strong), true)
        codeView.gravity = Gravity.CENTER
        codeView.letterSpacing = 0.08f
        codeView.setPadding(0, dp(14), 0, dp(2))
        mCodeView = codeView
        left.addView(codeView, LinearLayout.LayoutParams(-1, -2))

        val hintView = text("", 14, ContextCompat.getColor(context, R.color.yn_signin_soft), false)
        hintView.gravity = Gravity.CENTER
        mHintView = hintView
        left.addView(hintView, LinearLayout.LayoutParams(-1, -2))

        // Right: buttons
        val right = LinearLayout(context)
        right.orientation = LinearLayout.VERTICAL
        val rightLp = if (wide) LinearLayout.LayoutParams(0, -2, 1f) else LinearLayout.LayoutParams(-1, -2)
        if (wide) {
            rightLp.leftMargin = dp(28)
        } else {
            rightLp.topMargin = dp(20)
        }
        body.addView(right, rightLp)

        val fastest = text(getString(R.string.younew_signin_fastest), 18, ContextCompat.getColor(context, R.color.yn_text_strong), true)
        right.addView(fastest)
        val steps = text(getString(R.string.younew_signin_steps), 16, ContextCompat.getColor(context, R.color.yn_signin_steps), false)
        steps.setLineSpacing(0f, 1.15f)
        steps.setPadding(0, 0, 0, dp(16))
        right.addView(steps)

        // A browser on this device often knows the account already, so its button comes first. Most TVs have none.
        val browserName = SignInBrowserActivity.browserName(context)
        val hereButton = button(getString(R.string.younew_sign_in_here), getString(R.string.younew_sign_in_here_desc), browserName == null) { showWebLayer() }
        val signInButton = if (browserName == null) hereButton else
            button(getString(R.string.younew_sign_in_browser, browserName), getString(R.string.younew_sign_in_browser_desc), true) { openBrowser() }
        mSignInButton = signInButton
        right.addView(signInButton, buttonLp())
        if (signInButton !== hereButton) {
            right.addView(hereButton, buttonLp())
        }
        right.addView(button(getString(R.string.signin_view_action_text), null, false) { mSignInPresenter?.onActionClicked() }, buttonLp())

        // Google's page, inside this screen
        val webLayer = WebPointerLayout(context)
        webLayer.setBackgroundColor(ContextCompat.getColor(context, R.color.yn_signin_back))
        webLayer.visibility = View.GONE
        webLayer.isClickable = true // swallow touches so the card below does not react
        mWebLayer = webLayer
        val webColumn = LinearLayout(context)
        webColumn.orientation = LinearLayout.VERTICAL
        val bar = LinearLayout(context)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(12), dp(10), dp(12), dp(10))
        val back = button(getString(R.string.younew_sign_in_back), null, false) { hideWebLayer() }
        bar.addView(back, LinearLayout.LayoutParams(dp(150), dp(48)))
        val barTitle = text(getString(R.string.younew_sign_in_google_page), 16, ContextCompat.getColor(context, R.color.yn_signin_steps), false)
        barTitle.setPaddingRelative(dp(16), 0, 0, 0)
        bar.addView(barTitle, LinearLayout.LayoutParams(0, -2, 1f))
        val progress = ProgressBar(context)
        mWebProgress = progress
        bar.addView(progress, LinearLayout.LayoutParams(dp(28), dp(28)))
        webColumn.addView(bar, LinearLayout.LayoutParams(-1, -2))
        val webHolder = FrameLayout(context)
        webHolder.background = round(ContextCompat.getColor(context, R.color.yn_signin_card), 18)
        webHolder.clipToOutline = true // the page gets the round corners too
        mWebHolder = webHolder
        val holderLp = LinearLayout.LayoutParams(-1, 0, 1f)
        holderLp.setMargins(dp(12), 0, dp(12), dp(12))
        webColumn.addView(webHolder, holderLp)
        webLayer.addView(webColumn, FrameLayout.LayoutParams(-1, -1))
        root.addView(webLayer, FrameLayout.LayoutParams(-1, -1))

        render()
        signInButton.requestFocus()
        return root
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mSignInPresenter?.onViewInitialized()
    }

    override fun onDestroyView() {
        destroyWebView()
        mCodeView = null
        mHintView = null
        mQrView = null
        mWebLayer = null
        mWebProgress = null
        mWebHolder = null
        mSignInButton = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        super.onDestroy()
        mSignInPresenter?.onViewDestroyed()
    }

    /** Back key: closes Google's page first (goes back inside it when it can), then lets the screen close. */
    fun onBack(): Boolean {
        if (mWebLayer?.visibility == View.VISIBLE) {
            val webView = mWebView
            if (webView != null && webView.canGoBack()) {
                webView.goBack()
            } else {
                hideWebLayer()
            }
            return true
        }
        return false
    }

    override fun showCode(userCode: String?, signInUrl: String?) {
        showCode(userCode, signInUrl, null)
    }

    override fun showCode(userCode: String?, signInUrl: String?, fullSignInUrl: String?) {
        if (TextUtils.isEmpty(userCode)) {
            return
        }

        val isNewCode = mUserCode != null && mUserCode != userCode && !TextUtils.isEmpty(fullSignInUrl)

        mUserCode = userCode
        mSignInUrl = signInUrl
        mFullSignInUrl = fullSignInUrl ?: signInUrl
        render()

        if (isNewCode && mWebLayer?.visibility == View.VISIBLE) {
            mWebView?.loadUrl(fullSignInUrl!!) // the page still has the old code, which no longer works
        }
    }

    override fun close() {
        destroyWebView()
        activity?.let { SignInBrowserActivity.close(it) }
        activity?.finish()
    }

    private fun render() {
        val codeView = mCodeView ?: return
        if (context == null) {
            return
        }

        if (TextUtils.isEmpty(mUserCode)) {
            return
        }

        codeView.text = mUserCode

        // The QR code is drawn on the box (no outside web site), black on white so a phone reads it from the sofa
        val size = dp(QR_SIZE_DP)
        val fullUrl = mFullSignInUrl
        val qr = if (fullUrl == null || TextUtils.isEmpty(fullUrl)) null else createQrCode(fullUrl, size)
        if (qr != null) {
            mQrView?.setImageBitmap(qr)
        } else {
            mQrView?.setImageDrawable(null)
        }

        // An error message is shown as the "code": then there is no address to show
        mHintView?.text = if (TextUtils.isEmpty(mSignInUrl)) "" else getString(R.string.younew_signin_qr_hint, mSignInUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showWebLayer() {
        val activity = activity
        val webLayer = mWebLayer
        val fullUrl = mFullSignInUrl
        if (activity == null || webLayer == null || fullUrl == null || TextUtils.isEmpty(fullUrl)) {
            MessageHelpers.showMessage(context, R.string.signin_view_title)
            return
        }

        if (!Utils.isWebViewAvailable(context)) {
            MessageHelpers.showLongMessage(context, R.string.younew_no_webview)
            return
        }

        destroyWebView()
        val webView = try {
            WebView(activity)
        } catch (e: RuntimeException) { // No WebView on this box
            Log.e(TAG, "WebView error: $e")
            MessageHelpers.showLongMessage(context, R.string.younew_no_webview)
            return
        }
        mWebView = webView

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webViewClient = PageWatcher() // keep every page inside this screen
        webView.setBackgroundColor(ContextCompat.getColor(webView.context, R.color.yn_signin_card))
        webView.loadUrl(fullUrl)

        mWebHolder?.addView(webView, FrameLayout.LayoutParams(-1, -1))
        webLayer.page = webView
        webLayer.startAt(0.635f, 0.905f) // on "Continue" of Google's first page
        webLayer.alpha = 0f
        webLayer.visibility = View.VISIBLE
        webLayer.animate().alpha(1f).setDuration(180).start()
        webView.requestFocus()
    }

    private fun hideWebLayer() {
        destroyWebView()
        mWebLayer?.visibility = View.GONE
        mSignInButton?.requestFocus()
    }

    private fun destroyWebView() {
        val webView = mWebView ?: return
        try {
            mWebHolder?.removeView(webView)
            webView.destroy()
        } catch (e: RuntimeException) {
            // already gone
        }
        mWebView = null
    }

    /** Google's page in the browser of this device, as a window over the app. */
    private fun openBrowser() {
        val context = context ?: return
        val url = mFullSignInUrl
        if (url == null || TextUtils.isEmpty(url)) {
            MessageHelpers.showMessage(context, R.string.signin_view_title)
            return
        }

        SignInBrowserActivity.show(context, url)
    }

    /** Google decides itself where its page may be used. If it says no to this screen, the phone is the way to go. */
    private fun onRefused() {
        val webLayer = mWebLayer ?: return
        webLayer.post {
            if (mWebLayer != null && webLayer.visibility == View.VISIBLE) {
                hideWebLayer()
                MessageHelpers.showLongMessage(context, R.string.younew_signin_refused)
            }
        }
    }

    /** Looks only at the address of the page: is it still loading, and did Google refuse to show it here. */
    private inner class PageWatcher : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            mWebProgress?.visibility = View.VISIBLE
            checkRefused(url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            mWebProgress?.visibility = View.INVISIBLE
        }

        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
            checkRefused(url)
        }

        private fun checkRefused(url: String?) {
            if (url != null && (url.contains("/signin/rejected") || url.contains("disallowed_useragent"))) {
                onRefused()
            }
        }
    }

    // ---- small view helpers ----

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun round(color: Int, radiusDp: Int): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(radiusDp).toFloat()
        return d
    }

    private fun text(value: String, sp: Int, color: Int, bold: Boolean): TextView {
        val tv = TextView(requireContext())
        tv.text = value
        tv.textSize = sp.toFloat()
        tv.setTextColor(color)
        if (bold) {
            tv.typeface = AppLook.typeface(tv.context, true)
        }
        return tv
    }

    private fun buttonLp(): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.topMargin = dp(10)
        return lp
    }

    /** A rounded button that works with remote (focus ring), mouse (hover) and finger (press). */
    private fun button(label: String, description: String?, primary: Boolean, listener: View.OnClickListener): TextView {
        val b = TextView(requireContext())
        b.text = if (description == null) label else label + "\n" + description
        if (description != null) {
            val s = SpannableString(b.text)
            s.setSpan(StyleSpan(Typeface.BOLD), 0, label.length, 0)
            s.setSpan(RelativeSizeSpan(1.15f), 0, label.length, 0)
            s.setSpan(ForegroundColorSpan(if (primary) Color.WHITE else ContextCompat.getColor(b.context, R.color.yn_signin_text)), 0, label.length, 0)
            s.setSpan(ForegroundColorSpan(if (primary) 0xFFFFDDE2.toInt() else ContextCompat.getColor(b.context, R.color.yn_signin_muted)), label.length, s.length, 0)
            b.text = s
        } else {
            b.typeface = AppLook.typeface(b.context, true)
        }
        b.textSize = 15f
        b.setTextColor(if (primary) Color.WHITE else ContextCompat.getColor(b.context, R.color.yn_text_strong))
        b.gravity = Gravity.CENTER_VERTICAL
        b.minHeight = dp(56)
        b.setPadding(dp(22), dp(10), dp(22), dp(10))
        b.isFocusable = true
        b.isClickable = true

        if (!primary) { // a glass button like everywhere else; only the main one is red
            b.setBackgroundResource(R.drawable.younew_glass_button_states)
            b.setOnClickListener(listener)
            return b
        }

        val normal = round(ACCENT, 28)
        val lit = round(0xFFFF4D66.toInt(), 28)
        lit.setStroke(dp(3), ContextCompat.getColor(b.context, R.color.yn_ring)) // focus ring like the rest of the app
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_focused), lit)
        states.addState(intArrayOf(android.R.attr.state_hovered), lit)
        states.addState(intArrayOf(android.R.attr.state_pressed), lit)
        states.addState(intArrayOf(), normal)
        b.background = states

        b.setOnClickListener(listener)
        return b
    }

    companion object {
        private val TAG = SignInFragment::class.java.simpleName
        private const val QR_SIZE_DP = 220
        private const val ACCENT = 0xFFE5334B.toInt()

        private fun createQrCode(text: String, size: Int): Bitmap? {
            return try {
                val hints: MutableMap<EncodeHintType, Any> = EnumMap(EncodeHintType::class.java)
                hints[EncodeHintType.MARGIN] = 1
                hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.M
                val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)

                val width = matrix.width
                val height = matrix.height
                val pixels = IntArray(width * height)
                for (y in 0 until height) {
                    val offset = y * width
                    for (x in 0 until width) {
                        pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                    }
                }

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
                bitmap
            } catch (e: WriterException) {
                Log.e(TAG, "QR code error: $e")
                null
            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "QR code error: $e")
                null
            } catch (e: OutOfMemoryError) {
                Log.e(TAG, "QR code error: $e")
                null
            }
        }
    }
}
