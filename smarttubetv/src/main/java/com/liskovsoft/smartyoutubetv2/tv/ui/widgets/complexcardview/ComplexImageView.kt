package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ImageView.ScaleType
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import com.bumptech.glide.Glide
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import java.lang.ref.WeakReference
import kotlin.math.min

class ComplexImageView : RelativeLayout {
    // Nullable: setVisibility() can run from the parent constructor, before these are found
    private var mainImage: ImageView? = null
    private var previewImage: ImageView? = null
    private var previewPlayer: EmbedPlayerView? = null
    private var previewContainer: FrameLayout? = null
    private var progressBar: ProgressBar? = null
    private var badgeText: TextView? = null
    private var progressContainer: ViewGroup? = null
    private var previewWidth = 0
    private var previewHeight = 0
    private var createAndStartPlayer: Runnable? = null
    private var videoRef: WeakReference<Video>? = null
    private var isPreviewUrlEnabled = false
    private var mute = false

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        inflate(context, R.layout.text_badge_image_view, this)
        mainImage = findViewById(R.id.main_image)
        badgeText = findViewById(R.id.extra_text_badge)
        progressBar = findViewById(R.id.clip_progress)
        progressContainer = findViewById(R.id.clip_info)
        previewContainer = findViewById(R.id.preview_container)
    }

    /**
     * Main trick is to apply visibility to child image views<br/>
     * See: androidx.leanback.widget.BaseCardView#findChildrenViews()
     */
    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        mainImage?.visibility = visibility
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)

        if (!hasWindowFocus) {
            stopPlayback()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()

        stopPlayback()
    }

    /**
     * Sets the badge text.
     */
    fun setBadgeText(text: String?) {
        val badge = badgeText ?: return
        if (text != null) {
            badge.text = text
            badge.visibility = View.VISIBLE
        } else {
            badge.visibility = View.INVISIBLE
        }
    }

    fun setBadgeColor(color: Int) {
        badgeText?.setBackgroundColor(color)
    }

    /**
     * Sets the progress.
     */
    fun setProgress(percent: Int) {
        val bar = progressBar ?: return
        if (percent > 0) {
            bar.progress = percent
            bar.visibility = View.VISIBLE
        } else {
            bar.visibility = View.INVISIBLE
        }
    }

    fun setPreviewUrlEnabled(enabled: Boolean) {
        isPreviewUrlEnabled = enabled
    }

    fun setPreview(video: Video?) {
        if (video != null) {
            videoRef = WeakReference(video)
        }
    }

    fun setMute(mute: Boolean) {
        this.mute = mute
    }

    fun startPlayback() {
        val video = getVideo() ?: return

        if (isPreviewUrlEnabled) {
            if (video.previewUrl == null) return

            var image = previewImage
            if (image == null) {
                image = ImageView(context)
                image.scaleType = ScaleType.CENTER_CROP
                image.adjustViewBounds = true
                previewImage = image
                previewContainer?.addView(image, FrameLayout.LayoutParams(previewWidth, previewHeight))
                previewContainer?.visibility = View.VISIBLE
            }

            Glide.with(context.applicationContext) // FIX: "You cannot start a load for a destroyed activity"
                .load(video.previewUrl)
                .apply(ViewUtil.glideOptions())
                .into(image)
        } else if (video.videoId != null) {
            val task = createAndStartPlayer ?: Runnable { createAndStartPlayer() }.also { createAndStartPlayer = it }

            Utils.postDelayed(task, PLAYER_START_DELAY_MS)
        }
    }

    private fun createAndStartPlayer() {
        val video = getVideo() ?: return

        var player = previewPlayer
        if (player == null) {
            player = EmbedPlayerView(context)
            player.setQuality(if (min(previewWidth, previewHeight) < 300) EmbedPlayerView.QUALITY_LOW else EmbedPlayerView.QUALITY_NORMAL)
            player.setUseController(false)
            player.setMute(mute)
            player.setBackgroundColor(Color.BLACK)
            previewPlayer = player
            previewContainer?.addView(player, FrameLayout.LayoutParams(previewWidth, previewHeight))
            previewContainer?.visibility = View.VISIBLE
        }

        player.openVideo(video)
    }

    @JvmOverloads
    fun stopPlayback(stopImmediately: Boolean = false) {
        val video = getVideo() ?: return

        if (isPreviewUrlEnabled) {
            if (video.previewUrl == null) return

            val image = previewImage
            if (image != null) {
                previewContainer?.removeView(image)
                previewContainer?.visibility = View.GONE
                image.setImageDrawable(null)
                Glide.with(context.applicationContext).clear(image)
                previewImage = null
            }
        } else if (video.videoId != null) {
            Utils.removeCallbacks(createAndStartPlayer)

            val player = previewPlayer
            if (player != null) {
                previewContainer?.visibility = View.GONE
                if (stopImmediately) {
                    player.finish()
                    previewContainer?.removeView(player)
                } else {
                    player.setMute(true)
                    Utils.postDelayed({
                        player.finish()
                        previewContainer?.removeView(player)
                    }, 500)
                }
                previewPlayer = null
            }
        }
    }

    fun setMainImageAdjustViewBounds(adjustViewBounds: Boolean) {
        previewImage?.adjustViewBounds = adjustViewBounds
    }

    fun setMainImageScaleType(scaleType: ScaleType?) {
        previewImage?.scaleType = scaleType
    }

    fun setMainImageDimensions(width: Int, height: Int) {
        setPreviewDimensions(width, height)
        setProgressDimensions(width)
    }

    private fun setProgressDimensions(width: Int) {
        val container = progressContainer ?: return
        val lp = container.layoutParams
        lp.width = width
        container.layoutParams = lp
    }

    private fun setPreviewDimensions(width: Int, height: Int) {
        previewWidth = width
        previewHeight = height
    }

    private fun getVideo(): Video? = videoRef?.get()

    private companion object {
        const val PLAYER_START_DELAY_MS = 2_000L
    }
}
