package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build.VERSION
import android.text.TextUtils
import android.util.Pair
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Presenter
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import kotlin.math.roundToInt

/*
 * A CardPresenter is used to generate Views and bind Objects to them on demand.
 * It contains an Image CardView
 */
open class VideoCardPresenter : LongClickPresenter() {
    private var defaultBackgroundColor = -1
    private var defaultTextColor = -1
    private var selectedBackgroundColor = -1
    private var selectedTextColor = -1
    private var titleColor = 0
    private var titleSelectedColor = 0
    private var channelColor = 0
    private var cardPreviewType = 0
    private var thumbQuality = 0
    private var width = 0
    private var height = 0
    private var isWide = false

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val context = parent.context

        defaultBackgroundColor = ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardDefaultBackground))
        defaultTextColor = ContextCompat.getColor(context, R.color.card_default_text)
        selectedBackgroundColor = ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardSelectedBackground))
        selectedTextColor = ContextCompat.getColor(context, R.color.card_selected_text_grey)

        titleColor = ContextCompat.getColor(context, R.color.yn_card_title)
        titleSelectedColor = ContextCompat.getColor(context, R.color.yn_text_strong)
        channelColor = ContextCompat.getColor(context, R.color.yn_muted)

        cardPreviewType = getCardPreviewType(context)
        thumbQuality = getThumbQuality(context)

        isCardMultilineTitleEnabled(context)
        val isCardMultilineSubtitleEnabled = isCardMultilineSubtitleEnabled(context)
        val isCardTextAutoScrollEnabled = isCardTextAutoScrollEnabled(context)
        val cardTextScrollSpeed = getCardTextScrollSpeed(context)

        updateDimensions(context)

        val cardView = object : ComplexImageCardView(context) {
            override fun setSelected(selected: Boolean) {
                updateCardBackgroundColor(this, selected || hasFocus())
                super.setSelected(selected)
            }

            override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
                super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
                updateCardBackgroundColor(this, gainFocus || isSelected)
            }
        }

        cardView.setTitleLinesNum(2) // YouTube TV: titles up to 2 lines
        isWide = width >= WIDE_CARD_DP * context.resources.displayMetrics.density
        cardView.setContentLinesNum(if (isCardMultilineSubtitleEnabled && !isWide) 2 else 1)
        styleTexts(cardView)
        cardView.enableTextAutoScroll(isCardTextAutoScrollEnabled)
        cardView.setTextScrollSpeed(cardTextScrollSpeed)
        cardView.isFocusable = true
        cardView.isFocusableInTouchMode = true
        ViewUtil.enableSingleClick(cardView) // one mouse click plays the video
        cardView.enableBadge(isBadgeEnabled())
        cardView.enableTitle(isTitleEnabled())
        cardView.enableContent(isContentEnabled())
        cardView.setBackgroundColor(Color.TRANSPARENT)
        styleThumbnail(cardView)
        updateCardBackgroundColor(cardView, false)
        return ViewHolder(cardView)
    }

    /** YouNew: bold titles like on YouTube, larger on the large cards. */
    private fun styleTexts(card: ComplexImageCardView) {
        card.findViewById<TextView>(R.id.title_text)?.let {
            it.typeface = AppLook.typeface(card.context, true)
            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isWide) 17f else 15f)
        }
        card.findViewById<TextView>(R.id.content_text)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
    }

    /** YouNew: some lists have only spaces between the views and the age. */
    private fun tidyDetails(text: CharSequence?): CharSequence? =
        if (text != null && WIDE_GAP.containsMatchIn(text)) WIDE_GAP.replace(text, DETAILS_DIVIDER) else text

    /**
     * YouNew: "channel • views • age" in one line. If it is too long, the name of the channel is cut, not the age.
     */
    private fun fitDetails(text: CharSequence?, view: TextView?): CharSequence? {
        if (text == null || view == null || width <= 0) {
            return text
        }

        val paint = view.paint
        val room = width - 4 * view.resources.displayMetrics.density
        val cut = text.indexOf(DETAILS_DIVIDER)

        if (cut <= 0 || paint.measureText(text, 0, text.length) <= room) {
            return text
        }

        val rest = text.subSequence(cut, text.length)
        val nameRoom = room - paint.measureText(rest, 0, rest.length)

        return if (nameRoom < room / 5) text
            else TextUtils.concat(TextUtils.ellipsize(text.subSequence(0, cut), paint, nameRoom, TextUtils.TruncateAt.END), rest)
    }

    private fun updateCardBackgroundColor(view: ComplexImageCardView, selected: Boolean) {
        // YouTube TV look: no grey box behind the text, white title, grey channel line,
        // and a white rounded ring around the thumbnail when the card is focused.
        view.findViewById<View>(R.id.info_field)?.setBackgroundColor(Color.TRANSPARENT)

        view.findViewById<TextView>(R.id.title_text)?.setTextColor(if (selected) titleSelectedColor else titleColor)
        view.findViewById<TextView>(R.id.content_text)?.setTextColor(channelColor)

        showFocusRing(view, selected)
    }

    /**
     * YouNew: fades the white ring around the thumbnail in or out. It is drawn above everything in the thumbnail box
     * and follows the picture's real place, so it needs no view of its own (that view never showed up on the TV).
     */
    private fun showFocusRing(card: ComplexImageCardView, show: Boolean) {
        val box = card.findViewById<ViewGroup>(R.id.main_image_wrapper) ?: return
        var ring = box.getTag(R.id.card_focus_ring) as? Drawable

        if (ring == null) {
            if (!show) {
                return
            }

            val newRing = ContextCompat.getDrawable(card.context, R.drawable.card_focus_ring)?.mutate() ?: return
            newRing.alpha = 0
            box.setTag(R.id.card_focus_ring, newRing)
            box.overlay.add(newRing)

            val image: View = card.mainImageView
            // The picture gets its size later than the focus, and another one when the card is used again
            image.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ -> newRing.setBounds(left, top, right, bottom) }
            newRing.setBounds(image.left, image.top, image.right, image.bottom)
            ring = newRing
        }

        val target = if (show) 255 else 0
        (box.getTag(R.id.card_focus_ring_animator) as? ObjectAnimator)?.cancel()
        if (ring.alpha == target) {
            return // nothing to change (selected and focused are both reported)
        }
        val animator = ObjectAnimator.ofInt(ring, "alpha", ring.alpha, target)
        animator.duration = if (show) 120L else 90L
        box.setTag(R.id.card_focus_ring_animator, animator)
        animator.start()
    }
    // Clips each video thumbnail to the same rounded corners on Android 5 and newer.
    private fun styleThumbnail(view: ComplexImageCardView) {
        val density = view.resources.displayMetrics.density
        view.mainImageView.setBackgroundColor(ContextCompat.getColor(view.context, R.color.yn_picture)) // grey, like the skeleton, until the picture comes (was a black hole)
        if (VERSION.SDK_INT >= 21) {
            val radius = 12 * density
            val image: View = view.mainImageView
            image.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, radius)
                }
            }
            image.clipToOutline = true
        }
    }

    override fun onBindViewHolder(viewHolder: Presenter.ViewHolder, item: Any?) {
        super.onBindViewHolder(viewHolder, item)

        val video = item as Video

        val cardView = viewHolder.view as ComplexImageCardView
        val context = cardView.context

        cardView.titleText = video.getTitle()
        val details = tidyDetails(video.getSecondTitle())
        cardView.contentText = if (isWide) fitDetails(details, cardView.findViewById(R.id.content_text)) else details
        // Count progress that very close to zero. E.g. when user closed video immediately.
        cardView.setProgress(if (video.percentWatched > 0 && video.percentWatched < 1) 1 else video.percentWatched.roundToInt())
        cardView.setBadgeText(
            when {
                video.hasNewContent -> context.getString(R.string.badge_new_content)
                video.isLive -> context.getString(R.string.badge_live)
                video.isShorts -> context.getString(R.string.header_shorts).uppercase()
                else -> video.badge
            }
        )
        cardView.setBadgeColor(
            ContextCompat.getColor(context, if (video.hasNewContent || video.isLive || video.isUpcoming) R.color.yn_live_badge else R.color.yn_time_badge)
        )

        if (cardPreviewType != MainUIData.CARD_PREVIEW_DISABLED) {
            cardView.setPreview(video)
            cardView.setMute(cardPreviewType == MainUIData.CARD_PREVIEW_MUTED)
        }

        cardView.setMainImageDimensions(width, height)

        if (context is Activity && context.isDestroyed) {
            // Glide.with(context): IllegalArgumentException: You cannot start a load for a destroyed activity
            return
        }

        Glide.with(context)
            .load(ClickbaitRemover.updateThumbnail(video, thumbQuality))
            .apply(ViewUtil.glideOptions())
            // improve image compression on low end devices
            .override(width, height)
            .skipMemoryCache(false) // YouNew: keep thumbnails in memory so scrolling back is instant
            // Cache makes app crashing on old android versions
            .diskCacheStrategy(if (VERSION.SDK_INT > 21) DiskCacheStrategy.ALL else DiskCacheStrategy.NONE)
            .listener(errorListener)
            .error(
                // Updated thumbnail url not found
                Glide.with(context)
                    .load(video.cardImageUrl) // always working
                    .apply(ViewUtil.glideOptions())
                    .listener(errorListener)
                    .error(R.drawable.card_placeholder)
            )
            .into(cardView.mainImageView)
    }

    override fun onUnbindViewHolder(viewHolder: Presenter.ViewHolder) {
        super.onUnbindViewHolder(viewHolder)

        val cardView = viewHolder.view as ComplexImageCardView

        // Remove references to images so that the garbage collector can free up memory.
        cardView.badgeImage = null
        cardView.mainImage = null

        // Cleanup Glide resources.
        Glide.with(cardView.context.applicationContext).clear(cardView.mainImageView)
    }

    private fun updateDimensions(context: Context) {
        val dimens = getCardDimensPx(context)

        width = dimens.first
        height = dimens.second
    }

    protected open fun getCardDimensPx(context: Context): Pair<Int, Int> {
        return GridFragmentHelper.getCardDimensPx(context, R.dimen.card_width, R.dimen.card_height,
            MainUIData.instance(context).videoGridScale)
    }

    protected open fun isCardTextAutoScrollEnabled(context: Context): Boolean =
        MainUIData.instance(context).isCardTextAutoScrollEnabled

    protected open fun getCardPreviewType(context: Context): Int = MainUIData.instance(context).cardPreviewType

    protected open fun isCardMultilineTitleEnabled(context: Context): Boolean =
        MainUIData.instance(context).isCardMultilineTitleEnabled

    protected open fun isCardMultilineSubtitleEnabled(context: Context): Boolean =
        MainUIData.instance(context).isCardMultilineSubtitleEnabled

    protected open fun getCardTextScrollSpeed(context: Context): Float = MainUIData.instance(context).cardTextScrollSpeed

    protected open fun getThumbQuality(context: Context): Int = MainUIData.instance(context).thumbQuality

    protected open fun isContentEnabled(): Boolean = true

    protected open fun isTitleEnabled(): Boolean = true

    protected open fun isBadgeEnabled(): Boolean = true

    private val errorListener: RequestListener<Drawable> = object : RequestListener<Drawable> {
        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>?, isFirstResource: Boolean): Boolean {
            Log.e(TAG, "Glide load failed: $e")
            return false
        }

        override fun onResourceReady(resource: Drawable?, model: Any?, target: Target<Drawable>?, dataSource: DataSource?,
                                     isFirstResource: Boolean): Boolean = false
    }

    private companion object {
        val TAG: String = VideoCardPresenter::class.java.simpleName
        const val WIDE_CARD_DP = 300
        const val DETAILS_DIVIDER = " • "
        val WIDE_GAP = Regex("[ \\u00A0]*(\\u00A0 | \\u00A0)[ \\u00A0]*")
    }
}
