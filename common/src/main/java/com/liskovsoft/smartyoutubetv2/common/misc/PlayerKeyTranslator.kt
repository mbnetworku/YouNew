package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import android.view.KeyEvent
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import java.util.Arrays

open class PlayerKeyTranslator(private val mContext: Context?) : GlobalKeyTranslator(mContext) {
    private val mGeneralData: GeneralData = GeneralData.instance(mContext)
    private val likeAction = Runnable {
        val view = getPlaybackPresenter()?.getView()
        if (view != null) {
            val currentState = view.getButtonState(R.id.action_thumbs_up)
            getPlaybackPresenter()?.onButtonClicked(R.id.action_thumbs_up, currentState)
            MessageHelpers.showMessage(getContext(), if (currentState == PlayerUI.BUTTON_OFF) R.string.action_like else R.string.action_like_unset)
        }
    }
    private val dislikeAction = Runnable {
        val view = getPlaybackPresenter()?.getView()
        if (view != null) {
            val currentState = view.getButtonState(R.id.action_thumbs_down)
            getPlaybackPresenter()?.onButtonClicked(R.id.action_thumbs_down, currentState)
            MessageHelpers.showMessage(getContext(), if (currentState == PlayerUI.BUTTON_OFF) R.string.action_dislike else R.string.action_dislike_unset)
        }
    }
    private val speedUpAction = Runnable { speedUp(true) }
    private val speedDownAction = Runnable { speedUp(false) }
    private val volumeUpAction = Runnable { volumeUp(true) }
    private val volumeDownAction = Runnable { volumeUp(false) }
    private val speedToggleAction = Runnable {
        val view = getPlaybackPresenter()?.getView()
        if (view != null) {
            val currentSpeed = view.getSpeed()
            getPlaybackPresenter()?.onButtonClicked(R.id.action_video_speed, if (currentSpeed != 1.0f) PlayerUI.BUTTON_ON else PlayerUI.BUTTON_OFF)
        }
    }

    override fun initKeyMapping() {
        super.initKeyMapping()

        val globalKeyMapping = getKeyMapping()

        // Reset global mapping to default
        globalKeyMapping.remove(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        globalKeyMapping.remove(KeyEvent.KEYCODE_MEDIA_REWIND)
        globalKeyMapping.remove(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)

        if (mGeneralData.fastForwardRewindAction == GeneralData.ACTION_NEXT_PREVIOUS) {
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_FAST_FORWARD] = KeyEvent.KEYCODE_MEDIA_NEXT
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_REWIND] = KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }

