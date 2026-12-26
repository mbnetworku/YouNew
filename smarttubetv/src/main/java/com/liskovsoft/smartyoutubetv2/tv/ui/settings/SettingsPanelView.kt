package com.liskovsoft.smartyoutubetv2.tv.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.FocusFinder
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager
import com.liskovsoft.smartyoutubetv2.common.misc.AppUpdater
import com.liskovsoft.smartyoutubetv2.common.misc.MoreApps
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import com.liskovsoft.smartyoutubetv2.tv.util.WindowSize
import java.util.Locale

/**
 * YouNew: the Settings panel, drawn as tabs. The pages are a row of tabs along the top (Accounts, General, Player,
 * ...) and the options of the chosen page are in one rounded card below, so a click or a touch on either always works.
 * <br>
 * It is a plain view, so it can live inside the Home screen (next to the sidebar, see SettingsPanelFragment)
 * or fill a screen of its own (SettingsScreenActivity).
 * <br>
 * Remote: Left/Right choose a tab, Down goes into its options, Up comes back to the tabs. Mouse or touch: click a
 * tab, click an option. The row of tabs scrolls sideways when the screen is narrow (a phone).
 * <br>
 * Choices open inside the page (no pop-up): a click on a choice row unfolds its list right under it.
 * <br>
 * No motion: nothing slides, fades or grows (the owner found it slow). Only the colour of the focused or pressed
 * item changes.
 * <br>
 * Settings > About shows a progress bar under "Check for updates now" while an update is looked for or downloaded.
 * <br>
 * The options come from the same presenters as before (they build option lists for AppDialogPresenter);
 * this panel draws those lists itself. See [AppDialogPresenter.setCapture].
 *
 * @param startPage   the page to show first (-1: the first one on a wide panel, the list on a narrow one)
 * @param openOptions on a narrow panel, show the options of `startPage` at once
 * @param takeFocus   move the remote focus into the panel (a full screen does; the Home screen keeps it on the sidebar)
 */
