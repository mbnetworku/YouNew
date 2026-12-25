package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.widget.ImageView.ScaleType
import android.widget.TextView
import androidx.leanback.widget.ImageCardView
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * open: VideoCardPresenter makes an anonymous subclass (setSelected, onFocusChanged).
 */
open class ComplexImageCardView : ImageCardView {
    // Nullable: ImageCardView's constructor can call the overridden setters before these exist
    private var complexImageView: ComplexImageView? = null
    private var mainHandler: Handler? = null
    private var isCardTextAutoScrollEnabled = false
    private var isBadgeEnabled = false

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        complexImageView = findViewById(R.id.main_image_wrapper)
        mainHandler = Handler(Looper.getMainLooper())
    }

    private fun enableTitleAnimation(enable: Boolean) {
        enableTextAnimation(findViewById(R.id.title_text), enable)
    }

    private fun enableContentAnimation(enable: Boolean) {
        enableTextAnimation(findViewById(R.id.content_text), enable)
    }

    private fun enableTextAnimation(view: TextView?, enable: Boolean) {
        if (view == null) {
            return
        }

        if (enable) {
            val enableMarquee = Runnable { ViewUtil.enableMarquee(view) }

            mainHandler?.postDelayed(enableMarquee, 1_000)

            view.tag = enableMarquee
        } else {
            val tag = view.tag
            if (tag is Runnable) {
                mainHandler?.removeCallbacks(tag)
                view.tag = null
            }

            ViewUtil.disableMarquee(view)
        }
    }

    /** YouNew: all cards of a row have the same height, but under a title of one line the details move up to it. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)

        val title: TextView = findViewById(R.id.title_text) ?: return
        val emptyLines = if (title.lineCount > 0) (title.maxLines - title.lineCount).coerceIn(0, 1) else 0
        findViewById<TextView>(R.id.content_text)?.translationY = -emptyLines * title.lineHeight.toFloat()
    }

    /**
     * Sets the badge text.
     */
    fun setBadgeText(text: String?) {
        if (isBadgeEnabled) {
            complexImageView?.setBadgeText(text)
        }
    }

    fun setBadgeColor(color: Int) {
        complexImageView?.setBadgeColor(color)
    }

    /**
     * Sets the progress.
     */
    fun setProgress(percent: Int) {
        complexImageView?.setProgress(percent)
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)

        if (isCardTextAutoScrollEnabled) {
            enableTitleAnimation(selected)
            enableContentAnimation(selected)
        }

        enableVideoPreview(selected)
    }

    override fun performClick(): Boolean {
        complexImageView?.stopPlayback(true)

        return super.performClick()
    }

    override fun performLongClick(): Boolean {
        complexImageView?.stopPlayback(true)

        return super.performLongClick()
    }

    private fun enableVideoPreview(selected: Boolean) {
        if (selected) {
            complexImageView?.startPlayback()
        } else {
            complexImageView?.stopPlayback()
        }
    }

    fun setPreview(video: Video?) {
        complexImageView?.setPreview(video)
    }

    fun setMute(muted: Boolean) {
        complexImageView?.setMute(muted)
    }

    fun setTitleLinesNum(lines: Int) {
        val titleView: TextView? = findViewById(R.id.title_text)

        if (titleView == null || lines <= 0) {
            return
        }

        titleView.maxLines = lines
        titleView.setLines(lines)
    }

    fun setContentLinesNum(lines: Int) {
        val contentView: TextView? = findViewById(R.id.content_text)

        if (contentView == null || lines <= 0) {
            return
        }

        contentView.maxLines = lines
        contentView.setLines(lines)
    }

    fun enableBadge(enabled: Boolean) {
        isBadgeEnabled = enabled
    }

    fun enableTextAutoScroll(enabled: Boolean) {
        isCardTextAutoScrollEnabled = enabled
    }

    fun setTextScrollSpeed(speed: Float) {
        ViewUtil.setTextScrollSpeed(findViewById(R.id.title_text), speed)
        ViewUtil.setTextScrollSpeed(findViewById(R.id.content_text), speed)
    }

    fun enableTitle(enabled: Boolean) {
        ViewUtil.enableView(findViewById(R.id.title_text), enabled)
    }

    fun enableContent(enabled: Boolean) {
        ViewUtil.enableView(findViewById(R.id.content_text), enabled)
    }

    /**
     * Enables or disables adjustment of view bounds on the main image.
     */
    override fun setMainImageAdjustViewBounds(adjustViewBounds: Boolean) {
        super.setMainImageAdjustViewBounds(adjustViewBounds)
        complexImageView?.setMainImageAdjustViewBounds(adjustViewBounds)
    }

    /**
     * Sets the ScaleType of the main image.
     */
    override fun setMainImageScaleType(scaleType: ScaleType?) {
        super.setMainImageScaleType(scaleType)
        complexImageView?.setMainImageScaleType(scaleType)
    }

    /**
     * Sets the layout dimensions of the ImageView.
     */
    override fun setMainImageDimensions(width: Int, height: Int) {
        super.setMainImageDimensions(width, height)
        complexImageView?.setMainImageDimensions(width, height)
    }
}
