package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import android.annotation.SuppressLint;

import com.google.android.exoplayer2.source.sabr.parser.exceptions.SabrBackoffError;
import com.google.android.exoplayer2.source.sabr.parser.exceptions.SabrReloadPlayerError;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener.PlayerEventListener;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.misc.BufferingDetector;
import com.liskovsoft.smartyoutubetv2.common.misc.BufferingDetector.OnLongBuffering;
import com.liskovsoft.smartyoutubetv2.common.misc.InternetStatus;
import com.liskovsoft.smartyoutubetv2.common.misc.LoadingStatus;
import com.liskovsoft.smartyoutubetv2.common.misc.NoInternetDialog;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.List;
import java.util.Random;

public class ErrorFixerController extends BasePlayerController implements OnLongBuffering {
    private static final String TAG = ErrorFixerController.class.getSimpleName();
    private static final long STREAM_END_THRESHOLD_MS = 180_000;
    private static final int MAX_SABR_ERROR_FIX_ATTEMPTS = 3;
    // YouNew: automatic reloads after a playback error. Before, they ran every second for ever (a video that
    // cannot play, e.g. HTTP 403 on every client, was requested again and again). Now the wait doubles
    // (1, 2, 4, 8, 16, 20 s ... plus a little random jitter) and after MAX_RELOAD_ATTEMPTS the app stops and says so.
    private static final int MAX_RELOAD_ATTEMPTS = 8;
    private static final int RELOAD_BASE_DELAY_MS = 1_000;
    private static final int RELOAD_MAX_DELAY_MS = 8_000; // was 20 s: each try uses another proof code or source, so waiting longer doesn't help
    // YouNew: playing this long without a stop counts as "it plays" (a refused video often plays a few seconds first)
    private static final int PLAYS_WELL_MS = 20_000;
    // YouNew: YouTube cuts a source it doesn't trust after about a minute: past that, the source really works
    private static final int SOURCE_WORKS_MS = 90_000;
    private static final long GAVE_UP_QUIET_MS = 10_000; // an error later than this after giving up = the user tried again
    private final Random mRandom = new Random();
    private final Runnable mOnPlaysWell = this::onPlaysWell;
    private final Runnable mOnSourceWorks = () -> YouTubeServiceManager.instance().confirmWorkingClient();
    private String mReloadVideoId;
    private int mReloadAttempts;
    private long mGaveUpTimeMs;
    private final BufferingDetector mBufferingDetector = new BufferingDetector(this);
    private VideoLoaderController mVideoLoaderController;
    private String mSabrErrorFixVideoId;
    private int mSabrErrorFixAttempts;
    /** YouNew: the video that didn't start in time and was tried once more (see onLongBuffering). */
    private String mSlowStartVideoId;
    private final Runnable mOnOnline = this::onOnline;
    /** YouNew: goes on by itself when the player is not on the screen (sound only, small window). */
    private final InternetStatus.Watch mInternetWatch = new InternetStatus.Watch(mOnOnline);

    @Override
    public void onInit() {
        mVideoLoaderController = getController(VideoLoaderController.class);
    }

    @Override
    public void onEngineError(int type, int rendererIndex, Throwable error) {
        Log.e(TAG, "Player error occurred: %s. Trying to fix…", type);

        stopPlayTimers();

        mBufferingDetector.reset();
        runEngineErrorAction(type, rendererIndex, error);
    }

    /**
     * YouNew: without internet the player says so in plain words, offers the Wi-Fi settings and goes on by itself when the device
     * is online again. Before, it tried eight times, showed the error of the network code and changed its network settings.
     * Returns false when something else is wrong.
     */
    private boolean waitForInternet(Throwable error) {
        if (getPlayer() == null || !InternetStatus.isOffline(getContext(), error)) {
            return false;
        }

        Log.e(TAG, "No internet connection: waiting");
        Utils.removeCallbacks(mOnPlaysWell);
        mReloadAttempts = 0;
        LoadingStatus.clear();
        getPlayer().showProgressBar(false);

        if (getPlayer().isInPIPMode() || getPlayer().isEngineBlocked()) {
            mInternetWatch.start(getContext());
        } else {
            NoInternetDialog.show(mOnOnline);
        }

        return true;
    }

