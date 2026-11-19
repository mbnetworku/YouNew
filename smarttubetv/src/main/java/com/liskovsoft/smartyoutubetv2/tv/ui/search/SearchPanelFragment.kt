package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection

/**
 * YouNew: Search inside the Home screen. The Search entry of the sidebar shows this panel to the right of the
 * sidebar (like YouTube TV): the query, the suggestions list and a compact keyboard. The search itself (the list
 * of results) opens with the normal search screen.
 */
class SearchPanelFragment : Fragment(), BrowseSupportFragment.MainFragmentAdapterProvider, SettingsSection {
    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter<Fragment>(this)
    private var panel: SearchPanelView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = FrameLayout(requireContext())
        // start below the top bar (logo and topic buttons)
        root.setPadding(0, (64 * resources.displayMetrics.density).toInt(), 0, 0)

        val newPanel = SearchPanelView(requireContext())
        panel = newPanel
        root.addView(newPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyViewCreated(mainFragmentAdapter)
    }

    override fun onDestroyView() {
        panel?.release()
        panel = null
        super.onDestroyView()
    }

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<Fragment> = mainFragmentAdapter

    override fun update(items: SettingsGroup?) {
        // NOP
    }

    override fun clear() {
        // NOP
    }

    override fun isEmpty(): Boolean = false
}
