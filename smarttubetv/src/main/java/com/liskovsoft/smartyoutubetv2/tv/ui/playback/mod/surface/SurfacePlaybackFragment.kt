package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.SurfaceHolder
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.leanback.app.PlaybackSupportFragment
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.ui.SubtitleView
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * Subclass of [PlaybackSupportFragment] that is responsible for providing a [android.view.SurfaceView]
 * and rendering video.
 */
open class SurfacePlaybackFragment : PlaybackSupportFragment() {
    private var mVideoSurfaceWrapper: SurfaceWrapper? = null
    private lateinit var mVideoSurfaceRoot: AspectRatioFrameLayout
    private lateinit var mLeanbackSubtitles: SubtitleView
    private var mSubtitlesPadding = 0
    private var mBackgroundResId = 0
    private var mAspectRatio = 0f
    private var mPixelRatio = 1.0f
    private var mVideoAspectRatio = 0f

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = super.onCreateView(inflater, container, savedInstanceState) as ViewGroup?
            ?: throw IllegalStateException("Can't create root of SurfacePlaybackFragment")
        val context = requireContext()
        val wrapper: SurfaceWrapper = if (PlayerTweaksData.instance(context).isTextureViewEnabled ||
            PlayerData.instance(context).rotationAngle != 0) {
            TextureViewWrapper(context, root)
        } else {
            SurfaceViewWrapper(context, root)
        }
        mVideoSurfaceWrapper = wrapper
        mVideoSurfaceRoot = root.findViewById(R.id.surface_root)
        mVideoSurfaceRoot.addView(wrapper.getSurfaceView(), 0)
        mVideoSurfaceRoot.setAspectRatioListener { _, _, _ -> scaleIfNeeded() }
        mLeanbackSubtitles = root.findViewById(R.id.leanback_subtitles)
        mSubtitlesPadding = mLeanbackSubtitles.paddingLeft
        setBackgroundType(PlaybackSupportFragment.BG_LIGHT)
        return root
    }

    /**
     * Adds [SurfaceHolder.Callback] to [android.view.SurfaceView].
     */
    fun setSurfaceHolderCallback(callback: SurfaceHolder.Callback?) {
        mVideoSurfaceWrapper?.setSurfaceHolderCallback(callback)
    }

    override fun onVideoSizeChanged(width: Int, height: Int) {
        mVideoAspectRatio = width.toFloat() / height
        mVideoSurfaceRoot.setAspectRatio(calculateAspectRatio())
    }

    /**
     * Returns the surface view.
     */
    fun getSurfaceView(): View = mVideoSurfaceWrapper!!.getSurfaceView()

    override fun onDestroyView() {
        mVideoSurfaceWrapper = null
        super.onDestroyView()
    }

    /** Returns the [AspectRatioFrameLayout.ResizeMode]. */
    protected open fun getResize(): Int = mVideoSurfaceRoot.resizeMode

    /**
     * Sets the [AspectRatioFrameLayout.ResizeMode].
     *
     * @param resizeMode The [AspectRatioFrameLayout.ResizeMode].
     */
    protected open fun setResize(resizeMode: Int) {
        mVideoSurfaceRoot.resizeMode = resizeMode
    }

    protected open fun setZoom(percents: Int) {
        mVideoSurfaceRoot.zoom = percents
    }

    protected open fun setAspect(aspectRatio: Float) {
        mAspectRatio = aspectRatio
        mVideoSurfaceRoot.setAspectRatio(calculateAspectRatio())
    }

    protected open fun setRotation(angle: Int) {
        val wrapper = mVideoSurfaceWrapper
        if (Helpers.floatEquals(mVideoSurfaceRoot.rotation, angle.toFloat()) || wrapper == null) {
            return
        }

        if (wrapper is TextureViewWrapper) {
            mVideoSurfaceRoot.rotation = angle.toFloat()
        } else {
            mVideoSurfaceRoot.removeView(wrapper.getSurfaceView())
            val newWrapper = TextureViewWrapper(requireContext(), view as ViewGroup?)
            mVideoSurfaceWrapper = newWrapper
            mVideoSurfaceRoot.addView(newWrapper.getSurfaceView(), 0)
            mVideoSurfaceRoot.rotation = angle.toFloat()

            (this as PlayerEngine).restartEngine()
        }
    }

    protected open fun setFlipEnabled(enabled: Boolean) {
        val scaleX = if (enabled) -1f else 1f

        val wrapper = mVideoSurfaceWrapper
        if (Helpers.floatEquals(mVideoSurfaceRoot.scaleX, scaleX) || wrapper == null) {
            return
        }

        if (wrapper is TextureViewWrapper) {
            mVideoSurfaceRoot.scaleX = scaleX
        } else {
            mVideoSurfaceRoot.removeView(wrapper.getSurfaceView())
            val newWrapper = TextureViewWrapper(requireContext(), view as ViewGroup?)
            mVideoSurfaceWrapper = newWrapper
            mVideoSurfaceRoot.addView(newWrapper.getSurfaceView(), 0)
            mVideoSurfaceRoot.scaleX = scaleX

            (this as PlayerEngine).restartEngine()
        }
    }

    private fun scaleIfNeeded() {
        val wrapper = mVideoSurfaceWrapper as? TextureViewWrapper ?: return

        if (mVideoSurfaceRoot.width == 0 || mVideoSurfaceRoot.height == 0) {
            return
        }

        val angle = mVideoSurfaceRoot.rotation

        val width: Int
        val height: Int

        if (Helpers.floatEquals(angle, 90f) || Helpers.floatEquals(angle, 270f)) {
            val ratio = mVideoSurfaceRoot.width / mVideoSurfaceRoot.height.toFloat()

            width = mVideoSurfaceRoot.height
            height = (mVideoSurfaceRoot.height / ratio).toInt()
        } else {
            width = mVideoSurfaceRoot.width
            height = mVideoSurfaceRoot.height
        }

        // https://stackoverflow.com/questions/52196362/how-resize-textureview-to-fullscreen-when-rotation-90
        val textureView = wrapper.getSurfaceView()
        val params = textureView.layoutParams as FrameLayout.LayoutParams
        params.width = width
        params.height = height
        params.gravity = Gravity.CENTER
        textureView.layoutParams = params
    }

    protected open fun setPixelRatio(pixelRatio: Float) {
        mPixelRatio = pixelRatio
    }

    /**
     * Setup player's background used when controls are showed.
     * @param resId background
     */
    protected open fun setBackgroundResource(resId: Int) {
        if (resId <= 0 || mBackgroundResId == resId) {
            return
        }

        val backgroundView = Helpers.getField(this, "mBackgroundView") as View?

        if (backgroundView != null) {
            backgroundView.setBackgroundResource(resId)
            mBackgroundResId = resId
        }
    }

    protected open fun setGravity(gravity: Int) {
        ViewUtil.setGravity(mVideoSurfaceRoot, gravity)

        scaleSubtitles(gravity)
    }

    private fun scaleSubtitles(gravity: Int) {
        if ((gravity and Gravity.START) == Gravity.START) {
            scaleSubtitles(scaleSubsWidth(), scaleSubsPadding(), Gravity.START)
        } else if ((gravity and Gravity.END) == Gravity.END) {
            scaleSubtitles(scaleSubsWidth(), scaleSubsPadding(), Gravity.END)
        } else if ((gravity and Gravity.CENTER) == Gravity.CENTER) {
            scaleSubtitles(ViewGroup.LayoutParams.MATCH_PARENT, mSubtitlesPadding, Gravity.CENTER)
        }
    }

    private fun scaleSubtitles(width: Int, padding: Int, gravity: Int) {
        ViewUtil.setWidth(mLeanbackSubtitles, width)
        ViewUtil.setPadding(mLeanbackSubtitles, padding)
        ViewUtil.setGravity(mLeanbackSubtitles, gravity)
    }

    private fun scaleSubsWidth(): Int {
        val parent = mLeanbackSubtitles.parent as View
        return parent.width / 100 * calculateZoom()
    }

    private fun scaleSubsPadding(): Int = mSubtitlesPadding / 100 * calculateZoom()

    private fun calculateZoom(): Int {
        val parent = mLeanbackSubtitles.parent as View
        val widthRatio = mVideoSurfaceRoot.width * 100 / parent.width
        return mVideoSurfaceRoot.zoom * widthRatio / 100
    }

    private fun calculateAspectRatio(): Float = (if (mAspectRatio == 0f) mVideoAspectRatio else mAspectRatio) * mPixelRatio
}
