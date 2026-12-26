package com.liskovsoft.smartyoutubetv2.tv.ui.browse

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.leanback.widget.LateFocusMove
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

open class BrowseActivity : LeanbackActivity() {
    /** YouNew: whether a key of the remote was pressed since the screen was opened. */
    var isRemoteUsed = false
        private set
    /** YouNew: when the last key, click or touch came (time since the start of the device). */
    var lastKeyMs = 0L
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.fragment_main)
        } catch (e: NoClassDefFoundError) {
            // Failed resolution of: Landroidx/lifecycle/ViewTreeLifecycleOwner;
            MessageHelpers.showMessage(this, e.message)
        }
    }

    /** YouNew: remembers when the mouse or a finger was used the last time. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        lastKeyMs = SystemClock.uptimeMillis()

        return super.dispatchTouchEvent(event)
    }

    /** YouNew: an arrow key that comes while the list is still sliding is done a moment later (see LateFocusMove). */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        isRemoteUsed = true
        lastKeyMs = SystemClock.uptimeMillis()
        LateFocusMove.onKey(event)

        return super.dispatchKeyEvent(event)
    }

    /**
     * YouNew: one Back press leaves the app (back to your TV's home screen).
     * Before, the first Back from the videos only opened the sidebar and the second Back left.
     * Use Left to reach the sidebar.
     * Inside Settings the Back key first goes back step by step (options -> list of pages -> sidebar): before, it
     * closed the whole app from the middle of a setting.
     */
    override fun onBackPressed() {
        val fragment = supportFragmentManager.findFragmentById(R.id.main_frame)

        if (fragment is BrowseFragment) {
            if (fragment.onBackStep()) {
                return
            }

            finish()
            return
        }

        super.onBackPressed()
    }

    override fun initTheme() {
        val browseThemeResId = MainUIData.instance(this).colorScheme.browseThemeResId
        if (browseThemeResId > 0) {
            setTheme(browseThemeResId)
        }
        theme.applyStyle(R.style.YouNewHomePage, true) // YouNew: the rows reach under the glass side menu
    }
}
