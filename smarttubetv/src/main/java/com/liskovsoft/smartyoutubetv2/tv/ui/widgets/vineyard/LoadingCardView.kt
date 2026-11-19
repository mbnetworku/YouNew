package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard

import android.content.Context
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.leanback.widget.BaseCardView
import com.liskovsoft.smartyoutubetv2.tv.R

class LoadingCardView : BaseCardView {
    private var progressBar: View? = null

    constructor(context: Context, styleResId: Int) : super(ContextThemeWrapper(context, styleResId), null, 0) {
        buildLoadingCardView(styleResId)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
            super(getStyledContext(context, attrs, defStyleAttr), attrs, defStyleAttr) {
        buildLoadingCardView(getImageCardViewStyle(context, attrs, defStyleAttr))
    }

    constructor(context: Context) : this(context, null as AttributeSet?)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, R.attr.imageCardViewStyle)

    override fun hasOverlappingRendering(): Boolean {
        return false
    }

    private fun buildLoadingCardView(styleResId: Int) {
        setFocusable(false)
        setFocusableInTouchMode(false)
        cardType = CARD_TYPE_MAIN_ONLY
        setBackgroundResource(R.color.primary_light)

        val inflater = LayoutInflater.from(context)
        inflater.inflate(R.layout.view_loading_card, this)
        val cardAttrs = context.obtainStyledAttributes(styleResId, R.styleable.lbImageCardView)
        progressBar = findViewById(R.id.progress_indicator)

        cardAttrs.recycle()
    }

    fun isLoading(isLoading: Boolean) {
        progressBar?.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private companion object {
        fun getStyledContext(context: Context, attrs: AttributeSet?, defStyleAttr: Int): Context {
            val style = getImageCardViewStyle(context, attrs, defStyleAttr)
            return ContextThemeWrapper(context, style)
        }

        fun getImageCardViewStyle(context: Context, attrs: AttributeSet?, @Suppress("UNUSED_PARAMETER") defStyleAttr: Int): Int {
            var style = attrs?.styleAttribute ?: 0
            if (style == 0) {
                val styledAttrs = context.obtainStyledAttributes(R.styleable.LeanbackTheme)
                style = styledAttrs.getResourceId(R.styleable.LeanbackTheme_imageCardViewStyle, 0)
                styledAttrs.recycle()
            }
            return style
        }
    }
}