    /** YouNew: the device is online again, or the user pressed "Try again". */
    private void onOnline() {
        if (getPlayer() != null && getVideo() != null) {
            getPlayer().showProgressBar(true);
            mVideoLoaderController.reloadVideo(0);
        }
    }

    /** YouNew: the video plays, or the player is left: nothing to wait for. */
    private void stopWaitingForInternet() {
        mInternetWatch.stop();
        NoInternetDialog.stopWaiting();
    }

    @Override
    public void onLongBuffering() {
        if (getPlayer() == null) {
            return;
        }

        if (isStreamEnded()) {
            getMainController().onPlayEnd();
        } else if (waitForInternet(null)) {
            Log.e(TAG, "Long loading: no internet");
        } else if (isOfflineVideo() && isSubtitlesEnabled()) {
            // Long loading subtitles cause hangs
            disableSubtitles();
            reloadVideoLimited();
        } else if (isOfflineVideo() && !mBufferingDetector.isPlayable() && !Helpers.equals(getVideo().videoId, mSlowStartVideoId)) {
            // YouNew: once more first. One slow start can have many reasons, while the step below restarts the app and changes the
            // network settings for good
            mSlowStartVideoId = getVideo().videoId;
            reloadVideoLimited();
        } else if (isOfflineVideo() && !mBufferingDetector.isPlayable()) {
            int requiredEngine = PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP;
            int customDns = PlayerTweaksData.DNS_TYPE_IPV4;
            boolean isCustomEngineEnabled = getPlayerTweaksData().getPlayerDataSource() == requiredEngine;
            boolean isCustomDnsEnabled = getPlayerTweaksData().getPreferredDnsType() == customDns;
            boolean isCustomDnsActive = isCustomEngineEnabled && isCustomDnsEnabled;
            // YouNew: only when the device is online, see Utils.fixRetrofitErrors
            if (!isCustomDnsActive && !getPlayerTweaksData().isNetworkErrorFixingDisabled() && InternetStatus.isOnline(getContext())) {
                // Wrong DNS resolving could cause hanging at start
                // Do switch to only engine that respects custom DNS settings
                MessageHelpers.showLongMessage(getContext(), R.string.younew_fixing_connection);
                getPlayerTweaksData().setPlayerDataSource(requiredEngine);
                getPlayerTweaksData().setPreferredDnsType(customDns);
                if (!isCustomDnsEnabled) {
                    // Restart app to reinit OkHttp internal objects
                    Utils.restartTheApp(getContext());
                } else {
                    mVideoLoaderController.restartEngine();
                }
            } else {
                // Also, some clients like ANDROID_REEL may just hang at start
                YouTubeServiceManager.instance().switchNextClientNow();
                reloadVideoLimited();
            }
        } else {
            // NOTE: The bug. Avoid calling reloadVideo() after lowering the quality.
            // This will change current format to 'Disabled'. Do restartEngine() instead.
            //lowerVideoQuality();
            //mVideoLoaderController.restartEngine();

            // SABR may hang if the server issues a high backoffTime
            reloadVideoLimited();
        }
    }

    @Override
    public void onBuffering() {
        stopPlayTimers();
        mBufferingDetector.onStartBuffering();
    }

    @Override
    public void onSeekEnd() {
        mBufferingDetector.reset();
        // Needed to detect additional buffering (e.g. hanged clients).
        // Don't worry this event will be canceled by subsequent onPlay() or onPause() if everything is ok.
        mBufferingDetector.onStartBuffering();
    }

