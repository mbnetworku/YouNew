package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.liskovsoft.smartyoutubetv2.common.app.models.data.ChannelInfo
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * YouNew: the top of a channel page, like on YouTube: a round picture, the name, the subscribers and the buttons
 * Subscribe, Search and Sort. It is the first row of the page.
 */
class ChannelTitlePresenter : RowPresenter() {
    /** The row itself: what it shows, and what its buttons do. */
    abstract class Title : Row() {
        internal var onChanged: (() -> Unit)? = null

        abstract fun getInfo(): ChannelInfo
        abstract fun onSubscribe()
        abstract fun onSearch()
        abstract fun onSort()

        /** Shows the new name, picture or subscription. */
        fun update() {
            onChanged?.invoke()
        }
    }

    init {
        headerPresenter = null
        selectEffectEnabled = false
    }

    override fun createRowViewHolder(parent: ViewGroup): RowPresenter.ViewHolder = Holder(TitleView(parent.context))

    override fun onBindRowViewHolder(vh: RowPresenter.ViewHolder, item: Any?) {
        super.onBindRowViewHolder(vh, item)

        val title = item as Title
        val view = vh.view as TitleView
        view.subscribe.setOnClickListener { title.onSubscribe() }
        view.search.setOnClickListener { title.onSearch() }
        view.sort.setOnClickListener { title.onSort() }
        title.onChanged = { view.show(title.getInfo()) }
        view.show(title.getInfo())
    }

    override fun onUnbindRowViewHolder(vh: RowPresenter.ViewHolder) {
        (vh.rowObject as? Title)?.onChanged = null
        super.onUnbindRowViewHolder(vh)
    }

    private class Holder(view: View) : RowPresenter.ViewHolder(view)

    /** The picture, the texts and the buttons. */
    private class TitleView(context: Context) : LinearLayout(context) {
        private val image = ImageView(context)
        private val name = text(24f, true, R.color.yn_text_strong)
        private val subscribers = text(14f, false, R.color.yn_muted)
        val subscribe = button(R.string.younew_subscribe)
        val search = button(R.string.settings_search)
        val sort = button(R.string.search_sorting)
        private var shownImage: String? = null

        init {
            val side = resources.getDimensionPixelSize(R.dimen.channel_page_start)
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.channel_title_height))
            setPadding(side, dp(4), side, dp(14))

            image.setBackgroundResource(R.drawable.channel_picture_bg)
            addView(image, LayoutParams(dp(92), dp(92)).apply { marginEnd = dp(20) })

            val texts = LinearLayout(context)
            texts.orientation = VERTICAL
            texts.addView(name)
            texts.addView(subscribers)
            val buttons = LinearLayout(context)
            for (button in arrayOf(subscribe, search, sort)) {
                buttons.addView(button, LayoutParams(LayoutParams.WRAP_CONTENT, dp(34)).apply { marginEnd = dp(10) })
            }
            texts.addView(buttons, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
            addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        }

        fun show(info: ChannelInfo) {
            name.text = info.name ?: context.getString(R.string.content_type_channel)
            subscribers.text = info.subscribers
            subscribers.visibility = if (TextUtils.isEmpty(info.subscribers)) INVISIBLE else VISIBLE
            image.visibility = if (info.isComplete && info.imageUrl == null) GONE else VISIBLE
            subscribe.setText(if (info.isSubscribed) R.string.younew_subscribed else R.string.younew_subscribe)

            if (info.imageUrl != null && info.imageUrl != shownImage) {
                shownImage = info.imageUrl
                Glide.with(context.applicationContext)
                    .load(info.imageUrl)
                    .apply(RequestOptions.circleCropTransform())
                    .into(image)
            }
        }

        private fun text(size: Float, isBold: Boolean, color: Int): TextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            typeface = AppLook.typeface(context, isBold)
            setTextColor(ContextCompat.getColor(context, color))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            textAlignment = TEXT_ALIGNMENT_VIEW_START // an English name on an Arabic page stands next to the picture too
        }

        /** A small piece of glass, brighter when focused. */
        private fun button(label: Int): TextView = text(14f, true, R.color.yn_text).apply {
            setText(label)
            gravity = Gravity.CENTER
            textAlignment = TEXT_ALIGNMENT_GRAVITY
            minWidth = dp(96)
            setPadding(dp(18), 0, dp(18), 0)
            setBackgroundResource(R.drawable.topic_chip_bg)
            setTextColor(ContextCompat.getColorStateList(context, R.color.topic_chip_text))
            isFocusable = true
            isFocusableInTouchMode = true
            ViewUtil.enableSingleClick(this)
        }

        private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
    }
}
