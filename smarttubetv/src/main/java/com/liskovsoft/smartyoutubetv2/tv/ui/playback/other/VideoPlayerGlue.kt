package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.KeyEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.leanback.media.PlaybackGlueHost
import androidx.leanback.media.PlayerAdapter
import androidx.leanback.widget.Action
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.PlaybackControlsRow
import androidx.leanback.widget.PlaybackControlsRow.MultiAction
import androidx.leanback.widget.PlaybackRowPresenter
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.SimpleTarget
import com.bumptech.glide.request.transition.Transition
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.MaxControlsVideoPlayerGlue
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.widget.OnActionLongClickedListener
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.AFRAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ActionHelpers
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ChannelAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ChatAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ClosedCaptioningAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ContentBlockAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.FlipAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.HighQualityAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PipAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaybackModeAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaybackQueueAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.PlaylistAddAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.RotateAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ScreenDimmingAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SearchAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SeekIntervalAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ShareAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SoundOffAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SubscribeAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ThumbsDownAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.ThumbsUpAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoInfoAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoSpeedAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoStatsAction
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.VideoZoomAction
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import java.util.concurrent.TimeUnit

/**
 * Manages customizing the actions in the [PlaybackControlsRow]. Adds and manages the
 * following actions to the primary and secondary controls:
 *
 * <ul>
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.RepeatAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.ThumbsDownAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.ThumbsUpAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.SkipPreviousAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.SkipNextAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.FastForwardAction]
 *   <li>[androidx.leanback.widget.PlaybackControlsRow.RewindAction]
 * </ul>
 *
 * Note that the superclass, [androidx.leanback.media.PlaybackTransportControlGlue], manages the playback controls
 * row.
 */
