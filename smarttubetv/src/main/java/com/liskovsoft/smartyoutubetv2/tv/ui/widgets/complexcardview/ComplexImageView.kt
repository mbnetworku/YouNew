package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ImageView.ScaleType
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.styled.CardProgressBar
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
    private var cornerCover: Drawable? = null

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        inflate(context, R.layout.text_badge_image_view, this)
        mainImage = findViewById(R.id.main_image)
        badgeText = findViewById<TextView>(R.id.extra_text_badge).also {
            it.background = GradientDrawable().apply { cornerRadius = BADGE_CORNER_DP * resources.displayMetrics.density }
        }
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

    /** The colour behind the badge (a small box with round corners). */
    fun setBadgeColor(color: Int) {
        (badgeText?.background as? GradientDrawable)?.setColor(color)
    }

    /**
     * Sets the progress. The line is made for the first video that needs it (most videos don't).
     */
    fun setProgress(percent: Int) {
        if (percent > 0) {
            val bar = progressBar ?: CardProgressBar(context).also {
                progressBar = it
                findViewById<ViewGroup>(R.id.clip_progress_box)?.let { box ->
                    roundLikePicture(box)
                    box.addView(it)
                }
            }
            bar.progress = percent
            bar.visibility = View.VISIBLE
        } else {
            progressBar?.visibility = View.INVISIBLE
        }
    }

    /** The watched line lies on the lower edge of the picture: it ends in the same round corners. */
    private fun roundLikePicture(box: View) {
        val radius = PICTURE_CORNER_DP * resources.displayMetrics.density
        box.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                // as if the box were a taller picture, of which only the lower edge is seen
                outline.setRoundRect(0, (-2 * radius).toInt(), view.width, view.height, radius)
            }
        }
        box.clipToOutline = true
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
            roundPreviewCorners()
        }

        player.openVideo(video)
    }

    /**
     * YouNew: a playing video can't be cut to round corners, so its corners are painted over in the colour of the page.
     */
    private fun roundPreviewCorners() {
        val container = previewContainer ?: return

        if (cornerCover == null) {
            val radius = PICTURE_CORNER_DP * resources.displayMetrics.density
            cornerCover = CornerCover(ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.shelfBackground)), radius).also {
                it.setBounds(0, 0, previewWidth, previewHeight)
                container.overlay.add(it)
            }
        }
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
        const val PLAYER_START_DELAY_MS = 1_500L
        const val BADGE_CORNER_DP = 4f
        const val PICTURE_CORNER_DP = 12f
    }

    /** Paints the four corners outside of a rounded box. */
    private class CornerCover(color: Int, private val radius: Float) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val corners = Path()

        override fun onBoundsChange(bounds: Rect) {
            val box = RectF(bounds)
            corners.reset()
            corners.fillType = Path.FillType.EVEN_ODD
            corners.addRect(box, Path.Direction.CW)
            corners.addRoundRect(box, radius, radius, Path.Direction.CW)
        }

        override fun draw(canvas: Canvas) = canvas.drawPath(corners, paint)

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(filter: ColorFilter?) {
            paint.colorFilter = filter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
