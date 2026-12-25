package com.liskovsoft.smartyoutubetv2.common.app.presenters.service

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs.ProfileChangeListener
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import java.util.Collections

class SidebarService private constructor(context: Context) : ProfileChangeListener {
    private val mContext: Context = context.applicationContext
    private var mPinnedItems: MutableList<Video?> = ArrayList()
    private val mDefaultSections: MutableMap<Int, Int> = LinkedHashMap()
    private val mPrefs: AppPrefs = AppPrefs.instance(context)
    private var mIsSettingsSectionEnabled = false
    private var mBootSectionId = 0

    init {
        mPrefs.addListener(this)
        initSections()
        restoreState()
    }

    fun getPinnedItems(): Collection<Video?> = Collections.unmodifiableList(mPinnedItems)

    fun addPinnedItem(item: Video?): Int {
        if (mPinnedItems.contains(item)) {
            return -1
        }

        val idx = Helpers.indexOfFirst(mPinnedItems) { obj -> obj!!.getId() > RESERVED_ID }

        if (idx != -1) {
            mPinnedItems.add(idx, item)
        } else {
            mPinnedItems.add(item)
        }
        persistState()

        return idx
    }

    fun removePinnedItem(item: Video?) {
        mPinnedItems.remove(item)
        persistState()
    }

    fun enableSection(sectionId: Int, enabled: Boolean) {
        if (enabled) {
            if (sectionId == MediaGroup.TYPE_SETTINGS) {
                mIsSettingsSectionEnabled = true // prevent Settings lock
            }

            val section = Helpers.findFirst(mPinnedItems) { item -> item != null && item.sectionId == sectionId }

            if (section != null) { // don't reorder if item already exists
                return
            }

            val item = Video()
            item.sectionId = sectionId

            // YouNew: put the section back in its default order among the sections that are shown.
            // (The old code used the position in the full default list, which counts hidden sections too,
            // so e.g. Shorts came back below News.)
            mPinnedItems.add(getInsertIndex(sectionId), item)
        } else {
            Helpers.removeIf(mPinnedItems) { item -> item == null || item.sectionId == sectionId }
        }

        persistState()
    }

    fun getDefaultSections(): Map<Int, Int> = mDefaultSections

    /**
     * Where a re-enabled default section goes: just before the first shown default section
     * that comes after it in the default order (pinned channels and playlists are skipped).
     */
    private fun getInsertIndex(sectionId: Int): Int {
        val defaultIndex = getDefaultSectionIndex(sectionId)

        for (i in mPinnedItems.indices) {
            val pinned = mPinnedItems[i]

            if (pinned == null || !mDefaultSections.containsValue(pinned.sectionId)) {
                continue
            }

            if (getDefaultSectionIndex(pinned.sectionId) > defaultIndex) {
                return i
            }
        }

        return mPinnedItems.size
    }

    private fun getDefaultSectionIndex(sectionId: Int): Int {
        var index = -1

        for (item in mDefaultSections.values) {
            index++
            if (item == sectionId) {
                break
            }
        }

        return index
    }

    /**
     * Contains sections and pinned items!
     */
    fun isSectionPinned(sectionId: Int): Boolean {
        val section = Helpers.findFirst(mPinnedItems) { item -> getSectionId(item) == sectionId }
        return section != null // by default enable all pinned items
    }

    fun getSectionIndex(sectionId: Int): Int {
        // 1) Distinguish section from pinned item
        // 2) Add pinned items after the sections
        return findPinnedItemIndex(sectionId)
    }

    fun renameSection(sectionId: Int, newTitle: String?) {
        val index = findPinnedItemIndex(sectionId)
        if (index != -1) {
            val video = mPinnedItems[index]
            video!!.title = newTitle
            persistState()
        }
    }

    fun moveSectionUp(sectionId: Int) {
        shiftSection(sectionId, -1)
    }

    fun moveSectionDown(sectionId: Int) {
        shiftSection(sectionId, 1)
    }

    fun canMoveSectionUp(sectionId: Int): Boolean = canShiftSection(sectionId, -1)

    fun canMoveSectionDown(sectionId: Int): Boolean = canShiftSection(sectionId, 1)

    private fun canShiftSection(sectionId: Int, shift: Int): Boolean {
        val index = findPinnedItemIndex(sectionId)

        if (index != -1) {
            return index + shift >= 0 && index + shift < mPinnedItems.size
        }

        return false
    }

