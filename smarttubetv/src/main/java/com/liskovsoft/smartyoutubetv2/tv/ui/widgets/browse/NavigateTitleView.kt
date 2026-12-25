package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.PaintDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.leanback.widget.GlassPanelView
import androidx.leanback.widget.SearchOrbView
import androidx.leanback.widget.TitleView
import androidx.leanback.widget.TitleViewAdapter.BRANDING_VIEW_VISIBLE
import androidx.leanback.widget.TitleViewAdapter.FULL_VIEW_VISIBLE
import androidx.leanback.widget.TitleViewAdapter.SEARCH_VIEW_VISIBLE
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.target.SimpleTarget
import com.bumptech.glide.request.transition.Transition
import com.liskovsoft.mediaserviceinterfaces.oauth.Account
import com.liskovsoft.sharedutils.locale.LocaleUtility
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LanguageSettingsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.TooltipCompatHandler
import com.liskovsoft.smartyoutubetv2.tv.ui.search.SearchPanelView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.search.LongClickSearchOrbView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import kotlin.math.abs
import kotlin.math.ceil

/**
 * View that supports dpad navigation between children<br/>
 * NOTE: You should set android:nextFocusLeft and android:nextFocusRight<br/>
 * https://stackoverflow.com/questions/38169378/use-multiple-orb-buttons-or-other-buttons-in-the-leanbacks-title-view<br/>
 * https://stackoverflow.com/questions/40802470/add-button-to-browsefragment
 */
class NavigateTitleView : TitleView, OnDataChange, AccountChangeListener {
    private var accountView: LongClickSearchOrbView? = null
    private var languageView: SearchOrbView? = null
    private var exitPip: SearchOrbView? = null
    private var pipTitle: TextView? = null
    private var searchVisibility = View.INVISIBLE
    private var brandingVisibility = View.INVISIBLE
    private var globalClock: DateTimeView? = null
    private var globalDate: DateTimeView? = null
    private var searchOrbView: SearchOrbView? = null
    private var initDone = false
    private var flags = FULL_VIEW_VISIBLE
    private var iconWidth = 0
    private var iconHeight = 0
    private var isSearchOrbEnabled = false
    private var isAccountViewEnabled = false
    private var isLanguageViewEnabled = false
    private var isGlobalClockEnabled = false
    private var badgeHiddenByButtons = false
    private var badgePlace: IntArray? = IntArray(2)
    private var buttonsPlace: IntArray? = IntArray(2)
    private var topicButtonsVisible = false

