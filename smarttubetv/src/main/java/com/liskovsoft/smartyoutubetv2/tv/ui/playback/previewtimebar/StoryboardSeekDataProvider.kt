package com.liskovsoft.smartyoutubetv2.tv.ui.playback.previewtimebar

import android.content.Context
import androidx.leanback.media.PlaybackGlue
import androidx.leanback.widget.PlaybackSeekDataProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.framedrops.PlaybackTransportControlGlue

open class StoryboardSeekDataProvider(context: Context) : PlaybackSeekDataProvider() {
    private val mStoryboardManager = StoryboardManager(context)

    fun init(video: Video?, lengthMs: Long) {
        mStoryboardManager.init(video, lengthMs)
    }

    override fun getSeekPositions(): LongArray? = mStoryboardManager.getSeekPositions()

    override fun getThumbnail(index: Int, callback: ResultCallback) {
        mStoryboardManager.getBitmap(index) { bitmap -> callback.onThumbnailLoaded(bitmap, index) }
    }

    companion object {
        @JvmStatic
        fun setSeekProvider(glue: PlaybackTransportControlGlue<*>) {
            if (glue.isPrepared) {
                glue.seekProvider = StoryboardSeekDataProvider(glue.context)
            } else {
                glue.addPlayerCallback(object : PlaybackGlue.PlayerCallback() {
                    override fun onPreparedStateChanged(glue: PlaybackGlue) {
                        if (glue.isPrepared) {
                            glue.removePlayerCallback(this)
                            val transportControlGlue = glue as PlaybackTransportControlGlue<*>
                            transportControlGlue.seekProvider = StoryboardSeekDataProvider(glue.context)
                        }
                    }
                })
            }
        }
    }
}
