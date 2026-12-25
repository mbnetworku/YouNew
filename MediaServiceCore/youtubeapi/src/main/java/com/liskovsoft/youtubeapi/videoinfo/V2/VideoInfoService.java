package com.liskovsoft.youtubeapi.videoinfo.V2;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.youtubeapi.app.AppService;
import com.liskovsoft.youtubeapi.app.PoTokenGate;
import com.liskovsoft.youtubeapi.common.helpers.AppClient;
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper;
import com.liskovsoft.googlecommon.common.locale.LocaleManager;
import com.liskovsoft.youtubeapi.service.internal.MediaServiceData;
import com.liskovsoft.youtubeapi.innertube.initialresponse.InitialResponseService;
import com.liskovsoft.youtubeapi.videoinfo.VideoInfoServiceBase;
import com.liskovsoft.youtubeapi.videoinfo.models.CaptionTrack;
import com.liskovsoft.youtubeapi.videoinfo.models.TranslationLanguage;
import com.liskovsoft.youtubeapi.videoinfo.models.VideoInfo;
import com.liskovsoft.youtubeapi.videoinfo.models.VideoInfoHls;
import com.liskovsoft.youtubeapi.videoinfo.models.VideoInfoReel;

import java.util.List;

import retrofit2.Call;

public class VideoInfoService extends VideoInfoServiceBase {
    private static final String TAG = VideoInfoService.class.getSimpleName();
    private static final AppClient IOS_CLIENT = AppClient.VISIONOS;
    private static final AppClient TV_CLIENT = AppClient.TV_DOWNGRADED;
    private static final AppClient WEB_CLIENT = AppClient.WEB_EMBED;
    private static VideoInfoService sInstance;
    private final VideoInfoApi mVideoInfoApi;
    // TODO: TV clients are broken because of recently introduced '-tcl' player variant (different nParam and nSignature)
    private final static AppClient[] CLIENT_LIST = {
            AppClient.TV, // Supports auth. Fixes "please sign in" bug! (the best for Premium users)
            AppClient.VISIONOS, // no url formats
            AppClient.TV_DOWNGRADED, // works with old UAs like old Cobalt and old Xbox (non-tcl players)
            AppClient.WEB, // Fix video clip blocked in current location
            AppClient.WEB_EMBED, // Restricted (18+) videos (not working)
            //AppClient.ANDROID_REEL, // doesn't require pot and cipher (hangs on all engines)
            AppClient.WEB_SAFARI,
            AppClient.IOS,
            AppClient.GEO, // Fix video clip blocked in current location
            AppClient.MWEB, // single audio language
            //AppClient.TV_LEGACY,
            //AppClient.TV_EMBED, // single audio language
            AppClient.ANDROID_VR, // doesn't require pot and cipher (often hangs?)
            //AppClient.TV_SIMPLY, // hangs?
            //AppClient.ANDROID_SDK_LESS, // doesn't require pot (hangs on Cronet!)
    };
    @Nullable
    private AppClient mActualClient = null;
    @Nullable
    private AppClient mNextClient = null;
    private boolean mUseAuth;
    private List<TranslationLanguage> mCachedTranslationLanguages;
    private boolean mIsUnplayable;

    private VideoInfoService() {
        mVideoInfoApi = RetrofitHelper.create(VideoInfoApi.class);
    }

    public static VideoInfoService instance() {
        if (sInstance == null) {
            sInstance = new VideoInfoService();
        }

        return sInstance;
    }

    public VideoInfo getVideoInfo(String videoId, String clickTrackingParams) {
        if (videoId == null) {
            return null;
        }

        AppService.instance().resetClientPlaybackNonce(); // history fix: unique value per each video info

        mUseAuth = true;

        VideoInfo result = firstPlayable(videoId, clickTrackingParams);

        if (result == null) {
            Log.e(TAG, "Can't get video info. videoId: %s", videoId);
            return null;
        }

        applyFixesIfNeeded(result, videoId, clickTrackingParams);

        transformFormats(result);

        persistRecentTypeIfNeeded(result);

        mIsUnplayable = result.isUnplayable();

        return result;
    }

