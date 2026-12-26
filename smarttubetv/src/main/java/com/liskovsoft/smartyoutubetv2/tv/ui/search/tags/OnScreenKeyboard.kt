package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import kotlin.math.roundToInt

/**
 * YouNew: YouTube TV style on-screen keyboard for the Search screen.
 * Plain letters in 7 columns, delete / &123 / language down the right side, Space, Clear and Search below.
 * Keys have no tile; the focused key turns into a white rounded box. Works with the remote and a mouse.
 */
class OnScreenKeyboard(context: Context, private val listener: Listener) : LinearLayout(context) {
    /** What the keyboard asks the Search screen to do. */
    interface Listener {
        /** What is in the search box now (it also changes without the keyboard: a suggestion, voice, a real keyboard). */
        fun getText(): String?
        fun onTextChanged(text: String)
        fun onSearch(text: String)

        /** A letter was pressed. */
        fun onType(letters: String) = onTextChanged((getText() ?: "") + letters)

        /** DELETE was pressed: one whole character, also when it is stored as two (emoji). */
        fun onDelete() {
            val text = getText() ?: ""
            if (text.isNotEmpty()) {
                onTextChanged(text.substring(0, text.offsetByCodePoints(text.length, -1)))
            }
        }

        /** Another search language was picked: new suggestions are needed. */
        fun onLanguageChanged() = Unit
    }

    // YouNew: compact keys that follow the screen (a phone gets 28 dp keys, a big TV up to 36 dp);
    // before they were always 44 dp and the keyboard filled most of a phone screen.
    private var keyDp: Int = keyDp(context)
    private var sideDp: Int = (keyDp * SIDE_KEYS).roundToInt()
    private var maxWidthPx = 0
    private var language = KeyboardLanguage.current(context)
    private var symbols = false

    init {
        orientation = VERTICAL
        build()
    }

    /**
     * The room the keyboard really has (the Home screen's search panel on an upright phone is narrower than the
     * screen: the sidebar takes a part). The keys shrink until all of them fit, down to 20 dp; with more room
     * they go back to their normal size. Before, the DELETE / CLEAR column was cut off there.
     */
    fun setMaxWidthPx(maxWidthPx: Int) {
        this.maxWidthPx = maxWidthPx
        if (fittingKeyDp(columns()) != keyDp) {
            build()
        }
    }

    /** Keys in one row of letters. */
    private fun columns(): Int = if (symbols) SYMBOLS[0].size else language.rows()[0].size

    /** The key size with which a row (its keys, a small gap and the side key) fits into the room there is. */
    private fun fittingKeyDp(columns: Int): Int {
        if (maxWidthPx <= 0) {
            return keyDp(context)
        }
        val fitting = ((maxWidthPx / resources.displayMetrics.density - SIDE_GAP) / (columns + SIDE_KEYS)).toInt()
        return maxOf(20, minOf(keyDp(context), fitting))
    }

    /** Moves the remote focus onto the first key (A). Used when the search bar is clicked or touched. */
    fun focusFirstKey(): Boolean {
        val first = firstFocusable(this)
        return first != null && first.requestFocus()
    }

    private var lastKey: View? = null

    /** Remembers the key that had the focus (see getLastKey). */
    override fun requestChildFocus(child: View?, focused: View?) {
        super.requestChildFocus(child, focused)
        lastKey = focused
    }

    /** Back to the key the user came from, or to the first one. */
    fun getLastKey(): View? = lastKey?.takeIf { it.isAttachedToWindow } ?: firstFocusable(this)

