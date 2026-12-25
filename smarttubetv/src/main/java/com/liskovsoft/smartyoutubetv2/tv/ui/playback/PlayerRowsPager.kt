package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Rect
import android.util.SparseIntArray
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import androidx.leanback.widget.HorizontalGridView
import androidx.leanback.widget.OnChildViewHolderSelectedListener
import androidx.leanback.widget.VerticalGridView
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the videos under the player controls have fixed places. Exactly two rows are on the screen, at its lower edge, so
 * the video stays in sight above them; Down and Up change the videos in them.
 *
 * The list itself jumps (so the focus and loading more work as before). The rows are then drawn where they stood before
 * the jump and glide from there to their new places, all together. The row that leaves fades out on the way. Moving rows
 * that are already drawn is cheap, so this stays smooth while a video plays.
 */
class PlayerRowsPager(private val mGrid: VerticalGridView, private val mPaddingBottom: Int) {
    private val mNothing = Rect(0, 0, 0, 0)
    private var mFirst = 0 // first and last row on the screen, 0 = the controls
    private var mLast = 0
    private val mTops = SparseIntArray() // where each row stood when the screen was drawn last
    private var mIsChanged = false // other rows were chosen since then
    private val mLeaving = ArrayList<View>()
    private val mArriving = ArrayList<View>()
    private var mSlide: ValueAnimator? = null
    private var mIsPreparing = false // see prepareRows
    private var mUpperTop = Int.MIN_VALUE // the place of the upper row in the list, as it was before the end was reached
    private var mRest = 0f // at the end the list itself moves the rows too far up; they are drawn this much lower
    private var mOffset = 0f // how far the rows still are from their places

