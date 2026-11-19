package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.leanback.widget.BaseCardView
import com.liskovsoft.smartyoutubetv2.tv.R

class IconCardView : BaseCardView {
    private var layout: RelativeLayout? = null
    private var icon: ImageView? = null
    private var title: TextView? = null
    private var value: TextView? = null

    constructor(context: Context, styleResId: Int) : super(ContextThemeWrapper(context, styleResId), null, 0) {
        buildCardView(styleResId)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
            super(getStyledContext(context, attrs, defStyleAttr), attrs, defStyleAttr) {
        buildCardView(getImageCardViewStyle(context, attrs, defStyleAttr))
    }

    constructor(context: Context) : this(context, null as AttributeSet?)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, R.attr.imageCardViewStyle)

    private fun buildCardView(styleResId: Int) {
        // Make sure the ImageCardView is focusable.
        setFocusable(true)
        setFocusableInTouchMode(true)
        //setCardType(CARD_TYPE_INFO_UNDER)
        cardType = CARD_TYPE_MAIN_ONLY
        setBackgroundResource(R.color.primary_dark)
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.view_options_item, this)
        layout = view.findViewById(R.id.layout_option_card)
        icon = view.findViewById(R.id.image_option)
        title = view.findViewById(R.id.text_option_title)
        value = view.findViewById(R.id.text_option_value)
        val cardAttrs = context.obtainStyledAttributes(styleResId, R.styleable.lbImageCardView)
        cardAttrs.recycle()
    }

    fun setMainImageDimensions(width: Int, height: Int) {
        val optionLayout = layout ?: return
        val lp = optionLayout.layoutParams
        lp.width = width
        lp.height = height
        optionLayout.layoutParams = lp
    }

    fun setOptionIcon(drawable: Drawable?) {
        icon?.setImageDrawable(drawable)
    }

    fun setOptionTitleText(titleText: String?) {
        title?.text = titleText
    }

    fun setOptionValueText(valueText: String?) {
        value?.text = valueText
    }

    override fun hasOverlappingRendering(): Boolean {
        return false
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
