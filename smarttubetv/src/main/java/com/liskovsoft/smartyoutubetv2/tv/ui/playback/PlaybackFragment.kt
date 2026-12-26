package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.app.Activity
import android.media.session.PlaybackState
import android.os.Build.VERSION
import android.os.Bundle
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.app.RowsSupportFragment
import androidx.leanback.media.PlayerAdapter
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.ClassPresenterSelector
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.leanback.widget.OnItemViewSelectedListener
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import com.github.vkay94.dtpv.DoubleTapPlayerAdapter
import com.github.vkay94.dtpv.DoubleTapPlayerView
import com.github.vkay94.dtpv.youtube.YouTubeOverlay
import com.google.android.exoplayer2.ControlDispatcher
import com.google.android.exoplayer2.DefaultControlDispatcher
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.ext.leanback.LeanbackPlayerAdapter
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.util.Util
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCallback
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.misc.VideoPrefetcher
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ExoPlayerController
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.DebugInfoManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.ExoPlayerInitializer
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.SubtitleManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer.CustomOverridesRenderersFactory
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.RestoreTrackSelector
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomListRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.PlayerCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.ListEndWatcher
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.SeekModePlaybackFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfacePlaybackFragmentGlueHost
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.BackboneQueueNavigator
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.VideoPlayerGlue
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.previewtimebar.StoryboardSeekDataProvider
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat.LiveChatView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.EndingTimeView
import java.io.InputStream

/**
 * Plays selected video, loads playlist and related videos, and delegates playback to
 * [VideoPlayerGlue].
 */
open class PlaybackFragment : SeekModePlaybackFragment(), PlaybackView {
    private var mPlayerGlue: VideoPlayerGlue? = null
    private var mPlayer: SimpleExoPlayer? = null
    private lateinit var mPlaybackPresenter: PlaybackPresenter
    private var mRowsAdapter: ArrayObjectAdapter? = null
    private var mRowPresenter: ListRowPresenter? = null
    private var mCardPresenter: VideoCardPresenter? = null
    private var mShortsPresenter: VideoCardPresenter? = null
    private var mShortsOverlay: ShortsOverlayView? = null
    // YouNew: the music player (cover and sound only), chosen with the Display button
    private var mMusicView: MusicArtworkView? = null
    private var mIsArtwork = false
    private var mUpNextCard: UpNextCard? = null
    private var mPagedGrid: View? = null // the list that already has its PlayerRowsPager
    // YouNew: YouTube-like layer (back arrow, title, big play/pause/prev/next) and swipe/hold gestures
    private var mPlayerOverlay: PlayerOverlayView? = null
    private var mGestures: PlayerGestures? = null
    private var mConsumeShortsBackUp = false
    private var mStayInShorts = false
    private var mLastShortsWheelMs: Long = 0
    private var mShortsDownX = 0f
    private var mShortsDownY = 0f
    private val mVideoGroupAdapters: MutableMap<Int, VideoGroupObjectAdapter> = HashMap()
    private lateinit var mExoPlayerController: ExoPlayerController
    private lateinit var mPlayerInitializer: ExoPlayerInitializer
    private var mSubtitleManager: SubtitleManager? = null
    private var mDebugInfoManager: DebugInfoManager? = null
    private lateinit var mBackgroundManager: UriBackgroundManager
    private var mRowsSupportFragment: RowsSupportFragment? = null
    private var mIsUIAnimationsEnabled = false
    private var mIsEngineBlocked = false
    private var mMediaSession: MediaSessionCompat? = null
    private var mMediaSessionConnector: MediaSessionConnector? = null
    private var mDoubleTapPlayerAdapter: DoubleTapPlayerAdapter? = null
    private var mYouTubeOverlay: YouTubeOverlay? = null
    private var mIsControlsShownPreviously: Boolean? = null
    private var mPendingFocus: Video? = null
    private var mSelectedVideoId: String? = null

    private val isPresenterReady: Boolean
        get() = this::mPlaybackPresenter.isInitialized

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // trying to fix bug with presets

        val context = context ?: throw IllegalStateException("Can't create PlaybackFragment: the context is null")

        mSelectedVideoId = savedInstanceState?.getString(SELECTED_VIDEO_ID, null)
        mVideoGroupAdapters.clear()
        mBackgroundManager = getLeanbackActivity()!!.backgroundManager
        mBackgroundManager.setBackgroundColor(ContextCompat.getColor(context, R.color.player_background))
        mPlayerInitializer = ExoPlayerInitializer(context)

        mPlaybackPresenter = PlaybackPresenter.instance(context)
        mPlaybackPresenter.setView(this)
        mExoPlayerController = ExoPlayerController(context, mPlaybackPresenter)

        // Fix open previous video
        if (mPlaybackPresenter.getVideo() != null) {
            mSelectedVideoId = null
        }

        initPresenters()
        setupEventListeners()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mPlaybackPresenter.onViewInitialized()

