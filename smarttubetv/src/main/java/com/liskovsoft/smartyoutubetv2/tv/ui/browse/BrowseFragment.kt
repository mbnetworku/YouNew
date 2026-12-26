package com.liskovsoft.smartyoutubetv2.tv.ui.browse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.app.HeadersSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.PageRow
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.PresenterSelector
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoInternetError
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers.ExtendedHeadersSupportFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.SkeletonView
import com.liskovsoft.smartyoutubetv2.tv.ui.search.SearchPanelFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.settings.SettingsPanelFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse.NavigateTitleView

/*
 * Main class to show BrowseFragment with header and rows of videos
 */
open class BrowseFragment : BrowseSupportFragment(), BrowseView {
    private lateinit var mSectionRowAdapter: ArrayObjectAdapter
    private lateinit var mBrowsePresenter: BrowsePresenter
    private lateinit var mSections: MutableMap<Int, BrowseSection>
    private var mSectionFragmentFactory: BrowseSectionFragmentFactory? = null
    private lateinit var mHandler: Handler
    private lateinit var mProgressBarManager: ProgressBarManager
    private var mIsFragmentCreated = false
    private var mFocusOnContent = false
    private var mHeldGroup: VideoGroup? = null // see updateSection
    private var mOfflineSection = -1 // the section that shows the page without internet
    private var mContentFocusMs = 0L // when the page that was in the content the last time had the focus and was replaced
    private var mFocusLooks = 0 // see startOnFirstVideo
    private val mFocusLook = Runnable { lookAtFocus() }
    private lateinit var mCrashRestorer: CrashRestorer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null)

        val context = context ?: return

        mCrashRestorer = CrashRestorer(context, savedInstanceState)
        mIsFragmentCreated = true

        mSections = HashMap()
        mHandler = Handler()
        mBrowsePresenter = BrowsePresenter.instance(context)
        mBrowsePresenter.setView(this)
        mProgressBarManager = ProgressBarManager()

        setupAdapter()
        setupFragmentFactory()
        setupUi()

        enableMainFragmentScaling(false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, selectedPosition)
        mCrashRestorer.persistVideo(outState, mBrowsePresenter.currentVideo)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = super.onCreateView(inflater, container, savedInstanceState)
        // YouNew: the page passes behind the top bar
        (titleView as? NavigateTitleView)?.setGlass(root?.findViewById(R.id.browse_container_dock),
            ContextCompat.getColor(inflater.context, Helpers.getThemeAttr(inflater.context, R.attr.brandColor)))

        mProgressBarManager.setRootView(root as ViewGroup?)

        return root
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        setupEventListeners()

        prepareEntranceTransition()

        mBrowsePresenter.onViewInitialized()

        // Restore state after crash
        mCrashRestorer.restoreHeader { idx, video ->
            selectSection(idx, true)
            selectSectionItem(video)
        }
        mCrashRestorer.restorePlayback()
    }

    override fun onCreateHeadersSupportFragment(): HeadersSupportFragment = ExtendedHeadersSupportFragment()

    /** YouNew: the search box moves aside, so the open menu never covers it. */
    override fun onMenuShown(isOpen: Boolean) {
        (titleView as? NavigateTitleView)?.makeRoomForMenu(isOpen)
        (mainFragment as? SearchPanelFragment)?.makeRoomForMenu(isOpen, true)
    }

    private fun setupEventListeners() {
        headersSupportFragment.setOnHeaderClickedListener { viewHolder, row ->
            val headerId = row.headerItem.id
            val newPosition = indexOf(headerId)
            var opensBar = false

            if (headersSupportFragment.selectedPosition != newPosition) {
                // YouNew: one mouse click opens the section, even from the collapsed rail
                // (before, the first click only moved the selection in the hidden menu)
                selectSection(newPosition, true)
            } else {
                // update section when clicked or pressed
                mBrowsePresenter.onSectionFocused(headerId.toInt())
                // YouNew: tapping the open section's icon in the collapsed bar opens the bar (names shown);
                // tapping it in the open bar closes the bar
                opensBar = !isShowingHeaders
                startHeadersTransitionSafe(opensBar)
            }

            if (!opensBar && viewHolder != null && viewHolder.view.isInTouchMode) {
                focusContentAfterMouseClick(10)
            }
        }

        (headersSupportFragment as ExtendedHeadersSupportFragment).setOnHeaderLongPressedListener { _, row ->
            val headerId = row.headerItem.id

            mBrowsePresenter.onSectionLongPressed(headerId.toInt())
        }

        // YouNew: no search button at the top; Search is the first entry of the sidebar now
    }

    /**
     * YouNew: after a mouse click Android is in "touch mode" and nothing keeps the focus, so the next
     * remote key jumped to a default place (the first menu item, Home, or the search button).
     * Once the clicked section has something to focus, give it the focus and leave touch mode,
     * so the remote carries on inside that section. Tries every 0.3 s while the section loads (about 3 s).
     */
    private fun focusContentAfterMouseClick(triesLeft: Int) {
        val root = view ?: return

        root.postDelayed({
            val currentView = view
            if (currentView == null || !currentView.isInTouchMode) {
                return@postDelayed // the remote was used meanwhile, or the screen is gone
            }

            val content = mainFragment?.view

            // Wait until the section has loaded something to focus: asking too early would leave
            // touch mode with the focus on a default place (the search button)
            if (content != null && content.hasFocusable()) {
                content.requestFocusFromTouch()
            } else if (triesLeft > 0) {
                focusContentAfterMouseClick(triesLeft - 1)
            }
        }, 300)
    }

    private fun setupFragmentFactory() {
        val factory = BrowseSectionFragmentFactory(Runnable { mBrowsePresenter.onSectionLeft() }) {
            focusOnContentIfNeeded()
            mBrowsePresenter.onSectionFocused(getSelectedHeaderId())
            updateTopButtons()
        }
        mSectionFragmentFactory = factory

        mainFragmentRegistry.registerFragment(PageRow::class.java, factory)
    }

    private fun indexOf(headerId: Long): Int {
        for (i in 0 until mSectionRowAdapter.size()) {
            val row = mSectionRowAdapter.get(i) as PageRow
            if (row.headerItem.id == headerId) {
                return i
            }
        }

        return 0
    }

    private fun setupAdapter() {
        // Map category results from the database to ListRow objects.
        // This Adapter is used to render the MainFragment sidebar labels.
        mSectionRowAdapter = ArrayObjectAdapter(ListRowPresenter())
        adapter = mSectionRowAdapter
    }

    private fun setupUi() {
        val context = context ?: return

        headersState = BrowseSupportFragment.HEADERS_ENABLED
        isHeadersTransitionOnBackEnabled = true

        val brandColorRes = Helpers.getThemeAttr(context, R.attr.brandColor)
        val brandAccentColorRes = Helpers.getThemeAttr(context, R.attr.brandAccentColor)

        updateBadge()

        // The activity label is shown over the first sidebar entry (Search) when the
        // headers expand. The badge already carries the branding on the right.
        setTitle("")

        // Set fastLane (or headers) background color
        brandColor = ContextCompat.getColor(context, brandColorRes)

        // Set search icon color.
        searchAffordanceColor = ContextCompat.getColor(context, R.color.orb_color) // grey round button like YouTube TV

        setHeaderPresenterSelector(object : PresenterSelector() {
            private val mPresenterMap: MutableMap<Int, Presenter> = HashMap()

            override fun getPresenter(o: Any): Presenter {
                var presenter = mPresenterMap[o.hashCode()]

                if (presenter == null) {
                    presenter = IconHeaderItemPresenter(getHeaderResId(o), getIconUrl(o))
                    mPresenterMap[o.hashCode()] = presenter
                }

                return presenter
            }

            private fun getHeaderResId(o: Any): Int {
                return if (o is PageRow) (o.headerItem as SectionHeaderItem).getResId() else -1
            }

            private fun getIconUrl(o: Any): String? {
                return if (o is PageRow) (o.headerItem as SectionHeaderItem).getIconUrl() else null
            }
        })
    }

    /**
     * YouNew: the top header has no buttons any more (owner's wish): the topic shortcuts (Music, Gaming, News,
     * Sports) are hidden everywhere, and the account button is gone too (accounts are in Settings > Accounts).
     * Only the logo stays. The code is kept, so the shortcuts can come back.
     */
    private fun updateTopButtons() {
        val title = titleView

        if (title is NavigateTitleView) {
            title.setTopicButtonsVisible(false) // YouNew: hidden - the top header has no shortcuts (was: shown on Home only, getSelectedHeaderId() == MediaGroup.TYPE_HOME)
            title.setAccountInMenu(true) // YouNew: hidden - the account stands on top of the side menu
            val type = mSections[getSelectedHeaderId()]?.type
            title.setHiddenBySection(type == BrowseSection.TYPE_SETTINGS_GRID || type == BrowseSection.TYPE_SEARCH_PANEL)
        }
    }

    private fun getSelectedHeaderId(): Int {
        if (selectedPosition >= mSectionRowAdapter.size()) {
            return -1
        }

        return (mSectionRowAdapter.get(selectedPosition) as PageRow).headerItem.id.toInt()
    }

    fun updateErrorIfEmpty(data: ErrorFragmentData?) {
        mHandler.postDelayed({ showErrorIfEmpty(data) }, 500) // need delay because header may be not updated
    }

    override fun showError(data: ErrorFragmentData?) {
        if (data is NoInternetError) {
            val shown = shownOfflinePage()
            if (shown != null) {
                shown.onStillOffline() // YouNew: the same page again: it stays, and the selection stays on its button
                return
            }
            mOfflineSection = getSelectedHeaderId()
        }

        replaceMainFragment(ErrorDialogFragment(data))
    }

    /** YouNew: the page without internet, if the chosen section shows it now. */
    private fun shownOfflinePage(): NoInternetError? =
        if (mOfflineSection == getSelectedHeaderId()) (mainFragment as? ErrorDialogFragment)?.data as? NoInternetError else null

    private fun showErrorIfEmpty(data: ErrorFragmentData?) {
        if (isEmpty()) {
            replaceMainFragment(ErrorDialogFragment(data))
        }
    }

    private fun replaceMainFragment(fragment: Fragment?) {
        //Object mainFragment = Helpers.getField(this,"mMainFragment");
        val mainFragment = mainFragment

        if (mainFragment != null && fragment != null && mainFragment !== fragment) {
            val hadFocus = hasFocus() // YouNew: asked before the next line, because after it the new page would be asked
            Helpers.setField(this, "mMainFragment", fragment as Any)

            val ft = childFragmentManager.beginTransaction()
            ft.replace(R.id.scale_frame, fragment)
            //mFocusOnContent = !isShowingHeaders(); // Fix focus lost when error fragment shown and sidebar is hidden
            // Maintain focus. YouNew: and a page with buttons gets it when the app has just been opened
            mFocusOnContent = hadFocus || isFocusOnLoan() || (fragment is ErrorDialogFragment && isUntouched())
            if (mFocusOnContent) {
                (fragment as? ErrorDialogFragment)?.takesFocus = true // its buttons are not there yet
                mContentFocusMs = SystemClock.uptimeMillis()
            }
            ft.runOnCommit {
                focusOnContentIfNeeded()
                startOnFirstVideo() // the old page has gone only now, and the search box or the side menu got the focus
            }
            ft.commitAllowingStateLoss() // FIX: "Can not perform this action after onSaveInstanceState"
        }
    }

    /** YouNew: no key was pressed since the app was opened, so the focus is only where Android has put it. */
    private fun isUntouched(): Boolean = (activity as? BrowseActivity)?.isRemoteUsed == false

    /**
     * YouNew: a page that is loaded again is empty for a moment, and the focus went to the search box or the side menu and stayed
     * there ("Try again" without internet). It comes back, unless a key or the mouse was used meanwhile.
     */
    private fun isFocusOnLoan(): Boolean =
        !hasFocus() && mContentFocusMs > 0 && mContentFocusMs >= ((activity as? BrowseActivity)?.lastKeyMs ?: Long.MAX_VALUE)

    override fun addSection(index: Int, section: BrowseSection?) {
        if (section == null) {
            return
        }

        if (mSections[section.id] != null && (index == -1 || indexOf(section.id.toLong()) == index)) {
            return
        }

        removeSection(section)

        mSections[section.id] = section
        createHeader(index, section)
    }

    override fun removeSection(category: BrowseSection?) {
        if (category == null) {
            return
        }

        mSections.remove(category.id)
        removeHeader(category)
    }

    override fun removeAllSections() {
        mSections.clear()
        mSectionRowAdapter.clear()
    }

    override fun updateSection(group: VideoGroup?) {
        // YouNew: the page without internet looks for new videos ("Try again", or by itself). A page that is loaded again is emptied
        // first; then nothing could hold the selection and it went to the search box. So the message stays until there are videos.
        if (shownOfflinePage() != null && group?.isEmpty == true) {
            mHeldGroup = group
            return
        }

        restoreMainFragment()

        mHeldGroup?.takeIf { it !== group && it.section === group?.section }?.let { mSectionFragmentFactory?.updateCurrentFragment(it) }
        mHeldGroup = null
        mSectionFragmentFactory?.updateCurrentFragment(group)

        fixInvisibleSearchOrb()
        startOnFirstVideo()
    }

    /**
     * YouNew: when the first videos come late, nothing but the top bar can hold the focus until then, and it stayed
     * there. The first video gets it now, unless a key was pressed already. The videos need a moment to be drawn and the side menu
     * a moment to close, so it is looked at for about a second.
     */
    private fun startOnFirstVideo() {
        mFocusLooks = FOCUS_LOOKS
        view?.removeCallbacks(mFocusLook)
        view?.post(mFocusLook)
    }

    /** YouNew: one look of [startOnFirstVideo]. */
    private fun lookAtFocus() {
        val isLost = !hasFocus() && (isFocusOnLoan() || (titleView?.hasFocus() == true && isUntouched()))

        if (isLost && mainFragment?.view?.hasFocusable() == true) {
            focusOnContent()
        }

        if (--mFocusLooks > 0) {
            view?.postDelayed(mFocusLook, FOCUS_LOOK_EVERY_MS)
        }
    }

    override fun updateSection(group: SettingsGroup?) {
        restoreMainFragment()

        mSectionFragmentFactory?.updateCurrentFragment(group)
    }

    override fun selectSection(index: Int, focusOnContent: Boolean) {
        if (index >= 0 && mSectionRowAdapter.size() > 0) {
            mFocusOnContent = focusOnContent // focus after header transition

            // Fix refresh current section
            if (selectedPosition == index) {
                // update section manually
                // headers transition event not fired on the same index
                focusOnContentIfNeeded()
                mBrowsePresenter.onSectionFocused(getSelectedHeaderId())
            }

            // Need select again if current header is removed previously (can't check for it right now)
            // Fallback to the last section if index above size
            setSelectedPosition(if (index < mSectionRowAdapter.size()) index else mSectionRowAdapter.size() - 1, false)
        }
    }

    override fun focusOnContent() {
        startHeadersTransitionSafe(false)
        mainFragment?.view?.requestFocus()
    }

    /**
     * Usually called after header transition or fragment transaction
     */
    private fun focusOnContentIfNeeded() {
        if (mFocusOnContent) {
            focusOnContent()
            mFocusOnContent = false
        }
    }

    private fun hasFocus(): Boolean = mainFragment?.view?.hasFocus() ?: false

    override fun selectSectionItem(index: Int) {
        if (index >= 0) {
            mSectionFragmentFactory?.setCurrentFragmentItemIndex(index)
        }
    }

    override fun selectSectionItem(item: Video?) {
        if (item != null) {
            mSectionFragmentFactory?.selectCurrentFragmentItem(item)
        }
    }

    /**
     * YouNew: one step back inside the open section, before the Back key leaves the app.
     * Settings: from the options of a page to the list of pages, then to the sidebar.
     * @return true when the Back key was used for such a step
     */
    fun onBackStep(): Boolean {
        val main = mainFragment

        if (main is SearchPanelFragment && !isShowingHeaders) {
            // From the results to the keyboard, then to the page where the search box was pressed
            if (main.onBack() || mBrowsePresenter.closeSearch()) {
                return true
            }
        }

        if (main is SettingsPanelFragment) {
            if (main.onBack()) {
                return true
            }

            if (!isShowingHeaders) { // the list of pages: Back shows the sidebar (the next Back leaves the app)
                showSidebar()
                return true
            }
        }

        return false
    }

    /** YouNew: shows the sidebar (used by the Settings panel's back arrow). */
    fun showSidebar() {
        startHeadersTransitionSafe(true)
    }

    /**
     * Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
     */
    private fun startHeadersTransitionSafe(withHeaders: Boolean) {
        // Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
        if (!Utils.checkActivity(activity)) {
            return
        }

        try {
            startHeadersTransition(withHeaders)
        } catch (e: IllegalStateException) {
            // NOP
        }
    }

    /**
     * Restore after the error fragment
     */
    private fun restoreMainFragment() {
        val currentFragment = mSectionFragmentFactory?.getCurrentFragment()

        if (currentFragment != null) {
            replaceMainFragment(currentFragment)
        }
    }

    private fun createHeader(index: Int, header: BrowseSection) {
        val headerItem = SectionHeaderItem(header)

        val pageRow = PageRow(headerItem)
        if (index == -1 || mSectionRowAdapter.size() < index) {
            mSectionRowAdapter.add(pageRow) // add to the end
        } else {
            mSectionRowAdapter.add(index, pageRow)
        }
    }

    private fun removeHeader(header: BrowseSection) {
        var foundHeader: Any? = null

        for (item in mSectionRowAdapter.unmodifiableList<Any>()) {
            if ((item as PageRow).headerItem.id == header.id.toLong()) {
                foundHeader = item
                break
            }
        }

        if (foundHeader != null) {
            mSectionRowAdapter.remove(foundHeader)
        }
    }

    override fun clearSection(section: BrowseSection?) {
        mSectionFragmentFactory?.clearCurrentFragment()
    }

    override fun onDestroyView() {
        mSectionFragmentFactory?.cleanup()

        super.onDestroyView()
    }

    override fun onDestroy() {
        super.onDestroy()
        mBrowsePresenter.onViewDestroyed()
    }

    override fun onPause() {
        super.onPause()

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewPaused()
        }
    }

    override fun onResume() {
        super.onResume()

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewResumed()
        }

        mIsFragmentCreated = false
    }

    /**
     * Fix suddenly invisible search orb<br/>
     * Could happen on topmost category when the page partially scrolled<br/>
     * More info: [androidx.leanback.widget.TitleHelper]
     */
    private fun fixInvisibleSearchOrb() {
        val title = titleView
        if (isShowingTitle && title != null && title.visibility != View.VISIBLE) {
            title.visibility = View.VISIBLE
        }
    }

    override fun showProgressBar(show: Boolean) {
        val callback = if (show) Runnable {
            if (chooseLoadingPicture()) {
                mProgressBarManager.show()
            }
        } else Runnable { mProgressBarManager.hide() }

        // Essential. Need to run on the main thread.
        Handler(Looper.getMainLooper()).post(callback)
    }

    /**
     * YouNew: an empty section shows grey shapes where its videos will be (skeleton). A section that already has
     * videos loads more of them silently: no turning picture over the videos. Only the channel list of Subscriptions
     * keeps it, because there the space next to the list is empty until the videos of the channel come.
     * @return false if nothing has to be shown
     */
    private fun chooseLoadingPicture(): Boolean {
        val type = mSectionFragmentFactory?.getCurrentType()
        if (!isEmpty() && type != BrowseSection.TYPE_MULTI_GRID) {
            return false
        }
        val kind = if (!isEmpty()) SkeletonView.NONE else when (type) {
            BrowseSection.TYPE_ROW -> SkeletonView.ROWS
            BrowseSection.TYPE_GRID, BrowseSection.TYPE_MULTI_GRID -> SkeletonView.GRID
            BrowseSection.TYPE_SHORTS_GRID -> SkeletonView.SHORTS
            else -> SkeletonView.NONE
        }
        mProgressBarManager.setSkeleton(kind, view?.findViewById(R.id.scale_frame) as ViewGroup?)
        return true
    }

    override fun isProgressBarShowing(): Boolean = mProgressBarManager.isShowing

    override fun isEmpty(): Boolean = mSectionFragmentFactory?.isEmpty() ?: true

    /** Draws the logo of the top bar: the red logo picture (younew_mark.png), then the name. The picture is as wide as its text, so the name is never cut off. */
    override fun updateBadge() {
        val context = context ?: return
        val dp = context.resources.displayMetrics.density
        val height = context.resources.getDimensionPixelSize(R.dimen.lb_browse_title_icon_height)
        val middle = height / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        paint.textSize = 16f * dp
        val name = "YouTV"
        val nameEnd = " Plus" // in the red of the logo
        val mark = ContextCompat.getDrawable(context, R.drawable.younew_mark)
        val markSize = height.toFloat() // the logo is square and as high as the bar's picture
        val textStart = markSize + 9f * dp
        val width = Math.ceil((textStart + paint.measureText(name) + paint.measureText(nameEnd) + 2f * dp).toDouble()).toInt()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.density = context.resources.displayMetrics.densityDpi
        val canvas = Canvas(bitmap)

        mark?.setBounds(0, 0, Math.round(markSize), Math.round(markSize))
        mark?.draw(canvas)

        val textBase = middle - (paint.ascent() + paint.descent()) / 2
        paint.color = ContextCompat.getColor(context, R.color.yn_logo)
        canvas.drawText(name, textStart, textBase, paint)
        paint.color = ContextCompat.getColor(context, R.color.yn_logo_plus)
        canvas.drawText(nameEnd, textStart + paint.measureText(name), textBase, paint)
        badgeDrawable = BitmapDrawable(context.resources, bitmap)
    }

    private companion object {
        const val FOCUS_LOOKS = 10
        const val FOCUS_LOOK_EVERY_MS = 100L
    }
}
