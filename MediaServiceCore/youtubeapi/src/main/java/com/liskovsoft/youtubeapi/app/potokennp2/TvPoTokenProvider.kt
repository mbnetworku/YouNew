package com.liskovsoft.youtubeapi.app.potokennp2

import com.liskovsoft.googlecommon.common.helpers.DefaultHeaders
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.app.AppService
import com.liskovsoft.youtubeapi.app.potokennp2.core.BadWebViewException
import com.liskovsoft.youtubeapi.app.potokennp2.core.PoTokenException
import com.liskovsoft.youtubeapi.app.potokennp2.core.PoTokenGenerator
import com.liskovsoft.youtubeapi.app.potokennp2.core.PoTokenResult
import com.liskovsoft.youtubeapi.app.potokennp2.generators.TvPoTokenWebView4
import com.liskovsoft.youtubeapi.app.potokennp2.misc.runOnMainThreadSync
import com.liskovsoft.youtubeapi.common.helpers.AppClient

/**
 * The living room (TV) client has its own BotGuard request key and challenge (tv_config).
 * Its poToken is a session one: it is bound to the living room token id (the /tv page)
 * and not to the video id.
 */
internal object TvPoTokenProvider {
    private val TAG = TvPoTokenProvider::class.simpleName
    private val lock = Any()
    private const val FORCE_ATT_CHALLENGE = true
    /** The length of a token whose BotGuard run was trusted. A longer one plays about a minute of a video, then nothing. */
    private const val MAX_TRUSTED_POT_LENGTH = 120
    /** Each try takes a second or two, so not many. */
    private const val MAX_MINT_ATTEMPTS = 3
    /** How long the page may take for one step in the first try. Twice as long in each next one: the box may just be slow. */
    private const val STEP_WAIT_MS = 3_000L
    private var generator: PoTokenGenerator? = null
    private var result: PoTokenResult? = null
    @Volatile
    private var expirationMs: Long = -1

    /**
     * The id that should be passed to the player request: tvAppInfo.livingRoomPoTokenId
     */
    var livingRoomPoTokenId: String? = null
        private set

    fun isPotExpired(): Boolean = System.currentTimeMillis() > expirationMs

    fun getPoToken(): PoTokenResult? {
        if (!WebPoTokenProvider.isWebViewSupported()) {
            return null
        }

        return try {
            synchronized(lock) { getPoTokenSync() }
        } catch (e: Exception) {
            Log.e(TAG, "Could not obtain TV poToken", e)
            reset()
            null
        }
    }

    /** Clears all state, including the generator and cached tokens. The next call regenerates everything. */
    fun reset() {
        synchronized(lock) {
            result = null
            livingRoomPoTokenId = null
            expirationMs = -1
            release()
        }
    }

    /** Frees the generator to reduce memory. Cached values are kept; the generator is recreated on demand. */
    fun release() {
        synchronized(lock) {
            val old = generator
            generator = null
            old?.let { runOnMainThreadSync(3) { it.close() } }
        }
    }

    private fun getPoTokenSync(): PoTokenResult? {
        // The token stays good without its generator (see mintTrusted)
        result?.let { if (!isPotExpired()) return it }

        val tvConfig = AppService.instance().tvConfig
        val requestKey = tvConfig?.challengeRequestKey
        // May be absent (e.g. with the Cobalt user agent). Then the program is taken from /att/get.
        val challenge = if (FORCE_ATT_CHALLENGE) null else tvConfig?.challenge

        if (requestKey == null) {
            Log.e(TAG, "tv_config doesn't contain the BotGuard request key")
            return null
        }

        if (challenge == null) {
            Log.w(TAG, "tv_config doesn't contain the BotGuard challenge. Using /att/get")
        }

        // The id and the visitor data should come from the same /tv page
        val appInfo = AppService.instance().getAppInfo(DefaultHeaders.APP_USER_AGENT)
        val livingRoomId = appInfo?.livingRoomPoTokenId
        val visitorData = appInfo?.visitorData

        if (livingRoomId == null || visitorData == null) {
            Log.e(TAG, "The /tv page doesn't contain the living room token id or the visitor data")
            return null
        }

        reset()

        val (sessionPot, potExpirationMs) = mintTrusted(requestKey, challenge, livingRoomId)

        // Log.d(TAG, "TV poToken: livingRoomId=$livingRoomId, pot=$sessionPot, visitor_data=$visitorData")

        expirationMs = potExpirationMs
        livingRoomPoTokenId = livingRoomId
        // Same session token is used both for the player request and the streaming
        result = PoTokenResult("", visitorData, sessionPot, sessionPot)

        return result
    }

    /**
     * YouNew: makes a token until YouTube trusts it (see MAX_TRUSTED_POT_LENGTH), at most MAX_MINT_ATTEMPTS times. None trusted:
     * the shortest one. A try that fails is only a try: before, a failed first one left the video without a token.
     * The generator (a hidden web page, about 50 MB) is closed after each try: the token is used until it runs out without it.
     *
     * @return the token and when it runs out
     */
    private fun mintTrusted(requestKey: String, challenge: String?, livingRoomId: String): Pair<String, Long> {
        var best: Pair<String, Long>? = null
        var failure: Exception? = null
        var isInterrupted = false

        for (attempt in 1..MAX_MINT_ATTEMPTS) {
            val made = try {
                mint(requestKey, challenge, livingRoomId, STEP_WAIT_MS shl (attempt - 1))
            } catch (e: BadWebViewException) { // this box can't: no use in trying again
                failure = e
                break
            } catch (e: InterruptedException) { // the video was left. The token is made all the same: the next video needs it too
                isInterrupted = true
                failure = e
                continue
            } catch (e: Exception) {
                Log.e(TAG, "Could not make the TV poToken (%s of %s): %s", attempt, MAX_MINT_ATTEMPTS, e.message)
                failure = e
                continue
            }

            if (best == null || made.first.length < best.first.length) {
                best = made
            }

            if (best.first.length <= MAX_TRUSTED_POT_LENGTH) {
                break
            }

            Log.w(TAG, "TV poToken of %s characters isn't trusted (%s of %s)", made.first.length, attempt, MAX_MINT_ATTEMPTS)
        }

        if (isInterrupted) {
            Thread.currentThread().interrupt() // the caller stops at its next step
        }

        return best ?: throw failure ?: PoTokenException("No TV poToken")
    }

    /** Makes one token with a generator of its own, and closes the generator. */
    private fun mint(requestKey: String, challenge: String?, livingRoomId: String, stepWaitMs: Long): Pair<String, Long> {
        val newGenerator = TvPoTokenWebView4.newPoTokenGenerator(AppService.instance().context, requestKey, challenge, AppClient.TV, stepWaitMs)
        generator = newGenerator

        try {
            return Pair(newGenerator.generatePoToken(livingRoomId), newGenerator.expirationMs)
        } finally {
            release()
        }
    }
}
