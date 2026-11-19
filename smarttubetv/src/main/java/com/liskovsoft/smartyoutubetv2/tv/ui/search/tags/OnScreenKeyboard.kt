package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

/**
 * YouNew: YouTube TV style on-screen keyboard for the Search screen.
 * Plain letters in 7 columns, Delete / Clear / &123 / Arabic down the right side, Space and Search below.
 * Keys have no tile; the focused key turns into a white rounded box. Works with the remote and a mouse.
 */
class OnScreenKeyboard(context: Context, private val listener: Listener) : LinearLayout(context) {
    /** What the keyboard asks the Search screen to do. */
    interface Listener {
        /** What is in the search box now (it also changes without the keyboard: a suggestion, voice, a real keyboard). */
        fun getText(): String?
        fun onTextChanged(text: String)
        fun onSearch(text: String)
    }

    // YouNew: compact keys that follow the screen (a phone gets 28 dp keys, a big TV up to 36 dp);
    // before they were always 44 dp and the keyboard filled most of a phone screen.
    private var keyDp: Int = keyDp(context)
    private var sideDp: Int = (keyDp * 2.7f).roundToInt()
    private var mode = MODE_EN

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
        val density = resources.displayMetrics.density
        // one row = 7 keys + a 10 dp gap + the side key (2.7 keys)
        val fitting = ((maxWidthPx / density - 10) / 9.7f).toInt()
        val key = maxOf(20, minOf(keyDp(context), fitting))

