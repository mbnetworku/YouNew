package com.liskovsoft.smartyoutubetv2.common.app.models.playback.service

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs.ProfileChangeListener
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

class VideoStateService private constructor(context: Context) : ProfileChangeListener {
    // Don't store state inside Video object.
    // As one video might correspond to multiple Video objects.
    private val mStates: MutableList<State>
    private val mPrefs: AppPrefs = AppPrefs.instance(context)
    private var mIsHistoryBroken = false
    private val mPersistStateInt = Runnable {
        try {
            persistStateInt()
        } catch (e: OutOfMemoryError) {
            // NOP
        }
    }
    private var mSessionStartTimeMs: Long = 0

    init {
        mPrefs.addListener(this)
        mStates = Helpers.createSafeLRUList(
            if (Utils.isEnoughRam()) HIGH_RAM_STATE_MAX_SIZE else LOW_RAM_STATE_MAX_SIZE)
        restoreState()
    }

    fun getStates(): List<State> = mStates

    fun getLastState(): State? {
        if (isEmpty()) {
            return null
        }

        return mStates[mStates.size - 1]
    }

    fun getByVideoId(videoId: String?): State? {
        for (state in mStates) {
            if (Helpers.equals(videoId, state.video?.videoId)) {
                return state
            }
        }

        return null
    }

    fun removeByVideoId(videoId: String?) {
        Helpers.removeIf(mStates) { state -> Helpers.equals(state.video?.videoId, videoId) }
        persistState()
    }

    fun isEmpty(): Boolean = mStates.isEmpty()

    fun save(state: State) {
        mStates.add(state)
        persistState()
    }

    fun clear() {
        mStates.clear()
        persistState()
    }

    fun setHistoryBroken(isBroken: Boolean) {
        mIsHistoryBroken = isBroken
    }

    fun isHistoryBroken(): Boolean = mIsHistoryBroken

    fun getSessionStartTimeMs(): Long = mSessionStartTimeMs

    private fun restoreState() {
        mStates.clear()
        val data = mPrefs.stateUpdaterData

        val split = Helpers.splitData(data)

        setStateData(Helpers.parseStr(split, 0))
        mIsHistoryBroken = Helpers.parseBoolean(split, 1)
        mSessionStartTimeMs = System.currentTimeMillis()
    }

    private fun persistStateInt() {
        if (mIsHistoryBroken) {
            mPrefs.stateUpdaterData = Helpers.mergeData(getStateData(), mIsHistoryBroken)
        } else {
            // Eliminate additional string creation with the merge
            mPrefs.stateUpdaterData = getStateData()
        }
    }

    fun persistNow() {
        Utils.post(mPersistStateInt)
    }

    private fun persistState() {
        // Improve memory and disc usage
        Utils.postDelayed(mPersistStateInt, PERSIST_DELAY_MS)
    }

    open class State @JvmOverloads constructor(
        @JvmField val video: Video?,
        @JvmField val positionMs: Long,
        @JvmField val durationMs: Long = -1,
        @JvmField val speed: Float = 1.0f
    ) {
        @JvmField
        val timestamp: Long = System.currentTimeMillis()

        override fun toString(): String {
            return Helpers.merge(DELIM, video, positionMs, durationMs, speed)
        }

        override fun equals(other: Any?): Boolean {
            if (other is State) {
                return Helpers.equals(video, other.video)
            }

            return false
        }

        override fun hashCode(): Int = super.hashCode()

        companion object {
            private const val DELIM = "&sf;"

            @JvmStatic
            fun from(spec: String?): State? {
                if (spec == null) {
                    return null
                }

                val split = Helpers.split(spec, DELIM)

                val videoId = Helpers.parseStr(split, 0)
                var durationMs = Helpers.parseLong(split, 2)
                val positionMs = Helpers.parseLong(split, 1)
                val speed = Helpers.parseFloat(split, 3)

                var video = Video.fromString(videoId)

                // backward compatibility
                if (video == null) {
                    video = Video()
                    video.videoId = videoId
                }

                if (durationMs == -1L) {
                    durationMs = video.getDurationMs()
                }

                if (durationMs > 0) {
                    video.percentWatched = (positionMs * 100f) / durationMs
                }

                return State(video, positionMs, durationMs, speed)
            }
        }
    }

    override fun onProfileChanged() {
        restoreState()
    }

    private fun setStateData(data: String?) {
        if (data != null) {
            val split = Helpers.split(data, DELIM)

            for (spec in split) {
                val state = State.from(spec)

                if (state != null) {
                    mStates.add(state)
                }
            }
        }
    }

    private fun getStateData(): String {
        val sb = StringBuilder()

        for (state in mStates) {
            if (sb.isNotEmpty()) {
                sb.append(DELIM)
            }

            sb.append(state)
        }

        return sb.toString()
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: VideoStateService? = null
        private const val LOW_RAM_STATE_MAX_SIZE = 50
        private const val HIGH_RAM_STATE_MAX_SIZE = 300
        private const val PERSIST_DELAY_MS: Long = 10_000
        private const val DELIM = "&si;"

        @JvmStatic
        fun instance(context: Context?): VideoStateService? {
            if (sInstance == null && context != null) {
                sInstance = VideoStateService(context.applicationContext)
            }

            return sInstance
        }
    }
}