    @Override
    public void onPlay() {
        mBufferingDetector.onStopBuffering();
        LoadingStatus.clear();
        stopWaitingForInternet();
        stopPlayTimers();
        Utils.postDelayed(mOnPlaysWell, PLAYS_WELL_MS);
        Utils.postDelayed(mOnSourceWorks, SOURCE_WORKS_MS);
    }

    /**
     * YouNew: the video has been playing for a while: count the tries from the start again. Before, this was done as soon as it
     * played: a video that was refused again after 3 seconds never reached the limit and was tried without an end.
     */
    private void onPlaysWell() {
        mSabrErrorFixAttempts = 0;
        mReloadAttempts = 0;
        mGaveUpTimeMs = 0;
    }

    /** YouNew: the video isn't playing any more: don't count the time that follows. */
    private void stopPlayTimers() {
        Utils.removeCallbacks(mOnPlaysWell);
        Utils.removeCallbacks(mOnSourceWorks);
    }

    /**
     * The wait before the next automatic reload of the current video, or -1 when the limit is reached.
     * Counted per video: a different video, or an error long after the app gave up (the user pressed play again),
     * starts again from the first attempt.
     */
    private int nextReloadDelayMs() {
        Video video = getVideo();
        String id = video != null ? video.videoId : null;
        long now = System.currentTimeMillis();

        if (!Helpers.equals(id, mReloadVideoId) || (mGaveUpTimeMs != 0 && now - mGaveUpTimeMs > GAVE_UP_QUIET_MS)) {
            mReloadVideoId = id;
            mReloadAttempts = 0;
            mGaveUpTimeMs = 0;
        }

        if (mReloadAttempts >= MAX_RELOAD_ATTEMPTS) {
            if (mGaveUpTimeMs == 0) {
                mGaveUpTimeMs = now;
            }
            return -1;
        }

        int delay = Math.min(RELOAD_MAX_DELAY_MS, RELOAD_BASE_DELAY_MS << Math.min(mReloadAttempts, 5));
        mReloadAttempts++;

        return delay + mRandom.nextInt(delay / 4 + 1);
    }

    /** Stops the automatic reloads: one message, and the player stays open (the user can press play to try again). */
    private void giveUpReloading() {
        Log.e(TAG, "Giving up reloading the video after %s attempts", MAX_RELOAD_ATTEMPTS);

        if (mGaveUpTimeMs != 0 && System.currentTimeMillis() - mGaveUpTimeMs < 1_000) {
            MessageHelpers.showLongMessage(getContext(), R.string.younew_playback_gave_up);
        }

        LoadingStatus.clear();

        if (getPlayer() != null) {
            getPlayer().showProgressBar(false);
            getPlayer().setTitle(getContext().getString(R.string.younew_playback_gave_up));
            getPlayer().showOverlay(true);
        }
    }

    private void reloadVideoLimited() {
        int delay = nextReloadDelayMs();
        if (delay < 0) {
            giveUpReloading();
        } else {
            showRetryStatus();
            mVideoLoaderController.reloadVideo(delay);
        }
    }

    private void restartEngineLimited() {
        int delay = nextReloadDelayMs();
        if (delay < 0) {
            giveUpReloading();
        } else {
            showRetryStatus();
            mVideoLoaderController.restartEngine(delay);
        }
    }

    /** The loading picture says "Trying again... (2 of 8)" while the reloads go on. */
    private void showRetryStatus() {
        LoadingStatus.set(
                getContext().getString(R.string.younew_loading_retry, mReloadAttempts, MAX_RELOAD_ATTEMPTS));
    }

    @Override
    public void onPause() {
        stopPlayTimers();
        mBufferingDetector.onStopBuffering();
    }

    @Override
    public void onNewVideo(Video item) {
        stopPlayTimers();
        mBufferingDetector.start();
    }

