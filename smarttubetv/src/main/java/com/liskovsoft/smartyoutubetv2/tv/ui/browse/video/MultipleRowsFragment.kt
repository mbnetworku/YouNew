package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.leanback.app.RowsSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.ClassPresenterSelector
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.leanback.widget.OnItemViewSelectedListener
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelTitlePresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.BrowseRowVideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CardStock
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomListRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import java.lang.ref.WeakReference

abstract class MultipleRowsFragment : RowsSupportFragment(), VideoSection {
    private var mBackgroundManager: UriBackgroundManager? = null
    private var mRowsAdapter: ArrayObjectAdapter? = null
    private var mRowPresenter: ListRowPresenter? = null
    private var mVideoGroupAdapters: MutableMap<Int, VideoGroupObjectAdapter>? = null
    private val mPendingUpdates: MutableList<VideoGroup> = ArrayList()
    private var mMainPresenter: VideoGroupPresenter? = null
    private lateinit var mCardPresenter: VideoCardPresenter
    private lateinit var mShortsPresenter: ShortsCardPresenter
    private var mSelectedRowIndex = -1
    private var mChannelHeaderCallback: Row? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mMainPresenter = getMainPresenter()
        // Home, subscriptions, history, and other shelf screens share the same YouTube TV card size.
        mCardPresenter = BrowseRowVideoCardPresenter()
        mShortsPresenter = ShortsCardPresenter()
        mBackgroundManager = (activity as LeanbackActivity).backgroundManager

