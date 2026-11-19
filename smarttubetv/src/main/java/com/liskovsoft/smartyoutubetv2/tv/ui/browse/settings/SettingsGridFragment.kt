package com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.FocusHighlight
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import androidx.leanback.widget.VerticalGridPresenter
import androidx.leanback.widget.VerticalGridView
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.SettingsCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.GridFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.settings.SettingsScreenActivity

open class SettingsGridFragment : GridFragment(), SettingsSection {
    private var mSettingsAdapter: ArrayObjectAdapter? = null
    private var mMainPresenter: BrowsePresenter? = null
    private var mBackgroundManager: UriBackgroundManager? = null
    private val mPendingUpdates: MutableList<SettingsGroup?> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mMainPresenter = BrowsePresenter.instance(context)
        mBackgroundManager = (activity as LeanbackActivity).backgroundManager

        setupAdapter()
        setupEventListeners()
        applyPendingUpdates()

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // YouNew: a short list - keep it at the top instead of scrolling the selected row to a fixed spot
        val grid: VerticalGridView? = browseGrid
        if (grid != null) {
            grid.itemAlignmentOffset = 0
            grid.itemAlignmentOffsetPercent = VerticalGridView.ITEM_ALIGN_OFFSET_PERCENT_DISABLED // align the row top, not its middle
            grid.setVerticalSpacing(0)
            // start below the top bar (search pill and logo).
            // No bottom padding, so all 9 categories fit on the screen (otherwise the top row was cut in half when scrolling)
            view.setPadding(view.paddingLeft, (96 * resources.displayMetrics.density).toInt(), view.paddingRight, 0)
            grid.setPadding(grid.paddingLeft, 0, grid.paddingRight, 0)
            grid.clipToPadding = false
            grid.windowAlignment = VerticalGridView.WINDOW_ALIGN_BOTH_EDGE
            grid.windowAlignmentOffset = 0
            grid.windowAlignmentOffsetPercent = VerticalGridView.WINDOW_ALIGN_OFFSET_PERCENT_DISABLED
        }
    }

    override fun showOrHideTitle() {
        // NOP. Always show Browse fragment title
    }

    private fun applyPendingUpdates() {
        for (group in mPendingUpdates) {
            update(group)
        }

        mPendingUpdates.clear()
    }

    private fun setupEventListeners() {
        setOnItemViewClickedListener(ItemViewClickedListener())
    }

    private fun setupAdapter() {
        val presenter = VerticalGridPresenter(FocusHighlight.ZOOM_FACTOR_NONE, false) // YouNew: one plain list, no zoom
        presenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))
        presenter.numberOfColumns = 1 // YouNew: category list down the left side
        setGridPresenter(presenter)

        if (mSettingsAdapter == null) {
            val cardPresenter = SettingsCardPresenter()
            val adapter = ArrayObjectAdapter(cardPresenter)
            mSettingsAdapter = adapter
            setAdapter(adapter)
        }
    }

    override fun clear() {
        mSettingsAdapter?.clear()
    }

    override fun isEmpty(): Boolean {
        val adapter = mSettingsAdapter ?: return mPendingUpdates.isEmpty()

        return adapter.size() == 0
    }

    override fun update(items: SettingsGroup?) {
        val adapter = mSettingsAdapter
        if (adapter == null) {
            mPendingUpdates.add(items)
            return
        }

        // Always clear (continuation not supported)
        clear()

        if (items != null) {
            for (item in items.items.orEmpty()) {
                adapter.add(item)
            }
        }
    }

    /** YouNew: the Settings screen shows all pages on the left and the chosen page's options on the right. */
    private fun openSettingsScreen(item: SettingsItem) {
        val context = context ?: return

        val intent = Intent(context, SettingsScreenActivity::class.java)
        intent.putExtra(SettingsScreenActivity.EXTRA_PAGE, Math.max(0, mSettingsAdapter?.indexOf(item) ?: 0))
        startActivity(intent)
    }

    private fun getMainUIData(): MainUIData = MainUIData.instance(context)

    private fun getGeneralData(): GeneralData = GeneralData.instance(context)

    private inner class ItemViewClickedListener : OnItemViewClickedListener {
        override fun onItemClicked(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                   rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is SettingsItem) {
                val password = getGeneralData().settingsPassword

                if (password == null) {
                    openSettingsScreen(item)
                } else {
                    SimpleEditDialog.showPassword(
                        context,
                        requireContext().getString(R.string.enter_settings_password),
                        null
                    ) { newValue ->
                        if (Utils.passwordMatch(password, newValue)) {
                            openSettingsScreen(item)
                            true
                        } else {
                            false
                        }
                    }
                }

                // Close PIP inside Settings section
                //if (PlaybackPresenter.instance(getContext()).isInPipMode()) {
                //    PlaybackPresenter.instance(getContext()).forceFinish();
                //}
            } else {
                Toast.makeText(context, item.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
