package com.liskovsoft.smartyoutubetv2.common.app.models.playback

import android.app.Activity
import android.content.Context
import android.view.Gravity
import com.google.android.exoplayer2.Format
import com.liskovsoft.mediaserviceinterfaces.CommentsService
import com.liskovsoft.mediaserviceinterfaces.ContentService
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.NotificationsService
import com.liskovsoft.mediaserviceinterfaces.SignInService
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener.PlayerEventListener
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.misc.ScreensaverManager
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import com.liskovsoft.youtubeapi.service.internal.MediaServiceData

abstract class BasePlayerController : PlayerEventListener {
    private var mMainController: PlaybackPresenter? = null
    private var mContext: Context? = null
    private val mFitVideoStart = Runnable {
        val settingsPresenter = getAppDialogPresenter()!!
        if (getPlayer() == null || settingsPresenter.isOverlay || getPlayerTweaksData()!!.isDontResizeVideoToFitDialogEnabled) {
            return@Runnable
        }

        val videoFormat = getPlayer()!!.getVideoFormat()
        val format: Format? = if (videoFormat != null && videoFormat.track != null) videoFormat.track.format else null

        if (format == null) {
            return@Runnable
        }

        getPlayer()!!.showControls(false)

        // Dialog takes up 37% of the screen space
        val dialogWidth = if (Helpers.isCutoutMode(getContext())) 33f else 37 * getMainUIData()!!.getUIScale()
        val initialZoom = 100f
        var totalZoom = initialZoom - dialogWidth
        val ratio = format.width / format.height.toFloat()
        val targetRatio = 16 / 9f
        val multiplier = targetRatio / ratio

        if (multiplier > 1) { // skip cinema ratio
            totalZoom *= multiplier
        }

        if (totalZoom > 130) {
            return@Runnable // shorts overzoom fix
        }

        getPlayer()!!.setZoomPercents(Math.round(totalZoom))
        getPlayer()!!.setVideoGravity(if (settingsPresenter.isComments && getPlayerTweaksData()!!.isCommentsPlacedLeft)
            Gravity.END or Gravity.CENTER_VERTICAL else Gravity.START or Gravity.CENTER_VERTICAL)
    }
    private val mFitVideoFinish = Runnable {
        if (getPlayer() == null || getPlayerTweaksData()!!.isDontResizeVideoToFitDialogEnabled) {
            return@Runnable
        }

        getPlayer()!!.setZoomPercents(getPlayerData()!!.zoomPercents)
        getPlayer()!!.setVideoGravity(Gravity.CENTER)
    }

    open fun setMainController(mainController: PlaybackPresenter?) {
        mMainController = mainController
    }

    protected open fun getMainController(): PlayerEventListener? = mMainController

    protected open fun <T : PlayerEventListener> getController(clazz: Class<T>): T? {
        return mMainController?.getController(clazz)
    }

    open fun getPlayer(): PlaybackView? = mMainController?.player

    open fun getVideo(): Video? = mMainController?.video

    protected open fun setAltContext(context: Context?) {
        mContext = context
    }

    open fun getContext(): Context? = if (mMainController != null) mMainController!!.getContext() else mContext

    open fun getActivity(): Activity? = mMainController?.activity

    override fun onInit() {
        // NOP
    }

    override fun onNewVideo(item: Video?) {
        // NOP
    }

    override fun onSuggestionItemClicked(item: Video?) {
        // NOP
    }

    override fun onSuggestionItemLongClicked(item: Video?) {
        // NOP
    }

    override fun onScrollEnd(item: Video?) {
        // NOP
    }

    override fun onPreviousClicked(): Boolean {
        // NOP
        return false
    }

    override fun onNextClicked(): Boolean {
        // NOP
        return false
    }

    override fun onViewCreated() {
        // NOP
    }

    override fun onViewDestroyed() {
        // NOP
    }

    override fun onViewPaused() {
        // NOP
    }

    override fun onViewResumed() {
        // NOP
    }

    override fun onFinish() {
        // NOP
    }