    @Override
    public void onFinish() {
        stopPlayTimers();
        mBufferingDetector.reset();
        LoadingStatus.clear();
        stopWaitingForInternet();
    }

    @Override
    public void onEngineReleased() {
        stopPlayTimers();
        mBufferingDetector.reset();
    }

    private void runEngineErrorAction(int type, int rendererIndex, Throwable error) {
        // Hide begin errors in embed mode (e.g. wrong date/time: unable to connect to...)
        if (isEmbedPlayer() && getPlayer() != null && getPlayer().getPositionMs() == 0) {
            getPlayer().finish();
            return;
        }

        if (isStreamEnded()) {
            // Url no longer works (e.g. live stream ended)
            getMainController().onPlayEnd();
            return;
        }

        if (waitForInternet(error)) {
            return;
        }

        if (applySabrReloadPlayerAction(error)) {
            return;
        }

        if (applySabrBackoffAction(error)) {
            return;
        }

        applyEngineErrorAction(type, rendererIndex, error);
    }

    /**
     * SABR server sent ReloadPlayerResponse. It won't send any media until the player response is re-fetched with the token.
     */
    private boolean applySabrReloadPlayerAction(Throwable error) {
        SabrReloadPlayerError reloadError = null;
        Video video = getVideo();

        Throwable cause = error.getCause();
        if (cause instanceof SabrReloadPlayerError) {
            reloadError = (SabrReloadPlayerError) cause;
        }

        if (reloadError == null || video == null) {
            return false;
        }

        if (!Helpers.equals(video.videoId, mSabrErrorFixVideoId)) {
            mSabrErrorFixVideoId = video.videoId;
            mSabrErrorFixAttempts = 0;
        }

        // Reload doesn't help. Fallback to the common error handling (switch the client).
        if (++mSabrErrorFixAttempts > MAX_SABR_ERROR_FIX_ATTEMPTS) {
            return false;
        }

        showSabrStatus(reloadError);

        YouTubeServiceManager.instance().reloadPlayerResponse(video.videoId, reloadError.reloadPlaybackToken);
        mVideoLoaderController.reloadVideo();

        return true;
    }

    /**
     * The server told us to back off, honor it instead of re-requesting
     * immediately - otherwise we burn exactly the waiting period the server asked for.
     */
    private boolean applySabrBackoffAction(Throwable error) {
        SabrBackoffError backoffError = null;
        Video video = getVideo();

        Throwable cause = error.getCause();
        if (cause instanceof SabrBackoffError) {
            backoffError = (SabrBackoffError) cause;
        }

        if (backoffError == null || video == null) {
            return false;
        }

        if (!Helpers.equals(video.videoId, mSabrErrorFixVideoId)) {
            mSabrErrorFixVideoId = video.videoId;
            mSabrErrorFixAttempts = 0;
        }

        // Reload doesn't help. Fallback to the common error handling (switch the client).
        if (++mSabrErrorFixAttempts > MAX_SABR_ERROR_FIX_ATTEMPTS) {
            return false;
        }

        showSabrStatus(backoffError);

        // SABR may hang if the server issues a high backoffTime
        mVideoLoaderController.reloadVideo();

        return true;
    }

    /** YouNew: "Trying again... (1 of 3)" in the loading picture; the words of the server are in the log only. */
    private void showSabrStatus(Throwable error) {
        Log.e(TAG, "%s. Attempt: %s", error.getMessage(), mSabrErrorFixAttempts);
        LoadingStatus.set(getContext().getString(R.string.younew_loading_retry, mSabrErrorFixAttempts, MAX_SABR_ERROR_FIX_ATTEMPTS));
    }

