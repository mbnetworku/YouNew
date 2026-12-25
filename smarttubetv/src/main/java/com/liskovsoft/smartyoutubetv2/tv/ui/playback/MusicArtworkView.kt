package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook

/**
 * YouNew: the music player ("Display: Artwork" in YouTube's TV player). Covers the video with the square cover of the
 * song, its name and the artist, on a dark background in the colours of the cover. Lies between the video and the
 * player controls, so all buttons work as usual. The video itself is not loaded meanwhile (see PlaybackFragment).
 */
class MusicArtworkView(context: Context) : FrameLayout(context) {
    private val mBackdrop = ImageView(context)
    private val mCover = ImageView(context)
    private val mTitle = TextView(context)
    private val mArtist = TextView(context)
    private var mVideoId: String? = null

    init {
        visibility = GONE
        setBackgroundColor(Color.BLACK)

        // A very small copy of the cover, stretched over the whole screen: blurred without any work for the TV box
        mBackdrop.scaleType = ImageView.ScaleType.CENTER_CROP
        addView(mBackdrop, LayoutParams(-1, -1))
        val shade = View(context)
        shade.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x99000000.toInt(), 0xD9000000.toInt()))
        addView(shade, LayoutParams(-1, -1))

        mCover.scaleType = ImageView.ScaleType.CENTER_CROP
        mCover.setBackgroundColor(0xFF272727.toInt())
        if (Build.VERSION.SDK_INT >= 21) {
            mCover.clipToOutline = true
            mCover.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(12).toFloat())
                }
            }
        }
        addView(mCover)

        addText(mTitle, 22f, Color.WHITE, AppLook.typeface(context, true))
        addText(mArtist, 15f, 0xFFCCCCCC.toInt(), AppLook.typeface(context, false))
    }

    /** Adds one centred line of text. */
    private fun addText(view: TextView, size: Float, color: Int, face: Typeface) {
        view.textSize = size
        view.setTextColor(color)
        view.typeface = face
        view.gravity = Gravity.CENTER
        view.setSingleLine(true)
        view.ellipsize = TextUtils.TruncateAt.END
        addView(view)
    }

    /** Places cover and texts in the upper part, so the controls fit under them on any screen. */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val size = Math.min((h * 0.46f).toInt(), (w * 0.7f).toInt())
        val top = (h * 0.09f).toInt()
        place(mCover, size, size, top)
        place(mTitle, (w * 0.8f).toInt(), dp(32), top + size + dp(14))
        place(mArtist, (w * 0.8f).toInt(), dp(22), top + size + dp(46))
        post { requestLayout() }
    }

    /** Puts one view in the middle, this far from the top. */
    private fun place(view: View, width: Int, height: Int, top: Int) {
        val lp = LayoutParams(width, height, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        lp.topMargin = top
        view.layoutParams = lp
    }

    /** Shows this song. */
    fun show(videoId: String?, title: CharSequence?, artist: CharSequence?) {
        mTitle.text = title
        mArtist.text = artist
        if (visibility != VISIBLE) {
            alpha = 0f
            visibility = VISIBLE
            animate().alpha(1f).setDuration(200).start()
        }
        if (videoId == null || videoId == mVideoId) {
            return
        }
        mVideoId = videoId

        val small = "https://i.ytimg.com/vi/$videoId/mqdefault.jpg" // always there, without black bars
        val large = "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg" // missing for some old videos
        val glide = Glide.with(context.applicationContext)
        glide.asBitmap().load(small).override(32, 18).into(mBackdrop)
        glide.asBitmap().load(large)
            .thumbnail(glide.asBitmap().load(small))
            .error(glide.asBitmap().load(small))
            .transition(BitmapTransitionOptions.withCrossFade(200))
            .into(mCover)
    }

    /** Goes back to the video. */
    fun hide() {
        if (visibility != VISIBLE) {
            return
        }
        animate().cancel()
        visibility = GONE
    }

    /** Turns dp into pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
