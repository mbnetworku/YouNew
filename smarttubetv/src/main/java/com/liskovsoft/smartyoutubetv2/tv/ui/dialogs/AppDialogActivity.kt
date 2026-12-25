package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs

import android.content.pm.ActivityInfo
import android.os.Build.VERSION
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.fragment.app.Fragment
import com.liskovsoft.sharedutils.helpers.KeyHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.misc.GlobalKeyTranslator
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.misc.PlayerKeyTranslator
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity
import kotlin.math.abs

open class AppDialogActivity : MotherActivity() {
    private var fragment: AppDialogFragment? = null
    private var globalKeyTranslator: GlobalKeyTranslator? = null

    /**
     * YouNew: a tap or a mouse click on the dark area outside the dialog panel closes the dialog, like in every
     * phone app. Only a clean tap counts (finger down and up both outside the panel); anything on the panel
     * itself is handled as before. Dialogs without a panel (the notification type) are left alone.
     */
    private var outsideDownX = -1f
    private var outsideDownY = -1f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_app_settings)
        // Can't use getSupportFragmentManager because AppDialogFragment isn't subclass of androidx fragment
        @Suppress("DEPRECATION")
        fragment = fragmentManager.findFragmentById(R.id.app_settings_fragment) as AppDialogFragment?

        val translator = PlayerKeyTranslator(this)
        globalKeyTranslator = translator
        translator.apply()
    }

    /** YouNew: white above a white screen, dark above the player. */
    override fun isMenu(): Boolean = true

    override fun initTheme() {
        val settingsThemeResId = MainUIData.instance(this).colorScheme.settingsThemeResId
        if (settingsThemeResId > 0) {
            setTheme(settingsThemeResId)
        }
    }

    private fun setupActivity() {
        // Fix crash in AppSettingsActivity: "Only fullscreen opaque activities can request orientation"
        // Error happen only on Android O (api 26) when you set "portrait" orientation in manifest
        // So, to fix the problem, set orientation here instead of manifest
        if (VERSION.SDK_INT != 26) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val newEvent = globalKeyTranslator!!.translate(event) ?: return true // handled by an action
        return handleNavigation(newEvent) || super.dispatchKeyEvent(newEvent)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val fragment = fragment
        if (fragment != null && !fragment.isOverlay() && ev.pointerCount == 1) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    outsideDownX = if (isOutsidePanel(ev)) ev.rawX else -1f
                    outsideDownY = if (outsideDownX >= 0) ev.rawY else -1f
                }
                MotionEvent.ACTION_UP -> {
                    val density = resources.displayMetrics.density
                    val tapOutside = outsideDownX >= 0 && isOutsidePanel(ev) &&
                        abs(ev.rawX - outsideDownX) < 24 * density &&
                        abs(ev.rawY - outsideDownY) < 24 * density
                    outsideDownX = -1f
                    outsideDownY = -1f
                    if (tapOutside) {
                        finish()
                        return true
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    outsideDownX = -1f
                    outsideDownY = -1f
                }
            }
        }

        return super.dispatchTouchEvent(ev)
    }

    private fun isOutsidePanel(ev: MotionEvent): Boolean {
        val panel = fragment?.view?.findViewById<View>(R.id.settings_preference_fragment_container)

        if (panel == null || panel.visibility != View.VISIBLE || panel.width <= 0) {
            return false // no panel to measure against: never close by a tap
        }

        val place = IntArray(2)
        panel.getLocationOnScreen(place)
        val x = ev.rawX
        val y = ev.rawY

        return x < place[0] || x > place[0] + panel.width || y < place[1] || y > place[1] + panel.height
    }

    private fun handleNavigation(event: KeyEvent?): Boolean {
        if (event == null) {
            return false
        }

        val fragment = fragment!!

        // Toggle dialog
        if (!fragment.isOverlay() && (KeyHelpers.isLeftRightKey(event.keyCode) || KeyHelpers.isMenuKey(event.keyCode))) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                finish()
            }
            return true
        }

        // Notification dialog type. Imitate notification behavior.
        if (fragment.isOverlay() && (KeyHelpers.isNavigationKey(event.keyCode) || KeyHelpers.isMenuKey(event.keyCode))) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                finish()
            }
            val view = PlaybackPresenter.instance(this).getView()
            if (view is Fragment) {
                view.activity?.dispatchKeyEvent(event)
            }
            return true
        }

        return false
    }

    override fun finish() {
        // NOTE: Fragment's onDestroy/onDestroyView are not reliable way to catch dialog finish
        Log.d(TAG, "Dialog finish")
        val fragment = fragment
        if (fragment != null) { // fragment isn't created yet (expandable = true)
            // Fix touchscreen/mouse DPAD emulation on API 28+
            // The bug on API 28+ when using touchscreen/mouse to traverse nested dialog categories.
            // In this case the back gesture closes dialog instead of return to the previous category.
            if (isBackPressed && fragment.canGoBack()) {
                fragment.goBack()
                // No additional event like onResume is fired, so we should reset the state explicitly
                resetBackState()
                return
            }

            fragment.onFinish()
        }

        // Destroy dialog when BACK is pressed. NoHistory isn't reliable if combined with singleInstance
        finishReally()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()

        // Respect PIP mode
        val context = PlaybackPresenter.instance(this).getContext()
        if (ViewManager.instance(this).topView == PlaybackView::class.java && context is PlaybackActivity) {
            context.onUserLeaveHint()
        }

        finish()
    }

    private companion object {
        val TAG: String = AppDialogActivity::class.java.simpleName
    }
}
