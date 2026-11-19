package com.liskovsoft.smartyoutubetv2.common.exoplayer.errors

import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ParserException
import com.google.android.exoplayer2.upstream.DefaultLoadErrorHandlingPolicy
import com.google.android.exoplayer2.upstream.HttpDataSource.InvalidResponseCodeException
import com.google.android.exoplayer2.upstream.Loader.UnexpectedLoaderException
import java.io.FileNotFoundException
import java.io.IOException

open class DashDefaultLoadErrorHandlingPolicy : DefaultLoadErrorHandlingPolicy() {
    /**
     * Copied from the parent class!
     */
    override fun getBlacklistDurationMsFor(dataType: Int, loadDurationMs: Long, exception: IOException?, errorCount: Int): Long {
        if (exception is InvalidResponseCodeException) {
            val responseCode = exception.responseCode
            return if (responseCode == 404 // HTTP 404 Not Found.
                || responseCode == 410 // HTTP 410 Gone.
            ) DefaultLoadErrorHandlingPolicy.DEFAULT_TRACK_BLACKLIST_MS else C.TIME_UNSET
        }
        return C.TIME_UNSET
    }

    /**
     * Copied from the parent class!
     */
    override fun getRetryDelayMsFor(dataType: Int, loadDurationMs: Long, exception: IOException?, errorCount: Int): Long {
        return if (exception is ParserException ||
            exception is FileNotFoundException ||
            exception is UnexpectedLoaderException
        ) C.TIME_UNSET else Math.min((errorCount - 1) * 1000, 5000).toLong()
    }
}
