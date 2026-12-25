package com.liskovsoft.smartyoutubetv2.common.exoplayer

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.text.TextUtils
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ext.cronet.CronetDataSourceFactory
import com.google.android.exoplayer2.ext.cronet.CronetEngineWrapper
import com.google.android.exoplayer2.ext.okhttp.OkHttpDataSourceFactory
import com.google.android.exoplayer2.extractor.DefaultExtractorsFactory
import com.google.android.exoplayer2.source.ExtractorMediaSource
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.dash.DashChunkSource
import com.google.android.exoplayer2.source.dash.DashMediaSource
import com.google.android.exoplayer2.source.dash.DefaultDashChunkSource
import com.google.android.exoplayer2.source.dash.manifest.DashManifest
import com.google.android.exoplayer2.source.dash.manifest.DashManifestParser
import com.google.android.exoplayer2.source.dash.manifest.DashManifestParser2
import com.google.android.exoplayer2.source.dash.manifest.Period
import com.google.android.exoplayer2.source.dash.manifest.ProgramInformation
import com.google.android.exoplayer2.source.dash.manifest.UtcTimingElement
import com.google.android.exoplayer2.source.hls.HlsMediaSource
import com.google.android.exoplayer2.source.sabr.DefaultSabrChunkSource
import com.google.android.exoplayer2.source.sabr.SabrChunkSource
import com.google.android.exoplayer2.source.sabr.SabrMediaSource
import com.google.android.exoplayer2.source.sabr.manifest.SabrManifest
import com.google.android.exoplayer2.source.sabr.manifest.SabrManifestParser
import com.google.android.exoplayer2.source.smoothstreaming.DefaultSsChunkSource
import com.google.android.exoplayer2.source.smoothstreaming.SsMediaSource
import com.google.android.exoplayer2.upstream.DataSource
import com.google.android.exoplayer2.upstream.DefaultBandwidthMeter
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory
import com.google.android.exoplayer2.upstream.DefaultHttpDataSourceFactory
import com.google.android.exoplayer2.upstream.HttpDataSource
import com.google.android.exoplayer2.util.Util
import com.liskovsoft.googlecommon.common.helpers.DefaultHeaders
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.sharedutils.cronet.CronetManager
import com.liskovsoft.sharedutils.helpers.FileHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.okhttp.OkHttpManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.errors.DashDefaultLoadErrorHandlingPolicy
import com.liskovsoft.smartyoutubetv2.common.exoplayer.errors.SabrDefaultLoadErrorHandlingPolicy
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.SabrSessionRefresher
import com.liskovsoft.smartyoutubetv2.common.exoplayer.errors.TrackErrorFixer
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

open class ExoMediaSourceFactory(private val mContext: Context) {
    private var mTrackErrorFixer: TrackErrorFixer? = null
    private var mMediaDataSourceFactory: DataSource.Factory? = null
    private var mSabrMediaDataSourceFactory: DataSource.Factory? = null

    open fun fromSabrFormatInfo(formatInfo: MediaItemFormatInfo?): MediaSource = buildSabrMediaSource(formatInfo)

    open fun fromDashFormatInfo(formatInfo: MediaItemFormatInfo?): MediaSource = buildDashMediaSource(formatInfo)

    open fun fromDashManifest(dashManifest: InputStream?): MediaSource = buildMPDMediaSource(DASH_MANIFEST_URI, dashManifest)

    open fun fromDashManifestUrl(dashManifestUrl: String?): MediaSource =
        buildMediaSource(Uri.parse(dashManifestUrl), DASH_MANIFEST_EXTENSION)

    open fun fromHlsPlaylist(hlsPlaylist: String?): MediaSource = buildMediaSource(Uri.parse(hlsPlaylist), HLS_PLAYLIST_EXTENSION)

    open fun fromUrlList(urlList: List<String>?): MediaSource {
        val list = urlList!!
        val mediaSources = Array(list.size) { i -> buildMediaSource(Uri.parse(list[i]), null) }

        //return mediaSources.length == 1 ? mediaSources[0] : new ConcatenatingMediaSource(mediaSources); // or playlist
        return mediaSources[0] // item with max resolution
    }