    public VideoInfo getAuthVideoInfo(String videoId, String clickTrackingParams) {
        if (videoId == null) {
            return null;
        }

        mUseAuth = true;

        // Only the TV client supports auth features
        return getVideoInfo(TV_CLIENT, videoId, clickTrackingParams);
    }

    private VideoInfo firstPlayable(String videoId, String clickTrackingParams) {
        VideoInfo result = firstInfoWith(videoId, clickTrackingParams, info -> !info.isUnplayable());

        if (Thread.currentThread().isInterrupted()) {
            return null; // abandoned: no second pass
        }

        return result != null ? result : firstInfoWith(videoId, clickTrackingParams, info -> info.getRegularFormats() != null);
    }

    private interface InfoTester {
        boolean test(VideoInfo info);
    }

    private VideoInfo firstInfoWith(String videoId, String clickTrackingParams, InfoTester infoTester) {
        final AppClient beginClient = getClient();
        AppClient nextClient = beginClient;

        do {
            // YouNew: the caller gave up (Rx disposal interrupts the thread, e.g. the user moved on from a prefetched
            // card): stop trying the other clients. The global lock of FormatInfoWrapper is held until we return.
            if (Thread.currentThread().isInterrupted()) {
                Log.d(TAG, "Video info request abandoned. videoId: %s", videoId);
                return null;
            }

            VideoInfo result = getVideoInfoWithRentFix(nextClient, videoId, clickTrackingParams);

            if (result != null && infoTester.test(result)) {
                return result;
            }

            nextClient = Helpers.getNextValue(CLIENT_LIST, nextClient);
        } while (nextClient != beginClient);

        return null;
    }

    public boolean switchNextClient(boolean force) {
        // Try to reset pot cache for the last video
        if (!force && !mIsUnplayable && mActualClient != null && PoTokenGate.resetCache(mActualClient)) {
            return false;
        }

        // And last, try to switch the client
        forgetWorkingClient(mActualClient);
        switchNextClientInt();
        return mNextClient == CLIENT_LIST[0];
    }

    public void switchNextSubtitle() {
        CaptionTrack.sFormat = Helpers.getNextValue(CaptionTrack.CaptionFormat.values(), CaptionTrack.sFormat);
    }

    public void resetClient() {
        resetClientInt();
        PoTokenGate.resetCache();
    }

    public AppClient getClient() {
        if (mNextClient != null) {
            return mNextClient;
        }

        // YouNew: when the first client gives "Response code: 403" the app switches to the next ones, which makes every
        // video (and every app start) slow. Start with the client that worked last time (for a day), not with the first.
        AppClient recalled = recallWorkingClient();
        return recalled != null ? recalled : CLIENT_LIST[0];
    }

    private static final String YOUNEW_PREFS = "younew_client";
    private static final String YOUNEW_KEY_CLIENT = "confirmed_client"; // a new name: the old one ("working_client") may hold a client that never played
    private static final String YOUNEW_KEY_TIME = "confirmed_client_time";
    private static final long YOUNEW_RECALL_MS = 24L * 60 * 60 * 1000;

