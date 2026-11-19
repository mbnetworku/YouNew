package com.liskovsoft.smartyoutubetv2.tv.ui.settings

import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the Settings panel on a screen of its own (used when it is opened with a page number, and as a
 * fallback). In the Home screen the panel is shown by SettingsPanelFragment, next to the sidebar.
 */
class SettingsScreenActivity : MotherActivity() {
    private var panel: SettingsPanelView? = null

    override fun initTheme() {
        setTheme(R.style.App_Theme_SettingsScreen)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // YouNew: no fade/grow transition: when two Settings screens were started one after the other the new window
        // could stay at alpha 0 (black screen, app alive) in the emulator test
        overridePendingTransition(0, 0)

        val pageGiven = intent.hasExtra(EXTRA_PAGE)
        val start = intent.getIntExtra(EXTRA_PAGE, 0)

        val newPanel = SettingsPanelView(this, SettingsPanelView.Host { finish() }, if (pageGiven) start else -1, pageGiven, true)
        panel = newPanel
        setContentView(newPanel)
    }

    override fun onBackPressed() {
        if (panel?.onBack() == true) {
            return
        }

        super.onBackPressed()
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_PAGE = "page"
    }
}
