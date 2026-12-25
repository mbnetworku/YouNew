package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.annotation.TargetApi
import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

/**
 * Loads PlaybackFragment and delegates input from a game controller.
 * <br>
 * For more information on game controller capabilities with leanback, review the
 * <a href="https://developer.android.com/training/game-controllers/controller-input.html">docs</href>.
 */
open class PlaybackActivity : LeanbackActivity() {
    private var gamepadTriggerPressed = false
    private var mPlaybackFragment: PlaybackFragment? = null

    /** YouNew: no swipe-from-the-edge "back" on the player screen (no left and right sliders there). */
    override fun isEdgeSlideEnabled(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_playback)
        val fragment = supportFragmentManager.findFragmentByTag(getString(R.string.playback_tag))
        if (fragment is PlaybackFragment) {
            mPlaybackFragment = fragment
        }
    }

    /** YouNew: the player is dark in the white look too, like on YouTube. */
    override fun isAlwaysDark(): Boolean = true

    override fun initTheme() {
        val playerThemeResId = MainUIData.instance(this).colorScheme.playerThemeResId
        if (playerThemeResId > 0) {
            setTheme(playerThemeResId)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // YouNew: the Shorts screen uses its keys itself (Up/Down switch Shorts, OK pauses)
        if (mPlaybackFragment?.onDispatchKeyEvent(event) == true) {
            return true
        }

        return super.dispatchKeyEvent(event)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (mPlaybackFragment?.onDispatchTouchEvent(event) == true) {
            return true
        }

        return super.dispatchTouchEvent(event)
    }

    /** YouNew: here the wheel changes the volume. */
    override fun isWheelForLists(): Boolean = false

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (mPlaybackFragment?.onDispatchGenericMotionEvent(event) == true) {
            return true
        }

        return super.dispatchGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                mPlaybackFragment?.skipToNext()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> {
                mPlaybackFragment?.skipToPrevious()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L2 -> {
                mPlaybackFragment?.rewind()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_R2 -> {
                mPlaybackFragment?.fastForward()
                return true
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        // This method will handle gamepad events.
        if (event.getAxisValue(MotionEvent.AXIS_LTRIGGER) > GAMEPAD_TRIGGER_INTENSITY_ON && !gamepadTriggerPressed) {
            mPlaybackFragment?.rewind()
            gamepadTriggerPressed = true
        } else if (event.getAxisValue(MotionEvent.AXIS_RTRIGGER) > GAMEPAD_TRIGGER_INTENSITY_ON && !gamepadTriggerPressed) {
            mPlaybackFragment?.fastForward()
            gamepadTriggerPressed = true
        } else if (event.getAxisValue(MotionEvent.AXIS_LTRIGGER) < GAMEPAD_TRIGGER_INTENSITY_OFF &&
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER) < GAMEPAD_TRIGGER_INTENSITY_OFF) {
            gamepadTriggerPressed = false
        } else if ((event.source and InputDevice.SOURCE_CLASS_POINTER) != 0 && event.action == MotionEvent.ACTION_SCROLL) {
            // mouse wheel handling
            Utils.volumeUp(this, getPlaybackView(), event.getAxisValue(MotionEvent.AXIS_VSCROLL) < 0.0f)
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    // For N devices that support it, not "officially"
    // More: https://medium.com/s23nyc-tech/drop-in-android-video-exoplayer2-with-picture-in-picture-e2d4f8c1eb30
    @TargetApi(24)
    @Suppress("DEPRECATION")
    private fun enterPipMode() {
        // NOTE: When exiting PIP mode onPause is called immediately after onResume

        // Also, avoid enter pip on stop!
        // More info: https://developer.android.com/guide/topics/ui/picture-in-picture#continuing_playback

        if (Helpers.isPictureInPictureSupported(this)) {
            if (wannaEnterToPip()) {
                Log.d(TAG, "Entering PIP mode...")

                try {
                    if (Build.VERSION.SDK_INT >= 26) {
                        val params = PictureInPictureParams.Builder()
                        enterPictureInPictureMode(params.build())
                    } else {
                        enterPictureInPictureMode()
                    }
                } catch (e: Exception) {
                    // Device doesn't support picture-in-picture mode
                    Log.e(TAG, e.message)
                }
            }
        }
    }

    /**
     * BACK pressed, PIP player's button pressed
     */
    override fun finish() {
        Log.d(TAG, "Finishing activity...")

        //if (isBackgroundBackEnabled()) {
        //    mPlaybackFragment.blockEngine(true);
        //}

        // NOTE: When exiting PIP mode onPause is called immediately after onResume

        // Also, avoid enter pip on stop!
        // More info: https://developer.android.com/guide/topics/ui/picture-in-picture#continuing_playback

        // NOTE: block back button for PIP.
        // User pressed PIP button in the player.
        if (!skipPip()) {
            enterPipMode() // NOTE: without this call app will hangs when pressing on PIP button
        }

        if (doNotDestroy() && !skipPip()) {
            mPlaybackFragment?.blockEngine(true)
            // Ensure to opening this activity when the user is returning to the app
            viewManager.blockTop(this)
            viewManager.startParentView(this)
        } else {
            if (playerTweaksData.isKeepFinishedActivityEnabled) {
                //moveTaskToBack(true); // Don't do this or you'll have problems when player overlaps other apps (e.g. casting)
                viewManager.startParentView(this)

                // Player with TextureView keeps running in background because onStop() fired with huge delay (~5sec).
                mPlaybackFragment?.maybeReleasePlayer()
            } else {
                super.finish()
            }
        }
    }

    override fun finishReally() {
        super.finishReally()

        mPlaybackFragment?.onFinish()
    }

    override fun onPause() {
        val hasDialogBug = AppDialogPresenter.instance(this).isDialogShown && Build.VERSION.SDK_INT <= 23
        val isScreenOff = playerData.backgroundMode != PlayerConstants.BACKGROUND_MODE_DEFAULT && Utils.isHardScreenOff(this)

        if (hasDialogBug || isScreenOff) {
            mPlaybackFragment?.blockEngine(true)
        }

        // Run the code before the contained fragment
        super.onPause()
    }

    @Suppress("DEPRECATION")
    private fun enterBackgroundPlayMode() {
        if (Build.VERSION.SDK_INT >= 21 && Build.VERSION.SDK_INT < 26) {
            if (Build.VERSION.SDK_INT == 21) {
                // Playback pause fix?
                mPlaybackFragment?.showOverlay(true)
            }

            if (mPlaybackFragment?.isPlaying() == true) {
                // Argument equals true to notify the system that the activity
                // wishes to be visible behind other translucent activities
                if (!requestVisibleBehind(true)) {
                    // App-specific method to stop playback and release resources
                    // because call to requestVisibleBehind(true) failed
                    mPlaybackFragment?.onDestroy()
                }
            } else {
                // Argument equals false because the activity is not playing
                requestVisibleBehind(false)
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onVisibleBehindCanceled() {
        // App-specific method to stop playback and release resources
        mPlaybackFragment?.onDestroy()
        super.onVisibleBehindCanceled()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode)

        mPlaybackFragment?.onPIPChanged(isInPictureInPictureMode)
    }

    /**
     * HOME or BACK pressed
     */
    public override fun onUserLeaveHint() {
        // Check that user not open dialog/search activity instead of really leaving the activity
        // Activity may be overlapped by the dialog, back is pressed or new view started
        if (isBackPressed || isFinishing || viewManager.isNewViewPending ||
            generalData.backgroundPlaybackShortcut == GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_BACK) {
            return
        }

        when (playerData.backgroundMode) {
            PlayerConstants.BACKGROUND_MODE_PLAY_BEHIND -> {
                enterBackgroundPlayMode()
                // Do we need to do something additional when running Play Behind?
            }
            PlayerConstants.BACKGROUND_MODE_PIP -> {
                enterPipMode()
                if (doNotDestroy()) {
                    mPlaybackFragment?.blockEngine(true)
                    // Ensure to opening this activity when the user will return to the app
                    viewManager.blockTop(this)
                    // Enable collapse app to Home launcher
                    //getViewManager().enableMoveToBack(true);
                }
            }
            PlayerConstants.BACKGROUND_MODE_SOUND -> {
                if (doNotDestroy()) {
                    // Ensure to continue a playback
                    mPlaybackFragment?.blockEngine(true)
                    viewManager.blockTop(this)
                    //getViewManager().enableMoveToBack(true);
                }
            }
        }
    }

    fun isInPipMode(): Boolean {
        if (Build.VERSION.SDK_INT < 24) {
            return false
        }

        return isInPictureInPictureMode
    }

    fun getPlaybackView(): PlaybackView? = mPlaybackFragment

    private fun skipPip(): Boolean =
        isBackPressed && generalData.backgroundPlaybackShortcut == GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_HOME

    private fun isEngineBlocked(): Boolean = mPlaybackFragment?.isEngineBlocked() == true

    @TargetApi(24)
    private fun wannaEnterToPip(): Boolean {
        //return mPlaybackFragment != null && mPlaybackFragment.getBackgroundMode() == PlayerEngine.BACKGROUND_MODE_PIP && !isInPictureInPictureMode();
        //return mPlaybackFragment != null && mPlaybackFragment.isEngineBlocked() && !isInPictureInPictureMode();
        val isPip = playerData.backgroundMode == PlayerConstants.BACKGROUND_MODE_PIP || isEngineBlocked()
        return isPip && !isInPictureInPictureMode
    }

    private fun doNotDestroy(): Boolean {
        sIsInPipMode = isInPipMode()
        //return sIsInPipMode || mPlaybackFragment.getBackgroundMode() == PlayerConstants.BACKGROUND_MODE_SOUND;
        //return sIsInPipMode || mPlaybackFragment.isEngineBlocked();
        val isBackground = playerData.backgroundMode == PlayerConstants.BACKGROUND_MODE_SOUND || isEngineBlocked()
        return sIsInPipMode || isBackground
    }

    //private boolean isBackgroundBackEnabled() {
    //    return getGeneralData().getBackgroundPlaybackShortcut() == GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_BACK ||
    //            getGeneralData().getBackgroundPlaybackShortcut() == GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_HOME_BACK;
    //}

    companion object {
        private val TAG = PlaybackActivity::class.java.simpleName
        private const val GAMEPAD_TRIGGER_INTENSITY_ON = 0.5f
        // Off-condition slightly smaller for button debouncing.
        private const val GAMEPAD_TRIGGER_INTENSITY_OFF = 0.45f
    }
}
