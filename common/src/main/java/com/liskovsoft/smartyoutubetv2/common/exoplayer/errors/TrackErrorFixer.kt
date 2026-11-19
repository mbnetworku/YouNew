package com.liskovsoft.smartyoutubetv2.common.exoplayer.errors

import com.google.android.exoplayer2.source.DefaultMediaSourceEventListener
import com.google.android.exoplayer2.source.MediaSource.MediaPeriodId
import com.google.android.exoplayer2.source.MediaSourceEventListener
import com.google.android.exoplayer2.source.chunk.Chunk
import com.google.android.exoplayer2.source.chunk.ContainerMediaChunk
import com.google.android.exoplayer2.upstream.HttpDataSource.InvalidResponseCodeException
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorManager
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.MediaTrack
import java.io.IOException

open class TrackErrorFixer(private val mTrackSelectorManager: TrackSelectorManager) : DefaultMediaSourceEventListener() {
    private var mSelectionTimeMs: Long = 0
    private val mBlacklistedTracks: MutableMap<MediaTrack, Long> = HashMap()
    private var mLastEx: InvalidResponseCodeException? = null

    /**
     * 1) Blacklist non-playable audio tracks for live streams.<br/>
     * Last segment of such streams produce 404 error.<br/>
     * See DrLupo streams, for example.<br/>
     * <br/>
     * 2) Blacklist non-playable tracks for regular videos (error 503).<br/>
     */
    fun fixError(e: Exception?): Boolean {
        if (e !is InvalidResponseCodeException) {
            return false
        }

        if (e.responseCode != 404 && e.responseCode != 503 && e.responseCode != 500) {
            return false
        }

        if (System.currentTimeMillis() - mSelectionTimeMs < BLACKLIST_CHECK_MS) {
            return false
        }

        mLastEx = e

        return selectDifferentCodec(isAudio(e))
    }

    private fun selectDifferentCodec(isAudio: Boolean): Boolean {
        if (System.currentTimeMillis() - mSelectionTimeMs < BLACKLIST_CLEAR_MS) {
            return false
        }

        val tracks: Set<MediaTrack>? = if (isAudio) mTrackSelectorManager.audioTracks else mTrackSelectorManager.videoTracks

        if (tracks == null) {
            return false
        }

        var currentTrack: MediaTrack? = null

        for (track in tracks) {
            if (track.isSelected) {
                currentTrack = track
                break
            }
        }

        val currentFormat = currentTrack?.format
        val currentCodec = currentFormat?.codecs ?: return false
        val width = currentFormat.width

        var nextTrack: MediaTrack? = null

        for (track in tracks) {
            val format = track.format ?: continue

            if (currentCodec != format.codecs && format.width <= width) {
                nextTrack = track
                break
            }
        }

        if (nextTrack != null) {
            mTrackSelectorManager.selectTrack(nextTrack)
            mSelectionTimeMs = System.currentTimeMillis()
            return true
        }

        return false
    }

    private fun isAudio(ex: InvalidResponseCodeException): Boolean {
        val url = ex.dataSpec.uri.toString()

        return url.contains("mime/audio")
    }

    private fun isBlacklisted(track: MediaTrack): Boolean {
        for ((key, value) in mBlacklistedTracks) {
            if (track === key && System.currentTimeMillis() - value < BLACKLIST_CLEAR_MS) {
                return true
            }
        }

        return false
    }

    private fun addToBlacklist(track: MediaTrack) {
        mBlacklistedTracks[track] = System.currentTimeMillis()
    }

    fun fixEmptyChunk(chunk: Chunk?) {
        // Fix when just started new type live stream ahead of the position
        if (chunk is ContainerMediaChunk) {
            val nextLoadPosition = Helpers.getField(chunk, "nextLoadPosition") as Long
            if (nextLoadPosition == 0L) {
                Log.e(TAG, "Stream position behind the timeline. Waiting for new data...")
                try {
                    Thread.sleep(10_000)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }
            }
        }
    }

    override fun onLoadError(
        windowIndex: Int, mediaPeriodId: MediaPeriodId?, loadEventInfo: MediaSourceEventListener.LoadEventInfo?,
        mediaLoadData: MediaSourceEventListener.MediaLoadData?, error: IOException?, wasCanceled: Boolean
    ) {
        fixError(error)
    }

    companion object {
        private const val BLACKLIST_CHECK_MS = 1_000
        private const val BLACKLIST_CLEAR_MS = 10_000
        private val TAG = TrackErrorFixer::class.java.simpleName
    }
}