        mSelectedVideoId?.let { mPlaybackPresenter.openVideo(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = super.onCreateView(inflater, container, savedInstanceState)

        // We should use internal progress manager because it's used in many places like Exo engine etc.
        // ProgressBar.setRootView already called at this moment.
        ProgressBarManager.setup(progressBarManager, root as ViewGroup)

        addMusicView(root)
        addShortsOverlay(root)
        addPlayerOverlay(root)

        return root
    }

    /**
     * YouNew: the YouTube-like layer on top of the video: back arrow and title at the top, big Previous /
     * Play-Pause / Next buttons in the middle, and a pill for volume / brightness / 2x speed feedback.
     */
    private fun addPlayerOverlay(root: ViewGroup) {
        val overlay = PlayerOverlayView(requireContext())
        mPlayerOverlay = overlay
        overlay.setHost(object : PlayerOverlayView.Host {
            override fun onOverlayBack() {
                activity?.onBackPressed()
            }

            override fun onOverlayPrevious() {
                skipToPrevious()
            }

            override fun onOverlayNext() {
                skipToNext()
            }

            override fun onOverlayPlayPause() {
                setPlayWhenReady(!getPlayWhenReady())
                if (isPresenterReady) {
                    mPlaybackPresenter.onKeyDown(-1) // restart the hide timer
                }
            }

            override fun isOverlayPlaying(): Boolean = getPlayWhenReady()

            override fun isOverlaySuggestionsRow(): Boolean = isControlsOverlayVisible && getPlayerRowIndex() != 0
        })
        root.addView(overlay, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        addUpNextCard(overlay)

        mGestures = PlayerGestures(requireContext(), object : PlayerGestures.Host {
            override fun getGestureActivity(): Activity? = activity

            override fun isGestureOverlayShown(): Boolean = isOverlayShown()

            override fun hideGestureOverlay() {
                hideControlsOverlay(true)
            }

            override fun showGestureSuggestions() {
                showSuggestions(true)
            }

            override fun isGesturePlaying(): Boolean = getPlayWhenReady()

            override fun getGestureSpeed(): Float = getSpeed()

            override fun setGestureSpeed(speed: Float) {
                setSpeed(speed)
            }

            override fun isOnOverlayButton(rawX: Float, rawY: Float): Boolean =
                mPlayerOverlay?.hitsControl(rawX, rawY) == true || mUpNextCard?.hits(rawX, rawY) == true

            override fun showGesturePill(text: String?, autoHideMs: Long) {
                mPlayerOverlay?.showPill(text, autoHideMs)
            }

            override fun hideGesturePill(delayMs: Long) {
                mPlayerOverlay?.hidePill(delayMs)
            }

            override fun getBrightnessText(percent: Int): String? = getString(R.string.younew_gesture_brightness, percent)

            override fun getVolumeText(percent: Int): String? = getString(R.string.younew_gesture_volume, percent)

            override fun getSpeedText(speed: Float): String? =
                getString(R.string.younew_gesture_speed, Math.round(speed).toString())
        })
    }

    /** YouNew: the card with the next video, in the corner over the video. */
    private fun addUpNextCard(overlay: PlayerOverlayView) {
        val density = resources.displayMetrics.density
        val card = UpNextCard(requireContext())
        val lp = FrameLayout.LayoutParams((UpNextCard.WIDTH_DP * density).toInt(), -2, Gravity.BOTTOM or Gravity.END)
        lp.marginEnd = (UpNextCard.MARGIN_DP * density).toInt()
        lp.bottomMargin = (UpNextCard.MARGIN_DP * density).toInt()
        overlay.addView(card, lp)
        mUpNextCard = card
    }

    /** YouNew: not on the Shorts screen, not over the cover of a song, and not while the suggestions are open. */
    override fun showUpNext(next: Video, leftMs: Long, fromMs: Long, onPlay: Runnable, onCancel: Runnable) {
        if (isShortsMode() || mIsArtwork || isSuggestionsShown()) {
            hideUpNext()
        } else {
            mUpNextCard?.show(next, leftMs, fromMs, isOverlayShown(), onPlay, onCancel)
        }
    }

    override fun hideUpNext() {
        mUpNextCard?.hide()
    }

    /**
     * YouNew: YouTube TV style Shorts screen (blue background, white frame, title on the right).
     * Placed right above the video and below subtitles and player controls.
     */
    private fun addShortsOverlay(root: View) {
        val surfaceRoot = root.findViewById<View>(R.id.surface_root)
        val subtitles = root.findViewById<View>(R.id.leanback_subtitles)
        val parent = surfaceRoot?.parent as? ViewGroup ?: return

        val overlay = ShortsOverlayView(requireContext())
        mShortsOverlay = overlay
        overlay.setVideoView(surfaceRoot)
        overlay.setHost(object : ShortsOverlayView.Host {
            override fun onShortsButtonClicked(buttonId: Int, buttonState: Int) {
                mPlaybackPresenter.onButtonClicked(buttonId, buttonState)
            }

            override fun onShortsTogglePlay() {
                toggleShortsPlay()
            }

            override fun getShortsPositionMs(): Long = getPositionMs()

            override fun getShortsDurationMs(): Long = getDurationMs()

            override fun isShortsPlaying(): Boolean = getPlayWhenReady()

            override fun onShortsSectionClicked(sectionId: Int) {
                // Open the main screen on that section (Home, News, Settings...); the Short stops there
                BrowsePresenter.instance(context).selectSection(sectionId)
            }
        })
        val index = if (subtitles != null && subtitles.parent === parent) parent.indexOfChild(subtitles) else parent.indexOfChild(surfaceRoot) + 1
        parent.addView(overlay, index, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** YouNew: adds the music player, right above the video and below subtitles and player controls. */
    private fun addMusicView(root: View) {
        val surfaceRoot = root.findViewById<View>(R.id.surface_root)
        val parent = surfaceRoot?.parent as? ViewGroup ?: return
        val musicView = MusicArtworkView(requireContext())
        mMusicView = musicView
        parent.addView(musicView, parent.indexOfChild(surfaceRoot) + 1,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** YouNew: where the last choice for songs of the Music section is kept. */
    private fun getMusicPrefs() = requireContext().getSharedPreferences("younew_music", Context.MODE_PRIVATE)

    /**
     * YouNew: another video starts. The choice stays for all videos until the player is closed; songs of the Music
     * section always open with the last choice (as on YouTube, which offers it for music only).
     */
    private fun updateMusicView(video: Video?) {
        if (video != null && context != null && video.belongsToMusic()) {
            mIsArtwork = getMusicPrefs().getBoolean("artwork", false)
        }
        applyArtwork(video)
    }

    /** YouNew: shows the cover and stops loading the picture, or the other way round. */
    private fun applyArtwork(video: Video?) {
        val isOn = mIsArtwork && !isShortsMode()
        mExoPlayerController.setVideoOff(isOn)
        if (isOn && video != null) {
            mMusicView?.show(video.videoId, video.getTitleFull(), video.getAuthor())
        } else {
            mMusicView?.hide()
        }
        mPlayerOverlay?.setCovered(isOn || isSuggestionsShown()) // the name is already under the cover
    }

    /** YouNew: the Display button: video or music player. */
    private fun showDisplayMenu() {
        val dialog = AppDialogPresenter.instance(context)
        val choose = { isArtwork: Boolean ->
            mIsArtwork = isArtwork
            getMusicPrefs().edit().putBoolean("artwork", isArtwork).apply()
            applyArtwork(getVideo())
            dialog.closeDialog()
        }
        dialog.appendRadioCategory(getString(R.string.younew_display_question), listOf<OptionItem>(
            UiOptionItem.from(getString(R.string.younew_display_artwork), OptionCallback { choose(true) }, mIsArtwork),
            UiOptionItem.from(getString(R.string.younew_display_video), OptionCallback { choose(false) }, !mIsArtwork)))
        dialog.showDialog(getString(R.string.younew_display))
    }

    /**
     * YouNew: true while a Short is playing. The player then works as a Shorts player:
     * the normal controls never appear, Up/Down switch Shorts, OK pauses, Right goes to the buttons.
     */
    private fun isShortsMode(): Boolean = mShortsOverlay?.isActive() == true

    private fun updateShortsOverlay(video: Video?) {
        val shortsOverlay = mShortsOverlay ?: return
        val root = view ?: return

        val isShort = video != null && (video.isShorts || video.belongsToShorts()
                // YouNew: once you scroll Shorts with Up/Down, stay in the Shorts player until you leave it.
                // (A next item not marked as a Short used to switch to the normal player in the middle of scrolling.)
                || mStayInShorts)
        val surfaceRoot = root.findViewById<View>(R.id.surface_root)

        // Shorts: leave a little space above and below the video for the frame
        val lp = surfaceRoot?.layoutParams
        if (lp is ViewGroup.MarginLayoutParams) {
            val margin = if (isShort) (24 * resources.displayMetrics.density).toInt() else 0
            if (lp.topMargin != margin) {
                lp.topMargin = margin
                lp.bottomMargin = margin
                surfaceRoot.layoutParams = lp
            }
        }

        if (isShort && video != null) {
            shortsOverlay.show(video.getTitle(), video.getAuthor())
            shortsOverlay.setAmbientImage(video.cardImageUrl) // background colours from this Short
            hideControlsOverlay(false) // the normal player controls are not used for Shorts
        } else {
            shortsOverlay.hide()
        }
    }

    private fun toggleShortsPlay() {
        val play = !getPlayWhenReady()
        setPlayWhenReady(play)
        mShortsOverlay?.setPaused(!play)

        if (play) {
            mPlaybackPresenter.onPlayClicked()
        } else {
            mPlaybackPresenter.onPauseClicked()
        }
    }

    /**
     * YouNew: remote keys on the Shorts screen.
     * Up/Down = previous/next Short (or move between the buttons when one is chosen),
     * OK = pause/play (or press the chosen button), Right = go to the buttons, Left/Back = leave the buttons.
     * Returns true when the key was used here, so the normal player never sees it.
     */
    private fun onShortsKey(event: KeyEvent): Boolean {
        val overlay = mShortsOverlay ?: return false
        val keyCode = event.keyCode
        val isFirstDown = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        val onButtons = overlay.hasSelection()
        val onRail = overlay.hasRailSelection() // the sidebar on the left

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (isFirstDown) {
                    val down = keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                    if (onRail) {
                        overlay.moveRail(if (down) 1 else -1)
                    } else if (onButtons) {
                        overlay.moveSelection(if (down) 1 else -1)
                    } else {
                        switchShort(down)
                    }
                }
                return true
            }
            KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT -> {
                if (isFirstDown) {
                    switchShort(keyCode == KeyEvent.KEYCODE_CHANNEL_DOWN || keyCode == KeyEvent.KEYCODE_PAGE_DOWN ||
                            keyCode == KeyEvent.KEYCODE_MEDIA_NEXT)
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (isFirstDown) {
                    if (onRail) {
                        overlay.clearRail() // back to the video
                    } else if (!onButtons) {
                        overlay.select(0)
                    }
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (isFirstDown) {
                    if (onButtons) {
                        overlay.clearSelection() // back to the video
                    } else if (!onRail) {
                        overlay.selectRail() // go to the sidebar
                    }
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (isFirstDown) {
                    if (onRail && keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                        overlay.clickRail()
                    } else if (onButtons && keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                        overlay.clickSelected()
                    } else {
                        toggleShortsPlay()
                    }
                }
                return true
            }
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                // Back leaves the buttons first, the second Back closes the player as usual
                if (event.action == KeyEvent.ACTION_DOWN && (onButtons || onRail)) {
                    overlay.clearSelection()
                    overlay.clearRail()
                    mConsumeShortsBackUp = true
                    return true
                }
                if (event.action == KeyEvent.ACTION_UP && mConsumeShortsBackUp) {
                    mConsumeShortsBackUp = false
                    return true
                }
                return false
            }
            else -> return false
        }
    }

    private fun switchShort(next: Boolean) {
        mStayInShorts = true
        mShortsOverlay?.clearSelection()

        if (next) {
            mPlaybackPresenter.onNextClicked()
        } else {
            mPlaybackPresenter.onPreviousClicked()
        }
    }

    /**
     * YouNew: mouse on the Shorts screen. Clicks go straight to the Shorts screen (the hidden
     * player controls must not catch them), the pointer highlights the buttons and
     * the wheel scrolls between Shorts.
     */
    private fun onShortsMouse(event: MotionEvent, isTouch: Boolean): Boolean {
        val overlay = mShortsOverlay ?: return false

        if (!isTouch && event.action == MotionEvent.ACTION_SCROLL) {
            val now = System.currentTimeMillis()
            val scroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            if (scroll != 0f && now - mLastShortsWheelMs > 600) { // one Short per wheel turn
                mLastShortsWheelMs = now
                switchShort(scroll < 0)
            }
            return true
        }

        val loc = IntArray(2)
        overlay.getLocationInWindow(loc)
        val local = MotionEvent.obtain(event)
        local.offsetLocation(-loc[0].toFloat(), -loc[1].toFloat())

        if (isTouch) {
            // A finger (or a mouse drag) swiped up or down: next or previous Short, like in the YouTube app.
            // Without this a phone, which has no remote and no wheel, could never leave the first Short.
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                mShortsDownX = event.x
                mShortsDownY = event.y
            } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                val dx = event.x - mShortsDownX
                val dy = event.y - mShortsDownY
                if (Math.abs(dy) > 70 * resources.displayMetrics.density && Math.abs(dy) > Math.abs(dx) * 1.5f) {
                    local.action = MotionEvent.ACTION_CANCEL // not a click: no pause, no button
                    overlay.dispatchTouchEvent(local)
                    local.recycle()
                    switchShort(dy < 0)
                    return true
                }
            }

            overlay.dispatchTouchEvent(local)
        } else if (event.action == MotionEvent.ACTION_HOVER_MOVE) {
            overlay.onPointerMoved(local.x, local.y)
        }

        local.recycle()
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Store position in case activity is crashed
        outState.putString(SELECTED_VIDEO_ID, getVideo()?.videoId)
    }

    /**
     * Update background depending what's shown: controls or suggestions
     */
    private fun updatePlayerBackground() {
        if (!isOverlayShown()) {
            return
        }

        val view = view?.findViewById<View>(R.id.playback_fragment_background) ?: return
        var background = view.background as? PlayerBackground
        val isNew = background == null
        if (background == null) {
            background = PlayerBackground(view.context)
            background.alpha = if (Util.SDK_INT >= 19) view.background?.alpha ?: 0 else 0 // goes on from where the fade is now
            view.background = background
        }
        // YouNew: one softly turns into the other; nothing to animate while the controls were hidden
        background.showSuggestions(isSuggestionsShown(), !isNew && mIsControlsShownPreviously == true)
    }

    // NOTE: depending of SDK version Start/Stop may be called with delay (SDK_INT > 23) or not called at all (PIP/Dialogs)!

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    override fun onStart() {
        super.onStart()

        // Fix controls pop-up on Activity start/resume.
        // Should be called on earlier stage.
        hideControlsOverlay(true)

        if (Util.SDK_INT > 23) {
            initializePlayer()
        }
    }

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    override fun onStop() {
        super.onStop()
        mStayInShorts = false // left the player: the next video decides for itself

        if (Util.SDK_INT > 23) {
            maybeReleasePlayer()
        }
    }

    override fun onResume() {
        super.onResume()

        if (Util.SDK_INT <= 23 || mPlayer == null) {
            initializePlayer()
        }

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewResumed()

        showHideWidgets(true) // PIP mode fix
        blockEngine(false) // reset bg mode
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, true); // Restore focus after PIP
    }

    override fun onPause() {
        mPlayerGlue?.endSeek(false) // YouNew: the video must not start again after the screen was left
        super.onPause()

        mGestures?.release() // YouNew: leaving while the finger holds 2x must not keep the video at 2x

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewPaused()

        if (Util.SDK_INT <= 23) {
            maybeReleasePlayer()
        }

        showHideWidgets(false) // PIP mode fix
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, false); // Disable focus in PIP
    }

    /**
     * @return true if the key was used by the Shorts screen or by the "Up next" card and must not go further
     */
    fun onDispatchKeyEvent(event: KeyEvent): Boolean =
        if (isShortsMode()) onShortsKey(event) else !isOverlayShown() && mUpNextCard?.onKey(event) == true

    /**
     * @return true if the touch/click was used by the Shorts screen and must not go further
     */
    fun onDispatchTouchEvent(event: MotionEvent): Boolean {
        if (isShortsMode()) {
            return onShortsMouse(event, true)
        }

        // YouNew: swipes (volume, brightness, hide), press-and-hold 2x speed, tap to hide
        if (mGestures?.onTouch(event) == true) {
            return true
        }

        val doubleTap = mDoubleTapPlayerAdapter
        if (doubleTap != null && !isOverlayShown()) {
            val handled = doubleTap.onTouchEvent(event)

            if (handled) {
                return false
            }
        }

        applyTickle(event)
        return false
    }

    /**
     * @return true if the mouse event was used by the Shorts screen and must not go further
     */
    fun onDispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (isShortsMode()) {
            return onShortsMouse(event, false)
        }

        // YouNew: a mouse that only moves (or shakes a little on the table) must not keep the bar on screen
        // for ever: moving the pointer no longer restarts the hide timer. Clicks and the wheel still do.
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_HOVER_MOVE ||
            action == MotionEvent.ACTION_HOVER_ENTER ||
            action == MotionEvent.ACTION_HOVER_EXIT) {
            return false
        }

        applyTickle(event)
        return false
    }

