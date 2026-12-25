package com.liskovsoft.smartyoutubetv2.tv.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection

/**
 * YouNew: Settings inside the Home screen. The Settings entry of the sidebar shows this panel to the right of
 * the sidebar (before, a click opened a list and then another screen on top of the app).
 * <br>
 * The panel draws the options itself (see SettingsPanelView); this fragment only fits it into the Home screen.
 * If the Settings are protected by a password, the panel appears after the password is typed.
 */
class SettingsPanelFragment : Fragment(), BrowseSupportFragment.MainFragmentAdapterProvider, SettingsSection {
    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter<Fragment>(this)
    private var root: FrameLayout? = null
    private var panel: SettingsPanelView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val context = requireContext()
        val newRoot = FrameLayout(context)
        root = newRoot
        // the top bar is hidden in Settings: only a small margin at the top
        newRoot.setPadding(0, (24 * resources.displayMetrics.density).toInt(), 0, 0)

        val password = GeneralData.instance(context).settingsPassword

        if (password == null) {
            showPanel()
        } else {
            SimpleEditDialog.showPassword(
                context,
                context.getString(R.string.enter_settings_password),
                null
            ) { newValue ->
                if (Utils.passwordMatch(password, newValue)) {
                    showPanel()
                    true
                } else {
                    false
                }
            }
        }

        return newRoot
    }

    private fun showPanel() {
        val root = root ?: return
        val context = context ?: return

        root.removeAllViews()
        val newPanel = SettingsPanelView(context, SettingsPanelView.Host { showSidebar() }, -1, false, false)
        panel = newPanel
        root.addView(newPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        SettingsPanelView.restorePlace(newPanel)
    }

    /**
     * YouNew: the Back key goes one step back inside the panel (from the options of a page to the list of pages).
     * Returns false when there is nothing more to go back to inside the panel.
     */
    fun onBack(): Boolean = panel?.onBack() == true

    /** The back arrow of the list of pages: go back to the sidebar. */
    private fun showSidebar() {
        (parentFragment as? BrowseFragment)?.showSidebar()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyViewCreated(mainFragmentAdapter)
    }

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<Fragment> = mainFragmentAdapter

    override fun update(items: SettingsGroup?) {
        // NOP: the panel builds its own pages
    }

    override fun clear() {
        // NOP
    }

    override fun isEmpty(): Boolean = false
}
