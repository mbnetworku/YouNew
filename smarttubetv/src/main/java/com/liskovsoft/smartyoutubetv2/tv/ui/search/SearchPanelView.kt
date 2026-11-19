package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.OnScreenKeyboard
import com.liskovsoft.smartyoutubetv2.tv.util.WindowSize

/**
 * YouNew: the Search panel inside the Home screen (like YouTube TV).
 * <ul>
 *     <li>wide screen (TV, phone sideways): the suggestions list on the left, the round mic button and the compact
 *     keyboard on the right</li>
 *     <li>narrow screen (phone upright): the keyboard on top, the suggestions below it</li>
 * </ul>
 * The typed text shows in a rounded field above. SEARCH (or a tap on a suggestion) opens the search results,
 * the mic opens voice search.
 */
class SearchPanelView(context: Context) : FrameLayout(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var query: TextView? = null
    private var chips: LinearLayout? = null
    private var keyboard: OnScreenKeyboard? = null
    private val tagProvider = MediaServiceSearchTagProvider(false)
    private var text: String? = ""
    private var released = false
    private var narrow = false
    private var tags: List<Tag>? = null
    private val suggest = Runnable { loadSuggestions(text) }
    private var lastLeft = -1
    private var root: LinearLayout? = null
    private var side = 0

    /**
     * The sidebar opened or closed, or the Home screen slid the panel into place (an animation that runs after
     * the layout, so onLayout does not see it): the visible width changed. Checked before every frame is drawn,
     * which costs one position lookup; the layout is only redone when the panel really moved.
     */
    private val moveWatcher = ViewTreeObserver.OnPreDrawListener {
        val place = IntArray(2)
        getLocationOnScreen(place)
        if (place[0] != lastLeft && width > 0) {
            lastLeft = place[0]
            post { refit() }
        }
        true
    }

    private val refitTask = Runnable { refit() }

    init {
        build(isNarrow(0))

        loadSuggestions("") // history / trending when nothing is typed yet
    }

    /**
     * Narrow = a phone held upright. Decided by the room the panel really has (the sidebar takes a part of the
     * screen); before the panel is measured, by the screen without the collapsed sidebar.
     */
    private fun isNarrow(widthPx: Int): Boolean {
        val metrics = resources.displayMetrics
        // (the app is landscape only; before layout the metrics can still report a phone's upright size)
        val widthDp = if (widthPx > 0) widthPx / metrics.density
        else maxOf(metrics.widthPixels, metrics.heightPixels) / metrics.density - 72
        return widthDp < 548
    }

    /** The panel got its size, or another one (phone turned): choose the layout again and fit the keyboard. */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        if (w <= 0) {
            return
        }

        // Not inside the layout pass that reported the size
        post { refit() }
    }

    /**
     * The keyboard may use the width that is really visible, and no more. The Home screen moves this panel right
     * (next to the sidebar) without making it narrower, so its own width can reach past the screen edge: in
     * landscape the DELETE key ended outside the screen. Wide layout: the mic and a column of suggestions share
     * the row with the keyboard.
     */
    private fun fitKeyboard() {
        val keyboard = keyboard
        if (keyboard == null || width <= 0) {
            return
        }

        val visible = visibleWidth()

        // Keep everything inside the visible part: the hidden strip on the right becomes extra padding
        root?.let { root ->
            val right = side + maxOf(0, width - visible)
            if (root.paddingRight != right) {
                root.setPadding(root.paddingLeft, root.paddingTop, right, root.paddingBottom)
            }
        }

        if (narrow) {
            keyboard.setMaxWidthPx(visible - 2 * dp(12))
        } else {
            keyboard.setMaxWidthPx(visible - 2 * dp(24) - dp(52 + 12) - dp(140))
        }

        // Safety net, whatever the cause: when the layout is done, if the keyboard still reaches past the screen's
        // right edge (seen on an Android 5 emulator: keys A to E on the screen, the rest outside), pull the content
        // back in by exactly that overflow.
        keyboard.post { pullKeyboardIn() }
    }

    /** If the keyboard reaches past the screen's right edge, pull the content back in by exactly that overflow. */
    private fun pullKeyboardIn() {
        val root = root
        val keyboard = keyboard
        if (released || root == null || keyboard == null || keyboard.width <= 0) {
            return
        }

        val place = IntArray(2)
        keyboard.getLocationOnScreen(place)
        val over = place[0] + keyboard.width - (WindowSize.width(this) - dp(8))

        if (over > 0) {
            root.setPadding(root.paddingLeft, root.paddingTop, root.paddingRight + over, root.paddingBottom)
        }
    }

    /** The part of this panel's width that is on the screen. */
    private fun visibleWidth(): Int {
        val place = IntArray(2)
        getLocationOnScreen(place)
        val screen = WindowSize.width(this)
        val visible = minOf(width, screen - maxOf(0, place[0]))
        return if (visible > 0) visible else width
    }

    private fun refit() {
        if (released || width <= 0) {
            return
        }

        val isNarrowNow = isNarrow(visibleWidth())
        if (isNarrowNow != narrow) {
            build(isNarrowNow)
            showChips(tags)
        }
        fitKeyboard()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(moveWatcher)

        // Safety net, like the Settings panel has: the Home screen slides this panel into place and a slow device
        // can finish after the fits above, so check once more shortly after it appeared (cheap and harmless)
        postDelayed(refitTask, 500)
        postDelayed(refitTask, 1_500)
        postDelayed(refitTask, 3_000)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(moveWatcher)
        removeCallbacks(refitTask)
        super.onDetachedFromWindow()
    }

    private fun build(isNarrow: Boolean) {
        val context = context
        narrow = isNarrow
        removeAllViews()

        val newRoot = LinearLayout(context)
        newRoot.orientation = LinearLayout.VERTICAL
        val newSide = dp(if (isNarrow) 12 else 24) // an upright phone needs every bit of width for the keyboard
        newRoot.setPadding(newSide, dp(8), newSide, dp(8))
        addView(newRoot, LayoutParams(-1, -1))
        root = newRoot
        side = newSide

        // Title and the typed text
        val title = TextView(context)
        title.setText(R.string.younew_header_search)
        title.setTextColor(Color.WHITE)
        title.textSize = 26f
        title.typeface = Typeface.DEFAULT_BOLD
        newRoot.addView(title, LinearLayout.LayoutParams(-2, -2))

        val newQuery = TextView(context)
        query = newQuery
        newQuery.setTextColor(Color.WHITE)
        newQuery.textSize = 18f
        newQuery.setSingleLine(true)
        newQuery.ellipsize = TextUtils.TruncateAt.START
        newQuery.gravity = Gravity.CENTER_VERTICAL
        newQuery.setPadding(dp(18), 0, dp(18), 0)
        val queryBg = GradientDrawable()
        queryBg.setColor(0xFF272727.toInt())
        queryBg.cornerRadius = dp(22).toFloat()
        queryBg.setStroke(dp(1), 0xFF3A3A3A.toInt()) // soft edge, like the YouTube search field
        newQuery.background = queryBg
        showQuery()

        // Suggestions (chips)
        val newChips = LinearLayout(context)
        chips = newChips
        newChips.orientation = LinearLayout.VERTICAL
        val chipsScroll = ScrollView(context)
        chipsScroll.isVerticalScrollBarEnabled = false
        chipsScroll.addView(newChips, ViewGroup.LayoutParams(-1, -2))

        // Mic + keyboard
        val newKeyboard = OnScreenKeyboard(context, object : OnScreenKeyboard.Listener {
            override fun getText(): String? = text

            override fun onTextChanged(text: String) {
                this@SearchPanelView.text = text
                showQuery()
                mainHandler.removeCallbacks(suggest)
                mainHandler.postDelayed(suggest, SUGGEST_DELAY_MS.toLong())
            }

            override fun onSearch(text: String) {
                search(text)
            }
        })
        keyboard = newKeyboard
        // YouNew: check the keyboard's place after EVERY layout of it, not only once right after fitKeyboard(). The
        // one-time check could run before the keyboard had its new size, and then nothing looked again: on the
        // Android 5 emulator keys A to E stayed at the right edge and the rest outside the screen (an old flake).
        newKeyboard.addOnLayoutChangeListener { _, l, _, r, _, ol, _, or, _ ->
            if (r - l != or - ol || l != ol) {
                post { pullKeyboardIn() }
            }
        }
        val mic = MicButton(context)
        mic.setOnClickListener { SearchPresenter.instance(getContext()).startVoice() }

        if (isNarrow) {
            // The typed text and the mic share a line; the keyboard has the whole width below them, then the
            // suggestions. (Mic and keyboard side by side were wider than a phone: the right keys were cut off.)
            val queryRow = LinearLayout(context)
            queryRow.orientation = LinearLayout.HORIZONTAL
            queryRow.gravity = Gravity.CENTER_VERTICAL
            queryRow.addView(newQuery, LinearLayout.LayoutParams(0, dp(44), 1f))
            val micLp = LinearLayout.LayoutParams(dp(44), dp(44))
            micLp.leftMargin = dp(8)
            queryRow.addView(mic, micLp)
            val rowLp = LinearLayout.LayoutParams(-1, -2)
            rowLp.topMargin = dp(8)
            rowLp.bottomMargin = dp(8)
            newRoot.addView(queryRow, rowLp)

            val kbLp = LinearLayout.LayoutParams(-2, -2)
            kbLp.gravity = Gravity.CENTER_HORIZONTAL
            kbLp.bottomMargin = dp(8)
            newRoot.addView(newKeyboard, kbLp)
            newRoot.addView(chipsScroll, LinearLayout.LayoutParams(-1, 0, 1f))
            fitKeyboard()
        } else {
            val queryLp = LinearLayout.LayoutParams(dp(420), dp(44))
            queryLp.topMargin = dp(8)
            queryLp.bottomMargin = dp(10)
            newRoot.addView(newQuery, queryLp)

            val body = LinearLayout(context)
            body.orientation = LinearLayout.HORIZONTAL
            newRoot.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
            body.addView(chipsScroll, LinearLayout.LayoutParams(0, -1, 1f))
            val right = LinearLayout(context)
            right.orientation = LinearLayout.HORIZONTAL
            right.gravity = Gravity.TOP
            val micLp = LinearLayout.LayoutParams(dp(52), dp(52))
            micLp.topMargin = dp(40)
            micLp.rightMargin = dp(12)
            right.addView(mic, micLp)
            right.addView(newKeyboard, LinearLayout.LayoutParams(-2, -2))
            body.addView(right, LinearLayout.LayoutParams(-2, -1))
        }
    }

    private fun showQuery() {
        val query = query ?: return
        if (TextUtils.isEmpty(text)) {
            query.setText(R.string.younew_search_hint)
            query.setTextColor(0xFF9A9A9A.toInt())
        } else {
            query.text = text
            query.setTextColor(Color.WHITE)
        }
    }

    private fun search(text: String?) {
        val query = text?.trim() ?: ""
        if (query.isNotEmpty()) {
            SearchPresenter.instance(context).startSearch(query)
        }
    }

    private fun loadSuggestions(query: String?) {
        if (released) {
            return
        }

        tagProvider.search(query) { results -> mainHandler.post { showChips(results) } }
    }

    private fun showChips(tags: List<Tag>?) {
        if (released) {
            return
        }

        this.tags = tags // kept, so they can be drawn again when the layout changes (phone turned)
        val chips = chips ?: return
        chips.removeAllViews()
        if (tags == null) {
            return
        }

        var count = 0
        for (tag in tags) {
            val text = tag?.tag
            if (text == null || TextUtils.isEmpty(text)) {
                continue
            }
            chips.addView(newChip(text), chipLp())
            if (++count >= MAX_CHIPS) {
                break
            }
        }
    }

    private fun chipLp(): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(-2, dp(42))
        lp.bottomMargin = dp(10) // a little more air between the suggestion pills
        return lp
    }

    /** A suggestion: a rounded grey pill, white when focused or hovered. */
    private fun newChip(text: String): TextView {
        val chip = TextView(context)
        chip.text = text
        chip.textSize = 17f
        chip.typeface = Typeface.DEFAULT_BOLD
        chip.setSingleLine(true)
        chip.ellipsize = TextUtils.TruncateAt.END
        chip.gravity = Gravity.CENTER_VERTICAL
        chip.setPadding(dp(18), 0, dp(18), 0)
        chip.maxWidth = dp(420)
        chip.isFocusable = true
        chip.isClickable = true

        val lit = GradientDrawable()
        lit.setColor(0xFFF1F1F1.toInt())
        lit.cornerRadius = dp(19).toFloat()
        val normal = GradientDrawable()
        normal.setColor(0xFF3A3A3A.toInt())
        normal.cornerRadius = dp(19).toFloat()
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_focused), lit)
        states.addState(intArrayOf(android.R.attr.state_hovered), lit)
        states.addState(intArrayOf(android.R.attr.state_pressed), lit)
        states.addState(intArrayOf(), normal)
        chip.background = states
        // Dark text on the white pill when focused, hovered or pressed (a finger presses without focusing)
        chip.setTextColor(ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_hovered),
                intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(0xFF0F0F0F.toInt(), 0xFF0F0F0F.toInt(), 0xFF0F0F0F.toInt(), 0xFFF1F1F1.toInt())
        ))
        chip.setOnClickListener { search(text) }
        return chip
    }

    fun release() {
        released = true
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    /** The round white microphone button (voice search). */
    private class MicButton(context: Context) : View(context) {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glyph = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        init {
            isClickable = true
            isFocusable = true
            glyph.style = Paint.Style.FILL
        }

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val active = isFocused || isHovered || isPressed
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(width, height) / 2f

            fillPaint.color = if (active) Color.WHITE else 0xFFEDEDED.toInt()
            canvas.drawCircle(cx, cy, r, fillPaint)

            glyph.color = 0xFF0F0F0F.toInt()
            glyph.style = Paint.Style.FILL
            // the capsule
            rect.set(cx - r * 0.2f, cy - r * 0.5f, cx + r * 0.2f, cy + r * 0.12f)
            canvas.drawRoundRect(rect, r * 0.2f, r * 0.2f, glyph)
            // the cup
            glyph.style = Paint.Style.STROKE
            glyph.strokeWidth = r * 0.1f
            rect.set(cx - r * 0.34f, cy - r * 0.3f, cx + r * 0.34f, cy + r * 0.3f)
            canvas.drawArc(rect, 0f, 180f, false, glyph)
            // the stem
            canvas.drawLine(cx, cy + r * 0.3f, cx, cy + r * 0.5f, glyph)
        }
    }

    private companion object {
        const val SUGGEST_DELAY_MS = 250
        const val MAX_CHIPS = 10
    }
}