    private fun applyTickle(event: MotionEvent) {
        if (view != null && !isOverlayShown()) {
            view?.requestFocus() // fix mouse DPAD emulation on API 28+
        }

        if (event.action == MotionEvent.ACTION_DOWN) {
            tickle() // show Player UI
        }

        mPlaybackPresenter.onKeyDown(-1) // reset ui timer
    }

    fun onFinish() {
        if (Util.SDK_INT > 23) {
            maybeReleasePlayer()
        }

        mPlaybackPresenter.onFinish()
    }

    fun onPIPChanged(isInPIP: Boolean) {
        if (!isInPIP) {
            // Fix partially disappeared buttons after exit from PIP???
            notifyPlaybackRowChanged()
        }
    }

    override fun onSeekPositionChanged(positionMs: Long) {
        mPlaybackPresenter.onSeekPositionChanged(positionMs)
    }

    fun skipToNext() {
        mPlayerGlue?.next()
    }

    fun skipToPrevious() {
        mPlayerGlue?.previous()
    }

    fun rewind() {
        mPlayerGlue?.rewind()
    }

    fun fastForward() {
        mPlayerGlue?.fastForward()
    }

    /** YouNew: as on YouTube: Left/Right go to the progress bar (and seek), every other key goes to Play. */
    override fun onControlsOpenedByKey(keyCode: Int): Boolean {
        if (getPlayerRowIndex() != 0) {
            return false
        }

        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            mPlayerGlue?.focusProgressBar()
        } else {
            mPlayerGlue?.focusPlayButton()
        }

