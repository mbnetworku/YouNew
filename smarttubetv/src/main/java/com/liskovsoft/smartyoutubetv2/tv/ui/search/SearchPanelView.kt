package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.AttributeSet
import android.view.FocusFinder
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.leanback.widget.BaseGridView
import androidx.leanback.widget.HorizontalGridView
import androidx.leanback.widget.ItemBridgeAdapter
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.KeyboardLanguage
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.OnScreenKeyboard
import com.liskovsoft.smartyoutubetv2.tv.util.WindowSize

/**
 * YouNew: the Search panel inside the Home screen (like YouTube TV).
 * <ul>
 *     <li>wide screen (TV, phone sideways): the mic and the field on top, the suggestions and the compact keyboard
 *     side by side below them, then a row of videos to watch again</li>
 *     <li>narrow screen (phone upright): the keyboard on top, the suggestions below it</li>
 * </ul>
 * The typed text shows in a rounded field above. SEARCH (or a tap on a suggestion) shows the search
 * results in the same place, the mic listens to the voice.
 */
class SearchPanelView(context: Context, private val host: Host) : FrameLayout(context) {
    /** Who shows the results and listens to the voice (the Search section of the Home screen). */
    interface Host {
        /** SEARCH, or a suggestion was chosen. */
        fun onSearch(query: String)

        /** The mic was pressed. */
        fun onVoice()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var query: SearchField? = null
    private var help: TextView? = null
    private var chips: LinearLayout? = null
    private var keyboard: OnScreenKeyboard? = null
    // Follows the setting that turns the search history off
    private val tagProvider = MediaServiceSearchTagProvider(SearchData.instance(context).isSearchHistoryDisabled)
    private var text: String? = ""
    private var released = false
    private var narrow = false
    private var tags: List<Tag>? = null
    private val suggest = Runnable { loadSuggestions(text) }
    private var lastLeft = -1
    private var root: LinearLayout? = null
    private var side = 0
    private var body: LinearLayout? = null
    private var micButton: MicButton? = null
    private var watchBox: View? = null
    private var watchRow: HorizontalGridView? = null
    private var watchAdapter: VideoGroupObjectAdapter? = null

    /**
     * The sidebar opened or closed, or the Home screen slid the panel into place (an animation that runs after
     * the layout, so onLayout does not see it): the visible width changed. Checked before every frame is drawn,
     * which costs one position lookup; the layout is only redone when the panel really moved.
     */
    private val moveWatcher = ViewTreeObserver.OnPreDrawListener {
        val left = leftOnScreen()
        if (Math.abs(left - lastLeft) > 2 && width > 0) {
            lastLeft = left
            post { refit() }
        }
        true
    }

    private val refitTask = Runnable { refit() }

    /**
     * Where the panel begins. The page gliding aside for the open menu does not count as a new place: nothing is laid
     * out again for that short moment.
     */
    private fun leftOnScreen(): Int {
        val place = IntArray(2)
        getLocationOnScreen(place)
        return place[0] - ((parent as? View)?.translationX ?: 0f).toInt()
    }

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
            keyboard.setMaxWidthPx(visible - 2 * side - dp(SUGGESTION_GAP) - dp(140))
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
        val screen = WindowSize.width(this)
        val visible = minOf(width, screen - maxOf(0, leftOnScreen()))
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

    /**
     * Where the remote's arrows go: to the nearest suggestion, key or the mic. The Home screen would send Right to the
     * first suggestion each time. Only the way to the sidebar is left to the Home screen.
     */
    override fun focusSearch(focused: View?, direction: Int): View? {
        if (focused != null && focused === query && direction == View.FOCUS_DOWN) {
            return keyboard?.getLastKey() ?: focused // from the words back to the letters, not to the suggestions
        }

        val next = if (focused != null) FocusFinder.getInstance().findNextFocus(this, focused, direction) else null
        if (next != null) {
            return next
        }

        val toSidebar = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) View.FOCUS_RIGHT else View.FOCUS_LEFT
        return if (focused == null || direction == toSidebar) super.focusSearch(focused, direction) else focused
    }

