package com.liskovsoft.smartyoutubetv2.common.exoplayer.other

import android.media.audiofx.LoudnessEnhancer
import android.os.Build.VERSION
import androidx.annotation.RequiresApi
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.audio.AudioListener
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager
import com.liskovsoft.smartyoutubetv2.common.misc.TickleManager.TickleListener

open class VolumeBooster(enabled: Boolean, private val mVolume: Float, private val mPlayer: SimpleExoPlayer?) : AudioListener, TickleListener {
    private var mIsEnabled = enabled
    private var mBooster: LoudnessEnhancer? = null
    private var mIsSupported = false
    private var mCurrentSessionId = -1
    private var mGainMb = 0
    private var mTickleCount = 0

    override fun onAudioSessionId(audioSessionId: Int) {
        if (VERSION.SDK_INT < 19 || mVolume <= 1) {
            return
        }

        // NOTE: 5.1 audio cannot be boosted (format isn't supported error)
        val audioFormat = mPlayer?.audioFormat
        if (audioFormat != null && audioFormat.channelCount > 2) {
            return
        }

        Log.d(TAG, "Audio session id is %s, supported gain %s", audioSessionId, LoudnessEnhancer.PARAM_TARGET_GAIN_MB)

        if (mBooster != null && audioSessionId == mCurrentSessionId) {
            return // Already initialized for this session
        }

        mCurrentSessionId = audioSessionId

        release()

        try {
            val booster = LoudnessEnhancer(audioSessionId)
            mBooster = booster
            booster.setEnabled(mIsEnabled)

            //double log2 = Math.log(mVolume) / Math.log(2);
            //double gainMb = 10 * log2 * 100;
            //mBooster.setTargetGain((int) gainMb);

            val gainMb = 20 * Math.log10((mVolume * 3).toDouble()) * 100
            mGainMb = gainMb.toInt()
            booster.setTargetGain(mGainMb)

            //mBooster.setTargetGain((int) (1000 * mVolume));

            mIsSupported = true

            // DRIFT FIX: periodically reset the native compressor state.
            TickleManager.instance().addListener(this)
            mTickleCount = 0
        } catch (e: RuntimeException) { // Cannot initialize effect engine
            onInitError(e)
        } catch (e: UnsatisfiedLinkError) {
            onInitError(e)
        } catch (e: NoClassDefFoundError) {
            onInitError(e)
        } catch (e: NoSuchFieldError) {
            onInitError(e)
        }
    }

    private fun onInitError(e: Throwable) {
        e.printStackTrace()
        mIsSupported = false
    }

    /**
     * DRIFT FIX: AOSP's le_fx::AdaptiveDynamicRangeCompression accumulates compressor_gain_ <br/>
     * multiplicatively using a Taylor-approximated exp(), so it drifts downward over long <br/>
     * sessions and never recovers. Re-applying the target gain triggers <br/>
     * EFFECT_CMD_SET_PARAM -> LE_reset() -> Initialize(), which resets compressor_gain_ to 1.0f.
     */
    @RequiresApi(19)
    override fun onTickle() {
        val booster = mBooster
        if (++mTickleCount > DRIFT_FIX_INTERVAL_MINUTES && booster != null && mIsSupported) {
            mTickleCount = 0
            try {
                booster.setTargetGain(mGainMb)
                Log.d(TAG, "Drift fix: re-applied target gain %s mB", mGainMb)
            } catch (e: RuntimeException) {
                e.printStackTrace()
            }
        }
    }

    open fun isEnabled(): Boolean = mIsEnabled

    open fun setEnabled(enabled: Boolean) {
        mIsEnabled = enabled
        mBooster?.setEnabled(enabled)
    }

    open fun isSupported(): Boolean = mIsSupported

    open fun release() {
        TickleManager.instance().removeListener(this)
        mBooster?.release()
        mBooster = null
    }

    companion object {
        private val TAG = VolumeBooster::class.java.simpleName
        private const val DRIFT_FIX_INTERVAL_MINUTES = 5
    }
}
