package com.liskovsoft.youtubeapi.app;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.youtubeapi.app.models.AppInfo;
import com.liskovsoft.youtubeapi.app.models.ClientData;
import com.liskovsoft.youtubeapi.app.models.cached.AppInfoCached;
import com.liskovsoft.youtubeapi.app.models.cached.ClientDataCached;
import com.liskovsoft.youtubeapi.app.playerdata.PlayerDataExtractor;
import com.liskovsoft.youtubeapi.app.playerdata.TclPlayerDataExtractor;
import com.liskovsoft.youtubeapi.app.playerdata.TclPlayerStore;
import com.liskovsoft.youtubeapi.common.helpers.AppClient;
import com.liskovsoft.youtubeapi.common.helpers.AppConstants;

class AppServiceCoreCached extends AppServiceCore {
    private static final String TAG = AppServiceCoreCached.class.getSimpleName();
    private static final long CACHE_REFRESH_PERIOD_MS = 10 * 60 * 60 * 1_000; // check updated core files every 10 hours
    private AppInfoCached mAppInfo;
    private ClientDataCached mClientData;
    private PlayerDataExtractor mWebPlayerDataExtractor;
    private PlayerDataExtractor mTclPlayerDataExtractor;
    private long mAppInfoUpdateTimeMs;
    private final Object mAppInfoSync = new Object();
    private final Object mPlayerSync = new Object();
    private final Object mClientDataSync = new Object();
    private AppClient mRecentClient;
    /** YouNew: the new TV player that a ready one stands in for (see TclPlayerStore), until the app's data is loaded again. */
    private volatile String mReplacedPlayerUrl;
    /** YouNew: a video failed while a player stood in: from then on only the current one. */
    private volatile boolean mIsStandInFailed;

    @Override
    public AppInfo getAppInfo(String userAgent) {
        synchronized (mAppInfoSync) {
            return getAppInfoSync(userAgent);
        }
    }

    private AppInfo getAppInfoSync(String userAgent) {
        if (mAppInfo != null && System.currentTimeMillis() - mAppInfoUpdateTimeMs < CACHE_REFRESH_PERIOD_MS) {
            return mAppInfo;
        }

        Log.d(TAG, "updateAppInfoData");

        AppInfo appInfo = super.getAppInfo(userAgent);

        mAppInfo = AppInfoCached.from(appInfo);
        mAppInfoUpdateTimeMs = System.currentTimeMillis();
        mReplacedPlayerUrl = null; // the new player is mostly ready by now

        return mAppInfo;
    }

    @Override
    public PlayerDataExtractor getPlayerDataExtractor(String playerUrl) {
        return getPlayerDataExtractorSync(null, playerUrl);
    }

    @Override
    public PlayerDataExtractor getPlayerDataExtractor(@Nullable AppClient client) {
        return getPlayerDataExtractorSync(client, getPlayerUrl());
    }

    @Override
    public PlayerDataExtractor getPlayerDataExtractor(@Nullable AppClient client, String playerUrl) {
        return getPlayerDataExtractorSync(client, playerUrl);
    }

    private PlayerDataExtractor getPlayerDataExtractorSync(@Nullable AppClient client, String playerUrl) {
        synchronized (mPlayerSync) {
            return firstValidExtractor(
                    client,
                    playerUrl,
                    check(getData().getAppInfo()) ? getData().getAppInfo().getPlayerUrl() : null,
                    AppConstants.playerUrls.get(0)
            );
        }
    }

    @Override
    protected ClientData getClientData(String clientUrl) {
        synchronized (mClientDataSync) {
            return getClientDataSync(clientUrl);
        }
    }

    private ClientData getClientDataSync(String clientUrl) {
        if (mClientData != null && Helpers.equals(clientUrl, mClientData.getClientUrl())) {
            return mClientData;
        }

        ClientDataCached clientDataCached = getData().getClientData();

        if (clientDataCached != null && Helpers.equals(clientUrl, clientDataCached.getClientUrl())) {
            mClientData = clientDataCached;
            return mClientData;
        }

        Log.d(TAG, "updateClientData");

        ClientData clientData = super.getClientData(clientUrl);

        mClientData = ClientDataCached.from(clientUrl, clientData);

        if (check(mClientData)) {
            getData().setClientData(mClientData);
        }

        return mClientData;
    }

    @Override
    public void invalidateCache() {
        mAppInfo = null;
        if (mReplacedPlayerUrl != null) { // called after an error, or for another account
            mReplacedPlayerUrl = null;
            mIsStandInFailed = true;
        }
        // Don't reset Player's cache. It's too heavy to recreate often.
        // Better do it inside MediaServiceData after the update
    }

