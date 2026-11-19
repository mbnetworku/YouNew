package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.view.LayoutInflater
import android.view.Surface
import android.view.SurfaceHolder
import android.view.TextureView
import android.view.TextureView.SurfaceTextureListener
import android.view.View
import android.view.ViewGroup
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfaceWrapper.Companion.SURFACE_CREATED
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface.SurfaceWrapper.Companion.SURFACE_NOT_CREATED

open class TextureViewWrapper @SuppressLint("WrongConstant") constructor(context: Context, root: ViewGroup?) : SurfaceWrapper {
    private var mState = SURFACE_NOT_CREATED
    private val mVideoSurface: TextureView = LayoutInflater.from(context).inflate(
        R.layout.lb_video_texture, root, false) as TextureView
    private var mMediaPlaybackCallback: SurfaceHolder.Callback? = null

    init {
        mVideoSurface.surfaceTextureListener = object : SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                mMediaPlaybackCallback?.surfaceCreated(TextureViewSurfaceHolder(Surface(surface)))
                mState = SURFACE_CREATED
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                mMediaPlaybackCallback?.surfaceChanged(TextureViewSurfaceHolder(Surface(surface)), 4, width, height)
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                mMediaPlaybackCallback?.surfaceDestroyed(TextureViewSurfaceHolder(Surface(surface)))
                mState = SURFACE_NOT_CREATED

                return true
            }

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
            }
        }
    }

    /**
     * Adds [SurfaceHolder.Callback] to [android.view.SurfaceView].
     */
    override fun setSurfaceHolderCallback(callback: SurfaceHolder.Callback?) {
        mMediaPlaybackCallback = callback

        if (callback != null && mState == SURFACE_CREATED) {
            callback.surfaceCreated(TextureViewSurfaceHolder(Surface(mVideoSurface.surfaceTexture)))
        }
    }

    override fun getSurfaceView(): View = mVideoSurface
}