class SettingsPanelView(
    context: Context,
    private val host: Host?,
    private val startPage: Int,
    private val openOptions: Boolean,
    private val takeFocus: Boolean
) : FrameLayout(context) {
    /** Who shows the panel: told when the user leaves the list of pages with the back arrow. */
    fun interface Host {
        fun onClose()
    }

    // The colours, dark or white
    private val textColor = ContextCompat.getColor(context, R.color.yn_text_strong)
    private val mutedColor = ContextCompat.getColor(context, R.color.yn_muted)
    private val cardColor = ContextCompat.getColor(context, R.color.yn_card)
    private val hoverColor = ContextCompat.getColor(context, R.color.yn_hover)
    private val pressedColor = ContextCompat.getColor(context, R.color.yn_pressed)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pageViews: MutableList<View> = ArrayList()
    private val rows: MutableList<View> = ArrayList()
    private val onFinishCallbacks: MutableList<Runnable> = ArrayList()
    private var pages: List<SettingsItem> = ArrayList()
    private var content: LinearLayout? = null
    private var scroll: ScrollView? = null
    private var pageIconRes = 0
    private var collapseOpenChoices: Runnable? = null
    private var leftPanel: ViewGroup? = null // scrolls when the list of pages is taller than the screen
    private var leftList: LinearLayout? = null
    private var lastLeft = -1
    private var lastTop = -1
    private var twoPane = false

    /** YouTube TV look: the list of pages down the left, the options of the chosen page on the right (wide screens). */
    private var vertical = false
    private var showingOptions = false
    private var currentPage = -1
    private var holdPageUntil = 0L // until then the focus alone doesn't open another page
    private var loadId = 0
    private var pendingPage: Runnable? = null
    private var focusPage = -1

    // The Home screen slides the panel when the sidebar opens or closes WITHOUT laying the panel out again, so
    // onLayout never saw the move: a panel made while the sidebar was open stayed as narrow as it was then, and
    // its page names were cut off on a phone. Its place is now looked at before every frame; when it has moved
    // and come to rest, the panel is measured again.
    private val place = IntArray(2)
    private val measureAgain = Runnable { requestLayout() }
    private val watchPlace = ViewTreeObserver.OnPreDrawListener {
        getLocationOnScreen(place)
        if (place[0] != lastLeft || place[1] != lastTop) {
            lastLeft = place[0]
            lastTop = place[1]
            mainHandler.removeCallbacks(measureAgain)
            mainHandler.postDelayed(measureAgain, 80)
        }
        true
    }

    init {
        pages = AppDataSourceManager.instance().getSettingItems(context)

        addView(buildScreen())

        val start = (if (startPage < 0) 0 else startPage).coerceAtMost(pages.size - 1).coerceAtLeast(0)

        if (twoPane || (openOptions && startPage >= 0)) {
            showPage(start)
            showOptions(true)
        }

        focusPage = start
        if (takeFocus && start < pageViews.size) {
            pageViews[start].requestFocus()
        }
    }

    /**
     * The Home screen moves this panel to the right when the sidebar is expanded, but gives it the same width as
     * before, so its right part would be cut off by the edge of the screen. The panel takes only the part of the
     * screen that is really left (and the same for the height).
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val at = IntArray(2)
        getLocationOnScreen(at)

        // YouNew: the size of the window, not Resources' display metrics (they can be the upright size of a phone
        // that is turned sideways: Settings then used only the left half of the screen)
        val widthSpec = fitSpec(widthMeasureSpec, visibleWidth(at[0]))
        val heightSpec = fitSpec(heightMeasureSpec, WindowSize.height(this) - maxOf(0, at[1]))
        super.onMeasure(widthSpec, heightSpec)
    }

    /**
     * How wide the part of the panel is that can be seen. The sidebar pushes the panel out of the screen on the other
     * side: on the right, or on the left in Arabic, where the values of the options were cut off.
     */
    private fun visibleWidth(leftOnScreen: Int): Int {
        val window = WindowSize.width(this)

        return if (layoutDirection == View.LAYOUT_DIRECTION_RTL && width > 0) {
            minOf(window, leftOnScreen + width)
        } else {
            window - maxOf(0, leftOnScreen)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)

        // The panel was moved (the sidebar opened or closed): measure again with what is visible now
        val at = IntArray(2)
        getLocationOnScreen(at)
        if (at[0] != lastLeft || at[1] != lastTop) {
            lastLeft = at[0]
            lastTop = at[1]
            post { requestLayout() }
        }
    }

    /** The place the panel is in got another width (phone turned, or the real size is known now): choose the layout again. */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        // The look is chosen by the WINDOW's width, not by the panel's own: the Home screen changes the panel's width
        // while the sidebar opens and closes, and a look that flipped with it made the panel rebuild again and again
        // (a blank panel when two loads crossed).
        if (w > 0 && wantVertical(WindowSize.width(this)) != vertical) {
            rebuild()
        }
    }

    /** Wide enough (about 520 dp) for the YouTube TV look: pages on the left. Narrower: the pages are tabs on top. */
    private fun wantVertical(widthPx: Int): Boolean {
        val density = resources.displayMetrics.density
        return widthPx / density >= 520f
    }

    private fun rebuild() {
        val page = currentPage
        val showing = showingOptions
        currentPage = -1
        pageViews.clear()
        rows.clear()
        ++loadId // drop a page that was still loading

        removeAllViews()
        addView(buildScreen())

        if (page >= 0) {
            showPage(page)
            showOptions(showing || twoPane)

            if (takeFocus) { // a full screen: the chosen page keeps the remote focus after the rebuild
                post {
                    if (page < pageViews.size) {
                        pageViews[page].requestFocus()
                    }
                }
            }
        }
    }

    /** Goes back one step inside the panel. Returns false when there is nothing to go back to (the list of pages is shown). */
    fun onBack(): Boolean {
        // An unfolded list folds first, then the options go back to the list of pages (like YouTube TV)
        val openChoices = collapseOpenChoices
        if (openChoices != null) {
            openChoices.run()
            return true
        }
        if (vertical && content?.hasFocus() == true) {
            val page = pageViews.getOrNull(currentPage)
            if (page != null && page.requestFocus()) {
                return true
            }
        }
        if (!twoPane && showingOptions) {
            showOptions(false)
            return true
        }

        return false
    }

    /**
     * Where the remote's arrows go. Without this the Home screen answers first, and it sends Right to the first thing
     * in the panel: from any page you landed on "Accounts" and never in the options of the page.
     */
    override fun focusSearch(focused: View?, direction: Int): View? {
        val options = content
        if (!vertical || focused == null || options == null) {
            return super.focusSearch(focused, direction)
        }

        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        val toOptions = if (rtl) View.FOCUS_LEFT else View.FOCUS_RIGHT
        val toPages = if (rtl) View.FOCUS_RIGHT else View.FOCUS_LEFT
        val inOptions = isInside(focused, options)
        val column: ViewGroup = if (inOptions) options else leftList ?: return super.focusSearch(focused, direction)
        val next = FocusFinder.getInstance().findNextFocus(column, focused, direction)

        return when {
            next != null && (inOptions || direction != toOptions) -> next
            inOptions && direction == toPages -> pageViews.getOrNull(currentPage) ?: focused
            !inOptions && direction == toOptions -> rows.firstOrNull { it.isShown } ?: focused
            !inOptions && direction == toPages -> super.focusSearch(focused, direction) // the sidebar
            else -> focused // the end of the list: stay there
        }
    }

    /**
     * YouNew: coming from the sidebar, the remote lands on the page that is shown. Android chose the page next to the
     * sidebar's "Settings" entry, at the bottom of the screen: always "About".
     * The Home screen also asks when the app comes back from another window (Android's installer, for one). The remote is
     * in the panel already then and must stay where it was: Android chose the first page, "Often used".
     */
    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: android.graphics.Rect?): Boolean {
        if (vertical && hasFocus()) {
            return true
        }
        val page = pageViews.getOrNull(currentPage)
        if (vertical && page != null && page.requestFocus()) {
            return true
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect)
    }

    private fun isInside(view: View, group: ViewGroup): Boolean {
        var parent = view.parent
        while (parent != null) {
            if (parent === group) {
                return true
            }
            parent = parent.parent
        }
        return false
    }

    private fun onBackPressed() {
        if (!onBack()) {
            host?.onClose()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post { requestLayout() } // measure again once the window's size is known
        post { // the window's size is known now: the look may need to change once (never again while it is open)
            if (isAttachedToWindow && wantVertical(WindowSize.width(this)) != vertical) {
                rebuild()
            }
        }

        // The focus request in the constructor came too early (the view was not on the screen): the back arrow, the
        // first thing that can take the focus, got it. The chosen page gets it now.
        if (takeFocus) {
            post {
                if (focusPage >= 0 && focusPage < pageViews.size && !pageViews[focusPage].hasFocus()) {
                    pageViews[focusPage].requestFocus()
                }
            }
        }
        viewTreeObserver.addOnPreDrawListener(watchPlace)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(watchPlace)
        mainHandler.removeCallbacksAndMessages(null)
        AppDialogPresenter.instance(context).setCapture(null)
        runFinishCallbacks() // some pages ask for a restart or a refresh when you leave them
        super.onDetachedFromWindow()
    }

    private fun runFinishCallbacks() {
        val callbacks = ArrayList(onFinishCallbacks)
        onFinishCallbacks.clear()

        for (callback in callbacks) {
            try {
                callback.run()
            } catch (e: RuntimeException) {
                Log.e(TAG, "Finish callback error: %s", e.message)
            }
        }
    }

    private fun getString(resId: Int): String = context.getString(resId)

    private fun isFinishing(): Boolean = !isAttachedToWindow

    // ---------------------------------------------------------------- screen

    private fun buildScreen(): View {
        twoPane = true
        vertical = wantVertical(WindowSize.width(this))
        if (vertical) {
            return buildVerticalScreen()
        }
        // YouNew: the window's real width (the display metrics can report the upright size of a phone held sideways)
        val narrow = WindowSize.width(this) / resources.displayMetrics.density < 600f

        val root = LinearLayout(context)
        root.orientation = LinearLayout.VERTICAL

        // Top: back arrow and the row of tabs (scrolls sideways when it is wider than the screen)
        val bar = LinearLayout(context)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPaddingRelative(dp(if (narrow) 8 else 24), dp(8), dp(if (narrow) 8 else 24), dp(4))
        bar.addView(backArrow())

        val tabScroll = HorizontalScrollView(context)
        tabScroll.isHorizontalScrollBarEnabled = false
        tabScroll.clipToPadding = false
        leftPanel = tabScroll
        val tabs = LinearLayout(context)
        leftList = tabs
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.gravity = Gravity.CENTER_VERTICAL
        tabScroll.addView(tabs, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val tabScrollParams = LinearLayout.LayoutParams(0, dp(52), 1f)
        tabScrollParams.marginStart = dp(8)
        bar.addView(tabScroll, tabScrollParams)
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        for (index in pages.indices) {
            val tab = LinearLayout(context)
            tab.orientation = LinearLayout.HORIZONTAL
            tab.gravity = Gravity.CENTER_VERTICAL
            tab.setPaddingRelative(dp(20), 0, dp(20), 0)
            tab.isFocusable = true
            tab.isClickable = true
            tab.isFocusableInTouchMode = true // see the pages of the YouTube TV look: the remote works after a mouse click
            ViewUtil.enableSingleClick(tab)
            tab.background = pageBackground()

            val label = text(pages[index].title, 18, textColor, false)
            label.setSingleLine(true)
            tab.addView(label)

            tab.setOnClickListener { showPage(index) }
            // The remote moves the focus: show that page after a short moment (not while moving fast)
            tab.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    showPageDelayed(index)
                    tabScroll.post { tabScroll.smoothScrollTo(maxOf(0, v.left - dp(40)), 0) }
                }
            }

            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44))
            lp.marginEnd = dp(6)
            tabs.addView(tab, lp)
            pageViews.add(tab)
        }

        // Below: the options of the chosen page in one rounded card
        val newScroll = ScrollView(context)
        scroll = newScroll
        newScroll.isFillViewport = true
        newScroll.clipToPadding = false
        val newContent = LinearLayout(context)
        content = newContent
        newContent.orientation = LinearLayout.VERTICAL
        newContent.setPaddingRelative(dp(if (narrow) 12 else 28), dp(if (narrow) 12 else 20), dp(if (narrow) 12 else 28), dp(32))
        newScroll.addView(newContent, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        newScroll.background = round(cardColor, 28)
        val cardParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        cardParams.setMargins(dp(if (narrow) 8 else 24), dp(4), dp(if (narrow) 8 else 24), dp(12))
        root.addView(newScroll, cardParams)

        return root
    }

    /**
     * YouTube TV look: black screen, "Settings" with the back arrow on top left, the list of pages down the left
     * (icon and name, the chosen page is a white pill), the options of the chosen page on the right without a box
     * around them (title and small text on the left of a row, value or switch on the right).
     */
    private fun buildVerticalScreen(): View {
        val windowWidth = WindowSize.width(this)
        val leftWidth = maxOf(dp(200), minOf(dp(236), (windowWidth * 0.25f).toInt()))

        val root = LinearLayout(context)
        root.orientation = LinearLayout.HORIZONTAL

        // Left: title and the pages
        val leftScroll = ScrollView(context)
        leftScroll.isVerticalScrollBarEnabled = false
        leftScroll.clipToPadding = false
        leftPanel = leftScroll
        val left = LinearLayout(context)
        leftList = left
        left.orientation = LinearLayout.VERTICAL
        left.setPaddingRelative(dp(6), dp(8), dp(12), dp(20))
        leftScroll.addView(left, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(leftScroll, LinearLayout.LayoutParams(leftWidth, ViewGroup.LayoutParams.MATCH_PARENT))

        val titleRow = LinearLayout(context)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        titleRow.setPaddingRelative(0, 0, 0, dp(14))
        if (takeFocus) { // the full screen only: on the Home screen the sidebar is always there to go back to
            titleRow.addView(backArrow())
        }
        val title = text(getString(R.string.header_settings), 20, textColor, true)
        title.setPaddingRelative(dp(if (takeFocus) 6 else 10), 0, 0, 0)
        titleRow.addView(title)
        left.addView(titleRow)

        for (index in pages.indices) {
            val item = LinearLayout(context)
            item.orientation = LinearLayout.HORIZONTAL
            item.gravity = Gravity.CENTER_VERTICAL
            item.setPaddingRelative(dp(10), 0, dp(10), 0)
            item.isFocusable = true
            item.isClickable = true
            // After a mouse click or a touch Android is in "touch mode", where only views that are focusable in touch
            // mode can hold the focus: the first remote key then went to the back arrow (the first thing that could),
            // and OK on it closed Settings. The pages can hold the focus now, and one click still opens a page.
            item.isFocusableInTouchMode = true
            ViewUtil.enableSingleClick(item)
            item.background = pageBarBackground()

            val itemIcon = icon(pageIcon(index), 18)
            itemIcon.imageTintList = ColorStateList.valueOf(textColor)
            val iconLp = LinearLayout.LayoutParams(dp(18), dp(18))
            iconLp.marginEnd = dp(12)
            itemIcon.isDuplicateParentStateEnabled = true
            item.addView(itemIcon, iconLp)

            val label = text(pages[index].title, 14, textColor, true)
            label.maxLines = 2
            label.ellipsize = TextUtils.TruncateAt.END
            item.addView(label)

            item.setOnClickListener { showPage(index) }
            // The remote moves the focus (Up / Down): show that page after a short moment (not while moving fast)
            item.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    showPageDelayed(index)
                }
            }

            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36))
            lp.bottomMargin = dp(3)
            left.addView(item, lp)
            pageViews.add(item)
        }

        // A thin line between the pages and the options
        val line = View(context)
        line.setBackgroundColor(hoverColor)
        val lineLp = LinearLayout.LayoutParams(dp(1), ViewGroup.LayoutParams.MATCH_PARENT)
        lineLp.setMargins(0, dp(16), 0, dp(16))
        root.addView(line, lineLp)

        // Right: the options of the chosen page, no box around them
        val newScroll = ScrollView(context)
        scroll = newScroll
        newScroll.isFillViewport = true
        newScroll.clipToPadding = false
        newScroll.isVerticalScrollBarEnabled = false
        val newContent = LinearLayout(context)
        content = newContent
        newContent.orientation = LinearLayout.VERTICAL
        newContent.setPaddingRelative(dp(24), dp(8), dp(48), dp(32))
        newScroll.addView(newContent, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(newScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))

        return root
    }

    // ---------------------------------------------------------------- pages

    /** Tabs on top and options below are always both visible: nothing to switch. */
    private fun showOptions(show: Boolean) {
        showingOptions = show
    }

    private fun showPageDelayed(index: Int) {
        if (android.os.SystemClock.uptimeMillis() < holdPageUntil) {
            return // the focus was moved by the Home screen, not by the remote (see openAt)
        }

        pendingPage?.let { mainHandler.removeCallbacks(it) }

        val task = Runnable { showPage(index) }
        pendingPage = task
        mainHandler.postDelayed(task, FOCUS_DELAY_MS)
    }

    private fun showPage(index: Int) {
        if (index < 0 || index >= pages.size) {
            return
        }

        pendingPage?.let {
            mainHandler.removeCallbacks(it)
            pendingPage = null
        }

        if (index == currentPage) {
            return
        }

        currentPage = index

        for (i in pageViews.indices) {
            pageViews[i].isSelected = i == index
        }

        loadPage(index, -1)
    }

    /** Asks the page's presenter to build its options, and draws them when they arrive. */
    private fun loadPage(index: Int, focusRow: Int) {
        val thisLoadId = ++loadId
        val presenter = AppDialogPresenter.instance(context)

        presenter.setCapture { categories, _, onFinish ->
            post {
                if (thisLoadId != loadId || isFinishing()) {
                    return@post // another page was chosen meanwhile
                }

                if (onFinish != null) {
                    onFinishCallbacks.add(onFinish)
                }

                renderPage(index, categories, focusRow)
            }
        }

        try {
            pages[index].onClick?.run()
        } catch (e: RuntimeException) {
            Log.e(TAG, "Page error: %s", e.message)
            presenter.setCapture(null)
        }
    }

    /** Opens a page with the focus on one of its rows: the panel was made again right after that row was pressed. */
    fun openAt(page: Int, row: Int) {
        if (page < 0 || page >= pages.size) {
            return
        }

        pendingPage?.let { mainHandler.removeCallbacks(it) }
        holdPageUntil = android.os.SystemClock.uptimeMillis() + 1_500
        currentPage = page
        for (i in pageViews.indices) {
            pageViews[i].isSelected = i == page
        }
        loadPage(page, row)
        // The Home screen moves the focus to the sidebar or the first page while it finishes: take it back
        for (delay in longArrayOf(300, 700, 1_200)) {
            mainHandler.postDelayed({
                if (currentPage == page && row >= 0 && row < rows.size && content?.hasFocus() != true) {
                    rows[row].requestFocus()
                }
            }, delay)
        }
    }

    private fun reloadPage(focusRow: Int) {
        if (currentPage >= 0) {
            loadPage(currentPage, focusRow)
        }
    }

    private fun renderPage(index: Int, categories: List<OptionCategory?>?, focusRow: Int) {
        val content = content ?: return
        // Drawing the page again removes the row that was pressed. Android would then give the focus to the first page
        // of the list, which opens it ("Accounts"). So the page itself holds the focus until its row is back.
        val holdFocus = focusRow >= 0 && content.hasFocus()
        val oldScroll = if (holdFocus) scroll?.scrollY ?: 0 else 0
        if (holdFocus) {
            content.isFocusable = true
            content.isFocusableInTouchMode = true
            content.requestFocus()
        }
        content.removeAllViews()
        rows.clear()
        collapseOpenChoices = null

        pageIconRes = pageIcon(index)
        val heading = text(pages[index].title, 20, textColor, true)
        heading.setPaddingRelative(dp(20), 0, 0, dp(10))
        content.addView(heading)

        categories?.forEach { category ->
            val options = category?.options ?: return@forEach

            when (category.type) {
                OptionCategory.TYPE_SINGLE_SWITCH -> options.forEach { addSwitchRow(it) }
                OptionCategory.TYPE_CHECKBOX_LIST -> {
                    addLabel(category.title)
                    options.forEach { addSwitchRow(it) }
                }
                OptionCategory.TYPE_RADIO_LIST -> addChoiceRow(category)
                OptionCategory.TYPE_SINGLE_BUTTON -> options.forEach { addButtonRow(it) }
                OptionCategory.TYPE_STRING_LIST -> {
                    if (category.title?.toString() != pages[index].title) { // "About" stood twice, one under the other
                        addLabel(category.title)
                    }
                    options.forEach { addInfoRow(it) }
                }
                else -> {
                    // chat, comments, long text: not used in Settings
                }
            }
        }

        scroll?.scrollTo(0, 0)

        // A new page slides in softly; a page drawn again after a change (focusRow) stays still
        content.animate().cancel()
        content.alpha = 1f
        content.translationX = 0f
        if (focusRow < 0) {
            content.alpha = 0f
            content.translationX = dp(12).toFloat()
            content.animate().alpha(1f).translationX(0f).setDuration(180).start()
        }

        if (focusRow >= 0 && rows.isNotEmpty()) {
            rows[minOf(focusRow, rows.size - 1)].requestFocus()
        }
        if (holdFocus) {
            content.isFocusable = false
            content.isFocusableInTouchMode = false
            scroll?.let { scroll -> scroll.post { scroll.scrollTo(0, oldScroll) } } // the page doesn't jump under the focus
        }
    }

    // ---------------------------------------------------------------- rows

    private fun addLabel(label: CharSequence?) {
        if (label == null || label.isEmpty()) {
            return
        }

        val view = text(label.toString(), 13, mutedColor, true)
        view.setPaddingRelative(dp(20), dp(16), 0, dp(6))
        content?.addView(view)
    }

    private fun addSwitchRow(item: OptionItem) {
        val row = newRow(item.title)
        row.addView(titleBlock(item.title, item.description), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val toggle = Switch(context)
        toggle.isChecked = item.isSelected
        toggle.isClickable = false
        toggle.isFocusable = false
        row.addView(toggle)

        row.setOnClickListener {
            val now = !toggle.isChecked
            toggle.isChecked = now
            rememberPlace(currentPage, rows.indexOf(row)) // some switches rebuild the Home screen, this panel included
            item.onSelect(now)
        }

        addRow(row)
    }

    /**
     * A list where one choice is picked. The row shows the current choice; a click unfolds the choices right under
     * it, inside the page (no pop-up). Choosing one folds the list again.
     */
    private fun addChoiceRow(category: OptionCategory) {
        val options: List<OptionItem> = category.options ?: return
        val selected = options.indexOfFirst { it.isSelected }

        val wrapper = LinearLayout(context)
        wrapper.orientation = LinearLayout.VERTICAL

        val row = newRow(category.title)
        row.addView(titleBlock(category.title, null), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val value = text(if (selected >= 0) options[selected].title.toString() else "", 14, mutedColor, false)
        value.setSingleLine(true)
        value.maxWidth = dp(280)
        value.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        row.addView(value)

        val arrow = text("›", 20, mutedColor, true) // a chevron that turns down when unfolded
        arrow.setPaddingRelative(dp(12), 0, 0, dp(2))
        row.addView(arrow)
        wrapper.addView(row)

        val rowIndex = rows.size
        var list: MaxHeightScrollView? = null

        row.setOnClickListener {
            if (list != null) {
                collapseOpenChoices?.run()
                return@setOnClickListener
            }

            collapseOpenChoices?.run() // only one list is open at a time

            val box = buildChoiceList(options, value, rowIndex)
            list = box
            wrapper.addView(box)
            box.focusChecked() // start on the current choice
            arrow.rotation = 90f

            collapseOpenChoices = Runnable {
                val open = list
                list = null
                collapseOpenChoices = null
                arrow.rotation = 0f
                if (open != null) {
                    if (open.hasFocus()) {
                        row.requestFocus() // first, or the focus jumps to another page
                    }
                    wrapper.removeView(open)
                }
            }

            // Bring the unfolded list into view (long lists such as Language)
            scroll?.let { scroll -> scroll.post { scroll.scrollTo(0, maxOf(0, wrapper.top - dp(8))) } }
        }

        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(4)
        content?.addView(wrapper, lp)
        rows.add(row)
    }

    /** The unfolded choices: a radio dot and a name each. Long lists scroll inside their own box. */
    private fun buildChoiceList(options: List<OptionItem>, value: TextView, rowIndex: Int): MaxHeightScrollView {
        val box = MaxHeightScrollView(context, dp(320))
        val items = LinearLayout(context)
        items.orientation = LinearLayout.VERTICAL
        items.setPaddingRelative(dp(40), dp(2), 0, dp(8))
        box.addView(items, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val dots: MutableList<RadioButton> = ArrayList()
        val checked = options.indexOfLast { it.isSelected }

        for ((index, option) in options.withIndex()) {
            val choice = LinearLayout(context)
            choice.orientation = LinearLayout.HORIZONTAL
            choice.gravity = Gravity.CENTER_VERTICAL
            choice.setPaddingRelative(dp(12), dp(3), dp(12), dp(3))
            choice.isFocusable = true
            choice.isClickable = true
            choice.background = rowBackground()

            val dot = RadioButton(context)
            dot.isChecked = index == checked
            dot.isClickable = false
            dot.isFocusable = false
            dots.add(dot)
            choice.addView(dot)

            val name = text(option.title, 14, textColor, false) // a font is written in its own letters
            name.setPaddingRelative(dp(12), 0, 0, 0)
            choice.addView(name)

            choice.setOnClickListener {
                for (d in dots.indices) {
                    dots[d].isChecked = d == index
                }
                value.text = option.title.toString()
                rememberPlace(currentPage, rowIndex) // new colours or another font rebuild the screen, this panel included
                option.onSelect(true) // only the chosen one is told (the old screen did the same)
                collapseOpenChoices?.run()
                mainHandler.postDelayed({
                    if (!isFinishing()) {
                        reloadPage(rowIndex)
                    }
                }, 60)
            }

            items.addView(choice)
        }

        box.checkedChoice = items.getChildAt(maxOf(checked, 0))
        return box
    }

    private fun addButtonRow(item: OptionItem) {
        (item.data as? MoreApps.App)?.let {
            addAppRow(it)
            return
        }

        val row = newRow(item.title)
        row.addView(titleBlock(item.title, item.description), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val rowIndex = rows.size
        row.setOnClickListener {
            item.onSelect(true)
            mainHandler.postDelayed({
                if (!isFinishing()) {
                    reloadPage(rowIndex)
                }
            }, 120)
        }

        addRow(row)

        if (getString(R.string.younew_update_check).contentEquals(item.title.toString())) {
            addUpdateProgress()
        }
    }

    /**
     * Settings > More apps: the app's picture, its name, what it does, and on the right its state (Download, Update,
     * Installed). A press downloads the app; an installed one unfolds Open, Update and Uninstall under its row. The row
     * follows the download itself, so the page is not drawn again and the focus stays.
     */
    private fun addAppRow(app: MoreApps.App) {
        val row = newRow(app.name, false)
        row.setPaddingRelative(dp(16), dp(10), dp(20), dp(10))

        val picture = icon(app.icon, 44)
        picture.clipToOutline = true
        picture.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.23f)
            }
        }
        val pictureParams = LinearLayout.LayoutParams(dp(44), dp(44))
        pictureParams.marginEnd = dp(16)
        row.addView(picture, pictureParams)

        val names = LinearLayout(context)
        names.orientation = LinearLayout.VERTICAL
        names.addView(text(app.name, 15, textColor, true))
        val line = text("", 12, mutedColor, false)
        line.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        line.setPaddingRelative(0, dp(2), 0, 0)
        names.addView(line)
        row.addView(names, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val action = text("", 14, textColor, true)
        action.setSingleLine(true)
        action.setPaddingRelative(dp(16), 0, 0, 0)
        row.addView(action)

        val wrapper = LinearLayout(context)
        wrapper.orientation = LinearLayout.VERTICAL
        wrapper.addView(row)
        var choices: View? = null

        /** Writes the texts that fit the app's state now. */
        fun show() {
            val state = MoreApps.state(context, app)
            val canPress = state != MoreApps.State.TOO_OLD && state != MoreApps.State.PART_OF_HOME
            line.text = MoreApps.line(context, app)
            action.text = MoreApps.action(context, app)
            action.setTextColor(if (canPress && state != MoreApps.State.OPEN) textColor else mutedColor)
            if (choices != null && !MoreApps.isInstalled(context, app)) {
                collapseOpenChoices?.run() // it was uninstalled, or its update is being downloaded
            }
        }

        /** Unfolds the choices of an installed app under its row. Back or another press folds them again. */
        fun unfold() {
            collapseOpenChoices?.run() // only one is open at a time
            val box = appChoices(app)
            choices = box
            wrapper.addView(box)
            box.getChildAt(0).requestFocus()
            collapseOpenChoices = Runnable {
                choices = null
                collapseOpenChoices = null
                if (box.hasFocus()) {
                    row.requestFocus() // first, or the focus jumps to another page
                }
                wrapper.removeView(box)
            }
        }

        val listener = MoreApps.Listener { show() }
        val onWindowFocus = ViewTreeObserver.OnWindowFocusChangeListener { if (it) MoreApps.onBack() }
        row.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                MoreApps.addListener(listener)
                v.viewTreeObserver.addOnWindowFocusChangeListener(onWindowFocus)
                show()
            }

            override fun onViewDetachedFromWindow(v: View) {
                MoreApps.removeListener(listener)
                v.viewTreeObserver.removeOnWindowFocusChangeListener(onWindowFocus)
            }
        })

        show()
        row.setOnClickListener {
            when {
                choices != null -> collapseOpenChoices?.run()
                MoreApps.isInstalled(context, app) -> unfold()
                else -> MoreApps.press(context, app)
            }
        }

        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(4)
        content?.addView(wrapper, lp)
        rows.add(row)
    }

    /** The buttons of an installed app: Update when there is one, Open, and Uninstall (Android asks before it removes the app). */
    private fun appChoices(app: MoreApps.App): LinearLayout {
        val box = LinearLayout(context)
        box.orientation = LinearLayout.HORIZONTAL
        box.setPaddingRelative(dp(76), dp(4), 0, dp(10)) // under the name

        if (MoreApps.state(context, app) == MoreApps.State.UPDATE) {
            val update = pillButton(getString(R.string.younew_apps_update))
            update.setOnClickListener { MoreApps.get(context, app) }
            box.addView(update)
        }

        val open = pillButton(getString(R.string.younew_apps_open))
        open.setOnClickListener { MoreApps.launch(context, app) }
        box.addView(open)

        val uninstall = pillButton(getString(R.string.younew_apps_uninstall))
        uninstall.setOnClickListener { MoreApps.uninstall(context, app) }
        box.addView(uninstall)
        return box
    }

    private fun addInfoRow(item: OptionItem) {
        val view = text(item.title.toString(), 15, textColor, false)
        view.setPaddingRelative(dp(20), dp(10), dp(20), dp(10))
        content?.addView(view)
    }

    /** An empty row that can hold the focus. [withIcon]: starts with the icon that fits the setting's name. */
    private fun newRow(iconTitle: CharSequence?, withIcon: Boolean = true): LinearLayout {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPaddingRelative(dp(20), dp(8), dp(20), dp(8))
        row.minimumHeight = dp(44)
        row.isFocusable = true
        row.isClickable = true
        row.background = rowBackground()

        if (withIcon && !vertical) { // the YouTube TV look has no icon in front of an option
            val icon = icon(iconFor(iconTitle), 36)
            val iconParams = LinearLayout.LayoutParams(dp(36), dp(36))
            iconParams.marginEnd = dp(16)
            row.addView(icon, iconParams)
        }
        return row
    }

    private fun addRow(row: View) {
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(4)
        content?.addView(row, lp)
        rows.add(row)
    }

    private fun titleBlock(title: CharSequence?, description: CharSequence?): View {
        val block = LinearLayout(context)
        block.orientation = LinearLayout.VERTICAL

        block.addView(text(title?.toString() ?: "", 15, textColor, false))

        if (description != null && description.isNotEmpty()) {
            val descView = text(description.toString(), 12, mutedColor, false)
            descView.textAlignment = View.TEXT_ALIGNMENT_VIEW_START // under the title, also a Latin name in Arabic
            descView.setPaddingRelative(0, dp(2), 0, 0)
            block.addView(descView)
        }

        return block
    }

    // ---------------------------------------------------------------- update progress

    /**
     * Under "Check for updates now": a text line and a progress bar that follow AppUpdater (checking, downloading
     * with the percent, opening the installer, failed, up to date). Nothing shows while the updater is idle.
     */
    private fun addUpdateProgress() {
        val box = LinearLayout(context)
        box.orientation = LinearLayout.VERTICAL
        box.setPaddingRelative(dp(20), dp(6), dp(20), dp(14))

        val status = text("", 14, textColor, false)
        box.addView(status)

        val track = FrameLayout(context)
        track.background = round(ContextCompat.getColor(context, R.color.yn_button_strong), 6)
        val fill = View(context)
        fill.background = round(0xFF3EA6FF.toInt(), 6)
        track.addView(fill, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT))
        val trackParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6))
        trackParams.topMargin = dp(8)
        box.addView(track, trackParams)

        // "Update now" / "Later": asked here, in the page, when a newer version was found
        val buttons = LinearLayout(context)
        buttons.orientation = LinearLayout.HORIZONTAL
        buttons.setPaddingRelative(0, dp(8), 0, 0)
        val now = pillButton("")
        now.setOnClickListener { AppUpdater.startUpdate(context) }
        val later = pillButton(getString(R.string.younew_update_later))
        later.setOnClickListener { AppUpdater.dismissUpdate() }
        buttons.addView(now)
        buttons.addView(later)
        box.addView(buttons)

        val refresh = Runnable {
            val state = AppUpdater.getState()
            var percent = AppUpdater.getPercent()
            val version = AppUpdater.getVersion()
            var bar = false
            var ask = false
            val line: String

            when (state) {
                AppUpdater.STATE_CHECKING -> line = getString(R.string.younew_update_p_checking)
                AppUpdater.STATE_DOWNLOADING -> {
                    bar = percent >= 0
                    line = if (percent >= 0) context.getString(R.string.younew_update_p_downloading, version, percent)
                    else getString(R.string.younew_update_p_downloading_unknown)
                }
                AppUpdater.STATE_INSTALLING -> {
                    bar = true
                    percent = 100
                    line = getString(R.string.younew_update_p_installing)
                }
                AppUpdater.STATE_AVAILABLE -> {
                    ask = true
                    line = context.getString(R.string.younew_update_available, version)
                    now.text = context.getString(R.string.younew_update_now, version)
                }
                AppUpdater.STATE_FAILED -> line = getString(R.string.younew_update_p_failed)
                AppUpdater.STATE_UP_TO_DATE -> line = getString(R.string.update_not_found)
                else -> {
                    box.visibility = View.GONE
                    return@Runnable
                }
            }

            box.visibility = View.VISIBLE
            status.text = line
            track.visibility = if (bar) View.VISIBLE else View.GONE
            val wasHidden = buttons.visibility != View.VISIBLE
            buttons.visibility = if (ask) View.VISIBLE else View.GONE
            if (ask && wasHidden) {
                now.requestFocus() // the remote lands on "Update now"
            }

            if (bar) {
                val shown = percent.coerceIn(0, 100)
                track.post {
                    val lp = fill.layoutParams as FrameLayout.LayoutParams
                    lp.width = track.width * shown / 100
                    fill.layoutParams = lp
                }
            }
        }

        val listener = AppUpdater.ProgressListener { refresh.run() }
        box.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                AppUpdater.addProgressListener(listener)
                refresh.run()
            }

            override fun onViewDetachedFromWindow(v: View) {
                AppUpdater.removeProgressListener(listener)
            }
        })

        refresh.run()
        content?.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    /** A rounded text button for the update question. */
    private fun pillButton(label: String): TextView {
        val button = text(label, 14, textColor, true)
        button.gravity = Gravity.CENTER
        button.setPaddingRelative(dp(18), dp(8), dp(18), dp(8))
        button.isFocusable = true
        button.isClickable = true
        button.background = buttonBackground()
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.marginEnd = dp(10)
        button.layoutParams = lp
        return button
    }

    private fun buttonBackground(): StateListDrawable {
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_pressed), round(pressedColor))
        states.addState(intArrayOf(android.R.attr.state_focused), round(ContextCompat.getColor(context, R.color.yn_button_hover)))
        states.addState(intArrayOf(android.R.attr.state_hovered), round(ContextCompat.getColor(context, R.color.yn_button_strong)))
        states.addState(intArrayOf(), round(ContextCompat.getColor(context, R.color.yn_card_button)))
        return states
    }

    // ---------------------------------------------------------------- icons

    private fun drawableId(name: String): Int {
        return resources.getIdentifier("younew_ic_$name", "drawable", context.packageName)
    }

    /** The pages are always in this order (see AppDataSourceManager.getSettingItems and PAGE_ICONS). */
    private fun pageIcon(index: Int): Int {
        return if (index >= 0 && index < PAGE_ICONS.size) drawableId(PAGE_ICONS[index]) else 0
    }

    /** A round, coloured icon (the pictures are already round). */
    private fun icon(resId: Int, sizeDp: Int): ImageView {
        val view = ImageView(context)
        view.scaleType = ImageView.ScaleType.FIT_CENTER
        view.layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        if (resId > 0) {
            try {
                view.setImageResource(resId)
            } catch (e: RuntimeException) {
                // no icon: the space stays empty
            }
        }
        return view
    }

    /**
     * An icon for a setting, chosen by words in its (English) name; any other setting gets the icon of its page.
     */
    private fun iconFor(title: CharSequence?): Int {
        val name = if (title == null) "" else englishName(title.toString()).lowercase(Locale.ROOT)

        for ((word, iconName) in ICON_WORDS) {
            if (name.contains(word)) {
                val id = drawableId(iconName)
                if (id > 0) {
                    return id
                }
            }
        }

        return pageIconRes
    }

    /**
     * The icons are chosen by English words, but the app may run in another language (Arabic): then every setting
     * got the icon of its page. This gives the English text of a setting's name: the app's texts are read once in
     * both languages and matched. An unknown name (or English itself) is returned as it is.
     */
    @Suppress("DEPRECATION")
    private fun englishName(title: String): String {
        return try {
            val now = resources.configuration
            val locale = now.locale?.toString() ?: "null"

            if (now.locale == null || "en" == now.locale.language) {
                return title
            }

            var names = englishNames
            if (names == null || locale != englishNamesLocale) {
                val newNames = HashMap<String, String>()
                val english = Configuration(now)
                english.setLocale(Locale.ENGLISH)
                val englishTexts = context.createConfigurationContext(english).resources
                val texts = resources

                for (field in com.liskovsoft.smartyoutubetv2.common.R.string::class.java.fields) {
                    try {
                        val id = field.getInt(null)
                        val local = texts.getString(id)
                        if (!newNames.containsKey(local)) {
                            newNames[local] = englishTexts.getString(id)
                        }
                    } catch (e: Exception) {
                        // not a text: skip
                    }
                }

                names = newNames
                englishNames = newNames
                englishNamesLocale = locale
            }

            (names ?: emptyMap())[title] ?: title
        } catch (e: Exception) {
            Log.e(TAG, "English name error: %s", e.message)
            title
        }
    }

    /** A scroll box that stops growing at a maximum height (long lists scroll inside it). */
    private class MaxHeightScrollView(context: Context, private val maxHeight: Int) : ScrollView(context) {
        var checkedChoice: View? = null

        /** Moves the focus to the choice that is set now, for the remote only (a finger doesn't need it). */
        fun focusChecked() {
            if (!isInTouchMode) {
                checkedChoice?.requestFocus()
            }
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST))
        }
    }

    // ---------------------------------------------------------------- looks

    /**
     * An arrow button that works with the mouse alone (a TV box with only a USB mouse has no Back key):
     * it goes back one step, and leaves Settings from the list of pages.
     */
    private fun backArrow(): TextView {
        val back = text("‹", 36, textColor, true)
        back.gravity = Gravity.CENTER
        back.setPaddingRelative(dp(14), 0, dp(14), dp(4))
        back.isFocusable = true
        back.isClickable = true
        back.background = rowBackground()
        back.contentDescription = getString(R.string.younew_back)
        back.setOnClickListener { onBackPressed() }
        return back
    }

    private fun text(value: CharSequence?, sp: Int, color: Int, bold: Boolean): TextView {
        val view = TextView(context)
        view.text = value
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
        view.setTextColor(color)
        if (bold) {
            view.setTypeface(view.typeface, Typeface.BOLD)
        }
        return view
    }

    private fun pageBackground(): StateListDrawable {
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_focused), glassPill(true))
        states.addState(intArrayOf(android.R.attr.state_selected), glassPill(false))
        states.addState(intArrayOf(android.R.attr.state_hovered), round(hoverColor, 18))
        states.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        return states
    }

    /** A lighter piece of glass, like in the side menu; with a light edge where the remote is. */
    private fun glassPill(focused: Boolean): GradientDrawable {
        val pill = round(ContextCompat.getColor(context, if (focused) R.color.yn_glass_pill_focus else R.color.yn_glass_pill), 18)
        if (focused) {
            pill.setStroke(dp(1), ContextCompat.getColor(context, R.color.yn_glass_pill_edge))
        }
        return pill
    }

    /** The list of pages: bright glass while the remote is on it, softer for the open page while the remote is elsewhere. */
    private fun pageBarBackground(): StateListDrawable {
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_focused), glassPill(true))
        states.addState(intArrayOf(android.R.attr.state_selected), glassPill(false))
        states.addState(intArrayOf(android.R.attr.state_hovered), round(hoverColor, 18))
        states.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        return states
    }

    private fun rowBackground(): StateListDrawable {
        val states = StateListDrawable()
        states.addState(intArrayOf(android.R.attr.state_pressed), round(pressedColor, 18))
        states.addState(intArrayOf(android.R.attr.state_focused), glassPill(true))
        states.addState(intArrayOf(android.R.attr.state_hovered), round(hoverColor, 18))
        states.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        return states
    }

    private fun round(color: Int, radiusDp: Int = 12): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.setColor(color)
        drawable.cornerRadius = dp(radiusDp).toFloat()
        return drawable
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val PLACE_KEPT_MS = 4_000L
        private var placePage = -1
        private var placeRow = -1
        private var placeTime = 0L

        /** Keeps the page and row that were pressed, for the case that the panel is made again because of it. */
        private fun rememberPlace(page: Int, row: Int) {
            placePage = page
            placeRow = row
            placeTime = android.os.SystemClock.uptimeMillis()
        }

        /** In a panel that was just made: goes back to the row that was pressed a moment ago, if there was one. */
        fun restorePlace(panel: SettingsPanelView) {
            if (placePage >= 0 && android.os.SystemClock.uptimeMillis() - placeTime < PLACE_KEPT_MS) {
                panel.openAt(placePage, placeRow)
            }
        }

        private val TAG: String = SettingsPanelView::class.java.simpleName
        const val FOCUS_DELAY_MS = 150L

        val PAGE_ICONS = arrayOf("sparkle", "accounts", "general", "player", "language", "subtitles", "appearance", "cast", "grid", "about")

        val ICON_WORDS = arrayOf(
            "update" to "sparkle", "shorts" to "shorts", "watched" to "history", "history" to "history",
            "upcoming" to "live", "live" to "live", "mix" to "playlist",
            "playlist" to "playlist", "queue" to "queue", "boot" to "home",
            "background" to "queue", "news" to "news", "music" to "music",
            "subscription" to "subscriptions", "notification" to "bell",
            "language" to "language", "country" to "language", "location" to "language",
            "subtitle" to "subtitles", "sign" to "accounts", "account" to "accounts",
            "scale" to "grid", "grid" to "grid", "quality" to "hq", "preset" to "hq",
            "color" to "appearance", "thumbnail" to "appearance", "search" to "search", "block" to "block",
            "speed" to "speed", "volume" to "volume", "audio" to "volume", "seek" to "seek",
            "sleep" to "moon", "playback" to "player", "version" to "about", "clean" to "sparkle"
        )

        var englishNames: Map<String, String>? = null
        var englishNamesLocale: String? = null

        fun fitSpec(spec: Int, max: Int): Int {
            val mode = View.MeasureSpec.getMode(spec)
            if (mode != View.MeasureSpec.UNSPECIFIED && max > 0 && View.MeasureSpec.getSize(spec) > max) {
                return View.MeasureSpec.makeMeasureSpec(max, mode)
            }
            return spec
        }
    }
}