    @Override
    public boolean isPlayerCacheActual() {
        synchronized (mPlayerSync) {
            return mWebPlayerDataExtractor != null || mTclPlayerDataExtractor != null;
        }
    }

    private boolean check(AppInfoCached appInfo) {
        return appInfo != null && appInfo.validate();
    }

    private boolean check(ClientDataCached clientData) {
        return clientData != null && clientData.validate();
    }

    private String getFailedPlayerUrl() {
        return getData().getFailedAppInfo() != null ? getData().getFailedAppInfo().getPlayerUrl() : null;
    }

    private PlayerDataExtractor firstValidExtractor(@Nullable AppClient client, String... playerUrls) {
        if (client == null) {
            client = mRecentClient;
        } else {
            mRecentClient = client;
        }

        int idx = -1;
        final int MAIN = 0;
        final int DATA = 1;
        final int APP_CONST = 2;
        String actualTimestamp = null;
        PlayerDataExtractor playerDataExtractor = restoreExtractor(client);

        if (playerDataExtractor != null && Helpers.equalsAny(playerUrls[MAIN], playerDataExtractor.getPlayerUrl(), getFailedPlayerUrl())) {
            return playerDataExtractor;
        }

        PlayerDataExtractor standIn = isTcl(client) ? getStandIn(playerDataExtractor, playerUrls[MAIN]) : null;

        if (standIn != null) {
            return standIn;
        }

        for (String url : playerUrls) {
            idx++;
            if (url == null) {
                continue;
            }

            playerDataExtractor = super.getPlayerDataExtractor(client, url);
            persistExtractor(client, playerDataExtractor);

            if (playerDataExtractor.validate()) {
                switch (idx) {
                    case MAIN:
                        if (isTcl(client)) {
                            TclPlayerStore.INSTANCE.setSeen(TclPlayerDataExtractor.Companion.toTclUrl(url));
                        }
                        getData().setAppInfo(mAppInfo);
                        getData().setFailedAppInfo(null);
                        break;
                    case DATA:
                    case APP_CONST:
                        getData().setFailedAppInfo(mAppInfo);
                        getData().setAppInfo(null);
                        break;
                }

                if (actualTimestamp != null) {
                    playerDataExtractor.setSignatureTimestamp(actualTimestamp);
                }

                break;
            }

            // Try to fetch the actual timestamp for old players. Needed for history (tracking) and possibly more.
            // NOTE: the older player may not work on newer timestamp
            if (idx == MAIN) {
                actualTimestamp = playerDataExtractor.getSignatureTimestamp();
            }
        }

        return playerDataExtractor;
    }

    /**
     * YouNew: YouTube has a new TV player that isn't prepared yet: a ready one stands in for it, and the new one is prepared in the
     * background. The stand-in stays until the app's data is loaded again (the next start, some hours, an error), never for a part of
     * a video: what YouTube sends for one player is only decoded right by the same one.
     *
     * @param current the player in use, if any
     * @param newPlayerUrl the player that YouTube wants
     * @return null if the new player is ready, or nothing can stand in for it
     */
    @Nullable
    private PlayerDataExtractor getStandIn(@Nullable PlayerDataExtractor current, @Nullable String newPlayerUrl) {
        if (newPlayerUrl == null) {
            return null;
        }

        if (current != null && newPlayerUrl.equals(mReplacedPlayerUrl)) {
            return current;
        }

        String newUrl = TclPlayerDataExtractor.Companion.toTclUrl(newPlayerUrl);

        if (mIsStandInFailed || TclPlayerStore.INSTANCE.isReady(newUrl)) {
            return null;
        }

        String readyUrl = TclPlayerStore.INSTANCE.getStandIn();

        if (readyUrl == null) {
            return null;
        }

        PlayerDataExtractor standIn = new TclPlayerDataExtractor(readyUrl);

        if (!standIn.validate()) {
            return null;
        }

        Log.d(TAG, "The player %s stands in for the new one: %s", readyUrl, newUrl);
        mTclPlayerDataExtractor = standIn;
        mReplacedPlayerUrl = newPlayerUrl;
        TclPlayerStore.INSTANCE.prepareLater(newUrl);

        return standIn;
    }

    private PlayerDataExtractor restoreExtractor(@Nullable AppClient client) {
        return isTcl(client) ? mTclPlayerDataExtractor : mWebPlayerDataExtractor;
    }

    private void persistExtractor(@Nullable AppClient client, PlayerDataExtractor extractor) {
        if (isTcl(client)) {
            mTclPlayerDataExtractor = extractor;
        } else {
            mWebPlayerDataExtractor = extractor;
        }
    }
}