    private void applyEngineErrorAction(int type, int rendererIndex, Throwable error) {
        boolean restartEngine = true;
        boolean showMessage = true;
        String errorContent = error != null ? error.getMessage() : null;
        String errorTitle = getErrorTitle(type, rendererIndex);
        String errorMessage = errorTitle + "\n" + errorContent;

        if (Helpers.startsWithAny(errorContent, "Unable to connect to")) {
            // No internet connection or WRONG DATE on the device
            // Recently this message starting to show for other unknown reasons
            if (!getPlayerTweaksData().isNetworkErrorFixingDisabled()) {
                switchNextEngine();
            }
        } else if (error instanceof OutOfMemoryError || (error != null && error.getCause() instanceof OutOfMemoryError)) {
            if (getPlayerTweaksData().getPlayerDataSource() == PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP) {
                // OkHttp has memory leak problems
                enableFasterDataSource();
            } else if (getPlayerData().getVideoBufferType() == PlayerData.BUFFER_HIGH || getPlayerData().getVideoBufferType() == PlayerData.BUFFER_HIGHEST) {
                getPlayerData().setVideoBufferType(PlayerData.BUFFER_MEDIUM);
            } else {
                lowerVideoQuality(); // NOTE: restart engine required
            }
        } else if (Helpers.containsAny(errorContent, "Exception in CronetUrlRequest") && !getPlayerTweaksData().isNetworkErrorFixingDisabled()) {
            if (getVideo() != null && !getVideo().isLive) { // Finished live stream may provoke errors in Cronet
                getPlayerTweaksData().setTempPlayerDataSource(PlayerTweaksData.PLAYER_DATA_SOURCE_DEFAULT);
            } else {
                restartEngine = false;
            }
        } else if (type == PlayerEventListener.ERROR_TYPE_SOURCE && rendererIndex == PlayerEventListener.RENDERER_INDEX_UNKNOWN) {
            // NOTE: Starts with any (url deciphered incorrectly)
            // "Response code: 403" (poToken error, forbidden)
            // "Response code: 404" (not sure whether below helps)
            // "Response code: 503" (not sure whether below helps)
            // "Response code: 400" (not sure whether below helps)
            // "Response code: 429" (subtitle error, too many requests)
            // "Response code: 500" (subtitle error, generic server error)

            // NOTE: Fixing too many requests or network issues
            // NOTE: All these errors have unknown renderer (-1)
            // "Unable to connect to", "Invalid NAL length", "Response code: 421",
            // "Response code: 404", "Response code: 429", "Invalid integer size",
            // "Unexpected ArrayIndexOutOfBoundsException", "Unexpected IndexOutOfBoundsException"

            restartEngine = false;
            showMessage = false;

            boolean isGeneralError = Helpers.startsWithAny(errorContent, "Response code: 429", "Response code: 500");
            if (isGeneralError && isSubtitlesEnabled()) {
                disableSubtitles(); // Response code: 429
            } else if (isGeneralError && getPlayerTweaksData().isHighBitrateFormatsEnabled()) {
                getPlayerTweaksData().setHighBitrateFormatsEnabled(false); // Response code: 429
            } else if (!mBufferingDetector.isPlayable()) { // Response code: 403
                // The stream fails instantly if nParam isn't correct.
                // Note, nParam generation strictly tied to the client but some reported that OkHttp could help.
                YouTubeServiceManager.instance().switchNextClientNow();
                showMessage = true;
            } else {
                YouTubeServiceManager.instance().switchNextClient(); // Response code: 403
            }
        } else if (type == PlayerEventListener.ERROR_TYPE_RENDERER && rendererIndex == PlayerEventListener.RENDERER_INDEX_SUBTITLE) {
            // "Response code: 429" (subtitle error)
            // "Response code: 500" (subtitle error)
            disableSubtitles();
            restartEngine = false;
        } else if (type == PlayerEventListener.ERROR_TYPE_RENDERER && rendererIndex == PlayerEventListener.RENDERER_INDEX_VIDEO) {
            getPlayerData().setTempVideoFormat(FormatItem.VIDEO_FHD_AVC_30);
            if (getPlayerTweaksData().isSWDecoderForced()) {
                getPlayerTweaksData().setSWDecoderForced(false);
            } else {
                restartEngine = false;
            }
        } else if (type == PlayerEventListener.ERROR_TYPE_RENDERER && rendererIndex == PlayerEventListener.RENDERER_INDEX_AUDIO) {
            getPlayerData().setFormat(FormatItem.AUDIO_HQ_MP4A);
            restartEngine = false;
        } else if (type == PlayerEventListener.ERROR_TYPE_UNEXPECTED) {
            if (error instanceof NullPointerException) {
                // SABR extractor throws NPE on subtitle error
                // NOTE: the engine should be restarted
                disableSubtitles();
            } else if (Helpers.startsWithAny(errorContent,
                    "Buffer too small", "Invalid to call at Released state; only valid in executing state")) {
                // IllegalStateException: Buffer too small (5242880 < 7208383)
                // NOTE: The bug. Avoid calling reloadVideo() after lowering the quality.
                // This will change current format to 'Disabled'. Do restartEngine() instead.
                lowerVideoQuality(); // NOTE: restart engine required
            }
        }

        // YouNew: hidden (a technical text for the user) - a message and the title of the video with errorMessage.
        // The loading picture says "Trying again... (2 of 8)", and after the last try the player says that it gave up.
        if (showMessage) {
            Log.e(TAG, errorMessage);
        }

        if (restartEngine) {
            restartEngineLimited();
        } else {
            // Need at least to reload the video because the player becomes idle after error
            reloadVideoLimited();
        }
    }

