package com.liskovsoft.smartyoutubetv2.common.exoplayer.other;

import androidx.annotation.Nullable;

import com.google.android.exoplayer2.source.sabr.manifest.SabrManifest;
import com.google.android.exoplayer2.source.sabr.manifest.SabrManifestParser;
import com.google.android.exoplayer2.source.sabr.manifest.SabrSession;
import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

/**
 * Gets a new session for the video that plays, when the server asks for one (e.g. after some hours of a long video). It's swapped in
 * while the player plays what it has loaded: the video goes on, where it was stopped and opened again before.
 */
public final class SabrSessionRefresher implements SabrManifest.SessionRefresher {
    private static final String TAG = SabrSessionRefresher.class.getSimpleName();
    private final String mVideoId;

    /** @param videoId the video that plays */
    public SabrSessionRefresher(String videoId) {
        mVideoId = videoId;
    }

    /** Called on the player's thread. The download is started from the main one, like all the others. */
    @Override
    public void refresh(@Nullable String reloadPlaybackToken, SabrManifest.SessionCallback callback) {
        Utils.post(() -> fetchFormatInfo(reloadPlaybackToken, callback));
    }

    /** Downloads the video's formats again, with the server's token: without it, the server only asks again. */
    private void fetchFormatInfo(@Nullable String reloadPlaybackToken, SabrManifest.SessionCallback callback) {
        Log.d(TAG, "Fetching the formats of %s again for a new session", mVideoId);
        ServiceManager service = YouTubeServiceManager.instance();
        service.reloadPlayerResponse(mVideoId, reloadPlaybackToken);
        RxHelper.execute(service.getMediaItemService().getFormatInfoObserve(mVideoId),
                formatInfo -> onFormatInfo(formatInfo, callback),
                error -> {
                    Log.e(TAG, "The formats of %s failed: %s", mVideoId, error.getMessage());
                    callback.onSession(null);
                });
    }

    /** Gives the player the new session, or none when the new formats can't be used the same way. */
    private void onFormatInfo(MediaItemFormatInfo formatInfo, SabrManifest.SessionCallback callback) {
        callback.onSession(!formatInfo.isUnplayable() && formatInfo.containsSabrFormats()
                ? SabrManifestParser.parseSession(formatInfo) : null);
    }
}