        return true
    }

    private fun getPlayerRowIndex(): Int = mRowsSupportFragment?.verticalGridView?.selectedPosition ?: 0

    private fun setPlayerRowIndex(index: Int) {
        mRowsSupportFragment?.verticalGridView?.selectedPosition = index
    }

    override fun restartEngine() {
        if (isDetached || context == null) {
            Log.e(TAG, "Can't restart engine. Seems that player activity is being destroyed.")
            return
        }

        releasePlayer()
        // Improve memory usage??? Player may hangs on a second after close
        //Runtime.getRuntime().gc();
        initializePlayer()
    }

    override fun reloadPlayback() {
        if (mPlayer != null) {
            mPlaybackPresenter.onEngineReleased()
            mPlaybackPresenter.onEngineInitialized()
        }
    }

    /**
     * Internal method. Intended for enclosed Activity.
     */
    fun maybeReleasePlayer() {
        if (isEngineBlocked()) {
            Log.d(TAG, "releasePlayer: Playback activity is blocked. Exiting...")
            return
        }

        releasePlayer()
    }

    private fun releasePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "releasePlayer: Start releasing player engine...")
            mPlaybackPresenter.onEngineReleased()
            destroyPlayerObjects()
        }
    }

    private fun initializePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "Skip player initialization.")
            return
        }

        createPlayerObjects()

        mPlaybackPresenter.setView(this) // replaced by the embed player?
        mPlaybackPresenter.onEngineInitialized()
    }

    private fun destroyPlayerObjects() {
        setAdapter(null) // PlayerGlue->LeanbackPlayerAdapter->Context memory leak fix
        mRowsAdapter?.clear()
        mRowsAdapter = null
        // pollution exo SegmentBase.SegmentTimelineElement 3 million allocation and grown after the player reinstantiation
        setPlaybackRow(null)
        setOnPlaybackItemViewClickedListener(null)
        setHostCallback(null)
        setPlaybackSeekUiClient(null)
        setPlaybackRowPresenter(null)
        setOnKeyInterceptListener(null)
        val rowsFragment = mRowsSupportFragment
        val rowsGrid = rowsFragment?.verticalGridView
        if (rowsFragment != null && rowsGrid != null) {
            rowsGrid.adapter = null
            rowsFragment.bridgeAdapter.clear()
            rowsFragment.bridgeAdapter.presenterMapper.clear()
            mRowsSupportFragment = null
        }
        mMediaSessionConnector?.let {
            it.setPlayer(null)
            it.setControlDispatcher(null)
            it.setMediaMetadataProvider(null)
            it.setQueueNavigator(null)
            mMediaSessionConnector = null
        }
        mMediaSession?.let {
            it.isActive = false
            it.release()
            mMediaSession = null
        }
        mPlayerGlue?.let {
            (it.playbackRowPresenter as PlaybackTransportRowPresenter).setOnActionLongClickedListener(null)
            (it.playbackRowPresenter as PlaybackTransportRowPresenter).setOnActionClickedListener(null)
            it.playerAdapter.onDetachedFromHost()
            it.setHost(null)
            mPlayerGlue = null
        }
        mDebugInfoManager?.let {
            it.show(false)
            mDebugInfoManager = null
        }
        mPlayerInitializer.release()
        // Fix access calls when player isn't initialized
        mExoPlayerController.release()
        mPlayer = null
        mSubtitleManager = null
        mYouTubeOverlay
            ?.player(null)
            ?.playerView(null)
            ?.performListener(null)
        mDoubleTapPlayerAdapter = null
    }

    private fun createPlayerObjects() {
        // NOTE: position matters!

        createPlayer()

        createPlayerGlue()

        //createSubtitleManager();

        //createDebugManager();

        createMediaSession()

        initializePlayerRows()

        initializeGlobalClock()

        initializeGlobalEndingTime()

        initializePixelRatio()

        initializeDoubleTapHandler()
    }

    private fun createPlayer() {
        // Use default or pass your bandwidthMeter here: bandwidthMeter = new DefaultBandwidthMeter.Builder(getContext()).build()
        val trackSelector: DefaultTrackSelector = RestoreTrackSelector(AdaptiveTrackSelection.Factory())
        mExoPlayerController.setTrackSelector(trackSelector)

        val renderersFactory: DefaultRenderersFactory = CustomOverridesRenderersFactory(context)
        mPlayer = mPlayerInitializer.createPlayer(context, renderersFactory, trackSelector)

        mExoPlayerController.setPlayer(mPlayer)
    }

    private fun createPlayerGlue() {
        val playerAdapter: PlayerAdapter = LeanbackPlayerAdapter(context, mPlayer, UPDATE_DELAY_MS) // NOTE: possible context memory leak

        val playerActionListener: VideoPlayerGlue.OnActionClickedListener = PlayerActionListener()
        val glue = VideoPlayerGlue(requireContext(), playerAdapter, playerActionListener) // NOTE: possible context memory leak
        mPlayerGlue = glue
        glue.setHost(SurfacePlaybackFragmentGlueHost(this))
        glue.setSeekEnabled(true)
        glue.setControlsOverlayAutoHideEnabled(false) // don't show controls on some player events like play/pause/end
        StoryboardSeekDataProvider.setSeekProvider(glue)
        hideControlsOverlay(true) // fix player ui not synced correctly

        mIsUIAnimationsEnabled = getPlayerTweaksData().isUIAnimationsEnabled

        mExoPlayerController.setPlayerView(glue)
    }

    private fun createSubtitleManager() {
        val root = view ?: return
        val player = mPlayer ?: return

        if (mSubtitleManager == null) {
            val subtitleManager = SubtitleManager(root.findViewById(R.id.leanback_subtitles))
            mSubtitleManager = subtitleManager

            // subs renderer
            player.textComponent?.addTextOutput(subtitleManager)
        }
    }

    private fun createDebugManager() {
        val root = view ?: return

        if (mDebugInfoManager == null) {
            mDebugInfoManager = DebugInfoManager(root.findViewById(R.id.debug_view_group), mPlayer, mPlayerInitializer)
        }
    }

    private fun initializeGlobalClock() {
        val root = view ?: return

        val clock = root.findViewById<DateTimeView>(R.id.global_time)
        clock.showDate(false)
        clock.visibility = if (getPlayerData().isGlobalClockEnabled) View.VISIBLE else View.GONE
    }

    private fun initializeGlobalEndingTime() {
        val root = view ?: return

        val endingTime = root.findViewById<EndingTimeView>(R.id.global_ending_time)
        endingTime.visibility = if (getPlayerData().isGlobalEndingTimeEnabled) View.VISIBLE else View.GONE
    }

    private fun initializePixelRatio() {
        setPixelRatio(getPlayerTweaksData().pixelRatio)
    }

    private fun initializeDoubleTapHandler() {
        val context = context
        val root = view
        if (context == null || root == null || !Helpers.isTouchSupported(context)) {
            return
        }

        if (mYouTubeOverlay == null) {
            val youTubeOverlayStub = root.findViewById<ViewStub>(R.id.youtube_overlay_stub)
            mYouTubeOverlay = if (youTubeOverlayStub != null) {
                youTubeOverlayStub.inflate() as YouTubeOverlay
            } else {
                root.findViewById(R.id.youtube_overlay)
            }
        }

        val doubleTap = DoubleTapPlayerAdapter(root)
        mDoubleTapPlayerAdapter = doubleTap
        doubleTap.onSingleTap(object : DoubleTapPlayerAdapter.OnSingleTap {
            override fun onSingleTap(event: MotionEvent) {
                applyTickle(event)
            }
        })
        doubleTap.controller(mYouTubeOverlay)
        mYouTubeOverlay
            ?.player(mPlayer)
            ?.playerView(doubleTap)
            ?.seekSeconds(maxOf(10, getPlayerData().seekIncrementMs / 1_000)) // a double tap on a phone: at least 10 seconds, as before
            ?.performListener(object : YouTubeOverlay.PerformListener {
                override fun onAnimationStart() {
                    mYouTubeOverlay?.visibility = View.VISIBLE
                }

                override fun onAnimationEnd() {
                    mYouTubeOverlay?.visibility = View.GONE
                }

                override fun shouldForward(player: Player, playerView: DoubleTapPlayerView, posX: Float): Boolean? {
                    if (player.playbackState == PlaybackState.STATE_ERROR ||
                        player.playbackState == PlaybackState.STATE_NONE ||
                        player.playbackState == PlaybackState.STATE_STOPPED) {

                        playerView.cancelInDoubleTapMode()
                        return false
                    }

                    if (player.currentPosition > 500 && posX < playerView.playerWidth * 0.35) {
                        return false
                    }

                    if (player.currentPosition < player.duration && posX > playerView.playerWidth * 0.65) {
                        return true
                    }

                    return false
                }
            })
    }

    private fun createMediaSession() {
        val context = context
        if (VERSION.SDK_INT <= 19 || context == null) {
            // Fix Android 4.4 bug: java.lang.IllegalArgumentException: MediaButtonReceiver component may not be null
            return
        }

        // NOTE: No way to disable only a notifications. We need to disable the media session instead.
        val disableNotifications = getPlayerTweaksData().isPlaybackNotificationsDisabled
        val mediaSession = MediaSessionCompat(context.applicationContext, context.packageName) // NOTE: mem leak fix (SegmentTimelineElement)
        mMediaSession = mediaSession
        mediaSession.isActive = !disableNotifications
        val connector = MediaSessionConnector(mediaSession)
        mMediaSessionConnector = connector

        try {
            connector.setPlayer(mPlayer)
        } catch (e: NoSuchMethodError) {
            // Android 9, Sony
            // No virtual method setState(IJFJ)Landroid/media/session/PlaybackState$Builder;
            // in class Landroid/media/session/PlaybackState$Builder;
            return
        }

        // NOTE: Don't set to null. This won't disable a notifications but makes them empty.
        connector.setMediaMetadataProvider(MediaSessionConnector.MediaMetadataProvider {
            val video = getVideo()
            if (video == null) {
                null
            } else {
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, video.videoId)
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, video.getTitleFull())
                    .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, video.getTitleFull())
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, video.getAuthor())
                    .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, Helpers.toString(video.getSecondTitleFull()))
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, video.getCardImageUrl())
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDurationMs())
                    .build()
            }
        })

        connector.setQueueNavigator(object : BackboneQueueNavigator() {
            override fun getSupportedQueueNavigatorActions(player: Player?): Long =
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or PlaybackStateCompat.ACTION_SKIP_TO_NEXT

            override fun onSkipToPrevious(player: Player?, controlDispatcher: ControlDispatcher?) {
                mPlaybackPresenter.onPreviousClicked()
            }

            override fun onSkipToNext(player: Player?, controlDispatcher: ControlDispatcher?) {
                mPlaybackPresenter.onNextClicked()
            }
        })

        // Fix exoplayer pause when switching AFR. The code seems buggy.
        connector.setControlDispatcher(object : DefaultControlDispatcher() {
            override fun dispatchSetPlayWhenReady(player: Player, playWhenReady: Boolean): Boolean {
                // Fix exoplayer pause after activity is resumed (AFR switching).
                // It's tied to activity state transitioning because window has different mode.
                // NOTE: may be a problems with background playback or bluetooth button events
                if (System.currentTimeMillis() - getPlayerData().afrSwitchTimeMs < 5_000) {
                    return false
                }

                return super.dispatchSetPlayWhenReady(player, playWhenReady)
            }
        })
    }

    private fun initializePlayerRows() {
        mRowsSupportFragment = childFragmentManager.findFragmentById(R.id.playback_controls_dock) as RowsSupportFragment?

        /*
         * To add a new row to the mPlayerAdapter and not lose the controls row that is provided by the
         * glue, we need to compose a new row with the controls row and our related videos row.
         *
         * We start by creating a new {@link ClassPresenterSelector}. Then add the controls row from
         * the media player glue, then add the related videos row.
         */
        val glue = mPlayerGlue!!
        val presenterSelector = ClassPresenterSelector()
        presenterSelector.addClassPresenter(glue.controlsRow.javaClass, glue.playbackRowPresenter)
        presenterSelector.addClassPresenter(ListRow::class.java, mRowPresenter)

        val rowsAdapter = ArrayObjectAdapter(presenterSelector)
        mRowsAdapter = rowsAdapter

        // player controls row
        rowsAdapter.add(glue.controlsRow)

        setAdapter(rowsAdapter)

        // YouNew: the rows of videos have fixed places instead of a page that is pulled up
        val grid = mRowsSupportFragment?.verticalGridView
        if (grid != null && mPagedGrid !== grid) {
            mPagedGrid = grid
            PlayerRowsPager(grid, resources.getDimensionPixelSize(R.dimen.lb_playback_controls_padding_bottom))
        }
    }

    private fun initPresenters() {
        val rowPresenter = object : CustomListRowPresenter() {
            override fun initializeRowViewHolder(holder: RowPresenter.ViewHolder) {
                super.initializeRowViewHolder(holder)
                holder.headerViewHolder?.view?.findViewById<TextView>(R.id.row_header)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                // YouNew: the suggestion rows also load more cards when moved sideways by touch or mouse
                if (holder is ListRowPresenter.ViewHolder) {
                    ListEndWatcher.attach(holder.gridView, 4, ListEndWatcher.Source {
                        val row = holder.row // the holder is reused for other rows
                        if (row is ListRow) row.adapter as? VideoGroupObjectAdapter else null
                    }, ListEndWatcher.Callback { item ->
                        if (isPresenterReady) {
                            mPlaybackPresenter.onScrollEnd(item)
                        }
                    })
                }
            }

            override fun onBindRowViewHolder(holder: RowPresenter.ViewHolder, item: Any?) {
                super.onBindRowViewHolder(holder, item)

                focusPendingSuggestedItem(holder)
            }

            override fun onRowViewSelected(holder: RowPresenter.ViewHolder, selected: Boolean) {
                super.onRowViewSelected(holder, selected)

                updatePlayerBackground()

                // Don't select the pending item here because multiple items will be focused.
                //if (selected) {
                //    focusPendingSuggestedItem();
                //}
            }
        }
        mRowPresenter = rowPresenter
        rowPresenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))

        // YouNew: little room around the rows, so that they leave the video in sight
        rowPresenter.setExpandedRowPadding(resources.getDimensionPixelSize(R.dimen.player_row_top_padding),
            resources.getDimensionPixelSize(R.dimen.player_row_bottom_padding))
        mCardPresenter = PlayerCardPresenter(false)
        mShortsPresenter = PlayerCardPresenter(true)
    }

    private fun setupEventListeners() {
        setOnItemViewClickedListener(ItemViewClickedListener())
        setOnItemViewSelectedListener(ItemViewSelectedListener())
        mCardPresenter?.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
        mShortsPresenter?.setOnItemViewLongPressedListener(ItemViewLongPressedListener())
    }

    private inner class ItemViewLongPressedListener : OnItemLongPressedListener {
        override fun onItemLongPressed(itemViewHolder: Presenter.ViewHolder?, item: Any?) {
            if (item is Video) {
                mPlaybackPresenter.onSuggestionItemLongClicked(item)
            }
        }
    }

    private inner class ItemViewClickedListener : OnItemViewClickedListener {
        override fun onItemClicked(
            itemViewHolder: Presenter.ViewHolder?,
            item: Any?,
            rowViewHolder: RowPresenter.ViewHolder?,
            row: Row?
        ) {
            if (item is Video) {
                mPlaybackPresenter.onSuggestionItemClicked(item)
            }
        }
    }

    private inner class ItemViewSelectedListener : OnItemViewSelectedListener {
        override fun onItemSelected(
            itemViewHolder: Presenter.ViewHolder?,
            item: Any?,
            rowViewHolder: RowPresenter.ViewHolder?,
            row: Row?
        ) {
            // YouNew: the big middle buttons would cover the suggestion cards: hide them while a card is in front
            if (item != null) {
                mPlayerOverlay?.setMiddleVisible(item !is Video)
                mPlayerOverlay?.setCovered(item is Video || mIsArtwork)
            }
            if (item is Video) {
                mBackgroundManager.setBackgroundFrom(item)
                VideoPrefetcher.onCardSelected(item) // get it ready before OK, as on Home

                checkScrollEnd(item)
            }
        }

        private fun checkScrollEnd(item: Video) {
            for (adapter in mVideoGroupAdapters.values) {
                val index = adapter.indexOf(item)

                if (index != -1) {
                    val size = adapter.size()
                    if (index > size - 4) {
                        mPlaybackPresenter.onScrollEnd(item)
                    }
                    break
                }
            }
        }
    }

    private inner class PlayerActionListener : VideoPlayerGlue.OnActionClickedListener {
        override fun isPlayRequested(): Boolean = getPlayWhenReady()

        override fun onPrevious() {
            mPlaybackPresenter.onPreviousClicked()
        }

        override fun onNext() {
            mPlaybackPresenter.onNextClicked()
        }

        override fun onPlay() {
            mPlaybackPresenter.onPlayClicked()
        }

        override fun onPause() {
            mPlaybackPresenter.onPauseClicked()
        }

        override fun onAction(actionId: Int, actionIndex: Int) {
            if (actionId == R.id.action_display) {
                showDisplayMenu()
                return
            }
            mPlaybackPresenter.onButtonClicked(actionId, actionIndex)
        }

        override fun onLongAction(actionId: Int, actionIndex: Int) {
            mPlaybackPresenter.onButtonLongClicked(actionId, actionIndex)
        }

        override fun onTopEdgeFocused() {
            showOverlay(false)
        }

        override fun onKeyDown(keyCode: Int): Boolean = mPlaybackPresenter.onKeyDown(keyCode)
    }

    // Begin Ui events

    override fun setVideo(video: Video?) {
        mExoPlayerController.setVideo(video)

        val glue = mPlayerGlue
        if (glue != null && video != null) {
            // Preserve player formatting
            glue.setTitle(video.getTitleFull() ?: "...")
            mPlayerOverlay?.let {
                it.setTitle(video.getTitleFull())
                it.setSubtitle(if (video.getSecondTitleFull() != null) createTopLine(video) else "")
            }
            glue.setSubtitle(if (video.getSecondTitleFull() != null) createSubtitle(video) else "...")
            glue.setVideo(video)
        }

        updateShortsOverlay(video)
        updateMusicView(video)
    }

    override fun showBackground(url: String?) {
        mBackgroundManager.showBackground(url)
    }

    override fun showBackgroundColor(colorResId: Int) {
        mBackgroundManager.showBackgroundColor(colorResId)
    }

    /** YouNew: the line under the title, as on YouTube: channel, views, age (and "Live"), nothing more. */
    private fun createTopLine(video: Video): CharSequence? {
        val line: CharSequence? = video.getSecondTitleFull()
        val context = context
        if (context == null || !video.isLive) {
            return line
        }
        return TextUtils.concat(line, " ", Video.TERTIARY_TEXT_DELIM, " ",
            Utils.color(context.getString(R.string.badge_live), ContextCompat.getColor(context, R.color.red)))
    }

    private fun createSubtitle(video: Video): CharSequence? {
        var result: CharSequence? = video.getSecondTitleFull()
        val context = context

        if (context != null && video.isLive) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ",
                Utils.color(context.getString(R.string.badge_live), ContextCompat.getColor(context, R.color.red)))
        }

        if (context != null && video.likeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.likeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_UP) // color of thumb cannot be changed
        }

        if (context != null && video.dislikeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.dislikeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_DOWN) // color of thumb cannot be changed
        }

        val subscriberCount = video.subscriberCount
        if (context != null && subscriberCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", subscriberCount.replace(" ", Helpers.NON_BREAKING_SPACE))
        }

        return result
    }

    private fun createNextTitle(video: Video?): CharSequence? =
        if (video != null) YouTubeHelper.createInfo(video.getTitle(), video.getAuthor()) else null

    override fun loadStoryboard() {
        (mPlayerGlue?.seekProvider as? StoryboardSeekDataProvider)?.init(getVideo(), mExoPlayerController.getDurationMs())
    }

    override fun setTitle(title: String?) {
        mPlayerGlue?.setTitle(title)
        mPlayerOverlay?.setTitle(title)
    }

    override fun showProgressBar(show: Boolean) {
        val manager = progressBarManager ?: return

        // Fix interrupted progress (by suggestions, etc). The video player can handle these states correctly.
        if (mExoPlayerController.isLoading() || mExoPlayerController.isBuffering()) {
            return
        }

        if (show) {
            manager.show()
        } else {
            manager.hide()
        }
    }

    override fun setSeekBarSegments(segments: List<SeekBarSegment>?) {
        mPlayerGlue?.setSeekBarSegments(segments)
    }

    override fun updateEndingTime() {
        view?.findViewById<EndingTimeView>(R.id.global_ending_time)?.update()
    }

    override fun setChatReceiver(chatReceiver: ChatReceiver?) {
        view?.findViewById<LiveChatView>(R.id.live_chat)?.setChatReceiver(chatReceiver)
    }

    // End Ui events

    // Begin Engine Events

    override fun openSabr(formatInfo: MediaItemFormatInfo?) {
        mExoPlayerController.openSabr(formatInfo)
    }

    override fun openDash(formatInfo: MediaItemFormatInfo?) {
        mExoPlayerController.openDash(formatInfo)
    }

    override fun openDash(dashManifest: InputStream?) {
        mExoPlayerController.openDash(dashManifest)
    }

    override fun openDashUrl(dashManifestUrl: String?) {
        mExoPlayerController.openDashUrl(dashManifestUrl)
    }

    override fun openHlsUrl(hlsPlaylistUrl: String?) {
        mExoPlayerController.openHlsUrl(hlsPlaylistUrl)
    }

    override fun openUrlList(urlList: List<String>?) {
        mExoPlayerController.openUrlList(urlList)
    }

    override fun openMerged(formatInfo: MediaItemFormatInfo?, hlsPlaylistUrl: String?) {
        mExoPlayerController.openMerged(formatInfo, hlsPlaylistUrl)
    }

    override fun openMerged(dashManifest: InputStream?, hlsPlaylistUrl: String?) {
        mExoPlayerController.openMerged(dashManifest, hlsPlaylistUrl)
    }

    override fun getPositionMs(): Long = mExoPlayerController.getPositionMs()

    override fun setPositionMs(positionMs: Long) {
        mExoPlayerController.setPositionMs(positionMs)
    }

    override fun getDurationMs(): Long {
        var durationMs = mExoPlayerController.getDurationMs()

        val liveDurationMs = getVideo()?.getLiveDurationMs() ?: 0L

        if (durationMs > Video.MAX_LIVE_DURATION_MS && liveDurationMs != 0L) {
            durationMs = liveDurationMs
        }

        return durationMs
    }

    override fun setPlayWhenReady(play: Boolean) {
        mExoPlayerController.setPlayWhenReady(play)
    }

    override fun getPlayWhenReady(): Boolean = mExoPlayerController.getPlayWhenReady()

    override fun isPlaying(): Boolean = mExoPlayerController.isPlaying()

    override fun isLoading(): Boolean = mExoPlayerController.isLoading()

    override fun getVideoFormats(): List<FormatItem>? = mExoPlayerController.getVideoFormats()

    override fun getAudioFormats(): List<FormatItem>? = mExoPlayerController.getAudioFormats()

    override fun getSubtitleFormats(): List<FormatItem>? = mExoPlayerController.getSubtitleFormats()

    override fun setFormat(formatItem: FormatItem?) {
        // Android 4.4 fix for format selection dialog (player destroyed when dialog is focused)
        mExoPlayerController.selectFormat(formatItem)
    }

    override fun getVideoFormat(): FormatItem? = mExoPlayerController.getVideoFormat()

    override fun getAudioFormat(): FormatItem? = mExoPlayerController.getAudioFormat()

    override fun getSubtitleFormat(): FormatItem? = mExoPlayerController.getSubtitleFormat()

    override fun isEngineInitialized(): Boolean = mPlayer != null

    override fun blockEngine(block: Boolean) {
        mIsEngineBlocked = block
    }

    override fun isEngineBlocked(): Boolean = mIsEngineBlocked

    override fun isInPIPMode(): Boolean {
        val playbackActivity = activity as PlaybackActivity? ?: return false

        // Old api fix
        return playbackActivity.isInPipMode()
    }

    override fun containsMedia(): Boolean = mExoPlayerController.containsMedia()

    override fun getSpeed(): Float = mExoPlayerController.getSpeed()

    override fun setSpeed(speed: Float) {
        mExoPlayerController.setSpeed(speed)
        // NOTE: Real speed isn't changed immediately, so use supplied speed data
        setButtonState(R.id.action_video_speed, if (speed != 1.0f) PlayerUI.BUTTON_ON else PlayerUI.BUTTON_OFF)
    }

    override fun getPitch(): Float = mExoPlayerController.getPitch()

    override fun setPitch(pitch: Float) {
        mExoPlayerController.setPitch(pitch)
    }

    override fun getVolume(): Float = mExoPlayerController.getVolume()

    override fun setVolume(volume: Float) {
        mExoPlayerController.setVolume(volume)
    }

    override fun getResizeMode(): Int = getResize()

    override fun setResizeMode(mode: Int) {
        setResize(mode)
    }

    override fun setZoomPercents(percents: Int) {
        setZoom(percents)
    }

    override fun setAspectRatio(ratio: Float) {
        setAspect(ratio)
    }

    override fun setRotationAngle(angle: Int) {
        setRotation(angle)
    }

    override fun setVideoFlipEnabled(enabled: Boolean) {
        setFlipEnabled(enabled)
    }

    override fun setVideoGravity(gravity: Int) {
        setGravity(gravity)
    }

    // End Engine Events

    override fun onDestroy() {
        mGestures?.release()
        super.onDestroy()

        Log.d(TAG, "Destroying PlaybackFragment...")

        // Fix situations when engine didn't properly destroyed.
        // E.g. after closing dialogs.
        releasePlayer()

        if (mPlaybackPresenter.getView() === this) {
            mPlaybackPresenter.onViewDestroyed()
        }
    }

    override fun getVideo(): Video? {
        if (!this::mExoPlayerController.isInitialized) {
            return null
        }

        return mExoPlayerController.getVideo()
    }

    override fun finish() {
        getLeanbackActivity()?.finish()
    }

    /**
     * Force finish (PIP etc)
     */
    override fun finishReally() {
        getLeanbackActivity()?.finishReally()
    }

    override fun isOverlayShown(): Boolean = isControlsOverlayVisible

    override fun isSuggestionsShown(): Boolean = isControlsOverlayVisible && getPlayerRowIndex() != 0

    override fun isControlsShown(): Boolean = isControlsOverlayVisible && getPlayerRowIndex() == 0

    override fun showControlsOverlay(runAnimation: Boolean) {
        if (isShortsMode()) {
            return // YouNew: Shorts have their own screen, the normal controls never show
        }

        super.showControlsOverlay(mIsUIAnimationsEnabled)

        mPlayerOverlay?.setControlsShown(true)

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously == true) {
            return
        }

        updatePlayerBackground()

        mPlayerGlue?.setControlsVisibility(true)

        if (isPresenterReady) {
            mPlaybackPresenter.onControlsShown(true)
        }

        mIsControlsShownPreviously = true
    }

    override fun hideControlsOverlay(runAnimation: Boolean) {
        super.hideControlsOverlay(mIsUIAnimationsEnabled)

        mPlayerOverlay?.setControlsShown(false)

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously == false) {
            return
        }

        mPlayerGlue?.setControlsVisibility(false)

        if (isPresenterReady) {
            mPlaybackPresenter.onControlsShown(false)
        }

        mIsControlsShownPreviously = false
    }

    /**
     * Show controls or suggestions: depending what has been shown last.
     */
    override fun showOverlay(show: Boolean) {
        if (forbidShowOverlay(show)) {
            return
        }

        if (show) {
            showControlsOverlay(true)
        } else {
            hideControlsOverlay(true)
        }
    }

    override fun showSuggestions(show: Boolean) {
        if (forbidShowOverlay(show)) {
            return
        }

        showOverlay(show)

        if (show && !isSuggestionsShown() && !isSuggestionsEmpty()) {
            setPlayerRowIndex(1)
        }
    }

    /**
     * The same as [showOverlay] but scrolls from suggestions to controls if needed.
     */
    override fun showControls(show: Boolean) {
        if (forbidShowOverlay(show)) {
            return
        }

        showOverlay(show)

        setPlayerRowIndex(0)
    }

    override fun getButtonState(buttonId: Int): Int = mPlayerGlue?.getButtonState(buttonId) ?: -1

    override fun setButtonState(buttonId: Int, buttonState: Int) {
        mPlayerGlue?.setButtonState(buttonId, buttonState)

        mShortsOverlay?.setButtonState(buttonId, buttonState) // same Like/Dislike/Subscribe state on the Shorts screen
    }

    override fun setChannelIcon(iconUrl: String?) {
        mPlayerGlue?.setChannelIcon(iconUrl)

        mShortsOverlay?.setChannelIcon(iconUrl)
    }

    override fun setSeekPreviewTitle(title: String?) {
        // NOTE: setBody re-renders ui on change
        mPlayerGlue?.setSeekPreviewTitle(title) // seeking ui
    }

    override fun setNextTitle(nextVideo: Video?) {
        mPlayerGlue?.setNextTitle(createNextTitle(nextVideo))
    }

    override fun showDebugInfo(show: Boolean) {
        createDebugManager()
        mDebugInfoManager?.show(show)
    }

    override fun showSubtitles(show: Boolean) {
        createSubtitleManager()
        mSubtitleManager?.show(show)
    }

    fun isDebugInfoShown(): Boolean {
        createDebugManager()
        return mDebugInfoManager?.isShown == true
    }

    override fun updateSuggestions(group: VideoGroup?) {
        val rowsAdapter = mRowsAdapter
        if (rowsAdapter == null) {
            Log.e(TAG, "Related videos row not initialized yet.")
            return
        }

        if (group == null || group.isEmpty()) {
            Log.e(TAG, "Suggestions row is empty!")
            return
        }

        if (group.getAction() == VideoGroup.ACTION_SYNC) {
            mVideoGroupAdapters[group.getId()]?.sync(group)
            return
        } else if (group.getAction() == VideoGroup.ACTION_REPLACE) {
            val adapter = mVideoGroupAdapters[group.getId()]
            if (adapter != null) {
                adapter.clear()
                adapter.add(group)
                return
            }
        }

        val existingAdapter = GridFragmentHelper.findRelatedAdapter(mVideoGroupAdapters, group) { freeze(it) }

        if (existingAdapter == null) {
            val rowHeader = HeaderItem(group.getTitle())
            val videoGroupId = group.getId() // Create unique int from category.

            val videoGroupAdapter = VideoGroupObjectAdapter(group, if (group.isShorts()) mShortsPresenter else mCardPresenter)

            mVideoGroupAdapters[videoGroupId] = videoGroupAdapter

            val row = ListRow(rowHeader, videoGroupAdapter)

            val newPosition = group.getPosition() + SUGGESTIONS_START_INDEX
            if (group.getPosition() == -1 || newPosition > rowsAdapter.size()) {
                rowsAdapter.add(row)
            } else {
                rowsAdapter.add(newPosition, row)
            }
        } else {
            Log.d(TAG, "Continue row %s %s", group.getTitle(), System.currentTimeMillis())

            freeze(true)

            existingAdapter.add(group) // continue

            freeze(false)
        }
    }

    override fun removeSuggestions(group: VideoGroup?) {
        if (group == null) {
            return
        }

        val adapter = mVideoGroupAdapters[group.getId()]

        if (adapter != null) {
            adapter.remove(group)

            if (adapter.isEmpty()) {
                val position = getSuggestionsIndex(group)
                if (position != -1) {
                    mVideoGroupAdapters.remove(group.getId())
                    mRowsAdapter?.removeItems(position + SUGGESTIONS_START_INDEX, 1)
                }
            }
        }
    }

    override fun getSuggestionsIndex(group: VideoGroup?): Int {
        if (mRowsAdapter == null) {
            Log.e(TAG, "Related videos row not initialized yet.")
            return -1
        }

        val existingAdapter = if (group != null) mVideoGroupAdapters[group.getId()] else null

        val index = getRowAdapterIndex(existingAdapter)

        return if (index != -1) index - SUGGESTIONS_START_INDEX else -1
    }

    private fun getRowAdapterIndex(adapter: VideoGroupObjectAdapter?): Int {
        val rowsAdapter = mRowsAdapter ?: return -1

        for (i in 0 until rowsAdapter.size()) {
            val row = rowsAdapter.get(i)

            if (row is ListRow && row.adapter === adapter) {
                return rowsAdapter.indexOf(row)
            }
        }

        return -1
    }

    override fun getSuggestionsByIndex(rowIndex: Int): VideoGroup? {
        val video = getVideo()
        if (video == null || !video.hasVideo()) {
            return null
        }

        // NOTE: skip first row. It's PlaybackControlsRow
        val realIndex = rowIndex + SUGGESTIONS_START_INDEX
        val rowsAdapter = mRowsAdapter
        val row = if (rowsAdapter != null && rowsAdapter.size() > realIndex) rowsAdapter.get(realIndex) else null

        var result: VideoGroup? = null

        if (row is ListRow) {
            val adapter = row.adapter as VideoGroupObjectAdapter
            result = VideoGroup.from(adapter.getAll())
        }

        return result
    }

    override fun focusSuggestedItem(index: Int) {
        val vh = mRowsSupportFragment?.getRowViewHolder(SUGGESTIONS_START_INDEX)
        // Skip PlaybackRowPresenter.ViewHolder
        if (vh is ListRowPresenter.ViewHolder) {
            vh.gridView.selectedPosition = index
        }
    }

    override fun focusSuggestedItem(video: Video?) {
        if (mPendingFocus != null || video == null || video.getGroup() == null) {
            return
        }

        mPendingFocus = video

        focusPendingSuggestedItem(null)
    }

    private fun focusPendingSuggestedItem(holder: RowPresenter.ViewHolder?) {
        val pendingFocus = mPendingFocus
        val rowsFragment = mRowsSupportFragment
        val pendingGroup = pendingFocus?.getGroup()
        if (pendingFocus == null || pendingGroup == null || rowsFragment == null) {
            return
        }

        val existingAdapter = mVideoGroupAdapters[pendingGroup.getId()]

        if (existingAdapter == null) {
            mPendingFocus = null // probably a leftover from the previous player instance
            return
        }

        val holderRow = holder?.row
        val rowViewHolder: RowPresenter.ViewHolder? =
            if (holder != null && holderRow is ListRow && holderRow.adapter === existingAdapter) {
                holder
            } else {
                val rowIndex = getRowAdapterIndex(existingAdapter)
                rowsFragment.getRowViewHolder(rowIndex)
            }

        // Skip PlaybackRowPresenter.ViewHolder
        if (rowViewHolder is ListRowPresenter.ViewHolder) {
            val index = existingAdapter.indexOf(pendingFocus)
            rowViewHolder.gridView.selectedPosition = index
            mPendingFocus = null
        }
    }

    override fun resetSuggestedPosition() {
        setPlayerRowIndex(0)
    }

    override fun clearSuggestions() {
        val rowsAdapter = mRowsAdapter
        if (rowsAdapter != null && rowsAdapter.size() > 1) {
            rowsAdapter.removeItems(SUGGESTIONS_START_INDEX, rowsAdapter.size() - 1)
        }

        mVideoGroupAdapters.clear()
        mPendingFocus = null
    }

    override fun isSuggestionsEmpty(): Boolean {
        // Ignore first row. It's player controls row.
        val rowsAdapter = mRowsAdapter
        return rowsAdapter == null || rowsAdapter.size() <= SUGGESTIONS_START_INDEX
    }

    /**
     * Disable scrolling on partially updated rows. This prevent controls from misbehaving.
     */
    private fun freeze(freeze: Boolean) {
        // Disable scrolling on partially updated rows. This prevent controls from misbehaving.
        val rowPresenter = mRowPresenter
        val rowsFragment = mRowsSupportFragment
        if (rowPresenter != null && rowsFragment != null) {
            val vh = rowsFragment.getRowViewHolder(rowsFragment.selectedPosition)
            // Skip PlaybackRowPresenter.ViewHolder
            if (vh is ListRowPresenter.ViewHolder) {
                rowPresenter.freeze(vh, freeze)
            }
        }
    }

    /* End PlayerController */

    private fun getLeanbackActivity(): LeanbackActivity? = activity as LeanbackActivity?

    /**
     * Simply recreates exoplayer objects (silently) if prev track (current from this perspective) isn't empty<br/>
     * Fixes video artifacts when switching to the next video.<br/>
     * Also could help with memory leaks(??)<br/>
     * Without this also you'll have problems with track quality switching(??).
     */
    override fun resetPlayerState() {
        mPlayerGlue?.endSeek(true) // YouNew: a half finished move belongs to the old video
        mExoPlayerController.resetPlayerState()
        // Hide last frame of the previous video
        showBackgroundColor(R.color.player_background)
        setChatReceiver(null)
        setSeekBarSegments(null)
        setSeekPreviewTitle(null)
    }

    override fun isEmbed(): Boolean = false

    /**
     * PIP mode fix
     */
    private fun showHideWidgets(show: Boolean) {
        val root = view ?: return

        root.findViewById<View>(R.id.player_overlay_wrapper)?.visibility = if (show) View.VISIBLE else View.GONE

        root.findViewById<View>(R.id.live_chat_wrapper)?.visibility = if (show) View.VISIBLE else View.GONE
    }

    /**
     * UI couldn't be properly displayed in PIP mode<br/>
     * Also UI may auto hide if user holds seek (< or > buttons).
     */
    private fun forbidShowOverlay(show: Boolean): Boolean {
        val showUiInPip = show && isInPIPMode()
        val hideUiSeeking = !show && mPlayerGlue?.isSeeking == true
        return showUiInPip || hideUiSeeking
    }

    private fun getMainUIData(): MainUIData = MainUIData.instance(context)

    private fun getPlayerData(): PlayerData = PlayerData.instance(context)

    private fun getPlayerTweaksData(): PlayerTweaksData = PlayerTweaksData.instance(context)

    companion object {
        private val TAG = PlaybackFragment::class.java.simpleName
        private const val SELECTED_VIDEO_ID = "SelectedVideoId"
        private const val UPDATE_DELAY_MS = 100
        private const val SUGGESTIONS_START_INDEX = 1
    }
}