    @SuppressLint("StringFormatMatches")
    private String getErrorTitle(int type, int rendererIndex) {
        String errorTitle;
        int msgResId;

        switch (type) {
            // Some ciphered data could be outdated.
            // Might happen when the app wasn't used quite a long time.
            case PlayerEventListener.ERROR_TYPE_SOURCE:
                switch (rendererIndex) {
                    case PlayerEventListener.RENDERER_INDEX_VIDEO:
                        msgResId = R.string.msg_player_error_video_source;
                        break;
                    case PlayerEventListener.RENDERER_INDEX_AUDIO:
                        msgResId = R.string.msg_player_error_audio_source;
                        break;
                    case PlayerEventListener.RENDERER_INDEX_SUBTITLE:
                        msgResId = R.string.msg_player_error_subtitle_source;
                        break;
                    default:
                        msgResId = R.string.unknown_source_error;
                }
                errorTitle = getContext().getString(msgResId);
                break;
            case PlayerEventListener.ERROR_TYPE_RENDERER:
                switch (rendererIndex) {
                    case PlayerEventListener.RENDERER_INDEX_VIDEO:
                        msgResId = R.string.msg_player_error_video_renderer;
                        break;
                    case PlayerEventListener.RENDERER_INDEX_AUDIO:
                        msgResId = R.string.msg_player_error_audio_renderer;
                        break;
                    case PlayerEventListener.RENDERER_INDEX_SUBTITLE:
                        msgResId = R.string.msg_player_error_subtitle_renderer;
                        break;
                    default:
                        msgResId = R.string.unknown_renderer_error;
                }
                errorTitle = getContext().getString(msgResId);
                break;
            case PlayerEventListener.ERROR_TYPE_UNEXPECTED:
                errorTitle = getContext().getString(R.string.player_unexpected_error);
                break;
            default:
                errorTitle = getContext().getString(R.string.msg_player_error, type);
                break;
        }

        return errorTitle;
    }

