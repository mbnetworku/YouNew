package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.GlassPanelView
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the microphone and the search words on one small piece of dark glass. The same place, size and look as the search
 * box of the Home screen, so it seems to stay where it is when the Search page opens.
 */
class GlassSearchBox(
    context: Context,
    /** The search words. */
    val field: TextView = TextView(context)
) : FrameLayout(context) {
    private val glass = GlassPanelView(context)
    internal val mic = SearchPanelView.MicButton(context)

    init {
        val edge = resources.getDimensionPixelSize(R.dimen.younew_top_glass_edge)
        val height = resources.getDimensionPixelSize(R.dimen.browse_search_pill_height)

        glass.setBaseColor(ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.brandColor)))
        glass.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(glass, LayoutParams(-1, height + 2 * edge))

        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(edge, edge, edge, edge)
        addView(row, LayoutParams(-1, -2))

        mic.isOnGlass = true
        row.addView(mic, LinearLayout.LayoutParams(height, height))

        field.textSize = 14f
        field.setSingleLine(true)
        field.gravity = Gravity.CENTER_VERTICAL
        field.textAlignment = View.TEXT_ALIGNMENT_VIEW_START // English words begin next to the mic in Arabic too
        field.setPaddingRelative(edge * 3 / 2, 0, edge * 3 / 2, 0)
        val fieldLp = LinearLayout.LayoutParams(0, height, 1f)
        fieldLp.marginStart = edge / 2
        row.addView(field, fieldLp)
    }

    /** Makes the search words a button: OK on them, or a click anywhere on the glass. */
    fun setOnFieldClick(action: () -> Unit) {
        field.isFocusable = true
        field.setBackgroundResource(R.drawable.younew_top_search_bg)
        field.setTextColor(ContextCompat.getColorStateList(context, R.color.younew_top_search_text))
        field.setOnClickListener { action() }
        glass.setOnClickListener { action() } // a mouse may hit the edge
    }

    /** The videos below, whose light falls into the glass. */
    fun setBehind(page: View) {
        glass.setBehind(page)
    }

    companion object {
        /** As wide as on the Home screen, but never wider than the room there is. */
        fun width(context: Context, room: Int): Int {
            val size = context.resources
            val edge = size.getDimensionPixelSize(R.dimen.younew_top_glass_edge)
            return minOf(room, 2 * edge + size.getDimensionPixelSize(R.dimen.browse_search_pill_height) + edge / 2 +
                size.getDimensionPixelSize(R.dimen.younew_top_search_width))
        }
    }
}
