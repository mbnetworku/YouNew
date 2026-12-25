package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.leanback.widget.ItemBridgeAdapter
import androidx.leanback.widget.ListRowPresenter
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.tv.R
import androidx.leanback.R as LeanbackR

/**
 * YouNew: video cards that wait for their use. Making a card takes several times longer than filling it with a video, so the
 * screen stood still whenever a page had to make all its cards at once. Now the cards of a page that has been closed come back
 * here and the next page uses them, and a few more are made while nothing moves. Every screen (activity) has its own stock.
 */
class CardStock private constructor() {
    private val mCards = ArrayList<VideoCard>()

    /** A ready card for a list with this context, or null if there is none. */
    fun take(context: Context): VideoCard? {
        val index = mCards.indexOfLast { it.context === context }

        return if (index >= 0) mCards.removeAt(index) else null
    }

    /** Are there fewer cards than this for lists with this context? */
    fun isShort(context: Context, count: Int): Boolean = mCards.count { it.context === context } < count

    /** Makes one card and keeps it. */
    fun makeOne(context: Context) {
        mCards.add(VideoCard(context))
    }

    /** Takes back a card that no list needs any more, and removes what its last list has put on it. */
    private fun giveBack(card: VideoCard) {
        (card.parent as? ViewGroup)?.removeView(card)
        card.isSelected = false
        card.look = null
        card.isPressed = false
        card.scaleX = 1f
        card.scaleY = 1f
        card.onFocusChangeListener = null // every list puts its own one on top of the one it finds
        card.setOnClickListener(null)
        card.setOnLongClickListener(null)
        card.setOnKeyListener(null)
        card.setTag(LeanbackR.id.lb_focus_animator, null) // holds the zoom of the last list
        card.clipToOutline = false
        card.outlineProvider = ViewOutlineProvider.BACKGROUND
        card.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        if (mCards.size < MOST_CARDS) {
            mCards.add(card)
        }
    }

    /** Takes all cards out of a list of videos that nobody sees any more. */
    private fun empty(list: RecyclerView) {
        val types = (list.adapter as? ItemBridgeAdapter)?.presenterMapper?.size ?: return
        list.swapAdapter(null, true) // the cards go into the pool of the list
        for (type in 0 until types) {
            while (true) {
                val holder = list.recycledViewPool.getRecycledView(type) ?: break
                ((holder as? ItemBridgeAdapter.ViewHolder)?.viewHolder?.view as? VideoCard)?.let { giveBack(it) }
            }
        }
    }

    companion object {
        private const val MOST_CARDS = 32
        private const val FIRST_MS = 60L
        private const val STEP_MS = 30L

        /** The stock of the screen that this context belongs to. */
        fun of(context: Context): CardStock? {
            var owner: Context? = context
            while (owner is ContextWrapper && owner !is Activity) {
                owner = owner.baseContext
            }
            val root = (owner as? Activity)?.window?.decorView ?: return null

            return root.getTag(R.id.card_stock) as? CardStock ?: CardStock().also { root.setTag(R.id.card_stock, it) }
        }

        /** Call it when a page is being closed: a moment later its cards go back into the stock, one row at a time. */
        fun takeFrom(page: RecyclerView?) {
            val stock = of((page ?: return).context) ?: return
            val handler = Handler(Looper.getMainLooper())
            val lists = ArrayDeque<RecyclerView>()

            for (i in 0 until page.childCount) {
                val row = (page.getChildViewHolder(page.getChildAt(i)) as? ItemBridgeAdapter.ViewHolder)?.viewHolder
                (row as? ListRowPresenter.ViewHolder)?.let { lists.add(it.gridView) }
            }
            if (lists.isEmpty()) {
                lists.add(page) // the cards are right in the page
            }

            fun next() {
                if (isStillUsed(page)) {
                    return
                }
                lists.removeFirstOrNull()?.let {
                    stock.empty(it)
                    handler.postDelayed({ next() }, STEP_MS)
                }
            }
            handler.postDelayed({ next() }, FIRST_MS)
        }

        /** Is the page on the screen after all, or is its whole screen gone? */
        private fun isStillUsed(page: View): Boolean {
            var owner: Context? = page.context
            while (owner is ContextWrapper && owner !is Activity) {
                owner = owner.baseContext
            }

            return page.isAttachedToWindow || (owner as? Activity)?.isDestroyed != false
        }
    }
}
