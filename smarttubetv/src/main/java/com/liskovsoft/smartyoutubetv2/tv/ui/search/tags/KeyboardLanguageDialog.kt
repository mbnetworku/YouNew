package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.misc.GlassDrawable
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: "Select a search language" (like YouTube TV): a panel on the right with the recent languages on top and
 * all others below. OK picks one, Back closes the panel without a change.
 */
class KeyboardLanguageDialog(private val owner: Context, private val onPicked: (KeyboardLanguage) -> Unit) : Dialog(owner) {
    private val list = LinearLayout(owner)
    private val scroll = ScrollView(owner)
    private var first: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = LinearLayout(owner)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(18), dp(18), dp(18), dp(8))
        GlassDrawable.applyTo(card)
        card.addView(text(R.string.younew_language_title, 17f, ContextCompat.getColor(owner, R.color.yn_text_strong), true))
        val about = text(R.string.younew_language_about, 13f, ContextCompat.getColor(owner, R.color.yn_muted), false)
        about.setPadding(0, dp(6), 0, dp(8))
        card.addView(about)

        list.orientation = LinearLayout.VERTICAL
        fillList()
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(list, ViewGroup.LayoutParams(-1, -2))
        card.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val root = FrameLayout(owner)
        root.setPadding(dp(16), dp(16), dp(16), dp(16))
        root.addView(card, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.setLayout(dp(344), ViewGroup.LayoutParams.MATCH_PARENT)
            window.setGravity(Gravity.END)
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND) // the page shines through the glass
            // The same full screen as the page behind it
            (owner as? Activity)?.let { window.decorView.systemUiVisibility = it.window.decorView.systemUiVisibility }
        }

        // Slides in from the side
        val fromEnd = if (owner.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        card.alpha = 0f
        card.translationX = (fromEnd * dp(48)).toFloat()
        card.animate().alpha(1f).translationX(0f).setDuration(180).withEndAction { card.invalidate() }.start()
        first?.requestFocus()
    }

    /** The recent languages (the one in use has a tick), then the others. */
    private fun fillList() {
        val current = KeyboardLanguage.current(owner)
        val recent = SearchData.instance(owner).recentLanguages.mapNotNull { KeyboardLanguage.byCode(it) }.toMutableList()
        if (current !in recent) {
            recent.add(current)
        }

        addHeader(R.string.younew_language_recent)
        recent.forEach { addLanguage(it, it === current) }
        addHeader(R.string.younew_language_all)
        KeyboardLanguage.ALL.filter { it !in recent }.forEach { addLanguage(it, false) }
    }

    /** A small grey title above a group. */
    private fun addHeader(textId: Int) {
        val header = text(textId, 12f, ContextCompat.getColor(owner, R.color.yn_muted), true)
        header.setPadding(0, dp(10), 0, dp(8))
        list.addView(header)
    }

    /** One language: plain, a lighter piece of glass when focused. */
    private fun addLanguage(language: KeyboardLanguage, picked: Boolean) {
        val row = LinearLayout(owner)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(12), 0, dp(12), 0)
        row.isFocusable = true
        row.isClickable = true
        val lit = rounded(ContextCompat.getColor(owner, R.color.yn_glass_pill_focus), 16)
        lit.setStroke(dp(1), ContextCompat.getColor(owner, R.color.yn_glass_pill_edge))
        val background = StateListDrawable()
        ACTIVE.forEach { background.addState(it, lit) }
        background.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        row.background = background

        val onPill = ContextCompat.getColor(owner, R.color.yn_text_strong)
        val colors = ColorStateList(ACTIVE + arrayOf(intArrayOf()), intArrayOf(onPill, onPill, onPill, ContextCompat.getColor(owner, R.color.yn_text)))
        val name = text(0, 15f, 0, true)
        name.text = language.name
        name.setTextColor(colors)
        name.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        name.isDuplicateParentStateEnabled = true
        row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        if (picked) {
            val tick = text(0, 17f, 0, true)
            tick.text = "✓"
            tick.setTextColor(colors)
            tick.isDuplicateParentStateEnabled = true
            row.addView(tick)
        }

        row.setOnFocusChangeListener { v, focused ->
            if (focused) { // keeps the focused row in the middle, so the next ones are visible
                scroll.post { scroll.smoothScrollTo(0, if (v === first) 0 else v.top - (scroll.height - v.height) / 2) }
            }
        }
        row.setOnClickListener {
            dismiss()
            onPicked(language)
        }
        val lp = LinearLayout.LayoutParams(-1, dp(48))
        lp.bottomMargin = dp(5)
        list.addView(row, lp)
        if (first == null) {
            first = row
        }
    }

    /** A text in one size and colour (textId 0 = set later). */
    private fun text(textId: Int, size: Float, color: Int, bold: Boolean): TextView {
        val view = TextView(owner)
        if (textId != 0) {
            view.setText(textId)
        }
        view.textSize = size
        view.setTextColor(color)
        if (bold) {
            view.typeface = AppLook.typeface(owner, true)
        }
        return view
    }

    /** A rounded box in one colour. */
    private fun rounded(color: Int, radiusDp: Int): GradientDrawable {
        val shape = GradientDrawable()
        shape.setColor(color)
        shape.cornerRadius = dp(radiusDp).toFloat()
        return shape
    }

    /** dp to pixels. */
    private fun dp(value: Int): Int = (value * owner.resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        val ACTIVE = arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_hovered),
            intArrayOf(android.R.attr.state_pressed))
    }
}