    public void runFormatErrorAction(Throwable error) {
        if (getPlayer() == null) {
            return;
        }

        if (isEmbedPlayer()) {
            getPlayer().finish();
            return;
        }

        String message = error.getMessage();
        String className = error.getClass().getSimpleName();
        String fullMsg = String.format("loadFormatInfo error: %s: %s", className, Utils.getStackTraceAsString(error));
        Log.e(TAG, fullMsg);

        // YouNew: hidden (a technical text for the user) - a message and the title of the video with fullMsg
        if (waitForInternet(error)) {
            return;
        }

        if (Utils.fixRetrofitErrors(getContext(), error)) {
            return;
        }

        if (Helpers.containsAny(message, "Unexpected token", "Syntax error", "invalid argument") || // temporal fix
                Helpers.equalsAny(className, "PoTokenException", "BadWebViewException")) {
            YouTubeServiceManager.instance().switchNextClient();
            reloadVideoLimited();
        } else if (Helpers.containsAny(message, "is not defined")) {
            YouTubeServiceManager.instance().invalidateCache();
            reloadVideoLimited();
        } else {
            Log.e(TAG, "Probably no internet connection");
            reloadVideoLimited();
        }
    }

    /**
     * Bad idea. Faster source is different among devices
     */
    private void enableFasterDataSource() {
        if (isFasterDataSourceEnabled()) {
            return;
        }

        getPlayerTweaksData().setTempPlayerDataSource(Utils.getFasterDataSource());
    }

    /**
     * Bad idea. Faster source is different among devices
     */
    private boolean isFasterDataSourceEnabled() {
        int fasterDataSource = Utils.getFasterDataSource();
        return getPlayerTweaksData().getPlayerDataSource() == fasterDataSource;
    }

    private void switchNextEngine() {
        getPlayerTweaksData().setTempPlayerDataSource(getNextEngine());
    }

    private int getNextEngine() {
        int currentEngine = getPlayerTweaksData().getPlayerDataSource();
        Integer[] engineList = Utils.skipCronet() ?
                new Integer[] { PlayerTweaksData.PLAYER_DATA_SOURCE_DEFAULT, PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP } :
                new Integer[] { PlayerTweaksData.PLAYER_DATA_SOURCE_CRONET, PlayerTweaksData.PLAYER_DATA_SOURCE_DEFAULT, PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP };
        return Helpers.getNextValue(engineList, currentEngine);
    }

    private boolean isSubtitlesEnabled() {
        return getPlayer() != null && !FormatItem.SUBTITLE_NONE.equals(getPlayer().getSubtitleFormat());
    }

    private void disableSubtitles() {
        getPlayerData().setSubtitlesPerChannelEnabled(false); // Important!
        getPlayerData().setFormat(FormatItem.SUBTITLE_NONE);
    }

    private boolean isStreamEnded() {
        if (getPlayer() == null || getVideo() == null) {
            return false;
        }

        return getVideo().isLiveEnd && getPlayer().getDurationMs() > 0
                && getPlayer().getDurationMs() - getPlayer().getPositionMs() < STREAM_END_THRESHOLD_MS;
    }

    private boolean isOfflineVideo() {
        if (getPlayer() == null || getVideo() == null) {
            return false;
        }

        return !getVideo().isLive && !getVideo().isLiveEnd;
    }

    /**
     * NOTE: The bug. Avoid calling reloadVideo() after lowering the quality.<br/>
     * This will change current format to 'Disabled'. Do reloadEngine() instead.
     */
    private void lowerVideoQuality() {
        if (getPlayer() == null) {
            return;
        }

        List<FormatItem> videoFormats = getPlayer().getVideoFormats();

        if (videoFormats == null) {
            return;
        }

        FormatItem videoFormat = getPlayer().getVideoFormat();

        // Limit by 720p
        if (Math.max(videoFormat.getWidth(), videoFormat.getHeight()) <= 1280) {
            return;
        }

        int idx = videoFormats.indexOf(videoFormat);
        int nextIdx = idx + 1;

        if (videoFormats.size() > nextIdx) {
            FormatItem formatItem = videoFormats.get(nextIdx);
            // This helps to persist the format between engine restart
            getPlayerData().setTempVideoFormat(formatItem);
        }
    }
}
