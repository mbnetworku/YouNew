package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.layout

import android.content.Context
import android.util.AttributeSet
import androidx.leanback.widget.VerticalGridView
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.sharedutils.mylogger.Log
import kotlin.math.abs

/**
 * NOT working!<br/>
 * lb_rows_fragment.xml<br/>
 * lb_vertical_grid.xml
 */
class TouchVerticalGridView : VerticalGridView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    init {
        addOnScrollListener(object : RecyclerView.OnScrollListener() {
            private var lastState = 0
            private var lastPosition = 0
            private var lastDy = 0

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                lastState = newState
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                if (lastState != RecyclerView.SCROLL_STATE_DRAGGING || dy == 0) {
                    return
                }

                Log.d(TAG, dy)

                val height = recyclerView.layoutManager!!.getChildAt(0)!!.height
                lastDy += dy

                if (abs(lastDy) < height / 2) {
                    return
                }

                if (dy > 0) {
                    lastPosition += 1
                } else {
                    lastPosition -= 1
                }
                recyclerView.smoothScrollToPosition(lastPosition)

                lastDy = 0
            }
        })
    }

    private companion object {
        val TAG: String = TouchVerticalGridView::class.java.simpleName
    }
}