    /**
     * Returns a new DataSource factory.
     *
     * @param useBandwidthMeter Whether to set [BANDWIDTH_METER] as a listener to the new
     * DataSource factory.
     * @return A new DataSource factory.
     */
    private fun buildDataSourceFactory(useBandwidthMeter: Boolean): DataSource.Factory =
        buildDataSourceFactory(useBandwidthMeter, OkHttpManager.getReadTimeoutMs().toInt())

    private fun buildDataSourceFactory(useBandwidthMeter: Boolean, readTimeoutMs: Int): DataSource.Factory {
        val bandwidthMeter = if (useBandwidthMeter) BANDWIDTH_METER else null
        return DefaultDataSourceFactory(mContext, bandwidthMeter, buildHttpDataSourceFactory(useBandwidthMeter, readTimeoutMs))
    }

    /**
     * Returns a new HttpDataSource factory.
     *
     * @param useBandwidthMeter Whether to set [BANDWIDTH_METER] as a listener to the new
     * DataSource factory.
     * @return A new HttpDataSource factory.
     */
    private fun buildHttpDataSourceFactory(useBandwidthMeter: Boolean, readTimeoutMs: Int): HttpDataSource.Factory {
        val tweaksData = PlayerTweaksData.instance(mContext)
        val source = tweaksData.playerDataSource
        val bandwidthMeter = if (useBandwidthMeter) BANDWIDTH_METER else null
        return if (source == PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP) buildOkHttpDataSourceFactory(bandwidthMeter, readTimeoutMs)
        else if (source == PlayerTweaksData.PLAYER_DATA_SOURCE_CRONET && CronetManager.getEngine(mContext) != null) buildCronetDataSourceFactory(bandwidthMeter, readTimeoutMs)
        else buildDefaultHttpDataSourceFactory(bandwidthMeter, readTimeoutMs)
    }

    @Suppress("DEPRECATION")
    private fun buildMediaSource(uri: Uri, overrideExtension: String?): MediaSource {
        val type = if (TextUtils.isEmpty(overrideExtension)) Util.inferContentType(uri) else Util.inferContentType(".$overrideExtension")
        val fixer = mTrackErrorFixer
        when (type) {
            C.TYPE_SS -> {
                val ssSource = SsMediaSource.Factory(
                    getSsChunkSourceFactory(),
                    getMediaDataSourceFactory()
                )
                    .createMediaSource(uri)
                if (fixer != null) {
                    ssSource.addEventListener(Utils.sHandler, fixer)
                }
                return ssSource
            }
            C.TYPE_DASH -> {
                val dashSource = DashMediaSource.Factory(
                    getDashChunkSourceFactory(),
                    getMediaDataSourceFactory()
                )
                    .setManifestParser(LiveDashManifestParser()) // Don't make static! Need state reset for each live source.
                    .setLoadErrorHandlingPolicy(DashDefaultLoadErrorHandlingPolicy())
                    .createMediaSource(uri)
                if (fixer != null) {
                    dashSource.addEventListener(Utils.sHandler, fixer)
                }
                return dashSource
            }
            C.TYPE_HLS -> {
                val hlsSource = HlsMediaSource.Factory(getMediaDataSourceFactory()).createMediaSource(uri)
                if (fixer != null) {
                    hlsSource.addEventListener(Utils.sHandler, fixer)
                }
                return hlsSource
            }
            C.TYPE_OTHER -> {
                val extractorSource = ExtractorMediaSource.Factory(getMediaDataSourceFactory())
                    .setExtractorsFactory(DefaultExtractorsFactory())
                    .createMediaSource(uri)
                if (fixer != null) {
                    extractorSource.addEventListener(Utils.sHandler, fixer)
                }
                return extractorSource
            }
            else -> {
                throw IllegalStateException("Unsupported type: $type")
            }
        }
    }