    private fun shiftSection(sectionId: Int, shift: Int) {
        if (!canShiftSection(sectionId, shift)) {
            return
        }

        val index = findPinnedItemIndex(sectionId)

        if (index != -1) {
            val current = mPinnedItems[index]
            mPinnedItems.remove(current)

            mPinnedItems.add(index + shift, current)
            persistState()
        }
    }

    private fun findPinnedItemIndex(sectionId: Int): Int {
        var index = -1

        for (item in mPinnedItems) {
            // Distinguish pinned items by hashCode or extra field (default section)!
            if (getSectionId(item) == sectionId) {
                index = mPinnedItems.indexOf(item)
                break
            }
        }

        return index
    }

    fun setBootSectionId(sectionId: Int) {
        mBootSectionId = sectionId

        persistState()
    }

    fun getBootSectionId(): Int = mBootSectionId

    fun enableSettingsSection(enabled: Boolean) {
        mIsSettingsSectionEnabled = enabled

        persistState()
    }

    fun isSettingsSectionEnabled(): Boolean = mIsSettingsSectionEnabled

    private fun getSectionId(item: Video?): Int {
        if (item == null) {
            return -1
        }

        return if (item.sectionId == -1) item.getId() else item.sectionId
    }

    private fun initSections() {
        mDefaultSections[R.string.younew_header_search] = MediaGroup.TYPE_SEARCH // YouNew: first entry, like YouTube TV
        mDefaultSections[R.string.header_notifications] = MediaGroup.TYPE_NOTIFICATIONS
        mDefaultSections[R.string.header_home] = MediaGroup.TYPE_HOME
        mDefaultSections[R.string.header_shorts] = MediaGroup.TYPE_SHORTS
        mDefaultSections[R.string.header_news] = MediaGroup.TYPE_NEWS
        mDefaultSections[R.string.younew_header_live] = MediaGroup.TYPE_LIVE
        mDefaultSections[R.string.header_subscriptions] = MediaGroup.TYPE_CHANNEL_UPLOADS // YouNew: "Subscriptions" (channels + their videos), same name as in the sidebar
        mDefaultSections[R.string.header_music] = MediaGroup.TYPE_MUSIC
        mDefaultSections[R.string.header_gaming] = MediaGroup.TYPE_GAMING
        mDefaultSections[R.string.header_trending] = MediaGroup.TYPE_TRENDING
        mDefaultSections[R.string.header_kids_home] = MediaGroup.TYPE_KIDS_HOME
        mDefaultSections[R.string.header_sports] = MediaGroup.TYPE_SPORTS
        mDefaultSections[R.string.younew_subscriptions_feed] = MediaGroup.TYPE_SUBSCRIPTIONS // YouNew: the old video feed (needs an account), named apart from "Subscriptions"
        mDefaultSections[R.string.header_history] = MediaGroup.TYPE_HISTORY
        mDefaultSections[R.string.header_blocked_channels] = MediaGroup.TYPE_BLOCKED_CHANNELS
        mDefaultSections[R.string.header_playlists] = MediaGroup.TYPE_USER_PLAYLISTS
        mDefaultSections[R.string.my_videos] = MediaGroup.TYPE_MY_VIDEOS
        mDefaultSections[R.string.playback_queue_category_title] = MediaGroup.TYPE_PLAYBACK_QUEUE
        mDefaultSections[R.string.header_settings] = MediaGroup.TYPE_SETTINGS
    }

    private fun initPinnedItems() {
        for (sectionId in ArrayList(mDefaultSections.values)) {
            // Keep saved content easy to reach on a new installation. Existing users can
            // choose their sections from Settings > General > Set-up sections.
            enableSection(sectionId, Helpers.equalsAny(sectionId, *intArrayOf(
                MediaGroup.TYPE_SEARCH,
                MediaGroup.TYPE_HOME,
                MediaGroup.TYPE_SHORTS,
                MediaGroup.TYPE_NEWS,
                MediaGroup.TYPE_LIVE,
                MediaGroup.TYPE_CHANNEL_UPLOADS,
                MediaGroup.TYPE_MUSIC,
                MediaGroup.TYPE_GAMING,
                MediaGroup.TYPE_HISTORY,
                MediaGroup.TYPE_USER_PLAYLISTS,
                MediaGroup.TYPE_SETTINGS
            )))
        }
    }

