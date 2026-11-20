package com.liskovsoft.smartyoutubetv2.common.exoplayer.other

import android.content.Context
import android.os.Build
import android.os.Handler
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.ExoPlayerFactory
import com.google.android.exoplayer2.SeekParameters
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.audio.AudioAttributes
import com.google.android.exoplayer2.drm.DefaultDrmSessionManager
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.ExoMediaDrm.KeyRequest
import com.google.android.exoplayer2.drm.ExoMediaDrm.ProvisionRequest
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto
import com.google.android.exoplayer2.drm.MediaDrmCallback
import com.google.android.exoplayer2.drm.UnsupportedDrmException
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.upstream.BandwidthMeter
import com.google.android.exoplayer2.upstream.TransferListener
import com.liskovsoft.sharedutils.helpers.DeviceHelpers
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.common.misc.BuildKind
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import java.util.UUID

open class ExoPlayerInitializer(context: Context?) {
    private val mMaxBufferBytes: Int
    private val mFastBuild: Boolean = BuildKind.isFast(context)
    private val mPlayerData: PlayerData = PlayerData.instance(context)
    private val mPlayerTweaksData: PlayerTweaksData = PlayerTweaksData.instance(context)
    private var mVolumeBooster: VolumeBooster? = null
    private var mVolumeBoost = 0f
    private var mPlayer: SimpleExoPlayer? = null

    init {
        val deviceRam = DeviceHelpers.getDeviceRam(context)

        // If ram is too big, bigger then max int value DeviceRam will return a negative number...
        // use 196MB as that can only happens if device has more than 17GB of RAM, so 196 is enough and safe
        // https://github.com/yuliskov/SmartYouTubeTV/issues/532
        mMaxBufferBytes = if (deviceRam <= 0) 196_000_000 else (deviceRam / 18).toInt()
    }

    open fun createPlayer(context: Context?, renderersFactory: DefaultRenderersFactory?, trackSelector: DefaultTrackSelector?): SimpleExoPlayer {
        val loadControl = createLoadControl()

        // HDR fix?
        //trackSelector.setParameters(trackSelector.buildUponParameters().setTunnelingAudioSessionId(C.generateAudioSessionIdV21(context)));

        // Old initializer
        val player = ExoPlayerFactory.newSimpleInstance(context, renderersFactory, trackSelector, loadControl)

        // New initializer: ExoPlayerFactory.newSimpleInstance(context, renderersFactory, trackSelector, loadControl,
        //        null, DummyBandwidthMeter(), AnalyticsCollector.Factory(), Util.getLooper())

        //enableAudioFocus(player);

        // Lead to numbered errors
        //player.setRepeatMode(Player.REPEAT_MODE_ONE);

        // Fix still image while audio is playing (happens after format change or exit from sleep)
        //player.setPlayWhenReady(true);

        applyPlaybackFixes(player)

        setupAudioFocus(player)

        setupVolumeBoost(player)

        mPlayer = player

        return player
    }

    /**
     * Increase player's min/max buffer size to 60 secs
     * @return load control
     */
    private fun createLoadControl(): DefaultLoadControl {
        val baseBuilder = DefaultLoadControl.Builder()

        // Default values
        //DefaultLoadControl.DEFAULT_MIN_BUFFER_MS // 15_000
        //DefaultLoadControl.DEFAULT_MAX_BUFFER_MS // 50_000
        //DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS // 2_500
        //DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS // 5_000

        // Default values
        var minBufferMs = 30_000
        var maxBufferMs = 30_000
        // YouNew: back to the original start-up wait (2.5 s of video, 5 s after a stall). The 1 s / 2.5 s values of
        // 33.05-33.11 are the only video-path change since the owner's last working version: put back as a test
        // for the "Response code: 403" error the owner saw on Android 14 (2026-11-13).
        var bufferForPlaybackMs = 2_500
        var bufferForPlaybackAfterRebufferMs = 5_000
        if (mFastBuild) {
            // YouNew: the Fast test build starts after 1 s of video (2.5 s after a stall) to compare the start time
            bufferForPlaybackMs = 1_000
            bufferForPlaybackAfterRebufferMs = 2_500
        }

        when (mPlayerData.videoBufferType) {
            PlayerConstants.BUFFER_HIGHEST -> {
                minBufferMs = 50_000
                maxBufferMs = 100_000
                // Infinite buffer works awfully on live streams. Constant stuttering.
                //maxBufferMs = 36_000_000; // technical infinity, recommended here a very high number, the max will be based on setTargetBufferBytes() value
                baseBuilder.setTargetBufferBytes(mMaxBufferBytes)
                baseBuilder.setBackBuffer(minBufferMs, true)
            }
            PlayerConstants.BUFFER_HIGH -> {
                minBufferMs = 50_000
                maxBufferMs = 50_000
                baseBuilder.setBackBuffer(minBufferMs, true)
            }
            PlayerConstants.BUFFER_MEDIUM -> {
                //minBufferMs = 30_000;
                //maxBufferMs = 30_000;
            }
            PlayerConstants.BUFFER_LOW -> {
                minBufferMs = 5_000 // LIVE fix
                maxBufferMs = 5_000 // LIVE fix
                //bufferForPlaybackMs = 1_000;
                //bufferForPlaybackAfterRebufferMs = 1_000;
            }
        }

        baseBuilder.setBufferDurationsMs(minBufferMs, maxBufferMs, bufferForPlaybackMs, bufferForPlaybackAfterRebufferMs)

        // Decrease buffer size?
        //baseBuilder.setAllocator(new DefaultAllocator(true, 16 * 1024));

        return baseBuilder.createDefaultLoadControl()
    }