open class VideoPlayerGlue(
    context: Context,
    playerAdapter: PlayerAdapter,
    private val mActionListener: OnActionClickedListener
) : MaxControlsVideoPlayerGlue<PlayerAdapter>(context, playerAdapter), OnActionLongClickedListener {
    private val mActions: MutableMap<Int, Action> = HashMap()
    private val mPlayerTweaksData: PlayerTweaksData = PlayerTweaksData.instance(getContext())
    private val mGeneralData: GeneralData = GeneralData.instance(getContext())
    private val mSkipPreviousAction = PlaybackControlsRow.SkipPreviousAction(context)
    private val mSkipNextAction = PlaybackControlsRow.SkipNextAction(context)
    private val mFastForwardAction = PlaybackControlsRow.FastForwardAction(context)
    private val mRewindAction = PlaybackControlsRow.RewindAction(context)
    private var mPreviousAction = KeyEvent.ACTION_UP

    init {
        val thumbsUpAction = ThumbsUpAction(context)
        val thumbsDownAction = ThumbsDownAction(context)
        thumbsUpAction.boundAction = thumbsDownAction
        thumbsDownAction.boundAction = thumbsUpAction
        putAction(thumbsUpAction)
        putAction(thumbsDownAction)

        putAction(HighQualityAction(context))
        putAction(PlaybackModeAction(context))
        putAction(ChannelAction(context))
        putAction(ClosedCaptioningAction(context))
        putAction(PlaylistAddAction(context))
        putAction(SubscribeAction(context))
        putAction(VideoInfoAction(context))
        putAction(VideoSpeedAction(context))
        putAction(VideoStatsAction(context))
        putAction(SearchAction(context))
        putAction(PipAction(context))
        putAction(AFRAction(context))
        putAction(ScreenDimmingAction(context))
        putAction(ChatAction(context))
        putAction(PlaybackQueueAction(context))
        putAction(ContentBlockAction(context))
        putAction(ShareAction(context))
        putAction(SeekIntervalAction(context))
        putAction(VideoZoomAction(context))
        putAction(RotateAction(context))
        putAction(FlipAction(context))
        putAction(SoundOffAction(context))
    }

    override fun onCreatePrimaryActions(adapter: ArrayObjectAdapter) {
        // Order matters, super.onCreatePrimaryActions() will create the play / pause action.
        // Will display as follows:
        // play/pause, previous, rewind, fast forward, next
        //   > /||      |<        <<        >>         >|
        // YouNew: Play/Pause, Previous and Next are the big round buttons in the middle of the picture now
        // (PlayerOverlayView), so they are not repeated in this row.
        // (Remote: OK / Play-Pause key still pause and play, the skip keys still skip.)

        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE)) {
            adapter.add(mActions[R.id.action_repeat])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED)) {
            adapter.add(mActions[R.id.action_video_speed])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_PIP)) {
            adapter.add(mActions[R.id.action_pip])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING)) {
            adapter.add(mActions[R.id.action_screen_dimming])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_CHAT)) {
            adapter.add(mActions[R.id.action_chat])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SEARCH)) {
            adapter.add(mActions[R.id.action_search])
        }
        // YouNew: no Share button on a TV (nobody shares from the TV the phone keeps it)
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SHARE) && !isTvDevice(context)) {
            adapter.add(mActions[R.id.action_share])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL)) {
            adapter.add(mActions[R.id.action_seek_interval])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM)) {
            adapter.add(mActions[R.id.action_video_zoom])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE)) {
            adapter.add(mActions[R.id.action_rotate])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP)) {
            adapter.add(mActions[R.id.action_flip])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF)) {
            adapter.add(mActions[R.id.action_sound_off])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_AFR)) {
            adapter.add(mActions[R.id.action_afr])
        }    }

    override fun onCreateSecondaryActions(adapter: ArrayObjectAdapter) {
        // Does nothing
        super.onCreateSecondaryActions(adapter)

        // MAX: 7 items. But with custom modification it supports more.
        // Origin: {@link androidx.leanback.widget.ControlBarPresenter#MAX_CONTROLS}
        // Custom mod: {@link com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.ControlBarPresenter#MAX_CONTROLS}

        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY)) {
            adapter.add(mActions[R.id.lb_control_high_quality])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL)) {
            adapter.add(mActions[R.id.action_channel])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_LIKE)) {
            adapter.add(mActions[R.id.action_thumbs_up])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_DISLIKE)) {
            adapter.add(mActions[R.id.action_thumbs_down])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SUBTITLES)) {
            adapter.add(mActions[R.id.lb_control_closed_captioning])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST)) {
            adapter.add(mActions[R.id.action_playlist_add])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE)) {
            adapter.add(mActions[R.id.action_subscribe])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO)) {
            adapter.add(mActions[R.id.action_info])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE)) {
            adapter.add(mActions[R.id.action_playback_queue])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK)) {
            adapter.add(mActions[R.id.action_content_block])
        }
        if (mPlayerTweaksData.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS)) {
            adapter.add(mActions[R.id.action_video_stats])
        }    }

    override fun onCreateRowPresenter(): PlaybackRowPresenter {
        val rowPresenter = super.onCreateRowPresenter()

        (rowPresenter as PlaybackTransportRowPresenter).setOnActionLongClickedListener(this)

        return rowPresenter
    }

    override fun onActionClicked(action: Action?) {
        if (!dispatchAction(action)) {
            // Super class handles play/pause and delegates to abstract methods next()/previous().
            super.onActionClicked(action)
        }
    }

    override fun onActionLongClicked(action: Action?): Boolean = dispatchLongClickAction(action)

    override fun play() {
        super.play()
    }

    override fun pause() {
        super.pause()
    }

    override fun next() {
        mActionListener.onNext()
    }

    override fun previous() {
        mActionListener.onPrevious()
    }

    fun togglePlayback() {
        if (isPlaying) {
            pause()
        } else {
            play()
        }
    }

    /** Skips backwards 10 seconds. */
    fun rewind() {
        var newPosition = currentPosition - TEN_SECONDS
        newPosition = if (newPosition < 0) 0 else newPosition
        playerAdapter.seekTo(newPosition)
    }

    /** Skips forward 10 seconds. */
    fun fastForward() {
        if (duration > -1) {
            var newPosition = currentPosition + TEN_SECONDS
            newPosition = Math.min(newPosition, duration)
            playerAdapter.seekTo(newPosition)
        }
    }

    fun getButtonState(buttonId: Int): Int = getActionIndex(mActions[buttonId])

    fun setButtonState(buttonId: Int, buttonState: Int) {
        setActionIndex(mActions[buttonId], buttonState)
    }

    fun setChannelIcon(iconUrl: String?) {
        val channelAction = mActions[R.id.action_channel] as ChannelAction? ?: return

        if (iconUrl == null) {
            channelAction.icon = ContextCompat.getDrawable(context, R.drawable.action_channel)
            invalidateUi(channelAction)
            return
        }

        val originIcon = channelAction.icon
        Glide.with(context)
            .load(iconUrl)
            .apply(ViewUtil.glideOptions())
            .circleCrop() // resize image
            .into(object : SimpleTarget<Drawable>(originIcon.intrinsicWidth, originIcon.intrinsicHeight) {
                override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                    channelAction.icon = resource
                    channelAction.padding = 3
                    invalidateUi(channelAction)
                }
            })
    }

    fun setNextTitle(title: CharSequence?) {
        mSkipNextAction.label1 = title ?: context.getString(R.string.lb_playback_controls_skip_next)
        invalidateUi(mSkipNextAction)
    }

    override fun onKey(v: View?, keyCode: Int, event: KeyEvent): Boolean {
        if (!isSingleKeyDown(event.action)) {
            return false
        }

        var handled = mActionListener.onKeyDown(keyCode)

        if (!handled) {
            val action = findAction(keyCode)

            handled = dispatchAction(action)
        }

        // Ignore result to give a chance to handle this event in
        // com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.maxcontrols.PlaybackTransportRowPresenter.ViewHolder
        return handled || super.onKey(v, keyCode, event)
    }

    /**
     * Fixing sticky key press? <br/>
     * Notify key down only when there are paired action available.
     */
    private fun isSingleKeyDown(action: Int): Boolean {
        val result = action == KeyEvent.ACTION_DOWN && mPreviousAction == KeyEvent.ACTION_UP
        mPreviousAction = action
        return result
    }

    private fun dispatchAction(action: Action?): Boolean {
        if (action == null) {
            return false
        }

        if (checkShortActionDisabled(action)) {
            return true
        }

        var handled = false

        // Primary actions are handled manually.
        if (action === mRewindAction) {
            rewind()
            handled = true
        } else if (action === mFastForwardAction) {
            fastForward()
            handled = true
        } else if (mActions.containsKey(action.id.toInt())) {
            mActionListener.onAction(action.id.toInt(), getActionIndex(action))
            handled = true
        }

        if (handled) {
            invalidateUi(action)

            if (action is TwoStateAction) {
                invalidateUi(action.boundAction)
            }
        }

        return handled
    }

    private fun dispatchLongClickAction(action: Action?): Boolean {
        if (action == null) {
            return false
        }

        if (checkLongActionDisabled(action)) {
            return false
        }

        var handled = false

        if (mActions.containsKey(action.id.toInt())) {
            mActionListener.onLongAction(action.id.toInt(), getActionIndex(action))
            handled = true
        }

        return handled
    }

    private fun incrementActionIndex(action: Action?) {
        if (action is MultiAction) {
            action.nextIndex()
        }
    }

    /**
     * Properly handle ui changes of multi-action buttons
     */
    private fun invalidateUi(action: Action?) {
        if (action != null) {
            // Notify adapter of action changes to handle primary actions, such as, play/pause.
            notifyActionChanged(action, controlsRow.primaryActionsAdapter as ArrayObjectAdapter?)

            // Notify adapter of action changes to handle secondary actions, such as, thumbs up/down and repeat.
            notifyActionChanged(action, controlsRow.secondaryActionsAdapter as ArrayObjectAdapter?)
        }
    }

    private fun notifyActionChanged(action: Action, adapter: ArrayObjectAdapter?) {
        if (adapter != null) {
            val index = adapter.indexOf(action)
            if (index >= 0) {
                adapter.notifyArrayItemRangeChanged(index, 1)
            }
        }
    }

    private fun removePrimaryAction(action: Action) {
        (controlsRow.primaryActionsAdapter as ArrayObjectAdapter?)?.remove(action)
    }

    private fun removeSecondaryAction(action: Action) {
        (controlsRow.secondaryActionsAdapter as ArrayObjectAdapter?)?.remove(action)
    }

    private fun addPrimaryAction(action: Action, position: Int) {
        addAction(action, position, controlsRow.primaryActionsAdapter as ArrayObjectAdapter?)
    }

    private fun addSecondaryAction(action: Action, position: Int) {
        addAction(action, position, controlsRow.secondaryActionsAdapter as ArrayObjectAdapter?)
    }

    private fun addAction(action: Action, position: Int, adapter: ArrayObjectAdapter?) {
        if (adapter != null) {
            val index = adapter.indexOf(action)
            if (index == -1) {
                val size = adapter.size()
                adapter.add(Math.min(position, size), action)
            }
        }
    }

    private fun findAction(keyCode: Int): Action? {
        var action: Action? = null
        val controlsRow: PlaybackControlsRow? = controlsRow

        if (controlsRow != null) {
            val primaryActionsAdapter = controlsRow.primaryActionsAdapter
            action = controlsRow.getActionForKeyCode(primaryActionsAdapter, keyCode)

            if (action == null) {
                action = controlsRow.getActionForKeyCode(controlsRow.secondaryActionsAdapter, keyCode)
            }
        }

        return action
    }

    private fun putAction(action: Action) {
        mActions[action.id.toInt()] = action
    }

    private fun getActionIndex(action: Action?): Int = if (action is MultiAction) action.index else 0

    private fun setActionIndex(action: Action?, actionIndex: Int) {
        if (actionIndex == -1) { // button disabled
            disableAction(action!!)
        } else if (action is MultiAction) {
            action.index = actionIndex
            invalidateUi(action)
        }
    }

    private fun disableAction(action: Action) {
        val icon = action.icon
        action.icon = ActionHelpers.createDrawable(context, icon as BitmapDrawable?, ActionHelpers.getIconGrayedOutColor(context))
        invalidateUi(action)
    }

    /**
     * Long press actions usually more important than short ones. So, try to use it first in case long click is disabled.
     */
    private fun checkShortActionDisabled(action: Action): Boolean {
        if (!mGeneralData.isOkButtonLongPressDisabled && mPlayerTweaksData.isButtonLongClickEnabled) {
            return false
        }

        return (action === mActions[R.id.lb_control_closed_captioning] || action === mActions[R.id.action_video_speed]) &&
            dispatchLongClickAction(action) // replace short with long
    }

    private fun checkLongActionDisabled(action: Action): Boolean {
        if (!mGeneralData.isOkButtonLongPressDisabled && mPlayerTweaksData.isButtonLongClickEnabled) {
            return false
        }

        return action.id == R.id.action_chat.toLong()
    }

    override fun onAttachedToHost(host: PlaybackGlueHost) {
        super.onAttachedToHost(host)

        Log.d(TAG, "On attached to host")
    }

    override fun onTopEdgeFocused() {
        mActionListener.onTopEdgeFocused()
    }

    /** Listens for when skip to next and previous actions have been dispatched. */
    interface OnActionClickedListener {
        /** Skip to the previous item in the queue. */
        fun onPrevious()

        /** Skip to the next item in the queue. */
        fun onNext()

        fun onPlay()

        fun onPause()

        fun onAction(actionId: Int, actionIndex: Int)

        fun onLongAction(actionId: Int, actionIndex: Int)

        fun onTopEdgeFocused()

        fun onKeyDown(keyCode: Int): Boolean
    }

    companion object {
        private val TEN_SECONDS = TimeUnit.SECONDS.toMillis(10)
        private val TAG = VideoPlayerGlue::class.java.simpleName

        /**
         * YouNew: a TV or TV box: Android says so (TV mode, TV/leanback feature), or there is no touch screen at all
         * (a box used with a remote or a mouse, such as many Android 5 boxes that do not report the TV feature).
         */
        private fun isTvDevice(context: Context?): Boolean {
            if (context == null) {
                return false
            }

            val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager?
            if (uiMode != null && uiMode.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
                return true
            }

            val pm = context.packageManager
            return pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
                pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION) ||
                !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        }
    }
}
