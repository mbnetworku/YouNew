package com.liskovsoft.smartyoutubetv2.common.exoplayer.errors

import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.source.sabr.parser.exceptions.PoTokenError
import com.google.android.exoplayer2.source.sabr.parser.exceptions.SabrBackoffError
import com.google.android.exoplayer2.source.sabr.parser.exceptions.SabrProtocolError
import com.google.android.exoplayer2.source.sabr.parser.exceptions.SabrReloadPlayerError
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import java.io.IOException

open class SabrDefaultLoadErrorHandlingPolicy : DashDefaultLoadErrorHandlingPolicy() {
    override fun getBlacklistDurationMsFor(dataType: Int, loadDurationMs: Long, exception: IOException?, errorCount: Int): Long =
        super.getBlacklistDurationMsFor(dataType, loadDurationMs, exception, errorCount)

    override fun getRetryDelayMsFor(dataType: Int, loadDurationMs: Long, exception: IOException?, errorCount: Int): Long {
        if (Helpers.contains(exception?.message, "Wait 5 sec")) {
            return 5_000
        }

        val cause = exception?.cause

        // The server asked for a fresh player response. Retrying the same request is pointless -
        // it just hammers the server. Make the error fatal so the app reloads the video.
        if (cause is SabrReloadPlayerError) {
            Log.e(TAG, "Player response reload requested, errorCount: $errorCount")
            return C.TIME_UNSET // fatal, no retry. Propagate to ErrorFixerController
        }

        // The server sent NextRequestPolicy.backoff_time_ms instead of media. Wait it out
        // rather than re-requesting at full speed.
        if (cause is SabrBackoffError) {
            val delayMs = cause.backoffMs
            Log.d(TAG, "Honouring SABR backoff: $delayMs ms, errorCount: $errorCount")
            //return delayMs;
            return C.TIME_UNSET // fatal, no retry. Propagate to ErrorFixerController
        }

        // The server doesn't accept the proof code: no media comes with it, however often it's asked. The app takes another one.
        if (cause is PoTokenError) {
            Log.e(TAG, "${cause.message}, errorCount: $errorCount")
            return C.TIME_UNSET
        }

        // YouNew: the server refused the request. The same one again mostly gets the same answer: one more try after a second,
        // then it's an error the app handles (a new proof code or another source).
        if (cause is SabrProtocolError) {
            Log.e(TAG, "${cause.message}, errorCount: $errorCount")
            return if (errorCount > 1) C.TIME_UNSET else 1_000
        }

        return super.getRetryDelayMsFor(dataType, loadDurationMs, exception, errorCount)
    }

    companion object {
        private val TAG = SabrDefaultLoadErrorHandlingPolicy::class.java.simpleName
    }
}
