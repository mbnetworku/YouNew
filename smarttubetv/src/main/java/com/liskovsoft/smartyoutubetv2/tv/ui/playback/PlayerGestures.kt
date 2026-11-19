package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.view.ViewConfiguration

/**
 * YouNew: the touch and mouse gestures of the video screen, like in the YouTube app.
 * <ul>
 *     <li>tap on the video while the controls are shown: hide them (a tap while hidden shows them: that is done elsewhere)</li>
 *     <li>swipe up or down on the left half: brightness, on the right half: volume</li>
 *     <li>press and hold: 2x speed while held</li>
 *     <li>swipe down while the controls are shown: hide them</li>
 * </ul>
 * Double tap to skip 10 s is done by the existing double-tap adapter.
 * Gestures never start on the buttons or the bottom control area.
 */
open class PlayerGestures(private val mContext: Context, private val mHost: Host) {
    interface Host {
        fun getGestureActivity(): Activity?
        fun isGestureOverlayShown(): Boolean
        fun hideGestureOverlay()
        /** Swipe up while the controls are shown: open the Recommended / playlist row below. */
        fun showGestureSuggestions()
        fun isGesturePlaying(): Boolean
        fun getGestureSpeed(): Float
        fun setGestureSpeed(speed: Float)
        /** True if the point (raw screen coordinates) is on a button of the overlay. */
        fun isOnOverlayButton(rawX: Float, rawY: Float): Boolean
        fun showGesturePill(text: String?, autoHideMs: Long)
        fun hideGesturePill(delayMs: Long)
        fun getBrightnessText(percent: Int): String?
        fun getVolumeText(percent: Int): String?
        fun getSpeedText(speed: Float): String?
    }

    private val mHandler = Handler(Looper.getMainLooper())
    private val mSlop: Int = ViewConfiguration.get(mContext).scaledTouchSlop * 2
    private val mDensity: Float = mContext.resources.displayMetrics.density

    private var mMode = MODE_NONE
    private var mStartX = 0f
    private var mStartY = 0f
    private var mStartTime: Long = 0
    private var mOverlayWasShown = false
    private var mStartedInZone = false // on a button, or in the top / bottom control areas
    private var mMoved = false
    private var mStartLevel = 0f
    private var mSavedSpeed = 1f
    private var mScreenWidth = 0
    private var mScreenHeight = 0

    private val mLongPress = Runnable {
        if (mMode != MODE_NONE || mMoved || mStartedInZone || mOverlayWasShown || !mHost.isGesturePlaying()) {
            return@Runnable
        }
        mMode = MODE_SPEED
        mSavedSpeed = mHost.getGestureSpeed()
        mHost.hideGestureOverlay() // the touch down showed the controls
        mHost.setGestureSpeed(HOLD_SPEED)
        mHost.showGesturePill(mHost.getSpeedText(HOLD_SPEED), 0)
    }

