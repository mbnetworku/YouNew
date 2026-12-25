package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.leanback.widget.OnItemViewSelectedListener
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import androidx.leanback.widget.VerticalGridPresenter
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CardStock
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomVerticalGridPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.GridFragment
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class VideoGridFragment : GridFragment(), VideoSection {
    private var mGridAdapter: VideoGroupObjectAdapter? = null
    private val mPendingUpdates: MutableList<VideoGroup> = ArrayList()
    private var mBackgroundManager: UriBackgroundManager? = null
    private var mMainPresenter: VideoGroupPresenter? = null
    private lateinit var mCardPresenter: VideoCardPresenter
    private var mSelectedItemIndex = -1
    private var mSelectedItem: Video? = null
    private var mVideoGridScale = 0f
    private val mRestoreTask = Runnable { restorePosition() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val activity = activity ?: throw IllegalStateException("VideoGridFragment doesn't attached to the activity")

        mMainPresenter = getMainPresenter()
        mCardPresenter = if (isShorts()) ShortsCardPresenter() else VideoCardPresenter()
        mBackgroundManager = (activity as LeanbackActivity).backgroundManager
        mVideoGridScale = MainUIData.instance(activity).videoGridScale

        setupAdapter()
        setupEventListeners()
        applyPendingUpdates()

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        LinesAhead.attach(browseGrid)

        // YouNew: load the next videos also when the list is scrolled by touch or mouse (no focus change)
        ListEndWatcher.attach(browseGrid,
            if (isShorts()) ViewUtil.GRID_SCROLL_CONTINUE_NUM * 2 else ViewUtil.GRID_SCROLL_CONTINUE_NUM,
            { mGridAdapter },
            { item -> mMainPresenter?.onScrollEnd(item) })
    }

    override fun onDestroyView() {
        CardStock.takeFrom(browseGrid)
        super.onDestroyView()
    }

    protected open fun getMainPresenter(): VideoGroupPresenter = BrowsePresenter.instance(context)

    private fun setupEventListeners() {
        setOnItemViewClickedListener(ItemViewClickedListener())
        setOnItemViewSelectedListener(ItemViewSelectedListener())
        mCardPresenter.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
    }

    private fun applyPendingUpdates() {
        // prevent modification within update method
        val copyArray: List<VideoGroup> = ArrayList(mPendingUpdates)

        mPendingUpdates.clear()

        for (group in copyArray) {
            update(group)
        }
    }

    private fun setupAdapter() {
        val presenter: VerticalGridPresenter = CustomVerticalGridPresenter()
        presenter.numberOfColumns = GridFragmentHelper.getMaxColsNum(
            requireContext(), if (isShorts()) R.dimen.shorts_card_width else R.dimen.card_width, mVideoGridScale
        )
        presenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))
        setGridPresenter(presenter)

        if (mGridAdapter == null) {
            val adapter = VideoGroupObjectAdapter(mCardPresenter)
            mGridAdapter = adapter
            setAdapter(adapter)
        }
    }

    override fun getPosition(): Int = selectedPosition

    override fun setPosition(index: Int) {
        if (index < 0) {
            return
        }

        mSelectedItemIndex = index
        mSelectedItem = null

        val adapter = mGridAdapter
        if (adapter != null && index < adapter.size()) {
            selectedPosition = index
            mSelectedItemIndex = -1
        }
    }

    override fun selectItem(item: Video?) {
        if (item == null) {
            return
        }

        mSelectedItem = item
        mSelectedItemIndex = -1

        val adapter = mGridAdapter ?: return
        val index = adapter.indexOfAlt(item)

        if (index != -1) {
            selectedPosition = index
            mSelectedItem = null
        }
    }

    override fun update(group: VideoGroup?) {
        if (group == null) {
            return
        }

        val action = group.action

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && browseGrid?.isComputingLayout == true) {
            return
        }

        // Smooth remove animation
        if (action == VideoGroup.ACTION_REMOVE || action == VideoGroup.ACTION_REMOVE_AUTHOR) {
            updateInt(group)
            return
        }

        freeze(true)

        updateInt(group)

        freeze(false)
    }

    private fun updateInt(group: VideoGroup) {
        val adapter = mGridAdapter
        if (adapter == null) {
            mPendingUpdates.add(group)
            return
        }

        when (group.action) {
            VideoGroup.ACTION_REPLACE -> clear()
            VideoGroup.ACTION_REMOVE -> {
                adapter.remove(group)
                return
            }
            VideoGroup.ACTION_REMOVE_AUTHOR -> {
                adapter.removeAuthor(group)
                return
            }
            VideoGroup.ACTION_SYNC -> {
                adapter.sync(group)
                return
            }
        }

        if (group.isEmpty) {
            return
        }

        adapter.add(group)

        restorePosition()
    }

    private fun restorePosition() {
        setPosition(mSelectedItemIndex)
        selectItem(mSelectedItem)

        val adapter = mGridAdapter
        if ((mSelectedItemIndex == -1 && mSelectedItem == null) || adapter == null || adapter.size() > RESTORE_MAX_SIZE) {
            LoadingManager.showLoading(context, false)
            return
        }

        // Item not found? Lookup item in next group.
        if (mMainPresenter!!.hasPendingActions()) {
            TickleManager.instance().runTask(mRestoreTask, 500)
        } else {
            mMainPresenter!!.onScrollEnd(adapter.get(adapter.size() - 1) as Video?)
        }

        // Run after all rx handlers
        Utils.post { LoadingManager.showLoading(context, true) }
    }

    /**
     * Disable scrolling on partially updated grid. This shouldn't fix card position bug on Android 4.4.
     */
    private fun freeze(freeze: Boolean) {
        val grid = browseGrid ?: return
        grid.setScrollEnabled(!freeze)
        grid.setAnimateChildLayout(!freeze)
    }

    override fun clear() {
        val adapter = mGridAdapter ?: return
        // Fix: Invalid item position -1(-1). Item count:84 androidx.leanback.widget.VerticalGridView
        freeze(true)

        adapter.clear()
    }

    override fun isEmpty(): Boolean {
        val adapter = mGridAdapter ?: return mPendingUpdates.isEmpty()

        return adapter.isEmpty()
    }

    protected open fun isShorts(): Boolean = false

    private fun getMainUIData(): MainUIData = MainUIData.instance(context)

    private inner class ItemViewLongPressedListener : OnItemLongPressedListener {
        override fun onItemLongPressed(itemViewHolder: Presenter.ViewHolder?, item: Any?) {
            if (item is Video) {
                mMainPresenter?.onVideoItemLongClicked(item)
            } else {
                Toast.makeText(activity, item.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class ItemViewClickedListener : OnItemViewClickedListener {
        override fun onItemClicked(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                   rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mMainPresenter?.onVideoItemClicked(item)
            } else {
                Toast.makeText(activity, item.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class ItemViewSelectedListener : OnItemViewSelectedListener {
        override fun onItemSelected(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                    rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mBackgroundManager?.setBackgroundFrom(item)

                mMainPresenter?.onVideoItemSelected(item)

                checkScrollEnd(item)
            }
        }

        private fun checkScrollEnd(item: Video) {
            val adapter = mGridAdapter ?: return
            val size = adapter.size()
            val index = adapter.indexOf(item)

            if (index > size - (if (isShorts()) ViewUtil.GRID_SCROLL_CONTINUE_NUM * 2 else ViewUtil.GRID_SCROLL_CONTINUE_NUM)) {
                mMainPresenter?.onScrollEnd(adapter.get(size - 1) as Video?)
            }
        }
    }

    companion object {
        private const val RESTORE_MAX_SIZE = 10_000
    }
}
