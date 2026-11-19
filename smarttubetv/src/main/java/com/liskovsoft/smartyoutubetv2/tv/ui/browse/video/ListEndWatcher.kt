package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter

/**
 * YouNew: asks for more videos when the end of a list comes on the screen by touch, mouse drag or mouse wheel.
 * <br>
 * The original app loads the next videos only when the remote's focus reaches one of the last cards. A finger or
 * a mouse wheel scrolls the list without moving the focus, so on a phone or a TV box with a mouse the lists
 * (History, Subscriptions, a channel's videos, Shorts) stopped after the first page.
 */
class ListEndWatcher private constructor(
    private val mSource: Source,
    private val mThreshold: Int,
    private val mCallback: Callback
) : RecyclerView.OnScrollListener() {
    fun interface Source {
        fun getAdapter(): VideoGroupObjectAdapter?
    }

    fun interface Callback {
        fun onListEnd(lastItem: Video)
    }

    private var mAskedAtSize = -1
    private var mAskedTimeMs: Long = 0
    private var mAskedAdapter: VideoGroupObjectAdapter? = null

    override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
        if (dy > 0 || dx > 0) {
            check(rv)
        }
    }

    override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
            check(rv)
        }
    }

    private fun check(rv: RecyclerView) {
        val adapter = mSource.getAdapter()

        if (adapter == null || rv.childCount == 0) {
            return
        }

        val size = adapter.size()

        if (adapter !== mAskedAdapter) {
            mAskedAdapter = adapter
            mAskedAtSize = -1
        }

        if (size == 0 || (size == mAskedAtSize && System.currentTimeMillis() - mAskedTimeMs < RETRY_MS)) {
            return // already asked for this length of the list
        }

        val last = rv.getChildAdapterPosition(rv.getChildAt(rv.childCount - 1))

        if (last >= size - mThreshold || (!rv.canScrollVertically(1) && !rv.canScrollHorizontally(1))) {
            val lastItem = adapter.get(size - 1)
            if (lastItem is Video) {
                mAskedAtSize = size
                mAskedTimeMs = System.currentTimeMillis()
                mCallback.onListEnd(lastItem)
            }
        }
    }

    companion object {
        private const val RETRY_MS: Long = 5_000 // a page that failed to load is asked for again after a while

        /** Watches a vertical grid. threshold: how many cards before the end the next page is asked for. */
        @JvmStatic
        fun attach(grid: RecyclerView?, threshold: Int, source: Source, callback: Callback) {
            grid?.addOnScrollListener(ListEndWatcher(source, threshold, callback))
        }
    }
}
