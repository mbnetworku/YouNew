package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.Pair
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class ChannelCardPresenter : LongClickPresenter() {
    private var defaultBackgroundColor = 0
    private var defaultTextColor = 0
    private var selectedBackgroundColor = 0
    private var newContentBackgroundColor = 0
    private var selectedTextColor = 0
    private var width = 0
    private var height = 0

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val context = parent.context

        defaultBackgroundColor = ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardDefaultBackground))
        defaultTextColor = ContextCompat.getColor(context, R.color.card_default_text)
        newContentBackgroundColor = ContextCompat.getColor(context, R.color.dark_red)
        selectedBackgroundColor = ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardSelectedBackground))
        selectedTextColor = ContextCompat.getColor(context, R.color.card_selected_text_grey)

        updateDimensions(context)

        @SuppressLint("InflateParams")
        val container = LayoutInflater.from(context).inflate(R.layout.channel_card, null)
        // YouNew: YouTube TV look - no card box, grey rounded highlight on the focused channel
        container.setBackgroundColor(Color.TRANSPARENT)
        ViewUtil.enableSingleClick(container) // one mouse click
        val wrapper = container.findViewById<View>(R.id.channel_card_wrapper)

        val textView = container.findViewById<TextView>(R.id.channel_title)
        textView.setTextColor(CHANNEL_TEXT)

        val autoScrollEnabled = isCardTextAutoScrollEnabled(context)
        if (autoScrollEnabled) {
            ViewUtil.setTextScrollSpeed(textView, getCardTextScrollSpeed(context))
        }

        // YouNew: the mouse over a channel lights it a little (focus lights it more)
        container.setOnHoverListener { v, event ->
            val action = event.actionMasked
            if (action == MotionEvent.ACTION_HOVER_ENTER && !v.isFocused) {
                wrapper.setBackgroundResource(R.drawable.channel_row_hover)
            } else if (action == MotionEvent.ACTION_HOVER_EXIT && !v.isFocused) {
                wrapper.setBackgroundResource(0)
            }
            false
        }

        container.setOnFocusChangeListener { _, hasFocus ->
            wrapper.setBackgroundResource(if (hasFocus) R.drawable.channel_row_focused else 0)

            if (autoScrollEnabled) {
                if (hasFocus) {
                    ViewUtil.enableMarquee(textView)
                } else {
                    ViewUtil.disableMarquee(textView)
                }
            }
        }

        return ViewHolder(container)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        super.onBindViewHolder(viewHolder, item)

        val view = viewHolder.view
        val context = view.context
        val video = item as Video

        ViewUtil.setDimensions(view.findViewById(R.id.channel_card_wrapper), width, -1) // don't do auto height

        val textView = view.findViewById<TextView>(R.id.channel_title)
        textView.text = video.getTitle()

        // We should setup props each time because object may be reused by the underlying RecyclerView
        // Channels with new videos are shown in bold
        textView.setTypeface(null, if (video.hasNewContent) Typeface.BOLD else Typeface.NORMAL)
        textView.setTag(R.id.channel_new_content, if (video.hasNewContent) true else null)

        // YouNew: new videos: red ring around the picture, red dot, and a "New videos" line under the name
        view.findViewById<View>(R.id.channel_avatar_frame)
            .setBackgroundResource(if (video.hasNewContent) R.drawable.channel_avatar_ring_new else 0)
        view.findViewById<View>(R.id.channel_new_dot).visibility = if (video.hasNewContent) View.VISIBLE else View.GONE
        view.findViewById<View>(R.id.channel_subtitle).visibility = if (video.hasNewContent) View.VISIBLE else View.GONE

        val imageView = view.findViewById<ImageView>(R.id.channel_image)
        imageView.visibility = View.VISIBLE

        Glide.with(context)
            .load(video.cardImageUrl)
            .apply(ViewUtil.glideOptions())
            .apply(RequestOptions.circleCropTransform()) // round picture
            .listener(errorListener)
            .into(imageView)
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        // Remove references to images so that the garbage collector can free up memory.
        viewHolder.view.findViewById<ImageView>(R.id.channel_image).setImageDrawable(null)
    }

    private fun updateDimensions(context: Context) {
        val dimens = getCardDimensPx(context)

        width = dimens.first
        height = dimens.second
    }

    protected open fun getCardDimensPx(context: Context): Pair<Int, Int> {
        return GridFragmentHelper.getCardDimensPx(
            context, R.dimen.channel_card_width,
            R.dimen.channel_card_height,
            MainUIData.instance(context).videoGridScale,
            true
        )
    }

    protected open fun isCardTextAutoScrollEnabled(context: Context): Boolean =
        MainUIData.instance(context).isCardTextAutoScrollEnabled

    protected open fun getCardTextScrollSpeed(context: Context): Float = MainUIData.instance(context).cardTextScrollSpeed

    private val errorListener: RequestListener<Drawable> = object : RequestListener<Drawable> {
        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>?, isFirstResource: Boolean): Boolean {
            Log.e(TAG, "Glide load failed: $e")
            return false
        }

        override fun onResourceReady(resource: Drawable?, model: Any?, target: Target<Drawable>?, dataSource: DataSource?,
                                     isFirstResource: Boolean): Boolean = false
    }

    private companion object {
        const val CHANNEL_TEXT = 0xFFF1F1F1.toInt()
        val TAG: String = VideoCardPresenter::class.java.simpleName
    }
}
