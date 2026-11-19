package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.videoview

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.leanback.widget.BaseCardView
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.vineyard.NetworkUtil

class VideoCardView : BaseCardView {
    private lateinit var previewCard: PreviewCardView
    private var infoArea: ViewGroup? = null
    private var titleView: TextView? = null
    private var contentView: TextView? = null
    private var attachedToWindow = false

    constructor(context: Context, styleResId: Int) : super(ContextThemeWrapper(context, styleResId), null, 0) {
        buildImageCardView(styleResId)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
            super(getStyledContext(context, attrs, defStyleAttr), attrs, defStyleAttr) {
        buildImageCardView(getImageCardViewStyle(context, attrs, defStyleAttr))
    }

    constructor(context: Context) : this(context, null as AttributeSet?)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, R.attr.imageCardViewStyle)

    override fun hasOverlappingRendering(): Boolean {
        return false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attachedToWindow = true
        if (previewCard.imageView.alpha == 0f) fadeIn()
    }

    override fun onDetachedFromWindow() {
        val imageView = previewCard.imageView
        attachedToWindow = false
        imageView.animate().cancel()
        imageView.alpha = 1f
        super.onDetachedFromWindow()
    }

    private fun buildImageCardView(styleResId: Int) {
        // Make sure the ImageCardView is focusable.
        setFocusable(true)
        setFocusableInTouchMode(true)

        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.lb_video_card_view, this)

        previewCard = view.findViewById(R.id.layout_preview_card)
        val info: ViewGroup = view.findViewById(R.id.info_field)
        infoArea = info

        val cardAttrs = context.obtainStyledAttributes(styleResId, R.styleable.lbImageCardView)
        val cardType = cardAttrs.getInt(R.styleable.lbImageCardView_lbImageCardViewType, CARD_TYPE_FLAG_IMAGE_ONLY)
        val hasImageOnly = cardType == CARD_TYPE_FLAG_IMAGE_ONLY
        val hasTitle = cardType and CARD_TYPE_FLAG_TITLE == CARD_TYPE_FLAG_TITLE
        val hasContent = cardType and CARD_TYPE_FLAG_CONTENT == CARD_TYPE_FLAG_CONTENT

        if (hasImageOnly) {
            removeView(info)
            cardAttrs.recycle()
            return
        }

        // Create children
        if (hasTitle) {
            val title = inflater.inflate(R.layout.lb_image_card_view_themed_title, info, false) as TextView
            titleView = title
            info.addView(title)
        }

        if (hasContent) {
            val content = inflater.inflate(R.layout.lb_image_card_view_themed_content, info, false) as TextView
            contentView = content
            info.addView(content)
        }

        // Backward compatibility: Newly created ImageCardViews should change
        // the InfoArea's background color in XML using the corresponding style.
        // However, since older implementations might make use of the
        // 'infoAreaBackground' attribute, we have to make sure to support it.
        // If the user has set a specific value here, it will differ from null.
        // In this case, we do want to override the value set in the style.
        val background = cardAttrs.getDrawable(R.styleable.lbImageCardView_infoAreaBackground)
        if (background != null) {
            setInfoAreaBackground(background)
        }

        cardAttrs.recycle()
    }

    /**
     * Returns the main image view.
     */
    val mainImageView: ImageView
        get() = previewCard.imageView

    /**
     * Sets the layout dimensions of the ImageView.
     */
    fun setMainContainerDimensions(width: Int, height: Int) {
        val lp = previewCard.layoutParams
        lp.width = width
        lp.height = height
        previewCard.layoutParams = lp
    }

    /**
     * Sets the info area background drawable.
     */
    fun setInfoAreaBackground(drawable: Drawable?) {
        infoArea?.background = drawable
    }

    fun setVideoUrl(url: String?) {
        previewCard.setVideoUrl(url)
    }

    fun startVideo() {
        if (NetworkUtil.isNetworkConnected(context)) {
            previewCard.setLoading()
        }
    }

    fun stopVideo() {
        previewCard.setFinished()
    }

    /**
     * Sets the title text.
     */
    fun setTitleText(text: CharSequence?) {
        titleView?.text = text
    }

    /**
     * Sets the content text.
     */
    fun setContentText(text: CharSequence?) {
        contentView?.text = text
    }

    private fun fadeIn() {
        val imageView = previewCard.imageView
        imageView.alpha = 0f
        if (attachedToWindow) {
            val duration = imageView.resources.getInteger(android.R.integer.config_shortAnimTime)
            imageView.animate().alpha(1f).duration = duration.toLong()
        }
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        // BaseCardView's constructor can call this before the preview card exists
        if (!this::previewCard.isInitialized) {
            return
        }
        if (selected) {
            startVideo()
        } else {
            stopVideo()
        }
    }

    companion object {
        const val CARD_TYPE_FLAG_IMAGE_ONLY = 0
        const val CARD_TYPE_FLAG_TITLE = 1
        const val CARD_TYPE_FLAG_CONTENT = 2

        private fun getStyledContext(context: Context, attrs: AttributeSet?, defStyleAttr: Int): Context {
            val style = getImageCardViewStyle(context, attrs, defStyleAttr)
            return ContextThemeWrapper(context, style)
        }

        private fun getImageCardViewStyle(context: Context, attrs: AttributeSet?, @Suppress("UNUSED_PARAMETER") defStyleAttr: Int): Int {
            // Read style attribute defined in XML layout.
            var style = attrs?.styleAttribute ?: 0
            if (style == 0) {
                // Not found? Read global ImageCardView style from Theme attribute.
                val styledAttrs = context.obtainStyledAttributes(R.styleable.LeanbackTheme)
                style = styledAttrs.getResourceId(R.styleable.LeanbackTheme_imageCardViewStyle, 0)
                styledAttrs.recycle()
            }
            return style
        }
    }
}
