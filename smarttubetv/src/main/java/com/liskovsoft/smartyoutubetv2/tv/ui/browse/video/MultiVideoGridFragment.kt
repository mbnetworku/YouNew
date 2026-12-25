package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.leanback.widget.ClassPresenterSelector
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
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.HeaderVideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CardStock
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomVerticalGridPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.SearchFieldPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.SearchFieldPresenter.SearchFieldCallback
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.MultiGridFragment
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class MultiVideoGridFragment : MultiGridFragment(), VideoSection {
    private var mGridAdapter1: HeaderVideoGroupObjectAdapter? = null
    private var mGridAdapter2: VideoGroupObjectAdapter? = null
    private val mPendingUpdates1: MutableList<VideoGroup> = ArrayList()
    private val mPendingUpdates2: MutableList<VideoGroup> = ArrayList()
    private var mBackgroundManager: UriBackgroundManager? = null
    private var mMainPresenter: VideoGroupPresenter? = null
    private lateinit var mCardPresenter1: LongClickPresenter
    private lateinit var mCardPresenter2: LongClickPresenter
    private var mSelectedItemIndex1 = -1
    private var mSelectedItemIndex2 = -1
    private var mSelectedItem1: Video? = null
    private var mVideoGridScale = 0f
    private val mRestore1Task = Runnable { restorePosition1() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mMainPresenter = getMainPresenter()
        mCardPresenter1 = ChannelCardPresenter()
        mCardPresenter2 = VideoCardPresenter()
        mBackgroundManager = (activity as LeanbackActivity).backgroundManager
        mVideoGridScale = MainUIData.instance(activity).videoGridScale

        setupAdapter()
        setupEventListeners()
        applyPendingUpdates()

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        removePadding()
        LinesAhead.attach(browseGrid2)

        // YouNew: load the next videos also when the list is scrolled by touch or mouse (no focus change)
        ListEndWatcher.attach(browseGrid2, ViewUtil.GRID_SCROLL_CONTINUE_NUM, { mGridAdapter2 }, { item ->
            mMainPresenter?.onScrollEnd(item)
        })
    }

    override fun onDestroyView() {
        CardStock.takeFrom(browseGrid2)
        super.onDestroyView()
    }

    override fun getPosition(): Int = selectedPosition1

    override fun setPosition(index: Int) {
        if (index < 0) {
            return
        }

        mSelectedItemIndex1 = index

        val adapter = mGridAdapter1
        if (adapter != null && index < adapter.size()) {
            selectedPosition1 = index
            mSelectedItemIndex1 = -1
        }
    }

    override fun selectItem(item: Video?) {
        if (item == null) {
            return
        }

        mSelectedItem1 = item

        val adapter = mGridAdapter1 ?: return
        val index = adapter.indexOfAlt(item)

        if (index != -1) {
            selectedPosition1 = index
            mSelectedItem1 = null
        }
    }

    override fun update(group: VideoGroup?) {
        if (group == null) {
            return
        }

        if (group.position == 0) {
            addSearchHeader()

            // Smooth remove animation
            if (group.action == VideoGroup.ACTION_REMOVE) {
                updateGroup1(group)
                return
            }

            freeze1(true)
            updateGroup1(group)
            freeze1(false)
        } else if (group.position == 1) {
            val action = group.action

            // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
            if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && browseGrid2?.isComputingLayout == true) {
                return
            }

            // Smooth remove animation
            if (action == VideoGroup.ACTION_REMOVE) {
                updateGroup2(group)
                return
            }

            freeze2(true)
            updateGroup2(group)
            freeze2(false)
        }
    }

    /**
     * https://stackoverflow.com/questions/9685658/add-padding-on-view-programmatically
     */
    private fun removePadding() {
        // Don't remove padding at all. This could cause weird card zooming.
        browseGrid1?.let { it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight / 3, it.paddingBottom) }

        // Don't remove padding at all. This could cause weird card zooming.
        browseGrid2?.let { it.setPadding(it.paddingLeft / 3, it.paddingTop, it.paddingRight, it.paddingBottom) }
    }

    protected open fun getMainPresenter(): VideoGroupPresenter = BrowsePresenter.instance(context)

    private fun setupEventListeners() {
        // We'll use attribute on Video item to differentiate between grids
        setOnItemViewClickedListener1(ItemViewClickedListener1())
        setOnItemViewSelectedListener1(ItemViewSelectedListener1())
        setOnItemViewClickedListener2(ItemViewClickedListener2())
        setOnItemViewSelectedListener2(ItemViewSelectedListener2())
        mCardPresenter1.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
        mCardPresenter2.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
    }

    private fun applyPendingUpdates() {
        applyPendingUpdates1()
        applyPendingUpdates2()
    }

    private fun applyPendingUpdates1() {
        // prevent modification within update method
        val copyArray: List<VideoGroup> = ArrayList(mPendingUpdates1)

        mPendingUpdates1.clear()

        for (group in copyArray) {
            update(group)
        }
    }

    private fun applyPendingUpdates2() {
        // prevent modification within update method
        val copyArray: List<VideoGroup> = ArrayList(mPendingUpdates2)

        mPendingUpdates2.clear()

        for (group in copyArray) {
            update(group)
        }
    }

    private fun setupAdapter() {
        // Left vertical list of channels
        val presenter1: VerticalGridPresenter = CustomVerticalGridPresenter(R.layout.lb_vertical_grid1, R.id.browse_grid1)
        presenter1.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))
        presenter1.numberOfColumns = 1

        // Right grid of channel's content
        val presenter2: VerticalGridPresenter = CustomVerticalGridPresenter(R.layout.lb_vertical_grid2, R.id.browse_grid2)
        presenter2.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))
        val maxColsNum = GridFragmentHelper.getMaxColsNum(requireContext(), R.dimen.card_width, mVideoGridScale)
        presenter2.numberOfColumns = Math.max(maxColsNum, 1) - 1

        setGridPresenter1(presenter1)
        setGridPresenter2(presenter2)

        if (mGridAdapter1 == null) {
            val presenterSelector = ClassPresenterSelector()
            presenterSelector.addClassPresenter(Video::class.java, mCardPresenter1)
            presenterSelector.addClassPresenter(SearchFieldCallback::class.java, SearchFieldPresenter())

            val adapter = HeaderVideoGroupObjectAdapter(presenterSelector)
            mGridAdapter1 = adapter
            setAdapter1(adapter)
        }

        if (mGridAdapter2 == null) {
            val adapter = VideoGroupObjectAdapter(mCardPresenter2)
            mGridAdapter2 = adapter
            setAdapter2(adapter)
        }
    }

    private fun updateGroup1(group: VideoGroup) {
        val adapter = mGridAdapter1
        if (adapter == null) {
            mPendingUpdates1.add(group)
            return
        }

        // Clear both because second grid is dependable on first one
        when (group.action) {
            VideoGroup.ACTION_REPLACE -> {
                clear1()
                clear2()
            }
            VideoGroup.ACTION_REMOVE -> {
                adapter.remove(group)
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

        restorePosition1()
    }

    private fun updateGroup2(group: VideoGroup) {
        val adapter = mGridAdapter2
        if (adapter == null) {
            mPendingUpdates2.add(group)
            return
        }

        when (group.action) {
            VideoGroup.ACTION_REPLACE -> clear2()
            VideoGroup.ACTION_REMOVE -> {
                // Remove not supported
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

        // TODO: Do we need to restore position on second group?
        //restorePosition2();
    }

    private fun restorePosition1() {
        setPosition(mSelectedItemIndex1)
        selectItem(mSelectedItem1)

        // Item not found? Lookup in next group.
        if (mSelectedItemIndex1 != -1) {
            if (mMainPresenter!!.hasPendingActions()) {
                TickleManager.instance().runTask(mRestore1Task, 500)
            } else {
                val adapter = mGridAdapter1!!
                mMainPresenter!!.onScrollEnd(adapter.get(adapter.size() - 1) as Video?)
            }
        }
    }

    override fun clear() {
        clear1()
        clear2()
    }

    private fun clear1() {
        mGridAdapter1?.let {
            it.setHeader(null)
            it.clear()
        }
    }

    private fun clear2() {
        mGridAdapter2?.clear()
    }

    private fun addSearchHeader() {
        val adapter = mGridAdapter1
        if (adapter == null || adapter.getHeader() != null || !getMainUIData().isChannelsFilterEnabled) {
            return
        }

        setPosition(1)

        adapter.setHeader(object : SearchFieldCallback() {
            override fun onTextChanged(text: String?) {
                super.onTextChanged(text)
                adapter.filter(text)
            }
        })
    }

    override fun isEmpty(): Boolean = isEmpty1() && isEmpty2()

    private fun isEmpty1(): Boolean {
        val adapter = mGridAdapter1 ?: return mPendingUpdates1.isEmpty()

        return adapter.isEmpty()
    }

    private fun isEmpty2(): Boolean {
        val adapter = mGridAdapter2 ?: return mPendingUpdates2.isEmpty()

        return adapter.isEmpty()
    }

    /**
     * Disable scrolling on partially updated grid. This prevent cards from misbehaving.
     */
    private fun freeze1(freeze: Boolean) {
        val grid = browseGrid1 ?: return
        grid.setScrollEnabled(!freeze)
        grid.setAnimateChildLayout(!freeze)
    }

    /**
     * Disable scrolling on partially updated grid. This prevent cards from misbehaving.
     */
    private fun freeze2(freeze: Boolean) {
        val grid = browseGrid2 ?: return
        grid.setScrollEnabled(!freeze)
        grid.setAnimateChildLayout(!freeze)
    }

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

    private inner class ItemViewClickedListener2 : OnItemViewClickedListener {
        override fun onItemClicked(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                   rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mMainPresenter?.onVideoItemClicked(item)
            } else {
                Toast.makeText(activity, item.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class ItemViewClickedListener1 : OnItemViewClickedListener {
        override fun onItemClicked(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                   rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mMainPresenter?.onVideoItemClicked(item)
            }
        }
    }

    private inner class ItemViewSelectedListener1 : OnItemViewSelectedListener {
        override fun onItemSelected(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                    rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mMainPresenter?.onVideoItemSelected(item)

                // Not working: Exception: Cannot call this method while RecyclerView is computing a layout
                // Change unwatched state (remove red mark).
                // Possible this isn't what you want. Red mark improve navigation inside the channel list.
                //((Video) item).hasNewContent = false;
                //mGridAdapter1.notifyItemRangeChanged(mGridAdapter1.indexOf((Video) item), 1);
            }
        }
    }

    private inner class ItemViewSelectedListener2 : OnItemViewSelectedListener {
        override fun onItemSelected(itemViewHolder: Presenter.ViewHolder?, item: Any?,
                                    rowViewHolder: RowPresenter.ViewHolder?, row: Row?) {
            if (item is Video) {
                mBackgroundManager?.setBackgroundFrom(item)

                checkScrollEnd(item)
            }
        }

        private fun checkScrollEnd(item: Video) {
            val adapter = mGridAdapter2 ?: return

            val size = adapter.size()
            val index = adapter.indexOf(item)

            if (index > size - ViewUtil.GRID_SCROLL_CONTINUE_NUM) {
                mMainPresenter?.onScrollEnd(adapter.get(size - 1) as Video?)
            }
        }
    }
}