    /** Draws all keys for the language in use, or the symbols. */
    private fun build() {
        removeAllViews()
        val rows = if (symbols) SYMBOLS else language.rows()
        val columns = rows[0].size
        keyDp = fittingKeyDp(columns)
        sideDp = (keyDp * SIDE_KEYS).roundToInt()

        for (i in 0 until maxOf(rows.size, SIDE_ROWS)) {
            val line = newLine()
            // Arabic has its own question mark
            val row = rows.getOrElse(i) { emptyList() }.map { if (symbols && language.code == "ar" && it == "?") "؟" else it }
            val pads = List(columns - row.size) { "" }
            // Arabic and Hebrew run from right to left: the first letter is on the right
            for (key in if (language.isRtl && !symbols) (row + pads).reversed() else row + pads) {
                if (key.isEmpty()) {
                    line.addView(spacer(keyDp))
                } else {
                    line.addView(newKey(if (symbols) key else language.label(key), keyDp) { type(key) })
                }
            }
            line.addView(spacer(SIDE_GAP))
            // The labels of the drawn icons are for screen readers and tests
            when (i) {
                0 -> line.addView(newKey("DELETE", sideDp, KeyView.ICON_DELETE, false) { backspace() })
                1 -> line.addView(newKey(if (symbols) language.abc else "&123", sideDp) { switchSymbols() })
                2 -> if (!symbols) { // like YouTube TV: no language key beside the symbols
                    line.addView(newKey("LANGUAGE", sideDp, KeyView.ICON_GLOBE, false) { pickLanguage() })
                }
            }
            addView(line)
        }

        // Like YouTube TV: three grey pills centred under the letters
        val pillDp = (7 * keyDp - 12) / 3
        val bottom = newLine()
        bottom.addView(spacer((columns - 7) * keyDp / 2))
        bottom.addView(newKey(language.space, pillDp, KeyView.ICON_NONE, true) { type(" ") })
        bottom.addView(spacer(6))
        bottom.addView(newKey(language.clear, pillDp, KeyView.ICON_NONE, true) { clear() })
        bottom.addView(spacer(6))
        bottom.addView(newKey(language.search, pillDp, KeyView.ICON_NONE, true) { listener.onSearch(currentText()) })
        addView(bottom)
    }

    /** Letters or symbols. */
    private fun switchSymbols() {
        symbols = !symbols
        build()
        focusSideKey(1)
    }

    /** The globe: the list of languages. The picked one is remembered; it also counts for the suggestions and the voice. */
    private fun pickLanguage() {
        KeyboardLanguageDialog(context) { picked ->
            if (picked !== language) {
                SearchData.instance(context).setKeyboardLanguage(picked.code, language.code)
                language = picked
                build()
                listener.onLanguageChanged()
            }
            focusSideKey(2)
        }.show()
    }

    /** After the keys were drawn again the focus goes back to the same side key, so it can be pressed again. */
    private fun focusSideKey(row: Int) {
        val line = getChildAt(row) as LinearLayout
        line.getChildAt(line.childCount - 1).requestFocus()
    }

    // The keys always work on what the search box shows now. (Before, the keyboard kept its own copy of the text:
    // when the results screen opened with a search, or a suggestion or a voice search filled the box, the next key
    // threw that text away.)
    private fun currentText(): String = listener.getText() ?: ""

    private fun type(s: String) {
        listener.onType(s)
    }

    private fun backspace() {
        listener.onDelete()
    }

    private fun clear() {
        listener.onTextChanged("")
    }

    private fun newLine(): LinearLayout {
        val line = LinearLayout(context)
        line.orientation = HORIZONTAL
        line.isBaselineAligned = false // a smaller label must not push its key down
        line.layoutDirection = View.LAYOUT_DIRECTION_LTR // the keys keep their places in an Arabic app too
        return line
    }

    private fun spacer(widthDp: Int): View {
        val space = View(context)
        space.layoutParams = LayoutParams(dp(context, widthDp), dp(context, keyDp))
        return space
    }

    private fun newKey(label: String, widthDp: Int, onClick: OnClickListener): TextView =
        newKey(label, widthDp, KeyView.ICON_NONE, false, onClick)

