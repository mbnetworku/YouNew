package com.liskovsoft.smartyoutubetv2.tv.ui.browse

import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.widget.Row
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.Section
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultiVideoGridFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.ShortsGridFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoRowsFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.search.SearchPanelFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.settings.SettingsPanelFragment

open class BrowseSectionFragmentFactory @JvmOverloads constructor(
    private val mOnSectionLeft: Runnable? = null,
    private val mSectionSelectedListener: OnSectionSelectedListener? = null
) : BrowseSupportFragment.FragmentFactory<Fragment>() {
    private var mCurrentFragment: Fragment? = null
    private var mFragmentType = BrowseSection.TYPE_GRID
    private var mSelectedItemIndex = -1
    private var mSelectedItem: Video? = null
    private var mOnSectionSelected: Runnable? = null

    /** YouNew: the kind of the open section (BrowseSection.TYPE_...). */
    fun getCurrentType(): Int = mFragmentType

    fun interface OnSectionSelectedListener {
        fun onSectionSelected(row: Row)
    }

    /**
     * Called each time when header is changed.<br/>
     * So, no need to clear state.
     */
    override fun createFragment(rowObj: Any?): Fragment {
        Log.d(TAG, "Creating PageRow fragment")

        val row = rowObj as Row

        val header = row.headerItem

        if (header is SectionHeaderItem) {
            mFragmentType = header.getType()
        }

        val fragment: Fragment? = when (mFragmentType) {
            BrowseSection.TYPE_ROW -> VideoRowsFragment()
            BrowseSection.TYPE_GRID -> VideoGridFragment()
            BrowseSection.TYPE_SHORTS_GRID -> ShortsGridFragment()
            BrowseSection.TYPE_SETTINGS_GRID -> SettingsPanelFragment() // YouNew: Settings inside the Home screen
            BrowseSection.TYPE_SEARCH_PANEL -> SearchPanelFragment() // YouNew: Search inside the Home screen
            BrowseSection.TYPE_MULTI_GRID -> MultiVideoGridFragment()
            BrowseSection.TYPE_ERROR -> ErrorDialogFragment((header as SectionHeaderItem).getSection().data as ErrorFragmentData?)
            else -> null
        }

        if (fragment != null) {
            mOnSectionLeft?.run() // YouNew: before the next page is there, or it could get the videos of this one
            mCurrentFragment = fragment

            runListeners(row)

            setCurrentFragmentItemIndex(mSelectedItemIndex)
            selectCurrentFragmentItem(mSelectedItem)

            return fragment
        }

        throw IllegalArgumentException(String.format("Invalid row %s", rowObj))
    }

    fun updateCurrentFragment(group: SettingsGroup?) {
        if (group == null) {
            return
        }

        val current = mCurrentFragment
        if (current == null) {
            Log.e(TAG, "Page row fragment not initialized for group: " + group.title)
            return
        }

        if (current is SettingsSection) {
            current.update(group)
        } else {
            Log.e(TAG, "updateFragment: Page group fragment has incompatible type: " + current.javaClass.simpleName)
        }
    }

    fun updateCurrentFragment(group: VideoGroup?) {
        if (group == null) {
            return
        }

        val current = mCurrentFragment
        if (current == null) {
            Log.e(TAG, "Page row fragment not initialized for group: " + group.title)
            return
        }

        updateVideoFragment(current, group)
    }

    fun clearCurrentFragment() {
        mCurrentFragment?.let { clearFragment(it) }
    }

    fun isEmpty(): Boolean {
        val current = mCurrentFragment
        return if (current is Section) current.isEmpty() else false
    }

    fun getCurrentFragment(): Fragment? = mCurrentFragment

    fun cleanup() {
        Utils.removeCallbacks(mOnSectionSelected)
        mCurrentFragment = null
        mOnSectionSelected = null
    }

    fun getCurrentFragmentItemIndex(): Int {
        val current = mCurrentFragment
        return if (current is VideoSection) current.getPosition() else -1
    }

    fun setCurrentFragmentItemIndex(index: Int) {
        if (index < 0) {
            return
        }

        mSelectedItemIndex = index
        mSelectedItem = null

        val current = mCurrentFragment
        if (current is VideoSection) {
            current.setPosition(index)
            mSelectedItemIndex = -1
        }
    }

    fun selectCurrentFragmentItem(item: Video?) {
        if (item == null) {
            return
        }

        mSelectedItem = item
        mSelectedItemIndex = -1

        val current = mCurrentFragment
        if (current is VideoSection) {
            current.selectItem(item)
            mSelectedItem = null
        }
    }

    private fun updateVideoFragment(fragment: Fragment, group: VideoGroup) {
        if (fragment is VideoSection) {
            fragment.update(group)
        } else {
            Log.e(TAG, "updateFragment: Page group fragment has incompatible type: " + fragment.javaClass.simpleName)
        }
    }

    private fun clearFragment(fragment: Fragment) {
        if (fragment is Section) {
            fragment.clear()
        } else {
            Log.e(TAG, "clearFragment: Page group fragment has incompatible type: " + fragment.javaClass.simpleName)
        }
    }

    private fun runListeners(row: Row) {
        Utils.removeCallbacks(mOnSectionSelected)

        // give a chance to clear pending updates
        val onSectionSelected = Runnable {
            mSectionSelectedListener?.onSectionSelected(row)
        }
        mOnSectionSelected = onSectionSelected

        // Wait till the main fragment changed
        Utils.postDelayed(onSectionSelected, 100)
    }

    companion object {
        private val TAG = BrowseSectionFragmentFactory::class.java.simpleName
    }
}