        if (key != keyDp) {
            keyDp = key
            sideDp = (keyDp * 2.7f).roundToInt()
            build()
        }
    }

    /** Moves the remote focus onto the first key (A). Used when the search bar is clicked or touched. */
    fun focusFirstKey(): Boolean {
        val first = firstFocusable(this)
        return first != null && first.requestFocus()
    }

    private fun build() {
        removeAllViews()
        val rows = when (mode) {
            MODE_AR -> ROWS_AR
            MODE_NUM -> ROWS_NUM
            else -> ROWS_EN
        }
        val side = arrayOf(
            if (mode == MODE_AR) "حذف" else "DELETE",
            if (mode == MODE_AR) "مسح" else "CLEAR",
            if (mode == MODE_NUM) "ABC" else "&123",
            if (mode == MODE_AR) "ENG" else "عربي"
        )

        for (i in 0 until maxOf(rows.size, side.size)) {
            val line = newLine()
            val row = if (i < rows.size) rows[i] else emptyArray()
            for (key in row) {
                line.addView(newKey(if (mode == MODE_EN) key.uppercase(Locale.ROOT) else key, keyDp) { type(key) })
            }
            for (pad in row.size until 7) {
                line.addView(spacer(keyDp))
            }
            line.addView(spacer(10))
            if (i < side.size) {
                line.addView(newKey(side[i], sideDp, sideAction(i)))
            }
            addView(line)
        }

        val bottom = newLine()
        bottom.addView(spacer(keyDp))
        bottom.addView(newKey(if (mode == MODE_AR) "مسافة" else "SPACE", 2 * keyDp + 20) { type(" ") })
        bottom.addView(spacer(8))
        bottom.addView(newKey(if (mode == MODE_AR) "بحث" else "SEARCH", 2 * keyDp + 20) { listener.onSearch(currentText()) })
        addView(bottom)
    }

    private fun sideAction(index: Int): OnClickListener {
        return when (index) {
            0 -> OnClickListener { backspace() }
            1 -> OnClickListener { clear() }
            2 -> OnClickListener { switchMode(if (mode == MODE_NUM) MODE_EN else MODE_NUM, 2) }
            else -> OnClickListener { switchMode(if (mode == MODE_AR) MODE_EN else MODE_AR, 3) }
        }
    }

    // Changes the letters. Focus goes back to the same side key so it can be pressed again.
    private fun switchMode(newMode: Int, sideIndex: Int) {
        mode = newMode
        build()
        val line = getChildAt(sideIndex) as LinearLayout
        line.getChildAt(line.childCount - 1).requestFocus()
    }

    // The keys always work on what the search box shows now. (Before, the keyboard kept its own copy of the text:
    // when the results screen opened with a search, or a suggestion or a voice search filled the box, the next key
    // threw that text away.)
    private fun currentText(): String = listener.getText() ?: ""

    private fun type(s: String) {
        listener.onTextChanged(currentText() + s)
    }

    private fun backspace() {
        val text = currentText()
        if (text.isNotEmpty()) {
            // one whole character, also when it is stored as two (emoji)
            listener.onTextChanged(text.substring(0, text.offsetByCodePoints(text.length, -1)))
        }
    }

    private fun clear() {
        listener.onTextChanged("")
    }

    private fun newLine(): LinearLayout {
        val line = LinearLayout(context)
        line.orientation = HORIZONTAL
        return line
    }

    private fun spacer(widthDp: Int): View {
        val space = View(context)
        space.layoutParams = LayoutParams(dp(context, widthDp), dp(context, keyDp))
        return space
    }

    /** One key: just the label; when focused, a white rounded box with dark text. */
    private fun newKey(label: String, widthDp: Int, onClick: OnClickListener): TextView {
        val context = context
        val key = TextView(context)
        key.text = label
        key.gravity = Gravity.CENTER
        val small = keyDp < 26 // shrunk keys: smaller letters, so the side labels still fit
        key.textSize = (if (label.length > 1) (if (small) 10 else 12) else (if (small) 15 else 17)).toFloat()
        key.typeface = Typeface.DEFAULT_BOLD
        key.isFocusable = true
        key.isClickable = true
        key.setOnClickListener(onClick)
        key.background = keyBackground(context)
        // Dark text on the white box of a focused or pressed key (a finger presses without focusing)
        key.setTextColor(ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(Color.parseColor("#0F0F0F"), Color.parseColor("#0F0F0F"), Color.parseColor("#F1F1F1"))
        ))
        // Mouse: hovering a key focuses it, so the highlight follows the pointer
        key.setOnHoverListener { v, _ ->
            v.requestFocus()
            false
        }
        key.layoutParams = LayoutParams(dp(context, widthDp), dp(context, keyDp))
        return key
    }

    companion object {
        private const val MODE_EN = 0
        private const val MODE_AR = 1
        private const val MODE_NUM = 2

        private val ROWS_EN = arrayOf(
            arrayOf("a", "b", "c", "d", "e", "f", "g"),
            arrayOf("h", "i", "j", "k", "l", "m", "n"),
            arrayOf("o", "p", "q", "r", "s", "t", "u"),
            arrayOf("v", "w", "x", "y", "z", "-", "'")
        )
        private val ROWS_AR = arrayOf(
            arrayOf("ا", "ب", "ت", "ث", "ج", "ح", "خ"),
            arrayOf("د", "ذ", "ر", "ز", "س", "ش", "ص"),
            arrayOf("ض", "ط", "ظ", "ع", "غ", "ف", "ق"),
            arrayOf("ك", "ل", "م", "ن", "ه", "و", "ي"),
            arrayOf("ة", "ء", "أ", "إ", "آ", "ى", "ئ")
        )
        private val ROWS_NUM = arrayOf(
            arrayOf("1", "2", "3", "4", "5", "6", "7"),
            arrayOf("8", "9", "0", ".", "@", "_", "&"),
            arrayOf("#", "!", "?", "+", "/", ":", "ؤ")
        )

        /** Key size in dp: 7 % of the shorter screen side, between 28 and 36 dp. */
        @JvmStatic
        fun keyDp(context: Context): Int {
            val m = context.resources.displayMetrics
            val shortSideDp = minOf(m.widthPixels, m.heightPixels) / m.density
            return maxOf(28, minOf(36, (shortSideDp * 0.07f).roundToInt()))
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
            return dp(context, 7 * key + (key * 2.7f).roundToInt() + 16)
        }

        /** Height of the keyboard in pixels (5 rows of keys + the Space/Search row). */
        @JvmStatic
        fun getHeightPx(context: Context): Int = dp(context, 6 * keyDp(context) + 8)

        private fun keyBackground(context: Context): StateListDrawable {
            val focused = GradientDrawable()
            focused.setColor(Color.parseColor("#F1F1F1"))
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