    private fun buildSabrMediaSource(formatInfo: MediaItemFormatInfo?): MediaSource {
        val manifest = getSabrManifest(formatInfo)
        // The video goes on with a new session when the server wants one, instead of being stopped and opened again
        formatInfo?.videoId?.let { manifest.setSessionRefresher(SabrSessionRefresher(it)) }
        // Are you using FrameworkSampleSource or ExtractorSampleSource when you build your player?
        val sabrSource = SabrMediaSource.Factory(
            getSabrChunkSourceFactory(),
            null
        )
            .setLoadErrorHandlingPolicy(SabrDefaultLoadErrorHandlingPolicy())
            .createMediaSource(manifest)
        mTrackErrorFixer?.let { sabrSource.addEventListener(Utils.sHandler, it) }
        return sabrSource
    }

    private fun buildDashMediaSource(formatInfo: MediaItemFormatInfo?): MediaSource {
        // Are you using FrameworkSampleSource or ExtractorSampleSource when you build your player?
        val dashSource = DashMediaSource.Factory(
            getDashChunkSourceFactory(),
            null
        )
            .setLoadErrorHandlingPolicy(DashDefaultLoadErrorHandlingPolicy())
            .createMediaSource(getManifest(formatInfo))
        mTrackErrorFixer?.let { dashSource.addEventListener(Utils.sHandler, it) }
        return dashSource
    }

    private fun buildMPDMediaSource(uri: Uri, mpdContent: InputStream?): MediaSource {
        // Are you using FrameworkSampleSource or ExtractorSampleSource when you build your player?
        val dashSource = DashMediaSource.Factory(
            getDashChunkSourceFactory(),
            null
        )
            .setLoadErrorHandlingPolicy(DashDefaultLoadErrorHandlingPolicy())
            .createMediaSource(getManifest(uri, mpdContent))
        mTrackErrorFixer?.let { dashSource.addEventListener(Utils.sHandler, it) }
        return dashSource
    }

    @Suppress("unused")
    private fun buildMPDMediaSource(uri: Uri, mpdContent: String?): MediaSource? {
        if (mpdContent == null || mpdContent.isEmpty()) {
            Log.e(TAG, "Can't build media source. MpdContent is null or empty. $mpdContent")
            return null
        }

        // Are you using FrameworkSampleSource or ExtractorSampleSource when you build your player?
        val dashSource = DashMediaSource.Factory(
            DefaultDashChunkSource.Factory(getMediaDataSourceFactory()),
            null
        )
            .createMediaSource(getManifest(uri, mpdContent))
        mTrackErrorFixer?.let { dashSource.addEventListener(Utils.sHandler, it) }
        return dashSource
    }

    private fun getSabrManifest(formatInfo: MediaItemFormatInfo?): SabrManifest {
        val parser = SabrManifestParser()
        return parser.parse(formatInfo!!)
    }

    private fun getManifest(formatInfo: MediaItemFormatInfo?): DashManifest {
        val parser = DashManifestParser2()
        return parser.parse(formatInfo!!)
    }

    private fun getManifest(uri: Uri, mpdContent: InputStream?): DashManifest {
        val parser: DashManifestParser = StaticDashManifestParser()
        return try {
            parser.parse(uri, mpdContent)
        } catch (e: IOException) {
            throw IllegalStateException("Malformed mpd file:\n$mpdContent", e)
        }
    }

    private fun getManifest(uri: Uri, mpdContent: String): DashManifest {
        val parser: DashManifestParser = StaticDashManifestParser()
        return try {
            parser.parse(uri, FileHelpers.toStream(mpdContent))
        } catch (e: IOException) {
            throw IllegalStateException("Malformed mpd file:\n$mpdContent", e)
        }
    }

    /**
     * How long to wait for a connection. After some quick jumps a new connection may never be answered, while the next one is, at once.
     * With the app's usual 20 seconds, the video stood still for all of them.
     */
    private fun getConnectTimeoutMs(readTimeoutMs: Int, sabrTimeoutMs: Int): Int =
        if (readTimeoutMs == SABR_READ_TIMEOUT_MS) sabrTimeoutMs else OkHttpManager.getConnectTimeoutMs().toInt()

