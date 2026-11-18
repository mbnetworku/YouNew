package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.layout

import android.content.Context
import android.util.AttributeSet
import androidx.leanback.widget.HorizontalGridView
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.sharedutils.mylogger.Log
import kotlin.math.abs

/**
 * NOT working!
 */
class TouchHorizontalGridView : HorizontalGridView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    init {
        addOnScrollListener(object : RecyclerView.OnScrollListener() {
            private var lastState = 0
            private var lastPosition = 0
            private var lastDx = 0

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                lastState = newState
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                if (lastState != RecyclerView.SCROLL_STATE_DRAGGING || dx == 0) {
                    return
                }

                Log.d(TAG, dx)

                val width = recyclerView.layoutManager!!.getChildAt(0)!!.width
                lastDx += dx

                if (abs(lastDx) < width / 2) {
                    return
                }

                if (dy > 0) {
                    lastPosition += 1
                } else {
                    lastPosition -= 1
                }
                recyclerView.smoothScrollToPosition(lastPosition)

                lastDx = 0
            }
        })
    }

    private companion object {
        val TAG: String = TouchHorizontalGridView::class.java.simpleName
    }
}
