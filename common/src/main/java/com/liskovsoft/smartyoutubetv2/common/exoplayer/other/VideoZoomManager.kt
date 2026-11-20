package com.liskovsoft.smartyoutubetv2.common.exoplayer.other

import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.ui.PlayerView

/**
 * <a href="Zoom to fit video: https://stackoverflow.com/questions/33608746/in-android-using-exoplayer-how-to-fill-surfaceview-with-a-video-that-does-not">More info</a>
 */
open class VideoZoomManager(private val mPlayerView: PlayerView) {
    open fun getZoomMode(): Int = mPlayerView.resizeMode

    open fun setZoomMode(mode: Int) {
        mPlayerView.resizeMode = mode
    }

    companion object {
        const val MODE_DEFAULT = AspectRatioFrameLayout.RESIZE_MODE_FIT
        const val MODE_FIT_WIDTH = AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        const val MODE_FIT_HEIGHT = AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        const val MODE_FIT_BOTH = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        const val MODE_STRETCH = AspectRatioFrameLayout.RESIZE_MODE_FILL
    }
}