    /**
     * Use OkHttp for networking
     */
    private fun buildOkHttpDataSourceFactory(bandwidthMeter: DefaultBandwidthMeter?, readTimeoutMs: Int): HttpDataSource.Factory {
        var client = OkHttpManager.instance().client
        if (readTimeoutMs != client.readTimeoutMillis()) {
            client = client.newBuilder() // shares the connection pool
                .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
                .connectTimeout(getConnectTimeoutMs(readTimeoutMs, SABR_CONNECT_TIMEOUT_MS).toLong(), TimeUnit.MILLISECONDS)
                .build()
        }
        val dataSourceFactory = OkHttpDataSourceFactory(client, USER_AGENT, bandwidthMeter)
        addCommonHeaders(dataSourceFactory)
        return dataSourceFactory
    }

    private fun buildCronetDataSourceFactory(bandwidthMeter: DefaultBandwidthMeter?, readTimeoutMs: Int): HttpDataSource.Factory {
        val dataSourceFactory = CronetDataSourceFactory(
            CronetEngineWrapper(CronetManager.getEngine(mContext)),
            Executors.newSingleThreadExecutor(),
            null,
            bandwidthMeter,
            getConnectTimeoutMs(readTimeoutMs, SABR_CRONET_CONNECT_TIMEOUT_MS), // here it includes the wait for the answer
            readTimeoutMs,
            true,
            USER_AGENT)
        addCommonHeaders(dataSourceFactory)
        return dataSourceFactory
    }

    /**
     * Use built-in component for networking
     */
    private fun buildDefaultHttpDataSourceFactory(bandwidthMeter: DefaultBandwidthMeter?, readTimeoutMs: Int): HttpDataSource.Factory {
        val dataSourceFactory = DefaultHttpDataSourceFactory(
            USER_AGENT, bandwidthMeter, getConnectTimeoutMs(readTimeoutMs, SABR_CONNECT_TIMEOUT_MS),
            readTimeoutMs, true) // allowCrossProtocolRedirects = true

        addCommonHeaders(dataSourceFactory) // cause troubles for some users
        return dataSourceFactory
    }

    open fun setTrackErrorFixer(trackErrorFixer: TrackErrorFixer?) {
        mTrackErrorFixer = trackErrorFixer
    }

    open fun release() {
        mMediaDataSourceFactory = null
        mSabrMediaDataSourceFactory = null
    }

    private fun getSsChunkSourceFactory(): DefaultSsChunkSource.Factory = DefaultSsChunkSource.Factory(getMediaDataSourceFactory())

    private fun getSabrChunkSourceFactory(): SabrChunkSource.Factory =
        DefaultSabrChunkSource.Factory(getSabrMediaDataSourceFactory(), MAX_SEGMENTS_PER_LOAD)

    private fun getDashChunkSourceFactory(): DashChunkSource.Factory =
        DefaultDashChunkSource.Factory(getMediaDataSourceFactory(), MAX_SEGMENTS_PER_LOAD)

    /**
     * SABR answers within milliseconds when healthy. A media network that doesn't answer
     * (e.g. an ISP cache node hanging on cache misses) must fail fast, so the chunk source
     * switches to the alternate network before the buffer runs dry.
     */
    private fun getSabrMediaDataSourceFactory(): DataSource.Factory {
        return mSabrMediaDataSourceFactory ?: buildDataSourceFactory(USE_BANDWIDTH_METER, SABR_READ_TIMEOUT_MS)
            .also { mSabrMediaDataSourceFactory = it }
    }

    private fun getMediaDataSourceFactory(): DataSource.Factory {
        return mMediaDataSourceFactory ?: buildDataSourceFactory(USE_BANDWIDTH_METER).also { mMediaDataSourceFactory = it }
    }