    private fun cleanupPinnedItems() {
        Helpers.removeDuplicates(mPinnedItems)

        Helpers.removeIf(mPinnedItems) { item ->
            if (item == null) {
                return@removeIf true
            }

            item.videoId = null

            // Fix id collision between pinned and default sections
            if (item.getId() < RESERVED_ID && item.getId() >= -1 && item.sectionId == -1) {
                return@removeIf true
            }

            !item.hasPlaylist() && item.channelId == null && item.sectionId == -1 && item.channelGroupId == null && !item.hasReloadPageKey()
        }
    }

    private fun restoreState() {
        val data = mPrefs.sidebarData

        val split = Helpers.splitData(data)

        mPinnedItems = Helpers.parseList(split, 0) { spec -> Video.fromString(spec) }
        mBootSectionId = Helpers.parseInt(split, 1, MediaGroup.TYPE_HOME)
        mIsSettingsSectionEnabled = Helpers.parseBoolean(split, 2, true)

        transferOldPinnedItems()

        if (mPinnedItems.isEmpty()) {
            initPinnedItems()
        }

        // Backward compatibility
        enableSection(MediaGroup.TYPE_SETTINGS, true)

        // Search and History are always available, including in older saved layouts.
        // The old "add once" mark was kept for the whole app while the sections are kept per account, so an
        // account switched to later never got Search.
        enableSection(MediaGroup.TYPE_SEARCH, true)
        enableSection(MediaGroup.TYPE_HISTORY, true)

        // YouNew: Music and Gaming are shown like in YouTube TV. Older layouts get them once; who hides them later
        // in Set-up sections keeps them hidden. The mark is saved with the sections, so each account has its own.
        if (Helpers.parseInt(split, 3, 0) < SECTIONS_VERSION) {
            enableSection(MediaGroup.TYPE_MUSIC, true)
            enableSection(MediaGroup.TYPE_GAMING, true)
            persistState()
        }

        cleanupPinnedItems()
    }

    /**
     * YouNew: History became a default section. Boxes that already have saved sections get it once;
     * if the user hides it later in Set-up sections, it stays hidden.
     */
    @Suppress("unused") // YouNew: replaced by always enabling the section (see restoreState)
    private fun addHistoryOnce() {
        val prefs = mContext.getSharedPreferences("younew_sidebar", Context.MODE_PRIVATE)

        if (!prefs.getBoolean(KEY_HISTORY_ADDED, false)) {
            enableSection(MediaGroup.TYPE_HISTORY, true)
            prefs.edit().putBoolean(KEY_HISTORY_ADDED, true).apply()
        }
    }

    /**
     * YouNew: Search became an entry of the sidebar. Boxes that already have saved sections get it once, at the top;
     * if the user hides it later in Set-up sections, it stays hidden.
     */
    @Suppress("unused") // YouNew: replaced by always enabling the section (see restoreState)
    private fun addSearchOnce() {
        val prefs = mContext.getSharedPreferences("younew_sidebar", Context.MODE_PRIVATE)

        if (!prefs.getBoolean(KEY_SEARCH_ADDED, false)) {
            enableSection(MediaGroup.TYPE_SEARCH, true)
            prefs.edit().putBoolean(KEY_SEARCH_ADDED, true).apply()
        }
    }

    private fun transferOldPinnedItems() {
        if (mPinnedItems.isNotEmpty()) {
            return
        }

        val oldPinnedItems: MutableList<Video?>? = GeneralData.instance(mContext).oldPinnedItems

        if (oldPinnedItems != null && oldPinnedItems.isNotEmpty()) {
            mPinnedItems = oldPinnedItems
        }
    }

    fun persistState() {
        mPrefs.sidebarData = Helpers.mergeData(mPinnedItems, mBootSectionId, mIsSettingsSectionEnabled, SECTIONS_VERSION)
    }

    override fun onProfileChanged() {
        restoreState()
    }

    companion object {
        private const val SECTIONS_VERSION = 1 // 1 = Music and Gaming were added
        @SuppressLint("StaticFieldLeak")
        private var sInstance: SidebarService? = null
        private const val KEY_HISTORY_ADDED = "history_added"
        private const val KEY_SEARCH_ADDED = "search_added"
        private const val RESERVED_ID = 100

        @JvmStatic
        fun instance(context: Context?): SidebarService? {
            if (sInstance == null && context != null) {
                sInstance = SidebarService(context.applicationContext)
            }

            return sInstance
        }
    }
}