    /** Coming from the sidebar the focus starts on the mic (like YouTube TV), not on whatever is nearest.
     * After a video or a dialog the focus stays where it was. */
    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean =
        hasFocus() || micButton?.requestFocus() == true || super.onRequestFocusInDescendants(direction, previouslyFocusedRect)

    private fun build(isNarrow: Boolean) {
        val context = context
        narrow = isNarrow
        removeAllViews()
        body = null
        help = null
        watchBox = null
        watchAdapter = null

        val newRoot = LinearLayout(context)
        newRoot.orientation = LinearLayout.VERTICAL
        // an upright phone needs every bit of width for the keyboard
        val newSide = if (isNarrow) dp(12) else resources.getDimensionPixelSize(R.dimen.younew_search_page_side)
        newRoot.setPadding(newSide, 0, newSide, dp(8))
        addView(newRoot, LayoutParams(-1, -1))
        root = newRoot
        side = newSide

        // The mic and the typed text
        val newQuery = SearchField(context)
        val searchBox = GlassSearchBox(context, newQuery)
        query = newQuery
        newQuery.setTextColor(ContextCompat.getColor(context, R.color.yn_text_strong))
        newQuery.setListener(object : SearchField.Listener {
            override fun onEdited(words: String) = onWordsChanged(words)

            override fun onEmptied() {
                keyboard?.getLastKey()?.requestFocus()
            }

            override fun onModeChanged() = showHelp()
        })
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

            override fun onTextChanged(text: String) = onWordsChanged(text)

            // where the cursor of the search box is
            override fun onType(letters: String) {
                query?.insert(letters)
            }

            override fun onDelete() {
                query?.delete()
            }

            override fun onSearch(text: String) {
                search(text)
            }

            override fun onLanguageChanged() {
                showQuery() // the hint
                mainHandler.removeCallbacks(suggest)
                mainHandler.post(suggest)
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
        val mic = searchBox.mic
        micButton = mic
        mic.setOnClickListener { host.onVoice() }

        if (isNarrow) {
            // The typed text and the mic share a line; the keyboard has the whole width below them, then the
            // suggestions. (Mic and keyboard side by side were wider than a phone: the right keys were cut off.)
            val boxLp = LinearLayout.LayoutParams(-1, -2)
            boxLp.bottomMargin = dp(8)
            newRoot.addView(searchBox, boxLp)

            val kbLp = LinearLayout.LayoutParams(-2, -2)
            kbLp.gravity = Gravity.CENTER_HORIZONTAL
            kbLp.bottomMargin = dp(8)
            newRoot.addView(newKeyboard, kbLp)
            newRoot.addView(chipsScroll, LinearLayout.LayoutParams(-1, 0, 1f))
            fitKeyboard()
        } else {
            // Like YouTube TV: the mic and the field on one line, below them the suggestions and the keyboard side by
            // side, and at the bottom the videos to watch again
            val line = LinearLayout(context)
            line.gravity = Gravity.CENTER_VERTICAL
            line.addView(searchBox, LinearLayout.LayoutParams(GlassSearchBox.width(context, visibleOrScreenWidth() - 2 * newSide), -2))
            val helpLp = LinearLayout.LayoutParams(0, -2, 1f)
            helpLp.marginStart = dp(18)
            line.addView(buildHelp(), helpLp)
            val lineLp = LinearLayout.LayoutParams(-1, -2)
            lineLp.bottomMargin = dp(12)
            newRoot.addView(line, lineLp)

            val newBody = LinearLayout(context)
            body = newBody
            newBody.orientation = LinearLayout.HORIZONTAL
            newRoot.addView(newBody, LinearLayout.LayoutParams(-1, 0, 1f))
            val chipsLp = LinearLayout.LayoutParams(minOf(dp(265), (visibleOrScreenWidth() * 0.4f).toInt()), -2)
            chipsLp.marginEnd = dp(SUGGESTION_GAP)
            newBody.addView(chipsScroll, chipsLp)
            newBody.addView(newKeyboard, LinearLayout.LayoutParams(-2, -2))
            newRoot.addView(buildWatchAgain(), LinearLayout.LayoutParams(-1, -2))
            showWatchAgain()
        }
    }

    /** The words were changed with the keyboard or in the box itself. */
    private fun onWordsChanged(words: String) {
        text = words
        showQuery()
        showWatchAgain()
        mainHandler.removeCallbacks(suggest)
        mainHandler.postDelayed(suggest, SUGGEST_DELAY_MS.toLong())
    }

    /** The short help beside the box: which keys move, delete and mark. */
    private fun buildHelp(): View {
        val view = TextView(context)
        help = view
        view.textSize = 13f
        view.setTextColor(ContextCompat.getColor(context, R.color.yn_muted))
        view.typeface = AppLook.typeface(context, false)
        view.maxLines = 2
        view.ellipsize = TextUtils.TruncateAt.END
        view.visibility = View.INVISIBLE
        return view
    }

    /** Shows the help only while the cursor is in the words. */
    private fun showHelp() {
        val help = help ?: return
        val query = query ?: return
        help.visibility = if (query.isFocused) View.VISIBLE else View.INVISIBLE
        help.setText(when {
            query.isInTouchMode -> R.string.younew_edit_help_mouse
            query.isMarking -> R.string.younew_edit_help_marking
            else -> R.string.younew_edit_help
        })
    }

    /** The visible width, or before the first layout the screen's without the collapsed sidebar. */
    private fun visibleOrScreenWidth(): Int {
        val metrics = resources.displayMetrics
        return if (width > 0) visibleWidth() else maxOf(metrics.widthPixels, metrics.heightPixels) - dp(64)
    }

    // ---------------------------------------------------------------- "Watch again"

    /** A title and one row of the videos that were watched on this device. */
    private fun buildWatchAgain(): View {
        val box = LinearLayout(context)
        watchBox = box
        box.orientation = LinearLayout.VERTICAL
        box.clipChildren = false
        box.visibility = View.GONE

        val label = TextView(context)
        label.setText(R.string.younew_watch_again)
        label.setTextColor(ContextCompat.getColor(context, R.color.yn_muted))
        label.textSize = 14f
        label.typeface = AppLook.typeface(context, true)
        val labelLp = LinearLayout.LayoutParams(-2, -2)
        labelLp.topMargin = dp(20)
        labelLp.bottomMargin = dp(10)
        box.addView(label, labelLp)

        val presenter = VideoCardPresenter()
        presenter.setOnItemViewLongPressedListener { _, item ->
            if (item is Video) {
                VideoMenuPresenter.instance(context).showMenu(item)
            }
        }
        val adapter = VideoGroupObjectAdapter(presenter)
        watchAdapter = adapter
        val bridge = ItemBridgeAdapter(adapter)
        bridge.setAdapterListener(object : ItemBridgeAdapter.AdapterListener() {
            override fun onBind(viewHolder: ItemBridgeAdapter.ViewHolder) {
                viewHolder.itemView.isActivated = true // the cards show their title and channel only then
                viewHolder.itemView.setOnClickListener {
                    (viewHolder.item as? Video)?.let { video -> VideoActionPresenter.instance(context).apply(video) }
                }
            }
        })

        val row = HorizontalGridView(context)
        watchRow = row
        row.setRowHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
        row.setItemSpacing(dp(16))
        row.clipToPadding = false
        row.clipChildren = false
        // The first card stays at the left edge, like the rows of the Home screen
        row.windowAlignment = BaseGridView.WINDOW_ALIGN_LOW_EDGE
        row.windowAlignmentOffsetPercent = 0f
        row.windowAlignmentOffset = 0
        row.itemAlignmentOffsetPercent = 0f
        row.adapter = bridge
        box.addView(row, LinearLayout.LayoutParams(-1, -2))
        return box
    }

    /** Fills or hides "Watch again". It shows only while nothing is typed and when the screen is high enough. */
    private fun showWatchAgain() {
        val box = watchBox ?: return
        val adapter = watchAdapter ?: return
        if (released) {
            return
        }

        val metrics = resources.displayMetrics
        val highEnough = minOf(metrics.widthPixels, metrics.heightPixels) / metrics.density >= 480
        val videos = if (highEnough && TextUtils.isEmpty(text)) {
            VideoStateService.instance(context)?.getStates().orEmpty().mapNotNull { it.video }
                .filter { it.videoId != null && it.getTitle() != null }.reversed().distinctBy { it.videoId }.take(MAX_WATCHED)
        } else {
            emptyList()
        }

        val show = videos.isNotEmpty()
        if (show && videos.map { it.videoId } != adapter.getAll().map { it.videoId }) {
            // A new adapter for the bridge would lose the focus; clearing and adding in one step can crash the list
            val hadFocus = box.hasFocus()
            adapter.clear()
            post {
                if (!released && adapter.size() == 0) {
                    adapter.add(videos)
                    if (hadFocus) { // back from a video of this row: it is the first one now
                        watchRow?.scrollToPosition(0)
                        watchRow?.post { watchRow?.requestFocus() }
                    }
                }
            }
        }

        box.visibility = if (show) View.VISIBLE else View.GONE
        body?.let { body ->
            val lp = body.layoutParams as LinearLayout.LayoutParams
            lp.height = if (show) ViewGroup.LayoutParams.WRAP_CONTENT else 0
            lp.weight = if (show) 0f else 1f
            body.layoutParams = lp
        }
    }

    /** Back from a video: it belongs in "Watch again" now. */
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) {
            showWatchAgain()
        }
    }

    /** Puts a text in the field (a spoken search, or the search whose results were just closed). */
    fun setQuery(newText: String) {
        if (text == newText) {
            return
        }
        text = newText
        showQuery()
        showWatchAgain()
        mainHandler.removeCallbacks(suggest)
        mainHandler.post(suggest)
    }

    /** While the mic listens: it is red, and the field shows what was heard so far (null = it stopped listening). */
    fun showListening(heard: String?) {
        micButton?.listening = heard != null
        if (heard == null) {
            showQuery()
            return
        }
        query?.showHint(heard.ifEmpty { context.getString(R.string.younew_listening) })
        query?.setTextColor(ContextCompat.getColor(context, R.color.yn_text_strong))
    }

    private fun showQuery() {
        val query = query ?: return
        if (TextUtils.isEmpty(text)) {
            // In the language of the keyboard; the full hint when that is the language of the app
            val language = KeyboardLanguage.current(context)
            val isAppLanguage = language.code.substringBefore('-') == resources.configuration.locale.language
            query.showHint(if (isAppLanguage) context.getString(R.string.younew_search_hint)
                else language.search.lowercase().replaceFirstChar { it.uppercase() })
            query.setTextColor(ContextCompat.getColor(context, R.color.yn_hint))
        } else {
            query.showWords(text ?: "")
            query.setTextColor(ContextCompat.getColor(context, R.color.yn_text_strong))
        }
    }

    private fun search(text: String?) {
        val query = text?.trim() ?: ""
        if (query.isNotEmpty()) {
            host.onSearch(query)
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
            if (++count >= (if (watchBox?.visibility == View.VISIBLE) MAX_CHIPS_WITH_VIDEOS else MAX_CHIPS)) {
                break
            }
        }
    }

    private fun chipLp(): LinearLayout.LayoutParams {
        // As high as a row of keys, so both columns line up (like YouTube TV)
        return LinearLayout.LayoutParams(-1, dp(OnScreenKeyboard.keyDp(context)))
    }

    /** A suggestion: an icon and the text, no box; a white bar when focused or hovered. */
    private fun newChip(text: String): TextView {
        val chip = TextView(context)
        chip.text = text
        chip.textSize = 14f
        chip.textAlignment = View.TEXT_ALIGNMENT_VIEW_START // Arabic suggestions stay next to their icon too
        chip.typeface = AppLook.typeface(context, true)
        chip.setSingleLine(true)
        chip.ellipsize = TextUtils.TruncateAt.END
        chip.gravity = Gravity.CENTER_VERTICAL
        chip.setPadding(dp(10), 0, dp(10), 0)
        chip.isFocusable = true
        chip.isClickable = true

        val lit = GradientDrawable()
        lit.setColor(ContextCompat.getColor(context, R.color.yn_pill))
        lit.cornerRadius = dp(8).toFloat()
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_focused), lit)
        states.addState(intArrayOf(android.R.attr.state_hovered), lit)
        states.addState(intArrayOf(android.R.attr.state_pressed), lit)
        states.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        chip.background = states
        val onPill = ContextCompat.getColor(context, R.color.yn_on_pill)
        // Dark text on the white pill when focused, hovered or pressed (a finger presses without focusing)
        val colors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_hovered),
                intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(onPill, onPill, onPill, ContextCompat.getColor(context, R.color.yn_text))
        )
        chip.setTextColor(colors)
        ContextCompat.getDrawable(context, R.drawable.younew_ic_search)?.mutate()?.let { drawable ->
            val icon = DrawableCompat.wrap(drawable)
            DrawableCompat.setTintList(icon, colors)
            icon.setBounds(0, 0, dp(16), dp(16))
            chip.setCompoundDrawablesRelative(icon, null, null, null)
            chip.compoundDrawablePadding = dp(12)
        }
        chip.setOnClickListener { search(text) }
        return chip
    }

    fun release() {
        released = true
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    /** The round microphone button (voice search): dark, white when focused (like YouTube TV). */
    internal class MicButton @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
        /** Red while the app listens. */
        var listening = false
            set(value) {
                field = value
                invalidate()
            }
        /** On the glass search box: only the drawing, and a brighter piece with a light edge while it has the focus. */
        var isOnGlass = false
            set(value) {
                field = value
                invalidate()
            }
        private val pill = ContextCompat.getColor(context, R.color.yn_pill)
        private val onPill = ContextCompat.getColor(context, R.color.yn_on_pill)
        private val button = ContextCompat.getColor(context, R.color.yn_button)
        private val lines = ContextCompat.getColor(context, R.color.yn_text)
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glyph = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        init {
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(R.string.younew_search_hint)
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

            fillPaint.color = if (listening) 0xFFFF0033.toInt() else if (isOnGlass) glassColor(active) else if (active) pill else button
            canvas.drawCircle(cx, cy, r, fillPaint)

            if (isOnGlass && active && !listening) {
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = resources.displayMetrics.density
                glyph.color = ContextCompat.getColor(context, R.color.yn_glass_pill_edge)
                canvas.drawCircle(cx, cy, r - glyph.strokeWidth / 2, glyph)
            }

            glyph.color = if (listening) 0xFFF1F1F1.toInt() else if (active && !isOnGlass) onPill else lines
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

        /** The colour of the button on the glass, with and without the focus. */
        private fun glassColor(active: Boolean): Int =
            if (active) ContextCompat.getColor(context, R.color.yn_glass_pill_focus) else 0
    }

    private companion object {
        const val SUGGEST_DELAY_MS = 250
        const val MAX_CHIPS = 10
        const val MAX_CHIPS_WITH_VIDEOS = 5
        const val MAX_WATCHED = 15
        const val SUGGESTION_GAP = 14
    }
}
