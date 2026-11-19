package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard

import android.content.Context
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.BaseCardView
import com.liskovsoft.smartyoutubetv2.tv.R

// open: TagPresenter makes an anonymous subclass that overrides setSelected
open class TagCardView : BaseCardView {
    private var tagNameText: TextView? = null
    private var resultImage: ImageView? = null

    constructor(context: Context, styleResId: Int) : super(ContextThemeWrapper(context, styleResId), null, 0) {
        buildLoadingCardView(styleResId)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
            super(getStyledContext(context, attrs, defStyleAttr), attrs, defStyleAttr) {
        buildLoadingCardView(getImageCardViewStyle(context, attrs, defStyleAttr))
    }

    constructor(context: Context) : this(context, null as AttributeSet?)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, R.attr.imageCardViewStyle)

    private fun buildLoadingCardView(styleResId: Int) {
        setFocusable(false)
        setFocusableInTouchMode(false)
        cardType = CARD_TYPE_MAIN_ONLY
        setBackgroundResource(R.color.primary_light)
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.view_tag_card, this)
        tagNameText = view.findViewById(R.id.text_tag_name)
        resultImage = view.findViewById(R.id.image_icon)
        val cardAttrs = context.obtainStyledAttributes(styleResId, R.styleable.lbImageCardView)
        cardAttrs.recycle()
    }

    fun setCardText(string: String?) {
        tagNameText?.text = string
    }

    fun setCardIcon(resource: Int) {
        resultImage?.visibility = View.VISIBLE
        resultImage?.setImageDrawable(ContextCompat.getDrawable(context, resource))
    }

    override fun hasOverlappingRendering(): Boolean {
        return false
    }

    fun setTextColor(color: Int) {
        tagNameText?.setTextColor(color)
    }

    private companion object {
        fun getStyledContext(context: Context, attrs: AttributeSet?, defStyleAttr: Int): Context {
            val style = getImageCardViewStyle(context, attrs, defStyleAttr)
            return ContextThemeWrapper(context, style)
        }

        fun getImageCardViewStyle(context: Context, attrs: AttributeSet?, @Suppress("UNUSED_PARAMETER") defStyleAttr: Int): Int {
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
