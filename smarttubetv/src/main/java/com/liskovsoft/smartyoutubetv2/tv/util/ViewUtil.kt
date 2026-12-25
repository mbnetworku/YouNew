package com.liskovsoft.smartyoutubetv2.tv.util

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.os.Build.VERSION
import android.text.TextUtils.TruncateAt
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.FocusHighlight
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.VerticalGridView
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextview.MarqueeTextView
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.marqueetextviewcompat.MarqueeTextViewCompat
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.speedmarquee.SpeedMarquee

object ViewUtil {
    /** Focused card zoom factor */
    const val FOCUS_ZOOM_FACTOR = FocusHighlight.ZOOM_FACTOR_SMALL

    /** Dim focused card? */
    const val FOCUS_DIMMER_ENABLED = false

    /** Dim other rows in RowPresenter */
    const val ROW_SELECT_EFFECT_ENABLED = false

    /** Scroll continue threshold */
    const val GRID_SCROLL_CONTINUE_NUM = 10
    /** YouNew: was 4. The next videos are asked for early, so the row has them before the remote gets there. */
    const val ROW_SCROLL_CONTINUE_NUM = 9

    /**
     * YouNew: one mouse click opens an item. Without this the first click only focuses a card
     * (it is focusable in touch mode) and a second click is needed to open it.
     */
    @JvmStatic
    fun enableSingleClick(view: View?) {
        view ?: return

        view.setOnTouchListener { v, event ->
            // short click only: a long press keeps opening the item menu
            if (event.action == MotionEvent.ACTION_UP && !v.isFocused &&
                event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout()) {
                v.requestFocus()
                v.performClick()
                true
            } else {
                false
            }
        }
    }

    /** Checks whether text is truncated (e.g. has ... at the end) */
    @JvmStatic
    fun isTruncated(textView: TextView?): Boolean {
        val layout = textView?.layout ?: return false
        val lines = layout.lineCount
        return lines > 0 && layout.getEllipsisCount(lines - 1) > 0
    }

    @JvmStatic
    fun disableMarquee(vararg textViews: TextView?) {
        if (VERSION.SDK_INT <= 19) { // Android 4: Broken grid layout fix
            return
        }

        for (textView in textViews) {
            textView ?: continue
            textView.ellipsize = TruncateAt.END
            // Line below cause broken grid layout on Android 4 and older
            textView.setHorizontallyScrolling(false)

            applyMarqueeRtlParams(textView, false)
        }
    }

    /** [More info](https://stackoverflow.com/questions/3332924/textview-marquee-not-working) */
    @JvmStatic
    fun enableMarquee(vararg textViews: TextView?) {
        if (VERSION.SDK_INT <= 19) { // Android 4: Broken grid layout fix
            return
        }

        for (textView in textViews) {
            textView ?: continue
            if (isTruncated(textView)) { // multiline scroll fix
                textView.ellipsize = TruncateAt.MARQUEE
                textView.marqueeRepeatLimit = -1
                textView.setHorizontallyScrolling(true)

                applyMarqueeRtlParams(textView, true)
            }
        }
    }

    @JvmStatic
    fun applyMarqueeRtlParams(textView: TextView?, scroll: Boolean) {
        textView ?: return

        if (!Helpers.isTextRTL(textView.text)) {
            // TextView may be reused from rtl context. Do reset.
            // NOTE: don't change text alignment or gravity here, because Setting item's text won't be centered.
            textView.textDirection = View.TEXT_DIRECTION_LTR
            textView.layoutDirection = View.LAYOUT_DIRECTION_LTR
            return
        }

        if (scroll) {
            // Fix: right scrolling on rtl languages
            // Fix: text disappear on rtl languages
            textView.textAlignment = View.TEXT_ALIGNMENT_VIEW_END
            textView.textDirection = View.TEXT_DIRECTION_RTL
            textView.layoutDirection = View.LAYOUT_DIRECTION_RTL
            textView.gravity = Gravity.START
        } else {
            // Fix: text disappear on rtl languages
            textView.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }
    }

    @JvmStatic
    fun setTextScrollSpeed(textView: TextView?, speed: Float) {
        if (VERSION.SDK_INT <= 19) { // Android 4: Broken grid layout fix
            return
        }

        when (textView) {
            is MarqueeTextViewCompat -> textView.setMarqueeSpeedFactor(speed)
            is MarqueeTextView -> textView.marqueeSpeedFactor = speed
            is SpeedMarquee -> textView.speed = speed
        }
    }