    // EXO: 2.10 - 2.12 (the 2.13 variant, with a ServiceDescriptionElement parameter, is in the git history of the Java file)
    private class StaticDashManifestParser : DashManifestParser() {
        override fun buildMediaPresentationDescription(
            availabilityStartTime: Long,
            durationMs: Long,
            minBufferTimeMs: Long,
            dynamic: Boolean,
            minUpdateTimeMs: Long,
            timeShiftBufferDepthMs: Long,
            suggestedPresentationDelayMs: Long,
            publishTimeMs: Long,
            programInformation: ProgramInformation?,
            utcTiming: UtcTimingElement?,
            location: Uri?,
            periods: List<Period>?
        ): DashManifest {
            return DashManifest(
                availabilityStartTime,
                durationMs,
                minBufferTimeMs,
                false,
                minUpdateTimeMs,
                timeShiftBufferDepthMs,
                suggestedPresentationDelayMs,
                publishTimeMs,
                programInformation,
                utcTiming,
                location,
                periods)
        }
    }

    companion object {
        private val TAG = ExoMediaSourceFactory::class.java.simpleName
        //private static ExoMediaSourceFactory sInstance;
        private const val MAX_SEGMENTS_PER_LOAD = 1 // default - 1 (1-5)
        private const val SABR_READ_TIMEOUT_MS = 4_000
        private const val SABR_CONNECT_TIMEOUT_MS = 2_000
        private const val SABR_CRONET_CONNECT_TIMEOUT_MS = 5_000
        private val USER_AGENT: String = DefaultHeaders.APP_USER_AGENT
        @SuppressLint("StaticFieldLeak")
        private val BANDWIDTH_METER = DefaultBandwidthMeter()
        private val DASH_MANIFEST_URI: Uri = Uri.parse("https://example.com/test.mpd")
        private const val DASH_MANIFEST_EXTENSION = "mpd"
        private const val HLS_PLAYLIST_EXTENSION = "m3u8"
        private const val USE_BANDWIDTH_METER = false

        @Suppress("UNUSED_PARAMETER")
        private fun addCommonHeaders(dataSourceFactory: HttpDataSource.Factory) {
        // Doesn't work
        // Trying to fix 429 error (too many requests)
        //String authorization = RetrofitOkHttpHelper.getAuthHeaders().get("Authorization");
        //
        //if (authorization != null) {
        //    dataSourceFactory.getDefaultRequestProperties().set("Authorization", authorization);
        //}

        //HeaderManager headerManager = new HeaderManager(context);
        //HashMap<String, String> headers = headerManager.getHeaders();

        // NOTE: "Accept-Encoding" should not be set manually (gzip is added by default).

        //for (String header : headers.keySet()) {
        //    if (EXO_HEADERS.contains(header)) {
        //        dataSourceFactory.getDefaultRequestProperties().set(header, headers.get(header));
        //    }
        //}

        // Emulate browser request
        //dataSourceFactory.getDefaultRequestProperties().set("accept", "*/*");
        //dataSourceFactory.getDefaultRequestProperties().set("accept-encoding", "identity"); // Next won't work: gzip, deflate, br
        //dataSourceFactory.getDefaultRequestProperties().set("accept-language", "en-US,en;q=0.9");
        //dataSourceFactory.getDefaultRequestProperties().set("dnt", "1");
        //dataSourceFactory.getDefaultRequestProperties().set("origin", "https://www.youtube.com");
        //dataSourceFactory.getDefaultRequestProperties().set("referer", "https://www.youtube.com/");
        //dataSourceFactory.getDefaultRequestProperties().set("sec-fetch-dest", "empty");
        //dataSourceFactory.getDefaultRequestProperties().set("sec-fetch-mode", "cors");
        //dataSourceFactory.getDefaultRequestProperties().set("sec-fetch-site", "cross-site");

        // WARN: Compression won't work with legacy streams.
        // "Accept-Encoding" should not be set manually (gzip is added by default).
        // Otherwise you should do decompression yourself.
        // Source: https://stackoverflow.com/questions/18898959/httpurlconnection-not-decompressing-gzip/42346308#42346308
        //dataSourceFactory.getDefaultRequestProperties().set("Accept-Encoding", AppConstants.ACCEPT_ENCODING_DEFAULT);
        }
    }
}
