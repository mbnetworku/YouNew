package com.liskovsoft.smartyoutubetv2.common.app.presenters.base

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.fragment.app.Fragment
import com.liskovsoft.mediaserviceinterfaces.CommentsService
import com.liskovsoft.mediaserviceinterfaces.ContentService
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.NotificationsService
import com.liskovsoft.mediaserviceinterfaces.SignInService
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Playlist
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.Presenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.misc.ScreensaverManager
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import java.lang.ref.WeakReference
import java.lang.ref.WeakReference

abstract class BasePresenter<T>(context: Context?) : Presenter<T> {
    private var mView = WeakReference<T>(null)
    private var mActivity = WeakReference<Activity>(null)
    private var mApplicationContext = WeakReference<Context>(null)

    init {
        setContext(context)
    }

    override fun setView(view: T?) {
        if (checkView(view)) {
            mView = WeakReference(view)
        }
    }

    override fun getView(): T? {
        val view = mView.get()

        return if (checkView(view)) view else null
    }

    override fun setContext(context: Context?) {
        if (context == null) {
            return
        }

        // Localization fix: prefer Activity context
        if (context is Activity && Utils.checkActivity(context)) {
            mActivity = WeakReference(context)
        }

        // In case view was disposed like SplashView does
        mApplicationContext = WeakReference(context.applicationContext)
    }

    override fun getContext(): Context? {
        var activity: Activity? = null

        val viewActivity = getViewActivity(mView.get())

        // Trying to find localized context.
        // First, try the view that belongs to this presenter.
        // Second, try the activity that presenter called (could be destroyed).
        if (viewActivity != null) {
            activity = viewActivity
        } else if (mActivity.get() != null) {
            activity = mActivity.get()
        }

        // In case view was disposed like SplashView does
        // Fallback to non-localized ApplicationContext if others fail
        return if (Utils.checkActivity(activity)) activity else mApplicationContext.get()
    }

    override fun onViewInitialized() {
        enableSync()
        enableScreenOffIfNeeded()
    }

    override fun onViewDestroyed() {
        // Multiple views with same presenter fix?
        // View stays in RAM after has been destroyed. Is it a bug?
    }

    override fun onViewPaused() {
        // NOP
    }

    override fun onViewResumed() {
        if (canViewBeSynced()) {
            // NOTE: don't place cleanup in the onViewResumed!!! This could cause errors when view is resumed.
            if (syncItem(Playlist.instance().changedItems)) {
                Playlist.instance().onNewSession()
            }
        }

        enableScreenOffIfNeeded()
    }

    override fun onFinish() {
        if (getSearchData()!!.tempBackgroundModeClass == this.javaClass &&
            getPlaybackPresenter()!!.isRunningInBackground) {
            getViewManager()!!.startView(PlaybackView::class.java)
        }
    }

    protected open fun removeItem(item: Video?) {
        removeItem(listOf(item), VideoGroup.ACTION_REMOVE)
    }

    protected open fun removeItemAuthor(item: Video?) {
        removeItem(listOf(item), VideoGroup.ACTION_REMOVE_AUTHOR)
    }

    private fun removeItem(items: List<Video?>, action: Int) {
        if (items.isEmpty()) {
            return
        }

        val removedGroup = VideoGroup.from(items)
        removedGroup.setAction(action)
        val view = getView()

        updateView(removedGroup, view)
    }

    open fun syncItem(item: Video?): Boolean {
        return syncItem(listOf(item))
    }

    open fun syncItem(items: List<Video?>): Boolean {
        if (items.isEmpty()) {
            return false
        }

        val syncGroup = VideoGroup.from(items)
        syncGroup.setAction(VideoGroup.ACTION_SYNC)
        val view = getView()

        return updateView(syncGroup, view)
    }

    private fun canViewBeSynced(): Boolean {
        val view = getView()
        return view is BrowseView ||
               view is ChannelView ||
               view is ChannelUploadsView ||
               view is SearchView
    }

    private fun updateView(group: VideoGroup, view: T?): Boolean {
        when (view) {
            is BrowseView -> view.updateSection(group)
            is ChannelView -> view.update(group)
            is ChannelUploadsView -> view.update(group)
            is SearchView -> view.updateSearch(group)
            is PlaybackView -> view.updateSuggestions(group)
            else -> return false
        }

        return true
    }

    private fun enableSync() {
        if (this is PlaybackPresenter) {
            Playlist.instance().onNewSession()
        }
    }

    /**
     * Seamless behavior with the player screen off feature
     */
    private fun enableScreenOffIfNeeded() {
        if (this is BrowsePresenter
                || this is SearchPresenter
                || this is ChannelPresenter
                || this is ChannelUploadsPresenter) {
            val manager = getScreensaverManager() ?: return

            if (getPlayerTweaksData()!!.isBootScreenOffEnabled
                    && getPlayerTweaksData()!!.screenOffTimeoutSec == 0
                    && getPlayerTweaksData()!!.screenOffDimmingPercents < 100) {
                manager.setBlocked(true)
                manager.doScreenOff()
            } else {
                manager.setBlocked(false)
                manager.enable()
            }
        }
    }

    protected open fun getMainUIData(): MainUIData? = MainUIData.instance(getContext())

    protected open fun getGeneralData(): GeneralData? = GeneralData.instance(getContext())

    protected open fun getSearchData(): SearchData? = SearchData.instance(getContext())

    protected open fun getSidebarService(): SidebarService? = SidebarService.instance(getContext())

    protected open fun getCommentsService(): CommentsService? = YouTubeServiceManager.instance().commentsService

    protected open fun getContentService(): ContentService? = YouTubeServiceManager.instance().contentService

    protected open fun getSignInService(): SignInService? = YouTubeServiceManager.instance().signInService

    protected open fun getNotificationsService(): NotificationsService? = YouTubeServiceManager.instance().notificationsService

    protected open fun getMediaItemService(): MediaItemService? = YouTubeServiceManager.instance().mediaItemService

    protected open fun getServiceManager(): MediaServiceManager? = MediaServiceManager.instance()

    protected open fun getViewManager(): ViewManager? = ViewManager.instance(getContext())

    protected open fun getTickleManager(): TickleManager? = TickleManager.instance()

    protected open fun getPlaybackPresenter(): PlaybackPresenter? = PlaybackPresenter.instance(getContext())

    protected open fun getPlayerTweaksData(): PlayerTweaksData? = PlayerTweaksData.instance(getContext())

    protected open fun getScreensaverManager(): ScreensaverManager? {
        val context = getContext()
        if (context is MotherActivity) {
            return context.screensaverManager
        }

        return null
    }

    companion object {
        /**
         * Check that view's activity is alive
         */
        private fun <T> checkView(view: T?): Boolean {
            val activity = getViewActivity(view)

            return Utils.checkActivity(activity)
        }

        @Suppress("DEPRECATION")
        private fun <T> getViewActivity(view: T?): Activity? {
            var activity: Activity? = null

            if (view is Fragment) { // regular fragment
                activity = view.activity
            } else if (view is android.app.Fragment) { // dialog fragment
                activity = view.activity
            } else if (view is Activity) { // splash view
                activity = view
            } else if (view is View) {
                val context = view.context
                if (context is Activity) {
                    activity = context
                }
            }
            return activity
        }
    }
}