    /** The client that worked after the first one failed, if that was less than a day ago. */
    @Nullable
    private static AppClient recallWorkingClient() {
        try {
            if (!GlobalPreferences.isInitialized()) {
                return null;
            }

            android.content.SharedPreferences prefs = GlobalPreferences.sInstance.getContext().getSharedPreferences(YOUNEW_PREFS, 0);
            String name = prefs.getString(YOUNEW_KEY_CLIENT, null);
            long time = prefs.getLong(YOUNEW_KEY_TIME, 0);

            if (name == null || System.currentTimeMillis() - time > YOUNEW_RECALL_MS) {
                return null;
            }

            for (AppClient client : CLIENT_LIST) {
                if (client.name().equals(name)) {
                    return client;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Recall client error: %s", e.getMessage());
        }

        return null;
    }

    private static final String YOUNEW_KEY_LANGUAGES = "languages";
    private static final String YOUNEW_KEY_LANGUAGES_TIME = "languages_time";
    private static final long YOUNEW_LANGUAGES_MS = 7L * 24 * 60 * 60 * 1000;

    /** YouNew: the languages subtitles can be translated to, from the last week. Their names are in the app's language. */
    @Nullable
    private static List<TranslationLanguage> loadLanguages() {
        try {
            if (!GlobalPreferences.isInitialized()) {
                return null;
            }

            android.content.SharedPreferences prefs = GlobalPreferences.sInstance.getContext().getSharedPreferences(YOUNEW_PREFS, 0);
            String text = prefs.getString(YOUNEW_KEY_LANGUAGES, null);
            long age = System.currentTimeMillis() - prefs.getLong(YOUNEW_KEY_LANGUAGES_TIME, 0);
            String[] lines = text != null ? text.split("\n") : new String[0];

            if (age < 0 || age > YOUNEW_LANGUAGES_MS || lines.length < 2 || !lines[0].equals(LocaleManager.instance().getLanguage())) {
                return null;
            }

            List<TranslationLanguage> result = new java.util.ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                String[] parts = lines[i].split("\t");
                if (parts.length == 2) {
                    result.add(TranslationLanguage.from(parts[0], parts[1]));
                }
            }
            return result;
        } catch (Exception e) {
            Log.e(TAG, "Load languages error: %s", e.getMessage());
        }

        return null;
    }

    /** YouNew: keeps the languages for the next start of the app. */
    private static void saveLanguages(List<TranslationLanguage> languages) {
        try {
            if (languages == null || languages.size() < 100 || !GlobalPreferences.isInitialized()) {
                return;
            }

            StringBuilder text = new StringBuilder(LocaleManager.instance().getLanguage());
            for (TranslationLanguage language : languages) {
                text.append("\n").append(language.getLanguageCode()).append("\t").append(language.getLanguageName());
            }
            GlobalPreferences.sInstance.getContext().getSharedPreferences(YOUNEW_PREFS, 0).edit()
                    .putString(YOUNEW_KEY_LANGUAGES, text.toString())
                    .putLong(YOUNEW_KEY_LANGUAGES_TIME, System.currentTimeMillis())
                    .apply();
        } catch (Exception e) {
            Log.e(TAG, "Save languages error: %s", e.getMessage());
        }
    }

    private static void rememberWorkingClient(AppClient client) {
        try {
            if (client == null || !GlobalPreferences.isInitialized()) {
                return;
            }

            GlobalPreferences.sInstance.getContext().getSharedPreferences(YOUNEW_PREFS, 0).edit()
                    .putString(YOUNEW_KEY_CLIENT, client.name())
                    .putLong(YOUNEW_KEY_TIME, System.currentTimeMillis())
                    .apply();
        } catch (Exception e) {
            Log.e(TAG, "Remember client error: %s", e.getMessage());
        }
    }

    private void switchNextClientInt() {
        mNextClient = Helpers.getNextValue(CLIENT_LIST, mActualClient);
    }

    private VideoInfo getVideoInfoWithRentFix(AppClient client, String videoId, String clickTrackingParams) {
        VideoInfo result = getVideoInfo(client, videoId, clickTrackingParams);

        if (result != null && result.isRent()) {
            Log.e(TAG, "Found rent content. Show trailer instead...");
            result = getVideoInfo(client, result.getTrailerVideoId(), clickTrackingParams);
        }

        return result;
    }

    private VideoInfo getVideoInfo(AppClient client, String videoId, String clickTrackingParams) {
        VideoInfo result;

        if (client == AppClient.INITIAL) {
            result = InitialResponseService.getVideoInfo(videoId, client.isAuthSupported() && mUseAuth);
        } else {
            String videoInfoQuery = VideoInfoApiHelper.getVideoInfoQuery(client, videoId, clickTrackingParams);
            result = getVideoInfo(client, videoInfoQuery);
        }

        if (result != null) {
            result.setClient(client);
        }

        return result;
    }

    private VideoInfo getVideoInfo(AppClient client, String videoInfoQuery) {
        boolean auth = client.isAuthSupported() && mUseAuth;

        if (client.isReelClient()) {
            Call<VideoInfoReel> wrapper = mVideoInfoApi.getVideoInfoReel(videoInfoQuery, mAppService.getVisitorData(),
                    client.getUserAgent(), client.getInnerTubeName(), client.getClientVersion());
            return getVideoInfoReel(wrapper, auth);
        }

        Call<VideoInfo> wrapper = mVideoInfoApi.getVideoInfo(videoInfoQuery, mAppService.getVisitorData(),
                client.getUserAgent(), client.getInnerTubeName(), client.getClientVersion());
        return getVideoInfo(wrapper, auth);
    }

    private @Nullable VideoInfo getVideoInfo(Call<VideoInfo> wrapper, boolean auth) {
        VideoInfo videoInfo = RetrofitHelper.get(wrapper, auth);

        if (videoInfo == null) {
            return null;
        }

        videoInfo.setAuth(auth);

        return videoInfo;
    }

    private @Nullable VideoInfo getVideoInfoReel(Call<VideoInfoReel> wrapper, boolean auth) {
        VideoInfoReel videoInfo = RetrofitHelper.get(wrapper, auth);

        if (videoInfo == null || videoInfo.getVideoInfo() == null) {
            return null;
        }

        videoInfo.getVideoInfo().setAuth(auth);

        return videoInfo.getVideoInfo();
    }

    private VideoInfoHls getVideoInfoIOSHls(String videoId, String clickTrackingParams) {
        String videoInfoQuery = VideoInfoApiHelper.getVideoInfoQuery(IOS_CLIENT, videoId, clickTrackingParams);
        return getVideoInfoHls(IOS_CLIENT, videoInfoQuery);
    }

    private VideoInfoHls getVideoInfoHls(AppClient client, String videoInfoQuery) {
        Call<VideoInfoHls> wrapper = mVideoInfoApi.getVideoInfoHls(videoInfoQuery, mAppService.getVisitorData(),
                client.getUserAgent(), client.getInnerTubeName(), client.getClientVersion());

        return RetrofitHelper.get(wrapper, client.isAuthSupported() && mUseAuth);
    }

    /** YouNew: clients asked, in this order, for the HLS address of a live stream. */
    private static final AppClient[] LIVE_HLS_CLIENTS = {
            AppClient.VISIONOS, AppClient.IOS, AppClient.WEB_SAFARI, AppClient.ANDROID_VR
    };

    /**
     * YouNew: a live stream often arrives with SABR data only (no HLS and no DASH address). The player can't play live
     * SABR, so it stayed empty and tried again every 30 seconds. Other clients still give an HLS address: ask them.
     */
    private void addLiveStreamUrlIfNeeded(VideoInfo result, String videoId, String clickTrackingParams) {
        if (!result.isLive() || result.getHlsManifestUrl() != null || result.getDashManifestUrl() != null) {
            return;
        }

        for (AppClient client : LIVE_HLS_CLIENTS) {
            if (Thread.currentThread().isInterrupted()) {
                return; // the user moved on to another video
            }

            try {
                VideoInfoHls info = getVideoInfoHls(client, VideoInfoApiHelper.getVideoInfoQuery(client, videoId, clickTrackingParams));

                if (info != null && info.getHlsManifestUrl() != null) {
                    result.setHlsManifestUrl(info.getHlsManifestUrl());
                    return;
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "Live address error (%s): %s", client.name(), e.getMessage());
            }
        }

        Log.e(TAG, "No live address found. videoId: %s", videoId);
    }

    private void applyFixesIfNeeded(VideoInfo result, String videoId, String clickTrackingParams) {
        if (result == null || result.isUnplayable()) {
            return;
        }

        boolean oldUseAuth = mUseAuth;

        addLiveStreamUrlIfNeeded(result, videoId, clickTrackingParams);

        if (shouldObtainExtendedFormats(result) || result.isStoryboardBroken()) {
            Log.d(TAG, "Enable high bitrate formats...");
            mUseAuth = false;
            VideoInfoHls videoInfoHls = getVideoInfoIOSHls(videoId, clickTrackingParams);
            if (videoInfoHls != null && shouldObtainExtendedFormats(result)) {
                result.setHlsManifestUrl(videoInfoHls.getHlsManifestUrl());
            }
            if (videoInfoHls != null && result.isStoryboardBroken()) {
                result.setStoryboardSpec(videoInfoHls.getStoryboardSpec());
            }
        }

        // TV and others has a limited number of auto generated subtitles
        if (needMoreSubtitles(result)) {
            Log.d(TAG, "Enable full list of auto generated subtitles...");

            if (mCachedTranslationLanguages == null) {
                mCachedTranslationLanguages = loadLanguages(); // saves a request of about 0.8 s for the first video
            }

            if (mCachedTranslationLanguages == null || mCachedTranslationLanguages.size() < 100) {
                mUseAuth = false;
                VideoInfo webInfo = null;
                try {
                    webInfo = getVideoInfo(AppClient.WEB_DUMMY, videoId, clickTrackingParams);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (webInfo != null) {
                    mCachedTranslationLanguages = webInfo.getTranslationLanguages();
                    saveLanguages(mCachedTranslationLanguages);
                }
            }

            if (mCachedTranslationLanguages != null) {
                result.setTranslationLanguages(mCachedTranslationLanguages);
            }
        }

        mUseAuth = oldUseAuth;
    }

    private void resetClientInt() {
        mNextClient = null;
        mActualClient = CLIENT_LIST[0];
        persistClient();
    }

    private void persistClient() {
        if (!GlobalPreferences.isInitialized()) {
            return;
        }

        getData().setClientType(mActualClient != null ? mActualClient.ordinal() : -1);
    }

    private void persistRecentTypeIfNeeded(VideoInfo videoInfo) {
        if (videoInfo == null || videoInfo.isUnplayable()) {
            return;
        }

        // YouNew: the client isn't remembered here any more, only once the video really played (see confirmWorkingClient).
        AppClient client = videoInfo.getClient();

        if (client == mActualClient) {
            return;
        }

        mActualClient = client;
        persistClient();
    }

    /**
     * YouNew: called once a video has really been playing for a while. A client other than the first one was needed (the player
     * switched after an error, or one is remembered already): remember it, so the next video and the next app start begin with
     * it, and keep the memory fresh while it works. Before, this happened as soon as the video's details came: a client whose
     * video never started was remembered for a day too, and every video began with it.
     * A single video that the first client cannot play (no switch) isn't remembered: the first client is the only one with the
     * signed-in features.
     */
    public void confirmWorkingClient() {
        AppClient client = mActualClient;

        if (client != null && client != CLIENT_LIST[0] && (mNextClient != null || recallWorkingClient() != null)) {
            refreshWorkingClient(client);
        }
    }

    /** YouNew: the client failed: the next app start doesn't begin with it. */
    private static void forgetWorkingClient(@Nullable AppClient client) {
        if (client == null || recallWorkingClient() != client) {
            return;
        }

        GlobalPreferences.sInstance.getContext().getSharedPreferences(YOUNEW_PREFS, 0).edit()
                .remove(YOUNEW_KEY_CLIENT)
                .remove(YOUNEW_KEY_TIME)
                .apply();
    }

    private static long sLastRememberMs;

    /** Writes the memory at most once an hour while the same client keeps working. */
    private static void refreshWorkingClient(AppClient client) {
        long now = System.currentTimeMillis();
        AppClient recalled = recallWorkingClient();

        if (recalled == client && now - sLastRememberMs < 60L * 60 * 1000) {
            return;
        }

        sLastRememberMs = now;
        rememberWorkingClient(client);
    }

    private static boolean shouldObtainExtendedFormats(VideoInfo result) {
        return getData().isFormatEnabled(MediaServiceData.FORMATS_EXTENDED_HLS) && result.isExtendedHlsFormatsBroken();
    }

    private static boolean shouldUnlockMoreSubtitles(VideoInfo videoInfo) {
        return videoInfo != null && videoInfo.hasSubtitles() && getData().isMoreSubtitlesUnlocked();
    }

    private static boolean needMoreSubtitles(VideoInfo videoInfo) {
        return videoInfo != null && videoInfo.hasSubtitles() && (videoInfo.getTranslationLanguages() == null || videoInfo.getTranslationLanguages().size() < 100);
    }

    private static boolean isAuthSupported(AppClient client) {
        return client != null && client.isAuthSupported();
    }
}
