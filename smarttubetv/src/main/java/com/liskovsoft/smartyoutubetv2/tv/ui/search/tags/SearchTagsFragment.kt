package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags

import android.os.Bundle
import android.speech.SpeechRecognizer
import android.text.TextUtils
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.Presenter
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.vineyard.SearchTagsFragmentBase
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import java.lang.ref.WeakReference

open class SearchTagsFragment : SearchTagsFragmentBase() {
    private var mSearchPresenter: SearchPresenter? = null
    private val mSearchGroupAdapters: MutableMap<Int, VideoGroupObjectAdapter> = HashMap()
    private var mSearchQuery: String? = null
    private var mNewQuery: String? = null
    private lateinit var mCardPresenter: VideoCardPresenter
    private lateinit var mShortsPresenter: ShortsCardPresenter
    private lateinit var mSearchData: SearchData
    private var mIsFragmentCreated = false
    private lateinit var mCrashRestorer: CrashRestorer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // Real restore takes place in the presenter

        val context = context ?: throw IllegalStateException("Can't create SearchTagsFragment: the context is null")

        mCrashRestorer = CrashRestorer(context, savedInstanceState)
        mIsFragmentCreated = true
        mSearchPresenter = SearchPresenter.instance(context)
        mSearchPresenter?.setView(this)
        mCardPresenter = VideoCardPresenter()
        mShortsPresenter = ShortsCardPresenter()
        mSearchData = SearchData.instance(context)

