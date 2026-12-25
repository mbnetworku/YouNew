package com.liskovsoft.smartyoutubetv2.tv.ui.signin

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import com.liskovsoft.sharedutils.mylogger.Log

/**
 * YouNew: shows Google's page in the browser of the device (Chrome and others), as a window over the app. The browser
 * knows the account that is signed in there, so often nothing has to be typed.
 * This screen itself is empty. It lies under the browser's window, only to take it away when the sign-in is done.
 */
class SignInBrowserActivity : Activity() {
    private var isBrowserOpened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null || !open(intent)) {
            finish()
        }
    }

    /** The browser's window was closed by the user: back to the sign-in screen, which is still waiting. */
    override fun onResume() {
        super.onResume()

        if (isBrowserOpened) {
            finish()
            startActivity(Intent(this, SignInActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        isBrowserOpened = true
    }

    /** Signed in: Android already took the browser's window away (see close). */
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        isBrowserOpened = false
        finish()
    }

    /** Opens the page in the browser. False if that isn't possible. */
    private fun open(intent: Intent?): Boolean {
        val url = intent?.dataString ?: return false
        val browser = findBrowser(this) ?: return false

        return try {
            val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
            tab.intent.setPackage(browser)
            tab.launchUrl(this, Uri.parse(url))
            sIsOpen = true
            true
        } catch (e: RuntimeException) { // the browser was removed or doesn't let other apps in
            Log.e(TAG, "Browser error: %s", e.message)
            false
        }
    }

    override fun onDestroy() {
        sIsOpen = false
        super.onDestroy()
    }

    companion object {
        private val TAG = SignInBrowserActivity::class.java.simpleName
        private const val CHROME = "com.android.chrome"
        private var sIsOpen = false

        /** The browser that can show a page over the app: the user's own choice, or Chrome (null: this device has none, like most TVs). */
        @JvmStatic
        fun findBrowser(context: Context): String? {
            val manager = context.packageManager

            return try {
                val able = manager.queryIntentServices(Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION), 0)
                    .map { it.serviceInfo.packageName }
                val chosen = manager.resolveActivity(Intent(Intent.ACTION_VIEW, Uri.parse("http://")), 0)?.activityInfo?.packageName

                able.firstOrNull { it == chosen } ?: able.firstOrNull { it == CHROME } ?: able.firstOrNull()
            } catch (e: RuntimeException) {
                null
            }
        }

        /** The name of that browser, such as Chrome. */
        @JvmStatic
        fun browserName(context: Context): String? {
            val browser = findBrowser(context) ?: return null

            return try {
                val manager = context.packageManager
                manager.getApplicationLabel(manager.getApplicationInfo(browser, 0)).toString()
            } catch (e: Exception) {
                null
            }
        }

        @JvmStatic
        fun show(context: Context, url: String) {
            context.startActivity(Intent(context, SignInBrowserActivity::class.java)
                .setData(Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        /** Takes the browser's window away and comes back to the app. */
        @JvmStatic
        fun close(context: Context) {
            if (sIsOpen) {
                context.startActivity(Intent(context, SignInBrowserActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
        }
    }
}