    private fun setupVolumeBoost(player: SimpleExoPlayer) {
        // 5.1 audio cannot be boosted (format isn't supported error)
        // also, other 2.0 tracks in 5.1 group is already too loud. so cancel them too.
        val volume = if (mPlayerTweaksData.isPlayerAutoVolumeEnabled) mPlayerData.playerVolume * 2.0f else mPlayerData.playerVolume
        if (volume > 1f && Build.VERSION.SDK_INT >= 19) {
            val booster = VolumeBooster(true, volume, player)
            mVolumeBooster = booster
            player.addAudioListener(booster)
        }
        mVolumeBoost = Math.max(volume, 1f)
    }

    /**
     * Manage audio focus. E.g. use Spotify when audio is disabled.
     */
    private fun setupAudioFocus(player: SimpleExoPlayer?) {
        if (player != null && mPlayerTweaksData.isAudioFocusEnabled) {
            try {
                player.setAudioAttributes(getAudioAttributes(), true)
            } catch (e: SecurityException) { // uid 10390 not allowed to perform TAKE_AUDIO_FOCUS
                e.printStackTrace()
            }
        }
    }

    private fun applyPlaybackFixes(player: SimpleExoPlayer) {
        // Try to fix decoder error on Nvidia Shield 2019.
        // Init resources as early as possible.
        //player.setForegroundMode(true);
        // NOTE: Avoid using seekParameters. ContentBlock hangs because of constant skipping to the segment start.
        // ContentBlock hangs on the last segment: https://www.youtube.com/watch?v=pYymRbfjKv8

        // Fix seeking on TextureView (some devices only)
        if (mPlayerTweaksData.isTextureViewEnabled) {
            // Also, live stream (dash) seeking fix
            player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        }
    }

    open fun getVolumeBoost(): Float = mVolumeBoost

    open fun release() {
        val booster = mVolumeBooster
        booster?.release()

        if (booster != null) {
            mPlayer?.removeAudioListener(booster)
        }

        mVolumeBooster = null
        mPlayer = null
    }

    @Suppress("unused")
    private fun createDrmManager(): DrmSessionManager<FrameworkMediaCrypto>? {
        try {
            return DefaultDrmSessionManager.newWidevineInstance(object : MediaDrmCallback {
                override fun executeProvisionRequest(uuid: UUID?, request: ProvisionRequest?): ByteArray = ByteArray(0)

                override fun executeKeyRequest(uuid: UUID?, request: KeyRequest?): ByteArray = ByteArray(0)
            }, null)
        } catch (e: UnsupportedDrmException) {
            e.printStackTrace()
        }

        return null
    }

    @Suppress("unused")
    private class DummyBandwidthMeter : BandwidthMeter {
        override fun getBitrateEstimate(): Long = 0

        override fun getTransferListener(): TransferListener? = null

        override fun addEventListener(eventHandler: Handler?, eventListener: BandwidthMeter.EventListener?) {
            // Do nothing.
        }

        override fun removeEventListener(eventListener: BandwidthMeter.EventListener?) {
            // Do nothing.
        }
    }

    companion object {
        private var sAudioAttributes: AudioAttributes? = null

        private fun getAudioAttributes(): AudioAttributes {
            return sAudioAttributes ?: AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.CONTENT_TYPE_MOVIE)
                .build()
                .also { sAudioAttributes = it }
        }
    }
}
