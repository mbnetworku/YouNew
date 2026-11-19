package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.view.SurfaceHolder
import androidx.leanback.app.PlaybackSupportFragmentGlueHost
import androidx.leanback.media.SurfaceHolderGlueHost

/**
 * [androidx.leanback.media.PlaybackGlueHost] implementation
 * the interaction between [androidx.leanback.media.PlaybackGlue] and [androidx.leanback.app.VideoSupportFragment].
 */
open class SurfacePlaybackFragmentGlueHost(private val mSurfaceFragment: SurfacePlaybackFragment) :
    PlaybackSupportFragmentGlueHost(mSurfaceFragment), SurfaceHolderGlueHost {
    /**
     * Sets the [SurfaceHolder.Callback] on the host.
     * [androidx.leanback.media.PlaybackGlueHost] is assumed to either host the [SurfaceHolder] or
     * have a reference to the component hosting it for rendering the video.
     */
    override fun setSurfaceHolderCallback(callback: SurfaceHolder.Callback?) {
        mSurfaceFragment.setSurfaceHolderCallback(callback)
    }
}