        setupAdapter()
        setupEventListeners()
        applyPendingUpdates()
    }

    protected fun addHeader(callback: Row?) {
        mChannelHeaderCallback = callback
    }

    protected abstract fun getMainPresenter(): VideoGroupPresenter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        LinesAhead.attach(verticalGridView, mRowPresenter)

        // YouNew: endless Home. A finger or a mouse wheel scrolls the list without moving the focus, so the
        // "focus is on one of the last rows" check never ran there and the list ended. Also watch the scrolling.
        verticalGridView?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) {
                    checkNearBottom(rv)
                }
            }

            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    checkNearBottom(rv)
                }
            }
        })
    }

    override fun onDestroyView() {
        CardStock.takeFrom(verticalGridView)
        super.onDestroyView()
    }

    /** The last row is (nearly) on the screen, or the list cannot scroll down any more: ask for more rows. */
    private fun checkNearBottom(rv: RecyclerView) {
        val rowsAdapter = mRowsAdapter
        val presenter = mMainPresenter
        if (rowsAdapter == null || rowsAdapter.size() < 2 || presenter !is BrowsePresenter) {
            return
        }

        var last = -1
        if (rv.childCount > 0) {
            last = rv.getChildAdapterPosition(rv.getChildAt(rv.childCount - 1))
        }

        if ((last >= 0 && last >= rowsAdapter.size() - 2) || !rv.canScrollVertically(1)) {
            presenter.onRowsEnd()
        }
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
        if (mVideoGroupAdapters == null) {
            mVideoGroupAdapters = HashMap()
        }

        if (mRowsAdapter == null) {
            val rowPresenter = object : CustomListRowPresenter() {
                override fun initializeRowViewHolder(holder: RowPresenter.ViewHolder) {
                    super.initializeRowViewHolder(holder)
                    // YouNew: a finger, a mouse drag or a fling moves a row sideways without moving the focus, so
                    // the "focus is near the end of the row" check never ran and the row stopped after its first
                    // cards. Also watch the row's own scrolling.
                    if (holder is ListRowPresenter.ViewHolder) {
                        holder.gridView.setBuildsInSteps(true)
                        ListEndWatcher.attach(holder.gridView, ViewUtil.ROW_SCROLL_CONTINUE_NUM, {
                            val row = holder.row // the holder is reused for other rows
                            (row as? ListRow)?.adapter as? VideoGroupObjectAdapter
                        }, { item -> mMainPresenter?.onScrollEnd(item) })
                    }
                }
            }
            mRowPresenter = rowPresenter
            rowPresenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))

            val presenterSelector = ClassPresenterSelector()
            presenterSelector.addClassPresenter(ListRow::class.java, rowPresenter)
            presenterSelector.addClassPresenter(ChannelHeaderCallback::class.java, ChannelHeaderPresenter())
            presenterSelector.addClassPresenter(ChannelTitlePresenter.Title::class.java, ChannelTitlePresenter())

            val rowsAdapter = ArrayObjectAdapter(presenterSelector)
            mRowsAdapter = rowsAdapter
            adapter = rowsAdapter
        }
    }

    private fun setupEventListeners() {
        onItemViewClickedListener = ItemViewClickedListener()
        onItemViewSelectedListener = ItemViewSelectedListener()
        mCardPresenter.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
        mShortsPresenter.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
    }

    override fun clear() {
        mRowsAdapter?.let { rowsAdapter ->
            rowsAdapter.clear()
            mChannelHeaderCallback?.let { rowsAdapter.add(it) }
        }

        mVideoGroupAdapters?.clear()

        // Reset the position (bug appeared after fragment been reused)
        setPosition(if (mChannelHeaderCallback != null) 1 else 0)
    }

    private fun removeByIndex(idx: Int) {
        val rowsAdapter = mRowsAdapter ?: return
        if (rowsAdapter.size() > idx) {
            val row = rowsAdapter.get(idx) as ListRow
            rowsAdapter.remove(row)
            val group = row.adapter as VideoGroupObjectAdapter?
            mVideoGroupAdapters?.values?.remove(group)
        }
    }

    private fun removeById(id: Int) {
        val rowsAdapter = mRowsAdapter ?: return
        val needed = mVideoGroupAdapters?.get(id)
        var i = 0
        while (i < rowsAdapter.size()) {
            val row = rowsAdapter.get(i)

            if (row is ListRow) {
                val adapter = row.adapter as VideoGroupObjectAdapter?
                if (adapter === needed) {
                    rowsAdapter.remove(row)
                    mVideoGroupAdapters?.remove(id)
                }
            }
            i++
        }
    }

    private fun findPositionById(id: Int): Int {
        val rowsAdapter = mRowsAdapter ?: return -1
        val needed = mVideoGroupAdapters?.get(id)
        for (i in 0 until rowsAdapter.size()) {
            val row = rowsAdapter.get(i)

            if (row is ListRow) {
                val adapter = row.adapter as VideoGroupObjectAdapter?
                if (adapter === needed) {
                    return i
                }
            }
        }

        return -1
    }

    private fun isComputingLayout(group: VideoGroup): Boolean {
        val action = group.action

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        val gridView = verticalGridView
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && gridView != null) {
            if (gridView.isComputingLayout) {
                return true
            }
            val position = findPositionById(group.id)
            if (position != -1) {
                val viewHolder = gridView.findViewHolderForAdapterPosition(position)
                if (viewHolder != null) {
                    val nestedRecyclerView = Helpers.getField(viewHolder, "mNestedRecyclerView")
                    if (nestedRecyclerView is WeakReference<*>) {
                        val recyclerView = nestedRecyclerView.get()
                        return recyclerView is RecyclerView && recyclerView.isComputingLayout
                    }
                }
            }
        }

        return false
    }

    override fun isEmpty(): Boolean {
        val rowsAdapter = mRowsAdapter ?: return mPendingUpdates.isEmpty()

        return rowsAdapter.size() == 0
    }

    /** YouNew: are there videos yet? The search bar on top of a channel page is a row too, but not one with videos. */
    protected fun hasVideoRows(): Boolean {
        val rowsAdapter = mRowsAdapter ?: return false

        return rowsAdapter.size() > (if (mChannelHeaderCallback != null) 1 else 0)
    }

    override fun update(group: VideoGroup?) {
        if (group == null || isComputingLayout(group)) {
            return
        }

        val videoGroupAdapters = mVideoGroupAdapters
        if (videoGroupAdapters == null) {
            mPendingUpdates.add(group)
            return
        }

        // Correct position depending on the search bar presence
        if (group.position != -1 && mChannelHeaderCallback != null) {
            group.position = group.position + 1
        }

        when (group.action) {
            VideoGroup.ACTION_REPLACE -> {
                if (group.position == -1) {
                    clear()
                } else {
                    removeById(group.id)
                }
            }
            VideoGroup.ACTION_REMOVE -> {
                videoGroupAdapters[group.id]?.remove(group)
                return
            }
            VideoGroup.ACTION_SYNC -> {
                val adapter = videoGroupAdapters[group.id]
                if (adapter != null) {
                    freeze(true)
                    adapter.sync(group)
                    freeze(false)
                }
                return
            }
        }

        if (group.isEmpty) {
            return
        }

        val existingAdapter = GridFragmentHelper.findRelatedAdapter(videoGroupAdapters, group) { freeze(it) }

        if (existingAdapter == null) {
            val rowHeader = HeaderItem(group.title)
            val videoGroupId = group.id // Create unique int from category.

            val presenter: Presenter = if (group.isShorts) mShortsPresenter else mCardPresenter
            val videoGroupAdapter = VideoGroupObjectAdapter(group, presenter)

            videoGroupAdapters[videoGroupId] = videoGroupAdapter

            val row = ListRow(rowHeader, videoGroupAdapter)

            val rowsAdapter = mRowsAdapter!!
            if (group.position == -1 || group.position > rowsAdapter.size()) {
                rowsAdapter.add(row)
            } else {
                rowsAdapter.add(group.position, row)
            }
        } else {
            Log.d(TAG, "Continue row %s %s", group.title, System.currentTimeMillis())

            freeze(true)

            existingAdapter.add(group) // continue

            freeze(false)
        }

        restorePosition()
    }

    private fun restorePosition() {
        setPosition(mSelectedRowIndex)

        // Maybe we don't need to load next group since all rows already fetched?
    }

    override fun getPosition(): Int = selectedPosition

    override fun setPosition(index: Int) {
        if (index < 0) {
            return
        }

        val rowsAdapter = mRowsAdapter
        if (rowsAdapter != null && index < rowsAdapter.size()) {
            setSelectedPosition(index, false)
            mSelectedRowIndex = -1
        } else {
            mSelectedRowIndex = index
        }
    }

    override fun selectItem(item: Video?) {
        // NOP
    }

    /**
     * Disable scrolling on partially updated rows. This prevent cards from misbehaving.
     */
    private fun freeze(freeze: Boolean) {
        // Disable scrolling on partially updated rows. This prevent controls from misbehaving.
        val rowPresenter = mRowPresenter ?: return
        val vh = getRowViewHolder(selectedPosition)
        if (vh is ListRowPresenter.ViewHolder) {
            rowPresenter.freeze(vh, freeze)
        }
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
                checkRowsEnd(row)
            }
        }

        /** YouNew: near the last rows of Home: ask for more rows (endless feed). */
        private fun checkRowsEnd(row: Row?) {
            val rowsAdapter = mRowsAdapter
            val presenter = mMainPresenter
            if (rowsAdapter != null && row != null && presenter is BrowsePresenter) {
                val index = rowsAdapter.indexOf(row)
                if (index != -1 && index >= rowsAdapter.size() - 2) {
                    presenter.onRowsEnd()
                }
            }
        }

        private fun checkScrollEnd(item: Video) {
            val adapters = mVideoGroupAdapters ?: return
            for (adapter in adapters.values) {
                val index = adapter.indexOf(item)

                if (index != -1) {
                    val size = adapter.size()
                    if (index > size - ViewUtil.ROW_SCROLL_CONTINUE_NUM) {
                        mMainPresenter?.onScrollEnd(adapter.get(size - 1) as Video?)
                    }
                    break
                }
            }
        }
    }

    companion object {
        private val TAG = MultipleRowsFragment::class.java.simpleName
    }
}