    @JvmStatic
    fun enableView(view: View?, enabled: Boolean) {
        view?.visibility = if (enabled) View.VISIBLE else View.GONE
    }

    @JvmStatic
    fun setDimensions(view: View?, width: Int, height: Int) {
        val lp = view?.layoutParams ?: return
        if (width > 0) {
            lp.width = width
        }
        if (height > 0) {
            lp.height = height
        }
        view.layoutParams = lp
    }

    @JvmStatic
    fun isListRowEmpty(obj: Any?): Boolean {
        if (obj is ListRow) {
            val adapter = obj.adapter as VideoGroupObjectAdapter?
            return adapter == null || adapter.isEmpty()
        }

        return true
    }

    @JvmStatic
    fun glideOptions(): RequestOptions {
        return RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.NONE) // ensure start animation from beginning
            .format(DecodeFormat.PREFER_RGB_565) // YouNew: half the memory per thumbnail, faster to decode and draw
            .skipMemoryCache(true) // ensure start animation from beginning
    }

    @JvmStatic
    fun enableTransparentDialog(context: Context?, rootView: View?) {
        if (context == null || rootView == null || VERSION.SDK_INT <= 19) {
            return
        }

        // Usually null. Present only on parent fragment.
        val mainContainer = rootView.findViewById<View>(R.id.settings_preference_fragment_container)
        val mainFrame = rootView.findViewById<View>(R.id.main_frame)
        val itemsContainer = rootView.findViewById<View>(R.id.list)
        val title = rootView.findViewById<View>(R.id.decor_title_container)
        val transparent = ContextCompat.getColor(context, R.color.transparent)

        // Disable shadow outline on parent fragment
        if (mainContainer is FrameLayout && VERSION.SDK_INT >= 21) {
            // ViewOutlineProvider: NoClassDefFoundError on API 19
            mainContainer.outlineProvider = ViewOutlineProvider.BACKGROUND
            mainContainer.background = null // YouNew: no glass either, only the buttons
            mainContainer.clipToOutline = false
        }
        if (mainFrame is LinearLayout) {
            mainFrame.setBackgroundColor(transparent)
        }
        if (itemsContainer is VerticalGridView) {
            // Set background for individual buttons in the list.
            // This is the only way to do this because items haven't been added yet to the container.
            itemsContainer.setOnChildLaidOutListener { _, view, _, _ ->
                view.setBackgroundResource(R.drawable.transparent_dialog_item_bg)
            }
        }
        if (title is FrameLayout) {
            title.setBackgroundColor(transparent)
            title.visibility = View.GONE
        }
    }

    @JvmStatic
    fun enableLeftDialog(context: Context?, rootView: View?) {
        if (context == null || rootView == null || VERSION.SDK_INT <= 19) {
            return
        }

        // Usually null. Present only on parent fragment.
        val mainContainer = rootView.findViewById<View>(R.id.settings_preference_fragment_container)

        if (mainContainer is FrameLayout) {
            (mainContainer.layoutParams as FrameLayout.LayoutParams).gravity = Gravity.START
        }
    }

    @JvmStatic
    fun makeMonochrome(iconView: ImageView?) {
        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(0f)
        iconView?.colorFilter = ColorMatrixColorFilter(colorMatrix)
    }

    @JvmStatic
    fun setGravity(view: View?, gravity: Int) {
        val lp = view?.layoutParams
        if (lp is FrameLayout.LayoutParams) {
            lp.gravity = gravity
            view.layoutParams = lp
        }
    }

    @JvmStatic
    fun setWidth(view: View?, width: Int) {
        val lp = view?.layoutParams ?: return
        lp.width = width
        view.layoutParams = lp
    }

    @JvmStatic
    fun setPadding(view: View?, padding: Int) {
        view?.setPadding(padding, view.paddingTop, padding, view.paddingBottom)
    }

    /** Fix SDK 28+ GridLayoutManager broken navigation when using Japanese fonts */
    @JvmStatic
    fun fixApi28BrokenGridNavigation(textView: TextView?) {
        textView ?: return

        if (VERSION.SDK_INT >= 28) {
            // 1. Disable dynamic line spacing for special characters (prevents expansion for CJK glyphs)
            textView.isFallbackLineSpacing = false
        }

        // 2. Remove system font padding to ensure consistent baseline and height
        textView.includeFontPadding = false

        // 3. Add fixed internal padding to create a "safe zone" for both Latin and Japanese text
        val paddingExtra = (4 * textView.resources.displayMetrics.density).toInt()
        textView.setPadding(textView.paddingLeft, paddingExtra, textView.paddingRight, paddingExtra)
    }
}
