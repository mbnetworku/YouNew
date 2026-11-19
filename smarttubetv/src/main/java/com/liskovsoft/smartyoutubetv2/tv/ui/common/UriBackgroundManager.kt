package com.liskovsoft.smartyoutubetv2.tv.ui.common

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.util.DisplayMetrics
import android.view.View
import androidx.core.content.ContextCompat
import androidx.leanback.app.BackgroundManager
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.SimpleTarget
import com.bumptech.glide.request.transition.Transition
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class UriBackgroundManager(private val mActivity: Activity) {
    private var mBackgroundURI: Uri? = null
    private var mDefaultBackground: Drawable? = null
    private lateinit var mMetrics: DisplayMetrics
    private lateinit var mBackgroundTask: Runnable
    private var mBackgroundManager: BackgroundManager? = null
    private val mHandler: Handler = Handler()
    private var mBackgroundColor = -1

    init {
        prepareBackgroundManager()
        setDefaultBackground()
    }

    private fun prepareBackgroundManager() {
        val backgroundManager = BackgroundManager.getInstance(mActivity)
        mBackgroundManager = backgroundManager
        backgroundManager.attach(mActivity.window)
        mDefaultBackground = ContextCompat.getDrawable(mActivity, Helpers.getThemeAttr(mActivity, R.attr.shelfBackground))
        mBackgroundTask = UpdateBackgroundTask()
        mMetrics = DisplayMetrics()
        mActivity.windowManager.defaultDisplay.getMetrics(mMetrics)
    }

    private fun startBackgroundTimer(backgroundURI: Uri) {
        mBackgroundURI = backgroundURI
        mHandler.removeCallbacks(mBackgroundTask)
        mHandler.postDelayed(mBackgroundTask, BACKGROUND_UPDATE_DELAY_MS.toLong())
    }

    fun startBackgroundTimer(bgImageUrl: String?) {
        if (bgImageUrl != null) {
            startBackgroundTimer(Uri.parse(bgImageUrl))
        }
    }

    fun setBackgroundFrom(item: Video?) {
        // Selectively change background picture
    }

    fun onStart() {
        val uri = mBackgroundURI
        if (uri != null) {
            showBackground(uri.toString())
        } else if (mBackgroundColor != -1) {
            setBackgroundColor(mBackgroundColor)
        } else {
            setDefaultBackground()
        }
    }

    fun onStop() {
        mBackgroundManager!!.release()
    }

    fun onDestroy() {
        mHandler.removeCallbacks(mBackgroundTask)
        mBackgroundManager = null
    }

    fun removeBackground() {
        mBackgroundManager!!.drawable = null
    }

    fun setDefaultBackground() {
        mBackgroundManager!!.drawable = mDefaultBackground
    }

    fun setBackgroundColor(color: Int) {
        mBackgroundColor = color
        mBackgroundManager!!.color = color
    }

    private inner class UpdateBackgroundTask : Runnable {
        override fun run() {
            mBackgroundURI?.let { showBackground(it.toString()) }
        }
    }

    val backgroundManager: BackgroundManager?
        get() = mBackgroundManager

    fun showBackground(uri: String?) {
        val videoView = mActivity.findViewById<View?>(R.id.video_surface)

        videoView?.visibility = if (uri == null) View.VISIBLE else View.INVISIBLE

        if (uri == null) {
            removeBackground()
            return
        }

        val width = mMetrics.widthPixels
        val height = mMetrics.heightPixels

        val options = ViewUtil.glideOptions()
            .centerCrop()
            .error(mDefaultBackground)

        Glide.with(mActivity)
            .asBitmap()
            .load(uri)
            .apply(options)
            .into(object : SimpleTarget<Bitmap>(width, height) {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    mBackgroundManager!!.setBitmap(resource)
                }
            })
    }

    fun showBackgroundColor(colorResId: Int) {
        val videoView = mActivity.findViewById<View?>(R.id.video_surface)

        videoView?.visibility = if (colorResId == -1) View.VISIBLE else View.INVISIBLE

        if (colorResId == -1) {
            removeBackground()
            return
        }

        mBackgroundManager?.color = ContextCompat.getColor(mActivity, colorResId)
    }

    companion object {
        private const val BACKGROUND_UPDATE_DELAY_MS = 300
    }
}