    override fun onSourceChanged(item: Video?) {
        // NOP
    }

    override fun onVideoLoaded(item: Video?) {
        // NOP
    }

    override fun onEngineInitialized() {
        // NOP
    }

    override fun onEngineReleased() {
        // NOP
    }

    override fun onEngineError(type: Int, rendererIndex: Int, error: Throwable?) {
        // NOP
    }

    override fun onPlay() {
        // NOP
    }

    override fun onPause() {
        // NOP
    }

    override fun onPlayClicked() {
        // NOP
    }

    override fun onPauseClicked() {
        // NOP
    }

    override fun onSeekEnd() {
        // NOP
    }

    override fun onSeekPositionChanged(positionMs: Long) {
        // NOP
    }

    override fun onSpeedChanged(speed: Float) {
        // NOP
    }

    override fun onPlayEnd() {
        // NOP
    }

    override fun onBuffering() {
        // NOP
    }

    override fun onControlsShown(shown: Boolean) {
        // NOP
    }

    override fun onKeyDown(keyCode: Int): Boolean {
        // NOP
        return false
    }

    override fun onTrackSelected(track: FormatItem?) {
        // NOP
    }

    override fun onTrackChanged(track: FormatItem?) {
        // NOP
    }

    override fun onButtonClicked(buttonId: Int, buttonState: Int) {
        // NOP
    }

    override fun onButtonLongClicked(buttonId: Int, buttonState: Int) {
        // NOP
    }

    override fun onTickle() {
        // NOP
    }

    override fun onMetadata(metadata: MediaItemMetadata?) {
        // NOP
    }

    protected open fun getPlayerData(): PlayerData? = PlayerData.instance(getContext())

    protected open fun getGeneralData(): GeneralData? = GeneralData.instance(getContext())

    protected open fun getMediaServiceData(): MediaServiceData? = MediaServiceData.instance()

    protected open fun getPlayerTweaksData(): PlayerTweaksData? = PlayerTweaksData.instance(getContext())

    protected open fun getRemoteControlData(): RemoteControlData? = RemoteControlData.instance(getContext())

    protected open fun getStateService(): VideoStateService? = VideoStateService.instance(getContext())

    protected open fun getSponsorBlockData(): SponsorBlockData? = SponsorBlockData.instance(getContext())

    protected open fun getSearchData(): SearchData? = SearchData.instance(getContext())

    protected open fun getMainUIData(): MainUIData? = MainUIData.instance(getContext())

    protected open fun getServiceManager(): MediaServiceManager? = MediaServiceManager.instance()

    protected open fun getViewManager(): ViewManager? = ViewManager.instance(getContext())

    protected open fun getAppDialogPresenter(): AppDialogPresenter? = AppDialogPresenter.instance(getContext())

    protected open fun getCommentsService(): CommentsService? = YouTubeServiceManager.instance().commentsService

    protected open fun getContentService(): ContentService? = YouTubeServiceManager.instance().contentService

    protected open fun getSignInService(): SignInService? = YouTubeServiceManager.instance().signInService

    protected open fun getNotificationsService(): NotificationsService? = YouTubeServiceManager.instance().notificationsService

    protected open fun getMediaItemService(): MediaItemService? = YouTubeServiceManager.instance().mediaItemService

    protected open fun getSearchPresenter(): SearchPresenter? = SearchPresenter.instance(getContext())

    protected open fun getPlaybackPresenter(): PlaybackPresenter? = PlaybackPresenter.instance(getContext())

    protected open fun isEmbedPlayer(): Boolean = getPlayer() != null && getPlayer()!!.isEmbed()

    protected open fun getScreensaverManager(): ScreensaverManager? {
        val activity = getActivity()
        if (activity is MotherActivity) {
            return activity.screensaverManager
        }

        return null
    }

    protected open fun fitVideoIntoDialog() {
        if (getPlayer() == null) {
            return
        }

        val settingsPresenter = getAppDialogPresenter()!!

        settingsPresenter.setOnStart(mFitVideoStart)

        settingsPresenter.setOnFinish(mFitVideoFinish)
    }
}
