package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.content.Context
import android.view.LayoutInflater
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfaceWrapper.Companion.SURFACE_CREATED
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfaceWrapper.Companion.SURFACE_NOT_CREATED

open class SurfaceViewWrapper(context: Context, root: ViewGroup?) : SurfaceWrapper {
    private var mState = SURFACE_NOT_CREATED
    private val mVideoSurface: SurfaceView = LayoutInflater.from(context).inflate(
        androidx.leanback.R.layout.lb_video_surface, root, false) as SurfaceView
    private var mMediaPlaybackCallback: SurfaceHolder.Callback? = null

    init {
        // PIP flickering fix
        // https://github.com/google/ExoPlayer/issues/8611
        //mVideoSurface.getHolder().setFixedSize(1, 1);
        mVideoSurface.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                mMediaPlaybackCallback?.surfaceCreated(holder)
                mState = SURFACE_CREATED
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                mMediaPlaybackCallback?.surfaceChanged(holder, format, width, height)
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                mMediaPlaybackCallback?.surfaceDestroyed(holder)
                mState = SURFACE_NOT_CREATED
            }
        })
    }

    /**
     * Adds [SurfaceHolder.Callback] to [SurfaceView].
     */
    override fun setSurfaceHolderCallback(callback: SurfaceHolder.Callback?) {
        mMediaPlaybackCallback = callback

        if (callback != null && mState == SURFACE_CREATED) {
            callback.surfaceCreated(mVideoSurface.holder)
        }
    }

    override fun getSurfaceView(): View = mVideoSurface
}