        if (mGeneralData.nextPreviousAction == GeneralData.ACTION_FAST_FORWARD_REWIND) {
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_NEXT] = KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_PREVIOUS] = KeyEvent.KEYCODE_MEDIA_REWIND
        }

        if (mGeneralData.pageUpDownAction == GeneralData.ACTION_NEXT_PREVIOUS) {
            globalKeyMapping[KeyEvent.KEYCODE_PAGE_UP] = KeyEvent.KEYCODE_MEDIA_NEXT
            globalKeyMapping[KeyEvent.KEYCODE_PAGE_DOWN] = KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }

        if (mGeneralData.channelUpDownAction == GeneralData.ACTION_NEXT_PREVIOUS) {
            globalKeyMapping[KeyEvent.KEYCODE_CHANNEL_UP] = KeyEvent.KEYCODE_MEDIA_NEXT
            globalKeyMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }

        if (!PlaybackPresenter.instance(mContext).isInPipMode && mGeneralData.isRemapPlayToOKEnabled) {
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE] = KeyEvent.KEYCODE_DPAD_CENTER
        } else {
            globalKeyMapping.remove(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }

        globalKeyMapping[KeyEvent.KEYCODE_DEL] = KeyEvent.KEYCODE_0 // reset position of the video (if enabled number key handling in the settings)

        // Toggle playback on PLAY/PAUSE. NOTE: cause troubles with IoT handlers!!!
        //globalKeyMapping.put(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        //globalKeyMapping.put(KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    override fun initActionMapping() {
        super.initActionMapping()

        val actionMapping = getActionMapping()

        if (mGeneralData.isRemapSToSpeedToggleEnabled) { // New mapping check
            actionMapping[KeyEvent.KEYCODE_S] = speedToggleAction
        }

        if (mGeneralData.pageUpDownAction == GeneralData.ACTION_LIKE_DISLIKE) {
            actionMapping[KeyEvent.KEYCODE_PAGE_UP] = likeAction
            actionMapping[KeyEvent.KEYCODE_PAGE_DOWN] = dislikeAction
        } else if (mGeneralData.pageUpDownAction == GeneralData.ACTION_SPEED_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_PAGE_UP] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_PAGE_DOWN] = speedDownAction
        } else if (mGeneralData.pageUpDownAction == GeneralData.ACTION_SPEED_DOWN_UP) {
            actionMapping[KeyEvent.KEYCODE_PAGE_UP] = speedDownAction
            actionMapping[KeyEvent.KEYCODE_PAGE_DOWN] = speedUpAction
        }

        if (mGeneralData.channelUpDownAction == GeneralData.ACTION_LIKE_DISLIKE) {
            actionMapping[KeyEvent.KEYCODE_CHANNEL_UP] = likeAction
            actionMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = dislikeAction
        } else if (mGeneralData.channelUpDownAction == GeneralData.ACTION_SPEED_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_CHANNEL_UP] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = speedDownAction
        } else if (mGeneralData.channelUpDownAction == GeneralData.ACTION_VOLUME_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_CHANNEL_UP] = volumeUpAction
            actionMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = volumeDownAction
        } else if (mGeneralData.channelUpDownAction == GeneralData.ACTION_SPEED_TOGGLE) {
            actionMapping[KeyEvent.KEYCODE_CHANNEL_UP] = speedToggleAction
            actionMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = speedToggleAction
        }

        if (mGeneralData.fastForwardRewindAction == GeneralData.ACTION_SPEED_TOGGLE) {
            actionMapping[KeyEvent.KEYCODE_MEDIA_FAST_FORWARD] = speedToggleAction
            actionMapping[KeyEvent.KEYCODE_MEDIA_REWIND] = speedToggleAction
        } else if (mGeneralData.fastForwardRewindAction == GeneralData.ACTION_SPEED_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_MEDIA_FAST_FORWARD] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_MEDIA_REWIND] = speedDownAction
        }

        if (mGeneralData.nextPreviousAction == GeneralData.ACTION_SPEED_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_MEDIA_NEXT] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_MEDIA_PREVIOUS] = speedDownAction
        }

        if (mGeneralData.dpadUpDownAction == GeneralData.ACTION_SPEED_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_DPAD_UP] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_DPAD_DOWN] = speedDownAction
        } else if (mGeneralData.dpadUpDownAction == GeneralData.ACTION_VOLUME_UP_DOWN) {
            actionMapping[KeyEvent.KEYCODE_DPAD_UP] = volumeUpAction
            actionMapping[KeyEvent.KEYCODE_DPAD_DOWN] = volumeDownAction
        }

        if (mGeneralData.isRemapNumbersToSpeedEnabled) {
            actionMapping[KeyEvent.KEYCODE_3] = speedUpAction
            actionMapping[KeyEvent.KEYCODE_1] = speedDownAction
        }

        if (mGeneralData.isRemapDpadLeftToVolumeEnabled) {
            actionMapping[KeyEvent.KEYCODE_DPAD_LEFT] = volumeDownAction
            actionMapping[KeyEvent.KEYCODE_DPAD_RIGHT] = volumeUpAction
        }
    }

    private fun speedUp(up: Boolean) {
        val data = PlayerTweaksData.instance(mContext)
        val speedSteps = if (data.isLongSpeedListEnabled) Utils.SPEED_LIST_LONG else
            if (data.isExtraLongSpeedListEnabled) Utils.SPEED_LIST_EXTRA_LONG else Utils.SPEED_LIST_SHORT

        val view = getPlaybackPresenter()?.getView()

        if (view != null) {
            val currentSpeed = view.getSpeed()
            var currentIndex = Arrays.binarySearch(speedSteps, currentSpeed)

            if (currentIndex < 0) {
                currentIndex = Arrays.binarySearch(speedSteps, 1.0f)
            }

            val newIndex = if (up) currentIndex + 1 else currentIndex - 1

            val speed = if (newIndex >= 0 && newIndex < speedSteps.size) speedSteps[newIndex] else speedSteps[currentIndex]

            PlayerData.instance(mContext).speed = speed
            view.setSpeed(speed)
            MessageHelpers.showMessage(mContext, String.format("%sx", speed))
        }
    }

    private fun volumeUp(up: Boolean) {
        val view = getPlaybackPresenter()?.getView()

        if (view != null) {
            Utils.volumeUp(mContext, view, up)
        }
    }

    private fun getPlaybackPresenter(): PlaybackPresenter? {
        return PlaybackPresenter.instance(mContext)
    }

    private fun getContext(): Context? {
        return mContext
    }
}
