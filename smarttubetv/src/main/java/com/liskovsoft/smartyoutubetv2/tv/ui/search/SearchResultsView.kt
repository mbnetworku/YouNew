package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.FocusFinder
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the second half of the Search page: the mic, the field with the searched text and the filters on one line,
 * and the results below them. OK on the field (or Back) goes back to the keyboard.
 */
class SearchResultsView(context: Context, onVoice: () -> Unit, onEdit: () -> Unit, onFilters: () -> Unit) : LinearLayout(context) {
    private val header = LinearLayout(context)
    private val field = pill(16f, 18)
    private val message = TextView(context)
    /** The rows of results go in here. */
    val container = FrameLayout(context)

    init {
        orientation = VERTICAL
        val side = dp(14)
        header.orientation = HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(side, dp(8), side, dp(8))

        // The same places as on the keyboard page, so nothing jumps
        val mic = SearchPanelView.MicButton(context)
        mic.setOnClickListener { onVoice() }
        val micLp = LayoutParams(dp(36), dp(36))
        micLp.marginEnd = dp(10)
        header.addView(mic, micLp)

        field.ellipsize = TextUtils.TruncateAt.END
        field.setOnClickListener { onEdit() }
        val metrics = resources.displayMetrics
        val room = maxOf(metrics.widthPixels, metrics.heightPixels) - dp(64 + 28 + 46 + 120) // sidebar, sides, mic, filters
        header.addView(field, LayoutParams(minOf(dp(514), room), dp(36)))

        val filters = pill(13f, 16)
        filters.setText(R.string.younew_filters)
        filters.typeface = AppLook.typeface(context, true)
        filters.setOnClickListener { onFilters() }
        val filtersLp = LayoutParams(-2, dp(36))
        filtersLp.marginStart = dp(10)
        header.addView(filters, filtersLp)
        addView(header, LayoutParams(-1, -2))

        container.id = R.id.search_results_container
        val body = FrameLayout(context)
        body.addView(container, FrameLayout.LayoutParams(-1, -1))
        message.setText(R.string.nothing_found)
        message.setTextColor(ContextCompat.getColor(context, R.color.yn_muted))
        message.textSize = 16f
        message.setPadding(side, dp(24), side, 0)
        message.visibility = View.GONE
        body.addView(message, FrameLayout.LayoutParams(-2, -2))
        addView(body, LayoutParams(-1, 0, 1f))
    }

    /** The searched text in the field. */
    fun setQuery(text: String) {
        field.text = text
    }

    /** "Nothing found" instead of an empty page. */
    fun showNothingFound(show: Boolean) {
        message.visibility = if (show) View.VISIBLE else View.GONE
    }

    /** The focus waits on the field while the results load. */
    fun focusField() {
        field.requestFocus()
    }

    /** The first results are here: the focus goes to them, unless the user moved on to another button. */
    fun focusResults() {
        post {
            if (field.isFocused && container.hasFocusable()) {
                container.requestFocus()
            }
        }
    }

    /** Coming back from the sidebar: to the results if there are any. */
    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean =
        (container.hasFocusable() && container.requestFocus()) || field.requestFocus()

    /** Where the arrows go at the edge of the rows: Up to the field, Down from the top line to the results. */
    override fun focusSearch(focused: View?, direction: Int): View? {
        if (focused == null) {
            return super.focusSearch(focused, direction)
        }

        val inHeader = focused.parent === header
        val toSidebar = if (layoutDirection == LAYOUT_DIRECTION_RTL) FOCUS_RIGHT else FOCUS_LEFT
        return when {
            direction == FOCUS_DOWN -> if (inHeader && container.hasFocusable()) container else focused
            direction == FOCUS_UP -> if (inHeader) focused else field
            inHeader -> FocusFinder.getInstance().findNextFocus(header, focused, direction)
                ?: if (direction == toSidebar) super.focusSearch(focused, direction) else focused
            direction == toSidebar -> super.focusSearch(focused, direction)
            else -> focused
        }
    }

    /** A dark rounded button with a text; white with dark text when focused, hovered or pressed. */
    private fun pill(size: Float, sideDp: Int): TextView {
        val view = TextView(context)
        view.textSize = size
        view.setSingleLine(true)
        view.gravity = Gravity.CENTER_VERTICAL
        view.setPadding(dp(sideDp), 0, dp(sideDp), 0)
        view.isFocusable = true
        view.isClickable = true

        val active = arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_hovered),
            intArrayOf(android.R.attr.state_pressed))
        val background = StateListDrawable()
        for (state in active) {
            background.addState(state, rounded(ContextCompat.getColor(context, R.color.yn_pill)))
        }
        background.addState(intArrayOf(), rounded(ContextCompat.getColor(context, R.color.yn_button)))
        view.background = background
        val onPill = ContextCompat.getColor(context, R.color.yn_on_pill)
        view.setTextColor(ColorStateList(active + arrayOf(intArrayOf()), intArrayOf(onPill, onPill, onPill, ContextCompat.getColor(context, R.color.yn_text))))
        return view
    }

    /** A fully rounded shape in one colour. */
    private fun rounded(color: Int): GradientDrawable {
        val shape = GradientDrawable()
        shape.setColor(color)
        shape.cornerRadius = dp(22).toFloat()
        return shape
    }

    /** dp to pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
