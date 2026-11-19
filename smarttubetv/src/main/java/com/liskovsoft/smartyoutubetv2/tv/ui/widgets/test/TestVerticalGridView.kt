package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.test

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.leanback.widget.VerticalGridView

/**
 * A grid that only passes every focus call on, so a debugger can stop in each of them.
 */
class TestVerticalGridView : VerticalGridView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect)
    }

    override fun focusSearch(direction: Int): View? {
        return super.focusSearch(direction)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
    }

    override fun dispatchGenericFocusedEvent(event: MotionEvent?): Boolean {
        return super.dispatchGenericFocusedEvent(event)
    }

    override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        return super.requestFocus(direction, previouslyFocusedRect)
    }

    override fun restoreDefaultFocus(): Boolean {
        return super.restoreDefaultFocus()
    }

    override fun requestChildFocus(child: View?, focused: View?) {
        super.requestChildFocus(child, focused)
    }

    override fun setDescendantFocusability(focusability: Int) {
        super.setDescendantFocusability(focusability)
    }

    override fun setOnFocusChangeListener(l: View.OnFocusChangeListener?) {
        super.setOnFocusChangeListener(l)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
    }

    override fun setFocusable(focusable: Boolean) {
        super.setFocusable(focusable)
    }

    override fun setFocusable(focusable: Int) {
        super.setFocusable(focusable)
    }

    override fun setFocusableInTouchMode(focusableInTouchMode: Boolean) {
        super.setFocusableInTouchMode(focusableInTouchMode)
    }
}