    constructor(context: Context) : super(context)

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    // findViewById is null in constructor. Init accountView later.
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        placeGlass()
        hideBadgeUnderButtons()
    }

    /**
     * YouNew: on a narrow screen (a phone held upright) the row of buttons reaches the logo on the other side and
     * was drawn over it (a red spot between two buttons). The logo is hidden while the buttons cover its place.
     */
    private fun hideBadgeUnderButtons() {
        val badge = findViewById<View>(R.id.title_badge)
        val buttons = findViewById<View>(R.id.title_buttons_scroll)

        if (badge == null || buttons == null || badge.visibility == View.GONE || badge.width == 0) {
            return
        }

        val badgeXY = badgePlace ?: IntArray(2).also { badgePlace = it }
        val buttonsXY = buttonsPlace ?: IntArray(2).also { buttonsPlace = it }
        badge.getLocationOnScreen(badgeXY)
        buttons.getLocationOnScreen(buttonsXY)
        val covered = buttons.visibility == View.VISIBLE &&
            badgeXY[0] < buttonsXY[0] + buttons.width &&
            buttonsXY[0] < badgeXY[0] + badge.width

        if (covered && badge.visibility == View.VISIBLE) {
            badge.visibility = View.INVISIBLE
            badgeHiddenByButtons = true
        } else if (!covered && badgeHiddenByButtons && badge.visibility == View.INVISIBLE) {
            badge.visibility = View.VISIBLE
            badgeHiddenByButtons = false
        }
    }

    /**
     * YouNew: the topic buttons are shown on Home only (the Home screen turns them on for its Home section).
     * Other screens that use this top bar (Settings, Search, History, channels, ...) show only the logo.
     */
    fun setTopicButtonsVisible(visible: Boolean) {
        topicButtonsVisible = visible
        applyTopicButtonsVisibility()
    }

    private fun applyTopicButtonsVisibility() {
        for (chipId in TOPIC_BUTTONS) {
            findViewById<View>(chipId)?.visibility = if (topicButtonsVisible) View.VISIBLE else View.GONE
        }
    }

    private var accountInMenu = false

    /** YouNew: the account is shown somewhere else on this screen (on top of the side menu), so not here too. */
    fun setAccountInMenu(inMenu: Boolean) {
        accountInMenu = inMenu
        if (inMenu) {
            isAccountViewEnabled = false
            accountView?.visibility = View.GONE
        }
    }

    private var glass: GlassPanelView? = null

    /**
     * YouNew: puts the microphone and the search box on one small piece of dark glass, with this page shining through it.
     * @param pageColor the colour of the page where it is empty
     */
    fun setGlass(page: View?, pageColor: Int) {
        val panel = findViewById<GlassPanelView>(R.id.younew_top_glass)

        if (page == null || panel == null || glass != null) {
            return
        }

        glass = panel
        panel.setBehind(page)
        panel.setBaseColor(pageColor)
        panel.setOnClickListener { findViewById<View>(R.id.search_pill)?.performClick() } // a mouse may hit the edge

        val edge = resources.getDimensionPixelSize(R.dimen.younew_top_glass_edge)
        findViewById<View>(R.id.title_buttons_scroll)?.apply { setPaddingRelative(edge, paddingTop, paddingEnd, paddingBottom) }
        findViewById<TextView>(R.id.search_pill)?.apply {
            layoutParams = (layoutParams as MarginLayoutParams).also {
                it.width = resources.getDimensionPixelSize(R.dimen.younew_top_search_width)
                it.marginStart = edge / 2
            }
            setPaddingRelative(edge * 3 / 2, 0, edge, 0)
            setBackgroundResource(R.drawable.younew_top_search_bg)
            setTextColor(ContextCompat.getColorStateList(context, R.color.younew_top_search_text))
        }
        findViewById<SearchPanelView.MicButton>(R.id.voice_button)?.isOnGlass = true

        val top = resources.getDimensionPixelSize(R.dimen.younew_top_glass_start)
        setPaddingRelative(paddingStart, top, paddingEnd, paddingTop + paddingBottom - top)

        addShade(page, pageColor)
        showGlass()
    }

    /** YouNew: the glass is there when the search box is (it can be switched off, and some screens hide it). */
    private fun showGlass() {
        glass?.visibility = findViewById<View>(R.id.search_pill)?.visibility ?: View.GONE
    }

    /** YouNew: lays the glass around the microphone and the search box, wherever they are (from right to left too). */
    private fun placeGlass() {
        val panel = glass ?: return
        val buttons = findViewById<View>(R.id.title_buttons_scroll) ?: return
        val pill = findViewById<View>(R.id.search_pill) ?: return
        val row = pill.parent as? View ?: return
        val edge = resources.getDimensionPixelSize(R.dimen.younew_top_glass_edge)
        val left = buttons.left + row.left
        val top = buttons.top + row.top + pill.top - edge
        val bottom = top + pill.height + 2 * edge

        if (isRtl()) {
            panel.layout(left + pill.left - edge, top, buttons.right, bottom)
        } else {
            panel.layout(buttons.left, top, left + pill.right + edge, bottom)
        }
    }

    private var shade: View? = null

    /**
     * YouNew: the page fades away at the top, so no half lines of text stand around the search box and the logo. The shade lies
     * right on the page, under the side menu; the glass doesn't show it, because it looks at the page itself.
     */
    private fun addShade(page: View, pageColor: Int) {
        val frame = page.parent as? ViewGroup ?: return
        val height = resources.getDimensionPixelSize(R.dimen.younew_top_shade_height)
        val fade = LinearGradient(0f, 0f, 0f, height.toFloat(),
            intArrayOf(ColorUtils.setAlphaComponent(pageColor, 248), ColorUtils.setAlphaComponent(pageColor, 225),
                ColorUtils.setAlphaComponent(pageColor, 0)), floatArrayOf(0f, 0.8f, 1f), Shader.TileMode.CLAMP)

        shade = View(context).apply {
            background = PaintDrawable().also { it.paint.shader = fade }
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            visibility = this@NavigateTitleView.visibility
        }
        frame.addView(shade, frame.indexOfChild(page) + 1, LayoutParams(LayoutParams.MATCH_PARENT, height))
    }

    /** YouNew: the search box, its glass and the buttons beside it glide aside while the side menu is open, and back again. */
    fun makeRoomForMenu(isOpen: Boolean) {
        val buttons = findViewById<View>(R.id.title_buttons_scroll) ?: return
        val room = if (isOpen) resources.getDimension(R.dimen.younew_menu_room) * (if (isRtl()) -1 else 1) else 0f

        buttons.animate().cancel()
        if (isLaidOut && isShown) {
            val way = ceil(abs(room - buttons.translationX)).toInt()
            buttons.animate().translationX(room).setDuration(200)
                .setUpdateListener { glass?.glideTo(buttons.translationX, way) }
                .withEndAction {
                    glass?.glideTo(room, 0)
                    hideBadgeUnderButtons()
                }
                .start()
        } else {
            buttons.translationX = room
            glass?.glideTo(room, 0)
        }
    }

    private var hiddenBySection = false
    private var askedVisibility = View.VISIBLE

    /** YouNew: Settings and Search have their own heading, so the top bar leaves the screen there (like YouTube on TV). */
    fun setHiddenBySection(hidden: Boolean) {
        hiddenBySection = hidden
        super.setVisibility(if (hidden) View.GONE else askedVisibility)
        shade?.visibility = visibility
    }

    /** Remembers what the Home screen asks for, and keeps the bar away while the section hides it. */
    override fun setVisibility(visibility: Int) {
        askedVisibility = visibility
        super.setVisibility(if (hiddenBySection) View.GONE else visibility)
        shade?.visibility = getVisibility()
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        applyTopicButtonsVisibility() // hidden until a screen asks for them
    }

    override fun focusSearch(focused: View?, direction: Int): View? {
        var nextFoundFocusableViewInLayout: View? = null

        // Only concerned about focusing left and right at the moment
        if (focused != null && (direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT)) {
            // Try to find the next focusable item in this layout for the supplied direction
            val nextId = if (direction == View.FOCUS_LEFT) focused.nextFocusLeftId else focused.nextFocusRightId

            // View id for next focus direction found....get the View
            if (nextId != -1) {
                nextFoundFocusableViewInLayout = findViewById(nextId)
            }
        }

        // Return the found View in the layout if it's focusable
        return if (nextFoundFocusableViewInLayout != null && nextFoundFocusableViewInLayout !== focused &&
            nextFoundFocusableViewInLayout.isFocusable) {
            if (nextFoundFocusableViewInLayout.visibility == View.VISIBLE) {
                nextFoundFocusableViewInLayout
            } else {
                focusSearch(nextFoundFocusableViewInLayout, direction)
            }
        } else if (focused != null && direction == (if (isRtl()) View.FOCUS_LEFT else View.FOCUS_RIGHT)) {
            findFocus() // YouNew: the last button: stay here (it fell down into the videos)
        } else {
            // No focusable view found in layout...propagate to super (should invoke the BrowseFrameLayout.OnFocusSearchListener
            super.focusSearch(focused, direction)
        }
    }

    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        // YouNew: the search box first. The round search button that had the focus here before is hidden,
        // so Up landed on the account button and the search box couldn't be reached at all.
        val searchPill = findViewById<View>(R.id.search_pill)

        return searchPill?.isShown == true && searchPill.requestFocus() || searchAffordanceView.requestFocus() ||
            super.onRequestFocusInDescendants(direction, previouslyFocusedRect)
    }

    /** Whether the app is shown from right to left (Arabic). */
    private fun isRtl(): Boolean = layoutDirection == View.LAYOUT_DIRECTION_RTL

    override fun updateComponentsVisibility(flags: Int) {
        // Fix for: Fatal Exception: java.lang.IllegalStateException
        // Fragment has not been attached yet.
        // Inside: super.updateComponentsVisibility(flags);
        if (windowToken == null) {
            return
        }

        super.updateComponentsVisibility(flags)

        init()

        this.flags = flags

        searchVisibility = if (flags and SEARCH_VIEW_VISIBLE == SEARCH_VIEW_VISIBLE) View.VISIBLE else View.INVISIBLE

        brandingVisibility = if (flags and BRANDING_VIEW_VISIBLE == BRANDING_VIEW_VISIBLE) View.VISIBLE else View.INVISIBLE

        if (isSearchOrbEnabled) {
            searchOrbView?.visibility = View.GONE
        }

        // YouNew: the open sidebar covers this place (its name was hidden behind the search box)
        for (id in SEARCH_BUTTONS) {
            findViewById<View>(id)?.let { button ->
                if (button.visibility != View.GONE) {
                    button.visibility = searchVisibility
                }
            }
        }

        showGlass()

        if (isAccountViewEnabled) {
            accountView?.visibility = searchVisibility
        }

        if (isLanguageViewEnabled) {
            languageView?.visibility = searchVisibility
        }

        val exitPip = exitPip
        if (exitPip != null && (PlaybackPresenter.instance(context).isRunningInBackground || searchVisibility != View.VISIBLE)) {
            exitPip.visibility = searchVisibility
            pipTitle?.visibility = searchVisibility
        }

        if (isGlobalClockEnabled) {
            globalClock?.visibility = brandingVisibility
            globalDate?.visibility = brandingVisibility
        }
    }

    private fun init() {
        if (initDone) {
            return
        }

        MediaServiceManager.instance().addAccountListener(this)

        setupButtons()

        MainUIData.instance(context).setOnChange(this)

        initDone = true
    }

    private fun setupButtons() {
        val mainUIData = MainUIData.instance(context)

        val searchOrb = findViewById<SearchOrbView>(R.id.title_orb)
        searchOrbView = searchOrb

        // YouNew: the search box opens the Search page of the sidebar
        val searchPill = findViewById<View>(R.id.search_pill)
        if (searchPill != null) {
            searchPill.setOnClickListener { SearchPresenter.instance(context).startSearch(null) }
        }
        findViewById<View>(R.id.voice_button)?.setOnClickListener { SearchPresenter.instance(context).startVoiceInPanel() }

        // YouNew: topic buttons (Music, Gaming, News, Sports) open a search for that topic
        for (chipId in TOPIC_BUTTONS) {
            val chip = findViewById<TextView>(chipId) ?: continue
            chip.setOnClickListener {
                SearchPresenter.instance(context).startSearch(chip.text.toString())
            }
        }

        val account = findViewById<LongClickSearchOrbView>(R.id.account_orb)
        accountView = account
        account.setOnOrbClickedListener { AccountSelectionPresenter.instance(context).nextAccountOrDialog() }
        account.setOnOrbLongClickedListener {
            AccountSettingsPresenter.instance(context).show()
            true
        }
        TooltipCompatHandler.setTooltipText(account, context.getString(R.string.settings_accounts))

        val language = findViewById<SearchOrbView>(R.id.language_orb)
        languageView = language
        language.setOnOrbClickedListener { LanguageSettingsPresenter.instance(context).show() }
        TooltipCompatHandler.setTooltipText(language, context.getString(R.string.settings_language_country))

        val pip = findViewById<SearchOrbView>(R.id.exit_pip)
        exitPip = pip
        val title = findViewById<TextView>(R.id.pip_title)
        pipTitle = title
        pip.setOnOrbClickedListener { ViewManager.instance(context).startView(PlaybackView::class.java) }
        ViewUtil.enableMarquee(title)
        ViewUtil.setTextScrollSpeed(title, mainUIData.cardTextScrollSpeed)
        TooltipCompatHandler.setTooltipText(pip, context.getString(R.string.return_to_background_video))

        val clock = findViewById<DateTimeView>(R.id.global_time)
        globalClock = clock
        clock.showDate(false)

        val date = findViewById<DateTimeView>(R.id.global_date)
        globalDate = date
        date.showTime(false)
        date.showDate(true)

        updateButtonsVisibility()
    }

    private fun updateButtonsVisibility() {
        val mainUIData = MainUIData.instance(context)

        isSearchOrbEnabled = mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_SEARCH)
        isAccountViewEnabled = !accountInMenu && mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_BROWSE_ACCOUNTS)
        isLanguageViewEnabled = false // YouNew: no Language button in the top bar (Settings > Language & Country does the same)
        isGlobalClockEnabled = GeneralData.instance(context).isGlobalClockEnabled

        searchOrbView!!.visibility = if (isSearchOrbEnabled) View.VISIBLE else View.GONE
        for (id in SEARCH_BUTTONS) {
            findViewById<View>(id)?.visibility = if (isSearchOrbEnabled) View.VISIBLE else View.GONE
        }
        showGlass()
        accountView!!.visibility = if (isAccountViewEnabled) View.VISIBLE else View.GONE
        languageView!!.visibility = if (isLanguageViewEnabled) View.VISIBLE else View.GONE
        globalClock!!.visibility = if (isGlobalClockEnabled) View.VISIBLE else View.GONE
        globalDate!!.visibility = if (isGlobalClockEnabled) View.VISIBLE else View.GONE

        Utils.postDelayed({ updateAccountIcon() }, 1_000) // give a time to engine to fetch an updated icon url
        updateLanguageIcon()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)

        if (visibility == View.VISIBLE) { // scroll grid up, scroll grid down
            applyPipParameters()
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)

        if (hasWindowFocus) { // pip window closed, dialog closed
            applyPipParameters()
        }
    }

    override fun onAccountChanged(account: Account?) {
        updateAccountIcon()
    }

    private fun applyPipParameters() {
        val exitPip = exitPip ?: return
        val newVisibility = if (PlaybackPresenter.instance(context).isRunningInBackground) searchVisibility else View.INVISIBLE
        exitPip.visibility = newVisibility
        pipTitle?.visibility = newVisibility

        if (newVisibility == View.VISIBLE) {
            val video = PlaybackPresenter.instance(context).video
            pipTitle?.text = if (video != null) String.format("%s - %s", video.getTitle(), video.getAuthor()) else ""
        }
    }

    private fun updateAccountIcon() {
        if (!isAccountViewEnabled) {
            return
        }

        val account = accountView ?: return
        val current = MediaServiceManager.instance().selectedAccount

        if (current != null && current.avatarImageUrl != null) {
            loadIcon(account, current.avatarImageUrl, false)
            val accountName = current.name ?: current.email
            TooltipCompatHandler.setTooltipText(account, accountName)
        } else {
            val orbColors = account.orbColors
            account.orbColors = SearchOrbView.Colors(orbColors.color, orbColors.brightColor,
                ContextCompat.getColor(context, R.color.orb_icon_color))
            account.orbIcon = ContextCompat.getDrawable(context, R.drawable.browse_title_account)
            TooltipCompatHandler.setTooltipText(account, context.getString(R.string.dialog_account_none))
        }
    }

    private fun updateLanguageIcon() {
        if (!isLanguageViewEnabled) {
            return
        }

        // Use delay to fix icon initialization on app boot
        Utils.postDelayed({
            val locale = LocaleUtility.getCurrentLocale(context)
            loadIcon(languageView, Utils.getCountryFlagUrl(locale.country), true) // flag server could be down
            TooltipCompatHandler.setTooltipText(languageView,
                String.format("%s (%s)", locale.displayCountry, locale.displayLanguage))
        }, 100)
    }

    private fun loadIcon(view: SearchOrbView?, url: String?, useCache: Boolean) {
        view ?: return

        // The view with GONE visibility has zero width and height
        if (view.width <= 0 || view.height <= 0) {
            Utils.postDelayed({ loadIcon(view, url, useCache) }, 500)
            return
        }

        val context = view.context

        if (context is Activity && !Utils.checkActivity(context)) {
            return
        }

        // Size of the view might increase after icon change (bug on some firmwares). So, it's better to cache initial values.
        if (iconWidth == 0 || iconHeight == 0) {
            iconWidth = view.width
            iconHeight = view.height
        }

        try {
            loadIcon(context, view, url, iconWidth, iconHeight, useCache)
        } catch (e: ExceptionInInitializerError) {
            // Glide Kivi error
            e.printStackTrace()
        }
    }

    override fun onDataChange() {
        try {
            updateButtonsVisibility()
            updateComponentsVisibility(flags)
        } catch (e: IllegalStateException) {
            // Fragment BrowseFragment has not been attached yet.
            e.printStackTrace()
        }
    }

    companion object {
        private val SEARCH_BUTTONS = intArrayOf(R.id.voice_button, R.id.search_pill)
        private val TOPIC_BUTTONS = intArrayOf(R.id.chip_music, R.id.chip_gaming, R.id.chip_news, R.id.chip_sports)

        private fun loadIcon(context: Context, view: SearchOrbView, url: String?, iconWidth: Int, iconHeight: Int, useCache: Boolean) {
            Glide.with(context)
                .load(url)
                .apply(ViewUtil.glideOptions())
                .diskCacheStrategy(if (useCache) DiskCacheStrategy.ALL else DiskCacheStrategy.NONE)
                .circleCrop() // resize image
                .into(object : SimpleTarget<Drawable>(iconWidth, iconHeight) {
                    override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                        val orbColors = view.orbColors
                        view.orbColors = SearchOrbView.Colors(orbColors.color, orbColors.brightColor, Color.TRANSPARENT)
                        view.orbIcon = resource
                    }
                })
        }
    }
}