    init {
        mGrid.setInstantScroll(true)
        mGrid.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) {
                mGrid.post { placeRows() }
            }
        }
        mGrid.addOnChildViewHolderSelectedListener(object : OnChildViewHolderSelectedListener() {
            override fun onChildViewHolderSelected(parent: RecyclerView, child: RecyclerView.ViewHolder?, position: Int, subposition: Int) {
                showRows(position)
            }
        })
        mGrid.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                hideOrShow(view)
                if (mSlide != null || mRest != 0f) {
                    view.translationY = mRest + mOffset // joins the others on their way
                }
            }

            override fun onChildViewDetachedFromWindow(view: View) {
                view.clipBounds = null // the view is used again for another row
                if (mSlide != null || mRest != 0f) {
                    view.translationY = 0f
                }
                if (mLeaving.remove(view) or mArriving.remove(view)) {
                    endFade(view)
                }
            }
        })
        mGrid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                // The move is done: rows that wait below the screen stay, also when the next press comes at once
                mGrid.setExtraLayoutSpaceQuietly(reserveOfBuiltRows())
            }
        })
        watchDrawing()
        placeRows()
    }

    /** Looks at the rows right before every drawing of the screen, as long as the list is on the screen. */
    private fun watchDrawing() {
        val listener = ViewTreeObserver.OnPreDrawListener {
            beforeDraw()
            true
        }
        mGrid.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                mGrid.viewTreeObserver.addOnPreDrawListener(listener)
            }

            override fun onViewDetachedFromWindow(v: View) {
                mGrid.viewTreeObserver.removeOnPreDrawListener(listener)
                mSlide?.cancel()
                mOffset = 0f
            }
        })
        if (mGrid.isAttachedToWindow) {
            mGrid.viewTreeObserver.addOnPreDrawListener(listener)
        }
    }

    /** Sets the fixed place of the upper row, measured from the top of the screen. */
    private fun placeRows() {
        if (mGrid.height <= 0) {
            return
        }
        // All rows are lined up with a point above the lower edge (where the controls end), so count from there
        mGrid.itemAlignmentOffsetPercent = 0f
        mGrid.itemAlignmentOffset = upperPlace()
    }

    /** Works out which two rows are on the screen now, and which ones come and go. */
    private fun showRows(selected: Int) {
        val count = mGrid.adapter?.itemCount ?: 0
        val first: Int
        val last: Int
        if (selected <= 0) { // the controls, with the first videos peeking in below
            first = 0
            last = Int.MAX_VALUE
        } else if (selected == count - 1 && selected > 1) { // the end of the list: the last two rows
            first = selected - 1
            last = selected
        } else {
            first = selected
            last = selected + 1
        }

        if (first == mFirst && last == mLast) {
            mIsChanged = true // the same rows, but at the end of the list their places have to be corrected
            mGrid.invalidate()
            return
        }

        if (first > 0) mGrid.setExtraLayoutSpaceQuietly(0) // the move itself must not build more rows than it shows
        mSlide?.cancel() // the new slide starts where this one is now
        for (i in 0 until mGrid.childCount) {
            val row = mGrid.getChildAt(i)
            val position = mGrid.getChildAdapterPosition(row)
            val was = position in mFirst..mLast && row.clipBounds == null
            val stays = position in first..last
            val wasSeen = mTops.get(position, Int.MAX_VALUE) < mGrid.height // not one that only waits below the screen
            if (was && !stays && wasSeen) {
                mLeaving.add(row)
            } else if (!was && stays) {
                mArriving.add(row)
            }
        }
        mFirst = first
        mLast = last
        mIsChanged = true

        for (i in 0 until mGrid.childCount) {
            hideOrShow(mGrid.getChildAt(i))
        }
        mGrid.invalidate()
    }

    /** The player sets its own places again whenever it comes back to the screen, so look before every drawing. */
    private fun keepPlaces() {
        if (mGrid.height > 0 && mGrid.itemAlignmentOffset != upperPlace()) {
            placeRows()
        }
    }

    /** The distance from the point all rows are lined up with (a point above the lower edge) to the upper row. */
    private fun upperPlace(): Int {
        val rowsHeight = mGrid.resources.getDimensionPixelSize(R.dimen.player_rows_height)
        val lowestTop = (TOP_DP * mGrid.resources.displayMetrics.density).toInt() // on a small screen they start here
        return mGrid.height - mPaddingBottom - maxOf(mGrid.height - rowsHeight, lowestTop)
    }

    /** Finds out how far the list has jumped since the last drawing and lets the rows glide that way. */
    private fun beforeDraw() {
        keepPlaces()
        if (mIsChanged) {
            mIsChanged = false
            val restBefore = mRest
            mRest = findRest()
            var jump = 0
            for (i in 0 until mGrid.childCount) {
                val row = mGrid.getChildAt(i)
                val before = mTops.get(mGrid.getChildAdapterPosition(row), Int.MIN_VALUE)
                if (before != Int.MIN_VALUE) {
                    jump = before - row.top + (restBefore - mRest).toInt()
                    break
                }
            }
            if (jump != 0) {
                startSlide(jump)
            } else if (mSlide == null) {
                endSlide()
            }
        }

        if (!sIsWarm && mSlide == null && mFirst == 0 && mGrid.childCount > 1 && mGrid.getChildAt(1).alpha == 1f) {
            sIsWarm = true
            mGrid.postDelayed({ warmUp(true) }, 300)
        }

        prepareRows(PREPARE_DELAY_MS)

        mTops.clear()
        for (i in 0 until mGrid.childCount) {
            val row = mGrid.getChildAt(i)
            mTops.put(mGrid.getChildAdapterPosition(row), row.top)
        }
    }

    /** How much lower than in the list the rows have to be drawn, so that the upper one is in its usual place. */
    private fun findRest(): Float {
        val upper = (0 until mGrid.childCount).map { mGrid.getChildAt(it) }
            .firstOrNull { mGrid.getChildAdapterPosition(it) == mFirst }
        if (mFirst == 0 || upper == null) {
            return 0f
        }
        if (mGrid.selectedPosition == mFirst) {
            mUpperTop = upper.top
        }
        return if (mUpperTop == Int.MIN_VALUE) 0f else (mUpperTop - upper.top).toFloat()
    }

    /**
     * Builds the next rows below the screen while nothing moves, in small steps: first a few empty cards, one at a time,
     * then one row at a time out of them. Otherwise Down had to build whole rows at once and the picture stood still.
     */
    private fun prepareRows(delayMs: Long) {
        if (mIsPreparing || !needsRows()) {
            return
        }
        mIsPreparing = true
        mGrid.postDelayed({
            mIsPreparing = false
            if (needsRows() && mGrid.isAttachedToWindow) {
                if (makeSpareCard()) {
                    prepareRows(CARD_STEP_MS)
                } else {
                    // Just enough room for one more row
                    mGrid.extraLayoutSpace = maxOf(reserveOfBuiltRows(), mGrid.extraLayoutSpace) + 1
                    prepareRows(ROW_STEP_MS)
                }
            }
        }, delayMs)
    }

    /** Are there rows that Down will need soon and that are not built yet? */
    private fun needsRows(): Boolean {
        val count = mGrid.adapter?.itemCount ?: 0
        if (mSlide != null || mIsChanged || mGrid.height <= 0 || count < 2 || mGrid.childCount == 0) {
            return false
        }
        val built = mGrid.getChildAdapterPosition(mGrid.getChildAt(mGrid.childCount - 1))
        val shown = if (mFirst == 0) 1 else mLast
        return built in 0 until minOf(count - 1, shown + ROWS_AHEAD) && mGrid.extraLayoutSpace < mGrid.height * 2
    }

    /** How far the built rows reach below the screen. */
    private fun reserveOfBuiltRows(): Int {
        val last = mGrid.getChildAt(mGrid.childCount - 1) ?: return 0
        return maxOf(last.bottom - mGrid.height, 0)
    }

    /** Puts one empty card into the stock that all rows share. Returns false if there are enough. */
    private fun makeSpareCard(): Boolean {
        val row = (0 until mGrid.childCount).mapNotNull {
            mGrid.getChildAt(it).findViewById<View>(androidx.leanback.R.id.row_content) as? HorizontalGridView
        }.firstOrNull { (it.adapter?.itemCount ?: 0) > 0 } ?: return false
        val adapter = row.adapter ?: return false
        val type = adapter.getItemViewType(0)
        if (row.recycledViewPool.getRecycledViewCount(type) >= SPARE_CARDS) {
            return false
        }
        row.recycledViewPool.putRecycledView(adapter.createViewHolder(row, type))
        return true
    }

    /**
     * Draws the rows once the way the slide does, but without moving anything. The TV has to prepare its drawing programs
     * for that (about 0.2 s, once after the app has started). Here nobody sees it; in the first slide it was a freeze.
     */
    private fun warmUp(start: Boolean) {
        if (mSlide != null || mFirst != 0) {
            return // the slide has already begun and looks after its rows itself
        }
        for (i in 0 until minOf(mGrid.childCount, 2)) {
            val row = mGrid.getChildAt(i)
            if (start && row.alpha != 1f) {
                continue // the controls are going away
            }
            row.setLayerType(if (start) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE, null)
            row.alpha = if (start) 0.99f else if (row.alpha == 0.99f) 1f else row.alpha
        }
        if (start) {
            mGrid.postDelayed({ warmUp(false) }, 60)
        }
    }

    /** Draws all rows [jump] pixels away from their places and brings them there. */
    private fun startSlide(jump: Int) {
        mSlide?.cancel() // the new slide goes on from where this one is
        val from = (mOffset + jump).coerceIn(-mGrid.height.toFloat(), mGrid.height.toFloat())

        for (row in mLeaving + mArriving) {
            row.clipBounds = null
            row.setLayerType(View.LAYER_TYPE_HARDWARE, null) // fading one picture is cheaper than a row of cards
        }

        val slide = ValueAnimator.ofFloat(0f, 1f)
        slide.duration = PlayerBackground.realDuration(mGrid.context, SLIDE_MS)
        slide.interpolator = DecelerateInterpolator(2f)
        slide.addUpdateListener { moveRows(from, it.animatedValue as Float) }
        slide.addListener(object : AnimatorListenerAdapter() {
            private var mIsCancelled = false

            override fun onAnimationCancel(animation: Animator) {
                mIsCancelled = true
            }

            override fun onAnimationEnd(animation: Animator) {
                mSlide = null
                val offset = mOffset
                endSlide()
                if (mIsCancelled) {
                    mOffset = offset // the next slide goes on from here
                }
            }
        })
        mSlide = slide
        moveRows(from, 0f)
        slide.start()
    }

    /** One step of the slide; [done] goes from 0 to 1. */
    private fun moveRows(from: Float, done: Float) {
        mOffset = from * (1f - done)
        for (i in 0 until mGrid.childCount) {
            mGrid.getChildAt(i).translationY = mRest + mOffset
        }
        for (row in mLeaving) {
            row.alpha = (1f - done * 1.7f).coerceAtLeast(0f)
        }
        for (row in mArriving) {
            row.alpha = done
        }
    }

    /** All rows stand in their places; the ones that left are not drawn any more. */
    private fun endSlide() {
        mOffset = 0f
        for (i in 0 until mGrid.childCount) {
            mGrid.getChildAt(i).translationY = mRest
        }
        for (row in mLeaving + mArriving) {
            endFade(row)
            hideOrShow(row)
        }
        mLeaving.clear()
        mArriving.clear()
    }

    /** Makes a row that was fading normal again. */
    private fun endFade(row: View) {
        row.alpha = 1f
        row.setLayerType(View.LAYER_TYPE_NONE, null)
    }

    /** Draws nothing of a row that is not one of the two. It keeps its place, so Up and Down can still reach it. */
    private fun hideOrShow(row: View) {
        val position = mGrid.getChildAdapterPosition(row)
        if (position == RecyclerView.NO_POSITION) {
            return
        }
        row.clipBounds = if (position in mFirst..mLast) null else mNothing
    }

    private companion object {
        var sIsWarm = false // see warmUp
        const val TOP_DP = 22
        const val SLIDE_MS = 300L
        const val ROWS_AHEAD = 3 // rows that are ready below the ones on the screen
        const val SPARE_CARDS = 6 // about one row
        const val PREPARE_DELAY_MS = 350L
        const val CARD_STEP_MS = 25L
        const val ROW_STEP_MS = 80L
    }
}
