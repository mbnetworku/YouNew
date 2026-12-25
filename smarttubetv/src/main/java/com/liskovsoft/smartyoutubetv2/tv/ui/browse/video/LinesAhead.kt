package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.view.View
import androidx.leanback.widget.BaseGridView
import androidx.leanback.widget.ItemBridgeAdapter
import androidx.leanback.widget.OnChildViewHolderSelectedListener
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.VerticalGridView
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.sharedutils.helpers.DeviceHelpers
import com.liskovsoft.smartyoutubetv2.tv.presenter.CardStock

/**
 * YouNew: keeps the lines of videos next to the screen ready. While nothing moves, first a few empty rows and cards are made,
 * one at a time, and then the next lines below the screen out of them. A page that still waits for its videos makes its parts
 * already, so the videos only have to be filled in. Lines that have just left the screen stay for a while. So Down and Up only have to move cards that are there
 * already; before, they had to build a whole line in the middle of the movement.
 */
class LinesAhead private constructor(private val mGrid: VerticalGridView, private val mRowPresenter: Presenter?) {
    private val mStock = CardStock.of(mGrid.context)
    private val mBuildNext = Runnable { buildNext() }

    init {
        mGrid.setBuildsInSteps(true)
        mGrid.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
            mGrid.setKeptSpace(((bottom - top) * if (DeviceHelpers.isMemoryCritical()) KEPT_IF_SMALL else KEPT).toInt())
            plan() // new videos have come, or a line has just been finished
        }
        mGrid.addOnChildViewHolderSelectedListener(object : OnChildViewHolderSelectedListener() {
            override fun onChildViewHolderSelected(parent: RecyclerView, child: RecyclerView.ViewHolder?, position: Int, subposition: Int) {
                pause()
                plan()
            }
        })
        mGrid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) plan() else pause()
            }
        })
        mGrid.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = plan()

            override fun onViewDetachedFromWindow(v: View) = pause()
        })
    }

    /** The list begins to move: from now on it builds nothing but what comes into sight. */
    private fun pause() {
        mGrid.removeCallbacks(mBuildNext)
        mGrid.setExtraLayoutSpaceQuietly(0)
    }

    /** Builds the next part a moment later, if nothing else happens until then. */
    private fun plan(delayMs: Long = REST_MS) {
        mGrid.removeCallbacks(mBuildNext)
        if (isRowMissing() || isCardMissing() || isLineMissing()) {
            mGrid.postDelayed(mBuildNext, delayMs)
        }
    }

    /** Makes one empty row or one empty card, or builds one more line below the last one. */
    private fun buildNext() {
        if (!mGrid.isAttachedToWindow || mGrid.scrollState != RecyclerView.SCROLL_STATE_IDLE || mGrid.isLayoutRequested) {
            return
        }
        when {
            isRowMissing() -> makeRow()
            isCardMissing() -> mStock?.makeOne(mGrid.context)
            isLineMissing() -> {
                // just enough room for one more line; the layout then plans the next one
                mGrid.extraLayoutSpace = maxOf(ready() + mGrid.verticalSpacing, mGrid.extraLayoutSpace) + 1
                return
            }
        }
        plan(STEP_MS)
    }

    /** Does the page still wait for its videos? */
    private fun isWaiting(): Boolean = mGrid.childCount == 0

    /** Are there too few empty rows in the pool of the list? */
    private fun isRowMissing(): Boolean {
        val presenter = mRowPresenter ?: return false
        val adapter = mGrid.adapter as? ItemBridgeAdapter ?: return false
        val enough = if (isWaiting()) ROWS_AT_START else SPARE_ROWS

        return mGrid.recycledViewPool.getRecycledViewCount(adapter.getPresenterType(presenter)) < enough
    }

    private fun makeRow() {
        val type = (mGrid.adapter as ItemBridgeAdapter).getPresenterType(mRowPresenter)
        mGrid.recycledViewPool.putRecycledView(mGrid.adapter!!.createViewHolder(mGrid, type))
    }

    /** Are there too few empty cards in the stock of the screen? */
    private fun isCardMissing(): Boolean {
        val enough = if (isWaiting()) CARDS_AT_START else if (DeviceHelpers.isMemoryCritical()) SPARE_CARDS_IF_SMALL else SPARE_CARDS

        return mStock?.isShort(mGrid.context, enough) == true
    }

    /** Are there more videos, and too few of them ready below the screen? */
    private fun isLineMissing(): Boolean {
        val last = mGrid.getChildAt(mGrid.childCount - 1) ?: return false
        val count = mGrid.adapter?.itemCount ?: 0
        val enough = mGrid.height * if (DeviceHelpers.isMemoryCritical()) AHEAD_IF_SMALL else AHEAD

        return mGrid.getChildAdapterPosition(last) in 0 until count - 1 && ready() < enough && mGrid.extraLayoutSpace < mGrid.height * 2
    }

    /** How many pixels below the screen are built already. */
    private fun ready(): Int {
        val last = mGrid.getChildAt(mGrid.childCount - 1) ?: return 0

        return maxOf(last.bottom - mGrid.height, 0)
    }

    companion object {
        private const val REST_MS = 120L
        private const val STEP_MS = 24L
        private const val ROWS_AT_START = 3
        private const val SPARE_ROWS = 1
        private const val CARDS_AT_START = 16
        private const val SPARE_CARDS = 8
        private const val SPARE_CARDS_IF_SMALL = 4
        private const val AHEAD = 0.5f // parts of the height of the list
        private const val AHEAD_IF_SMALL = 0.2f
        private const val KEPT = 1f
        private const val KEPT_IF_SMALL = 0.4f

        /** For a grid of videos, or a list whose lines are rows of videos made by [rowPresenter]. */
        fun attach(grid: BaseGridView?, rowPresenter: Presenter? = null) {
            (grid as? VerticalGridView)?.let { LinesAhead(it, rowPresenter) }
        }
    }
}