    /** One key: a label or an icon; pill = the grey keys of the bottom row. Focused: a white box with dark text. */
    private fun newKey(label: String, widthDp: Int, icon: Int, pill: Boolean, onClick: OnClickListener): TextView {
        val context = context
        val key = KeyView(context, icon)
        key.text = label
        key.gravity = Gravity.CENTER
        key.setSingleLine(true)
        val small = keyDp < 26 // shrunk keys: smaller letters, so the side labels still fit
        key.textSize = (if (label.length > 1) (if (small || label.length > 9) 9 else 11) else (if (small) 15 else 17)).toFloat()
        key.typeface = AppLook.typeface(context, label.length > 1)
        key.isFocusable = true
        key.isClickable = true
        key.setOnClickListener(onClick)
        // SPACE, CLEAR and SEARCH are glass buttons. A letter gets a white box when it is focused or pressed (a finger presses
        // without focusing), and is dark on it.
        if (pill) key.setBackgroundResource(R.drawable.younew_glass_button_states) else key.background = keyBackground(context)
        val onPill = ContextCompat.getColor(context, if (pill) R.color.yn_text_strong else R.color.yn_on_pill)
        key.setTextColor(ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(onPill, onPill, ContextCompat.getColor(context, R.color.yn_key))
        ))
        // Mouse: hovering a key focuses it, so the highlight follows the pointer
        key.setOnHoverListener { v, _ ->
            v.requestFocus()
            false
        }
        val lp = LayoutParams(dp(context, widthDp), dp(context, if (pill) keyDp - 6 else keyDp))
        if (pill) {
            lp.topMargin = dp(context, 4)
        }
        key.layoutParams = lp
        return key
    }

    /** A key that can draw an icon in place of its label. The label stays its text (screen readers, tests). */
    private class KeyView(context: Context, private val icon: Int) : TextView(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val oval = RectF()

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            if (icon == ICON_NONE) {
                super.onDraw(canvas)
                return
            }

            val unit = minOf(width, height) / 33f // drawn for a 33 dp key, grows and shrinks with it
            // A one-line text view scrolls sideways to centre its label: the icon must move with it to stay visible
            val cx = scrollX + width / 2f
            val cy = scrollY + height / 2f
            pen.color = currentTextColor
            pen.style = Paint.Style.STROKE
            pen.strokeWidth = 1.5f * unit
            pen.strokeJoin = Paint.Join.ROUND

            if (icon == ICON_DELETE) {
                path.reset()
                path.moveTo(cx - 9 * unit, cy)
                path.lineTo(cx - 4 * unit, cy - 6 * unit)
                path.lineTo(cx + 8 * unit, cy - 6 * unit)
                path.lineTo(cx + 8 * unit, cy + 6 * unit)
                path.lineTo(cx - 4 * unit, cy + 6 * unit)
                path.close()
                canvas.drawPath(path, pen)
                canvas.drawLine(cx - 1 * unit, cy - 3 * unit, cx + 5 * unit, cy + 3 * unit, pen)
                canvas.drawLine(cx - 1 * unit, cy + 3 * unit, cx + 5 * unit, cy - 3 * unit, pen)
            } else {
                val r = 7 * unit
                canvas.drawCircle(cx, cy, r, pen)
                oval.set(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r)
                canvas.drawOval(oval, pen)
                canvas.drawLine(cx - r, cy, cx + r, cy, pen)
            }
        }

        companion object {
            const val ICON_NONE = 0
            const val ICON_DELETE = 1
            const val ICON_GLOBE = 2
        }
    }

    companion object {
        private const val SIDE_ROWS = 3 // delete, symbols, language
        private const val SIDE_KEYS = 1.5f // width of the right column, in keys
        private const val SIDE_GAP = 4

        // The same symbols in the same places as YouTube TV
        private val SYMBOLS = listOf(
            listOf("1", "2", "3", "&", "#", "(", ")"),
            listOf("4", "5", "6", "@", "!", "?", ":"),
            listOf("7", "8", "9", ".", "-", "_", "\""),
            listOf("0", "/", "$", "%", "+", "[", "]")
        )

        /** Key size in dp: 6 % of the shorter screen side (YouTube TV), between 28 and 33 dp. */
        @JvmStatic
        fun keyDp(context: Context): Int {
            val m = context.resources.displayMetrics
            val shortSideDp = minOf(m.widthPixels, m.heightPixels) / m.density
            return maxOf(28, minOf(33, (shortSideDp * 0.061f).roundToInt()))
        }

        private fun firstFocusable(view: View?): View? {
            if (view == null) {
                return null
            }

            if (view.isFocusable && view !is OnScreenKeyboard) {
                return view
            }

            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    val found = firstFocusable(view.getChildAt(i))
                    if (found != null) {
                        return found
                    }
                }
            }

            return null
        }

        /** Width of the keyboard in pixels. */
        @JvmStatic
        fun getWidthPx(context: Context): Int {
            val key = keyDp(context)
            return dp(context, 7 * key + (key * SIDE_KEYS).roundToInt() + SIDE_GAP + 2)
        }

        /** Height of the keyboard in pixels (5 rows of keys + the Space/Search row). */
        @JvmStatic
        fun getHeightPx(context: Context): Int = dp(context, 6 * keyDp(context) + 8)

        private fun keyBackground(context: Context): StateListDrawable {
            val focused = GradientDrawable()
            focused.setColor(ContextCompat.getColor(context, R.color.yn_pill))
            focused.cornerRadius = dp(context, 8).toFloat()
            val states = StateListDrawable()
            states.addState(intArrayOf(android.R.attr.state_focused), focused)
            states.addState(intArrayOf(android.R.attr.state_pressed), focused)
            states.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
            return states
        }

        private fun dp(context: Context, value: Int): Int = (value * context.resources.displayMetrics.density).toInt()
    }
}