        setupEventListeners()
        setKeyboardAutoShowEnabled(mSearchData.isKeyboardAutoShowEnabled)
        setKeyboardFixEnabled(mSearchData.isKeyboardFixEnabled)
        setTypingCorrectionDisabled(mSearchData.isTypingCorrectionDisabled)
    }

    private fun setupEventListeners() {
        val listener = ItemViewLongPressedListener()
        mCardPresenter.setOnItemViewLongPressedListener(listener)
        mShortsPresenter.setOnItemViewLongPressedListener(listener)
        setSearchTagsLongPressListener(listener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Called when the activity is paused
        mCrashRestorer.persistVideo(outState, mSearchPresenter?.currentVideo)
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mSearchPresenter?.onViewInitialized()

        // Restore state after crash
        mCrashRestorer.restorePlayback()
    }

    override fun onDestroy() {
        super.onDestroy()
        mSearchPresenter?.onViewDestroyed()
    }

    override fun onResume() {
        super.onResume()

        if (!mIsFragmentCreated) {
            mSearchPresenter?.onViewResumed()
        }

        mIsFragmentCreated = false
    }

    override fun updateSearch(group: VideoGroup) {
        if (isComputingLayout(group)) {
            return
        }

        freeze(true)

        update(group)

        freeze(false)
    }

    override fun clearSearch() {
        mSearchQuery = null

        for (adapter in mSearchGroupAdapters.values) {
            adapter.clear()
        }

        mSearchGroupAdapters.clear()

        val resultsAdapter = getResultsAdapter() ?: return

        val size = resultsAdapter.size()
        var index = 0

        for (i in 0 until size) {
            val row = resultsAdapter.get(index)
            if (row is ListRow && row.adapter is VideoGroupObjectAdapter) {
                // Notify about changes (could help with search autofocus)
                detachAdapter(index)
            } else {
                index++
            }
        }
    }

    override fun clearSearchTags() {
        clearTags()
    }

    override fun removeSearchTag(tag: Tag?) {
        removeTag(tag)
    }

    override fun setTagsProvider(provider: MediaServiceSearchTagProvider?) {
        setSearchTagsProvider(provider)
    }

    override fun startSearch(searchText: String?) {
        startSearch(searchText, false)
    }

    override fun getSearchText(): String? = searchBarText

    override fun startVoiceRecognition() {
        startSearch(null, true)
    }

    override fun onQueryTextChange(newQuery: String?): Boolean {
        loadSearchTags(newQuery)

        // Commit on voice input.
        // Note, that voice detection is far from ideal and may results duplicate search loading.
        if (isVoiceQuery(newQuery)) {
            loadSearchResult(newQuery)
        }

        return true
    }

    override fun onQueryTextSubmit(query: String?): Boolean {
        loadSearchResult(query)
        return true
    }

    override fun focusOnResults() {
        if (mSearchData.isFocusOnResultsEnabled && !TextUtils.isEmpty(mNewQuery)) {
            super.focusOnResults()
            // Move selection to the videos (second row)
            rowsSupportFragment?.setSelectedPosition(findResultsIndex())
        }
    }

    /**
     * Usually, but not always: first row - tags, second row is video results
     */
    private fun findResultsIndex(): Int {
        val rows = getResultsAdapter() ?: return -1

        for (i in 0 until rows.size()) {
            val row = rows.get(i)
            if (row is ListRow && row.adapter is VideoGroupObjectAdapter) {
                return i
            }
        }

        return -1
    }

    override fun onItemViewClicked(item: Any?) {
        if (item is Video) {
            mSearchPresenter?.onVideoItemClicked(item)
        } else if (item is Tag) {
            startSearch(item.tag, false)
        }
    }

    override fun onItemViewSelected(item: Any?) {
        if (item is Video) {
            mSearchPresenter?.onVideoItemSelected(item)
            checkScrollEnd(item)
        }
    }

    /**
     * Fix: voice search: autofocus on results (mNewQuery is null)
     */
    override fun submitQuery(query: String?) {
        mNewQuery = query
        super.submitQuery(query)
    }

    override fun onSearchSettingsClicked() {
        mSearchPresenter?.onSearchSettingsClicked()
    }

    private fun checkScrollEnd(item: Video) {
        val resultsAdapter = getItemResultsAdapter(item) ?: return

        val size = resultsAdapter.size()
        val index = resultsAdapter.indexOf(item)

        if (index > size - ViewUtil.ROW_SCROLL_CONTINUE_NUM) {
            mSearchPresenter?.onScrollEnd(resultsAdapter.get(size - 1) as Video?)
        }
    }

    override fun onRowScrollEnd(lastItem: Video?) {
        mSearchPresenter?.onScrollEnd(lastItem)
    }

    private fun getItemResultsAdapter(item: Video): VideoGroupObjectAdapter? {
        for (adapter in mSearchGroupAdapters.values) {
            if (adapter.indexOf(item) != -1) {
                return adapter
            }
        }

        return null
    }

    private fun startSearch(searchText: String?, enableRecognition: Boolean) {
        mNewQuery = null

        if (searchText != null) {
            setSearchQuery(searchText, true)
        } else {
            selectAllText()
            loadSearchTags("")
            // Show suggested videos on empty search
            loadSearchResult("")

            if (enableRecognition && isRecognitionAvailable()) {
                startRecognition()
            } else {
                focusOnSearchField()
            }
        }

        // Move selection to the top
        rowsSupportFragment?.setSelectedPosition(0)
    }

    private fun isRecognitionAvailable(): Boolean {
        val context = context ?: return false
        return try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (e: NullPointerException) {
            // Attempt to invoke virtual method 'android.content.pm.PackageManager android.content.Context.getPackageManager()' on a null object reference
            false
        }
    }

    private fun update(group: VideoGroup) {
        val action = group.action

        if (action == VideoGroup.ACTION_REPLACE) {
            clearSearch()
        } else if (action == VideoGroup.ACTION_SYNC) {
            mSearchGroupAdapters[group.id]?.sync(group)
            return
        }

        if (group.isEmpty) {
            return
        }

        val rowHeader = HeaderItem(group.title)
        val mediaGroupId = group.id // Create unique int from category.

        val existingAdapter = mSearchGroupAdapters[mediaGroupId]

        if (existingAdapter == null) {
            val presenter: Presenter = if (group.isShorts) mShortsPresenter else mCardPresenter
            val mediaGroupAdapter = VideoGroupObjectAdapter(group, presenter)

            mSearchGroupAdapters[mediaGroupId] = mediaGroupAdapter

            attachAdapter(getResultsAdapter()?.size() ?: 0, rowHeader, mediaGroupAdapter)
        } else {
            Log.d(TAG, "Continue row %s %s", group.title, System.currentTimeMillis())

            existingAdapter.add(group) // continue row
        }
    }

    private fun loadSearchResult(searchQuery: String?) {
        // Don't show suggested videos (empty query).
        // They are inaccurate and usually have problems with layout.
        if (!TextUtils.isEmpty(searchQuery) && searchQuery != mSearchQuery) {
            mSearchQuery = searchQuery
            mSearchPresenter?.onSearch(searchQuery)
        }
    }

    /**
     * Check that previous query is null
     */
    private fun isVoiceQuery(newQuery: String?): Boolean {
        if (newQuery == null || TextUtils.isEmpty(newQuery)) {
            mNewQuery = null
            return false
        }

        val isVoice = mNewQuery == null && newQuery.length > 1

        mNewQuery = newQuery

        return isVoice
    }

    private fun findPositionById(id: Int): Int {
        val resultsAdapter = getResultsAdapter() ?: return -1
        val needed = mSearchGroupAdapters[id]
        for (i in 0 until resultsAdapter.size()) {
            val row = resultsAdapter.get(i)

            // Could be one of those: TagAdapter, VideoGroupObjectAdapter
            if (row is ListRow && row.adapter === needed) {
                return i
            }
        }

        return -1
    }

    private fun isComputingLayout(group: VideoGroup): Boolean {
        val action = group.action

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        val gridView = rowsSupportFragment?.verticalGridView
        if (action == VideoGroup.ACTION_SYNC && gridView != null) {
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

    fun onFinish() {
        mSearchPresenter?.onFinish()
    }

    override fun finishReally() {
        (activity as LeanbackActivity?)?.finishReally()
    }

    private inner class ItemViewLongPressedListener : OnItemLongPressedListener {
        override fun onItemLongPressed(itemViewHolder: Presenter.ViewHolder?, item: Any?) {
            if (item is Video) {
                mSearchPresenter?.onVideoItemLongClicked(item)
            } else if (item is Tag) {
                mSearchPresenter?.onTagLongClicked(item)
                //startSearch(item.tag, false)
            }
        }
    }

    companion object {
        private val TAG = SearchTagsFragment::class.java.simpleName
    }
}