    /**
     * @return true when a gesture is running and the event must not go any further
     */
    fun onTouch(e: MotionEvent): Boolean {
        return when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onDown(e)
                false
            }
            MotionEvent.ACTION_MOVE -> onMove(e)
            MotionEvent.ACTION_UP -> onUp(e, false)
            MotionEvent.ACTION_CANCEL -> onUp(e, true)
            else -> mMode != MODE_NONE
        }
    }

    private fun onDown(e: MotionEvent) {
        mStartX = e.x
        mStartY = e.y
        mStartTime = System.currentTimeMillis()
        mMoved = false
        if (mMode == MODE_SPEED) { // the last press-and-hold never got its "finger up": give the speed back
            mHost.setGestureSpeed(mSavedSpeed)
            mHost.hideGesturePill(0)
        }
        mMode = MODE_NONE
        mOverlayWasShown = mHost.isGestureOverlayShown()

        // YouNew: the size of the window, not Resources.getDisplayMetrics(): on a phone turned sideways by the
        // landscape lock the metrics can still report the upright size (height and width swapped). Then the
        // bottom area kept for the player controls started below the screen and gestures started there too.
        val activity = mHost.getGestureActivity()
        if (activity != null) {
            val decor = activity.window?.decorView
            if (decor != null && decor.width > 0 && decor.height > 0) {
                mScreenWidth = decor.width
                mScreenHeight = decor.height
            } else {
                val m = activity.resources.displayMetrics
                mScreenWidth = m.widthPixels
                mScreenHeight = m.heightPixels
            }
        }

        // Buttons, the top bar area and the bottom control area belong to the normal controls
        mStartedInZone = mHost.isOnOverlayButton(e.rawX, e.rawY) ||
            mStartY < 70 * mDensity ||
            mStartY > mScreenHeight * 0.62f

        mHandler.removeCallbacks(mLongPress)
        if (!mStartedInZone) {
            mHandler.postDelayed(mLongPress, LONG_PRESS_MS)
        }
    }

    private fun onMove(e: MotionEvent): Boolean {
        val dx = e.x - mStartX
        val dy = e.y - mStartY

        if (!mMoved && (Math.abs(dx) > mSlop || Math.abs(dy) > mSlop)) {
            mMoved = true
            mHandler.removeCallbacks(mLongPress)

            // A clear vertical move that started on the plain video: volume or brightness
            if (LEVEL_GESTURES_ENABLED && mMode == MODE_NONE && !mStartedInZone && !mOverlayWasShown && Math.abs(dy) > Math.abs(dx) * 1.5f) {
                startLevelGesture()
            }
        }

        if (mMode == MODE_BRIGHTNESS || mMode == MODE_VOLUME) {
            // the whole height of the picture (about 80 %) changes the level from 0 to 100 %
            val range = Math.max(1f, mScreenHeight * 0.8f)
            val level = clamp(mStartLevel - dy / range)
            applyLevel(level)
            return true
        }

        return mMode == MODE_SPEED
    }

    private fun onUp(e: MotionEvent, cancelled: Boolean): Boolean {
        mHandler.removeCallbacks(mLongPress)
        val mode = mMode
        mMode = MODE_NONE

        if (mode == MODE_SPEED) {
            mHost.setGestureSpeed(mSavedSpeed)
            mHost.hideGesturePill(0)
            return true
        }

        if (mode == MODE_BRIGHTNESS || mode == MODE_VOLUME) {
            mHost.hideGesturePill(700)
            return true
        }

        if (cancelled) {
            return false
        }

        val dx = e.x - mStartX
        val dy = e.y - mStartY
        val duration = System.currentTimeMillis() - mStartTime

        // Swipe down while the controls are shown: hide them
        if (mOverlayWasShown && mHost.isGestureOverlayShown() && dy > 60 * mDensity && Math.abs(dy) > Math.abs(dx) * 1.5f) {
            mHost.hideGestureOverlay()
            return false
        }

        // Swipe up while the controls are shown: the Recommended row below (and the playlist)
        if (mOverlayWasShown && mHost.isGestureOverlayShown() && dy < -60 * mDensity && Math.abs(dy) > Math.abs(dx) * 1.5f) {
            mHost.showGestureSuggestions()
            return false
        }

        // Tap on the plain video while the controls are shown: hide them
        if (mOverlayWasShown && !mStartedInZone && !mMoved && duration < TAP_MAX_MS && mHost.isGestureOverlayShown()) {
            mHost.hideGestureOverlay()
        }

        return false
    }

    private fun startLevelGesture() {
        mHost.hideGestureOverlay() // the touch down showed the controls

        if (mStartX < mScreenWidth / 2f) {
            mMode = MODE_BRIGHTNESS
            mStartLevel = getBrightness()
        } else {
            mMode = MODE_VOLUME
            mStartLevel = getVolume()
        }
    }

    private fun applyLevel(level: Float) {
        val percent = Math.round(level * 100)

        if (mMode == MODE_BRIGHTNESS) {
            setBrightness(level)
            mHost.showGesturePill(mHost.getBrightnessText(percent), 0)
        } else {
            setVolume(level)
            mHost.showGesturePill(mHost.getVolumeText(percent), 0)
        }
    }

    private fun getBrightness(): Float {
        val activity = mHost.getGestureActivity()
        if (activity != null) {
            val current = activity.window.attributes.screenBrightness
            if (current >= 0f) {
                return current
            }
        }
        return try {
            Settings.System.getInt(mContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        } catch (e: Exception) {
            0.5f
        }
    }

    private fun setBrightness(level: Float) {
        val activity = mHost.getGestureActivity() ?: return
        val window = activity.window
        val params = window.attributes
        params.screenBrightness = Math.max(0.02f, level) // 0 would switch the screen off on some devices
        window.attributes = params
    }

    private fun getVolume(): Float {
        val audio = mContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager? ?: return 0.5f
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return if (max > 0) audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat() else 0.5f
    }

    private fun setVolume(level: Float) {
        val audio = mContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager? ?: return
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(level * max), 0)
        } catch (ex: SecurityException) {
            // some boxes refuse; nothing to do
        }
    }

    /** Stops everything (screen closed). */
    fun release() {
        mHandler.removeCallbacks(mLongPress)
        if (mMode == MODE_SPEED) {
            mHost.setGestureSpeed(mSavedSpeed)
            mHost.hideGesturePill(0)
        }
        mMode = MODE_NONE
    }

    companion object {
        /**
         * YouNew: hidden. The swipe up/down on the left half (brightness) and the right half (volume) of the video were
         * not wanted on the player screen (the owner: "no need for Android TV"). The code stays, so it can come back:
         * set this to true.
         */
        private const val LEVEL_GESTURES_ENABLED = false

        private const val LONG_PRESS_MS: Long = 550
        private const val TAP_MAX_MS: Long = 280
        private const val HOLD_SPEED = 2.0f

        private const val MODE_NONE = 0
        private const val MODE_BRIGHTNESS = 1
        private const val MODE_VOLUME = 2
        private const val MODE_SPEED = 3

        private fun clamp(value: Float): Float = Math.max(0f, Math.min(1f, value))
    }
}
