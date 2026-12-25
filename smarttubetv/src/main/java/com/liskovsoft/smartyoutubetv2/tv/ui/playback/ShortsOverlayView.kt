package com.liskovsoft.smartyoutubetv2.tv.ui.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.SimpleTarget
import com.bumptech.glide.request.transition.Transition
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * YouNew: the YouTube TV style Shorts screen, drawn over the player while a Short is playing.
 *
 * A dark blue background fills everything around the vertical video, a rounded white frame
 * outlines the video, a thin progress line runs along its bottom and a play sign shows when paused.
 * The title, channel and the Like / Dislike / Subscribe / Channel buttons are shown on the right.
 *
 * The overlay only draws and reports clicks. The [Host] (the player screen) does the work:
 * switching Shorts, play/pause and the button actions.
 */
open class ShortsOverlayView(context: Context) : FrameLayout(context) {
    /** What the overlay needs from the player screen. */
    interface Host {
        fun onShortsButtonClicked(buttonId: Int, buttonState: Int)
        fun onShortsTogglePlay()
        fun getShortsPositionMs(): Long
        fun getShortsDurationMs(): Long
        fun isShortsPlaying(): Boolean
        fun onShortsSectionClicked(sectionId: Int)
    }

    private val mRailIcons: MutableList<ImageView> = ArrayList()
    private var mRailSelected = -1

    private val mBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mAmbientPaint = Paint(Paint.FILTER_BITMAP_FLAG) // smooth stretching = blur
    private val mAmbientRect = RectF()
    private var mAmbient: Bitmap? = null
    private var mAmbientUrl: String? = null
    private val mFramePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mPausePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mPlayIconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mPath = Path()
    private val mHole = RectF()
    private val mInfo: LinearLayout
    private val mTitle: TextView
    private val mChannel: TextView
    private val mButtons: MutableList<ButtonRow> = ArrayList()
    private var mVideoView: View? = null
    private var mHost: Host? = null
    private var mSelected = -1
    private var mSelectedByMouse = false
    private var mProgress = 0f
    private var mPaused = false

    private val mTicker: Runnable = object : Runnable {
        override fun run() {
            updateProgress()
            if (visibility == View.VISIBLE) {
                postDelayed(this, TICK_MS.toLong())
            }
        }
    }

    /** One button on the right: round icon with its label next to it. */
    private inner class ButtonRow(context: Context, val id: Int, val iconResId: Int, val labelResId: Int) {
        val view: LinearLayout = LinearLayout(context)
        val icon: ImageView
        val label: TextView
        val circle = GradientDrawable()
        var state = PlayerUI.BUTTON_OFF
        var isPicture = false // channel avatar: shown as is, never tinted
        var pictureUrl: String? = null

        init {
            view.orientation = LinearLayout.HORIZONTAL
            view.gravity = Gravity.CENTER_VERTICAL
            view.layoutDirection = View.LAYOUT_DIRECTION_LTR // icon always next to the video
            view.setPadding(0, dp(3), 0, dp(3)) // YouNew: compact, so all four buttons always fit on screen
            view.isClickable = true
            view.setOnClickListener { click(mButtons.indexOf(this)) }

            circle.shape = GradientDrawable.OVAL
            circle.setStroke(dp(1), ContextCompat.getColor(context, R.color.yn_glass_button_edge)) // a small piece of glass
            icon = ImageView(context)
            icon.background = circle
            icon.scaleType = ImageView.ScaleType.FIT_CENTER
            icon.setPadding(dp(10), dp(10), dp(10), dp(10))
            icon.setImageDrawable(ContextCompat.getDrawable(context, iconResId))
            view.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))

            label = TextView(context)
            label.textSize = 16f
            label.setSingleLine(true)
            label.ellipsize = TextUtils.TruncateAt.END
            label.setText(labelResId)
            label.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
            val labelParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            labelParams.leftMargin = dp(16)
            view.addView(label, labelParams)
        }

        fun setPicture(picture: Drawable?) {
            isPicture = true
            icon.setPadding(0, 0, 0, 0)
            icon.setImageDrawable(picture)
            refresh(mButtons.indexOf(this) == mSelected)
        }

        fun resetPicture() {
            isPicture = false
            pictureUrl = null
            icon.setPadding(dp(10), dp(10), dp(10), dp(10))
            icon.setImageDrawable(ContextCompat.getDrawable(getContext(), iconResId))
            refresh(mButtons.indexOf(this) == mSelected)
        }

        fun refresh(selected: Boolean) {
            val on = state == PlayerUI.BUTTON_ON
            circle.setColor(if (selected) Color.WHITE else Color.parseColor("#33FFFFFF"))

            if (isPicture) {
                icon.clearColorFilter()
            } else {
                icon.setColorFilter(if (on) COLOR_ON else (if (selected) Color.parseColor("#0F0F0F") else Color.WHITE), PorterDuff.Mode.SRC_IN)
            }

            if (id == R.id.action_subscribe) {
                label.setText(if (on) R.string.younew_shorts_subscribed else labelResId)
            }

            label.setTextColor(if (selected) Color.WHITE else Color.parseColor("#CCCCCC"))
            label.typeface = AppLook.typeface(context, selected)
        }
    }

    init {
        setWillNotDraw(false)
        isFocusable = false

        mFramePaint.style = Paint.Style.STROKE
        mFramePaint.color = Color.WHITE
        mFramePaint.strokeWidth = dp(4).toFloat()
        mTrackPaint.color = Color.parseColor("#66FFFFFF")
        mProgressPaint.color = Color.parseColor("#FF0000")
        mPausePaint.color = Color.parseColor("#99000000")
        mPlayIconPaint.color = Color.WHITE

        mInfo = LinearLayout(context)
        mInfo.orientation = LinearLayout.VERTICAL

        mTitle = TextView(context)
        mTitle.setTextColor(Color.WHITE)
        mTitle.textSize = 22f
        mTitle.typeface = AppLook.typeface(context, true)
        mTitle.maxLines = 2 // YouNew: 2 lines max, long titles must not push the buttons off screen
        mTitle.ellipsize = TextUtils.TruncateAt.END
        mTitle.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt()) // stays readable over the video (upright phone)
        mInfo.addView(mTitle)

        mChannel = TextView(context)
        mChannel.setTextColor(Color.parseColor("#DDDDDD"))
        mChannel.textSize = 16f
        mChannel.setSingleLine(true)
        mChannel.ellipsize = TextUtils.TruncateAt.END
        mChannel.setPadding(0, dp(8), 0, dp(20))
        mChannel.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
        mInfo.addView(mChannel)

        addButton(context, R.id.action_thumbs_up, R.drawable.lb_ic_thumb_up, R.string.action_like)
        addButton(context, R.id.action_thumbs_down, R.drawable.lb_ic_thumb_down, R.string.action_dislike)
        addButton(context, R.id.action_subscribe, R.drawable.action_subscribe, R.string.action_subscribe)
        addButton(context, R.id.action_channel, R.drawable.action_channel, R.string.younew_shorts_channel)

        val hint = TextView(context)
        hint.setTextColor(Color.parseColor("#AAAAAA"))
        hint.textSize = 14f
        hint.setPadding(0, dp(12), 0, 0)
        hint.setText(R.string.younew_shorts_hint)
        hint.setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xCC000000.toInt())
        mInfo.addView(hint)

        val infoParams = LayoutParams(dp(300), LayoutParams.WRAP_CONTENT)
        infoParams.gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
        addView(mInfo, infoParams)

        addRail(context)

        // A click anywhere else (the video or the background) pauses or resumes
        setOnClickListener { mHost?.onShortsTogglePlay() }

        visibility = View.GONE
    }

    private fun addButton(context: Context, id: Int, iconResId: Int, labelResId: Int) {
        val row = ButtonRow(context, id, iconResId, labelResId)
        mButtons.add(row)
        mInfo.addView(row.view, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        row.refresh(false)
    }

    /**
     * YouNew: the main sidebar icons (Home, Shorts, News, Live, Subscriptions, Settings) stay visible
     * on the left while watching Shorts, like YouTube TV. Click one, or press Left and OK, to go there.
     */
    private fun addRail(context: Context) {
        val rail = LinearLayout(context)
        rail.orientation = LinearLayout.VERTICAL
        rail.gravity = Gravity.CENTER_HORIZONTAL
        rail.setPadding(0, dp(96), 0, 0) // same height as the main screen's sidebar icons
        rail.layoutDirection = View.LAYOUT_DIRECTION_LTR

        for (i in RAIL_ICONS.indices) {
            val icon = ImageView(context)
            icon.setImageDrawable(ContextCompat.getDrawable(context, RAIL_ICONS[i]))
            icon.scaleType = ImageView.ScaleType.FIT_CENTER
            icon.setPadding(dp(10), dp(10), dp(10), dp(10))
            icon.isClickable = true
            icon.setOnClickListener { openRailSection(i) }
            val lp = LinearLayout.LayoutParams(dp(48), dp(48))
            lp.topMargin = dp(5)
            lp.bottomMargin = dp(5)
            rail.addView(icon, lp)
            mRailIcons.add(icon)
        }

        val railParams = LayoutParams(dp(72), LayoutParams.MATCH_PARENT)
        railParams.gravity = Gravity.LEFT
        addView(rail, railParams)
        refreshRail()
    }

    fun hasRailSelection(): Boolean = mRailSelected >= 0

    /** Left on the remote: go to the sidebar, starting on Shorts (the current section). */
    fun selectRail() {
        clearSelection()
        mRailSelected = RAIL_CURRENT
        refreshRail()
    }

    fun moveRail(delta: Int) {
        if (hasRailSelection()) {
            mRailSelected = Math.max(0, Math.min(mRailSelected + delta, mRailIcons.size - 1))
            refreshRail()
        }
    }

    fun clearRail() {
        mRailSelected = -1
        refreshRail()
    }

    fun clickRail() {
        openRailSection(mRailSelected)
    }

    private fun openRailSection(index: Int) {
        val host = mHost
        if (index < 0 || index >= RAIL_SECTIONS.size || host == null) {
            return
        }

        host.onShortsSectionClicked(RAIL_SECTIONS[index])
    }

    private fun refreshRail() {
        for (i in mRailIcons.indices) {
            val icon = mRailIcons[i]
            val selected = i == mRailSelected
            if (selected) {
                val pill = GradientDrawable()
                pill.setColor(Color.parseColor("#CC0000")) // same red highlight as the main sidebar
                pill.cornerRadius = dp(12).toFloat()
                icon.background = pill
            } else {
                icon.background = null
            }
            // White for the chosen one and the current section (Shorts), grey for the others
            icon.setColorFilter(if (selected || i == RAIL_CURRENT) Color.WHITE else Color.parseColor("#AAAAAA"), PorterDuff.Mode.SRC_IN)
        }
    }

    fun setHost(host: Host?) {
        mHost = host
    }

    /** The view that shows the video (its bounds follow the video's shape). */
    fun setVideoView(videoView: View) {
        mVideoView = videoView
        videoView.viewTreeObserver.addOnGlobalLayoutListener { updateHole() }
    }

    fun show(title: String?, channel: String?) {
        mTitle.text = title
        mChannel.text = channel
        val wasHidden = visibility != View.VISIBLE
        visibility = View.VISIBLE
        mProgress = 0f
        mPaused = false
        updateHole()

        if (wasHidden) {
            removeCallbacks(mTicker)
            post(mTicker)
        }
    }

    /**
     * YouNew: background colours from the Short's picture. The picture is loaded very small (24 px wide),
     * then stretched over the screen: that gives a smooth blur with almost no work for the box.
     */
    fun setAmbientImage(imageUrl: String?) {
        mAmbientUrl = imageUrl
        if (imageUrl == null) {
            mAmbient = null
            invalidate()
            return
        }

        Glide.with(context)
            .asBitmap()
            .load(imageUrl)
            .override(24, 42)
            .into(object : SimpleTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    if (imageUrl == mAmbientUrl) { // ignore a late picture from the previous Short
                        mAmbient = resource
                        invalidate()
                    }
                }
            })
    }

    fun hide() {
        visibility = View.GONE
        removeCallbacks(mTicker)
        clearSelection()
        clearRail()
    }

    fun isActive(): Boolean = visibility == View.VISIBLE

    // Buttons: selection with the remote (Right / Up / Down / OK / Left / Back)

    fun hasSelection(): Boolean = mSelected >= 0

    fun select(index: Int) {
        if (mRailSelected >= 0) {
            clearRail()
        }
        mSelected = Math.max(0, Math.min(index, mButtons.size - 1))
        mSelectedByMouse = false
        refreshButtons()
    }

    fun moveSelection(delta: Int) {
        if (hasSelection()) {
            select(mSelected + delta)
        }
    }

    fun clearSelection() {
        mSelected = -1
        mSelectedByMouse = false
        refreshButtons()
    }

    fun clickSelected() {
        click(mSelected)
    }

    private fun click(index: Int) {
        val host = mHost
        if (index < 0 || index >= mButtons.size || host == null) {
            return
        }

        val row = mButtons[index]
        host.onShortsButtonClicked(row.id, row.state)
    }

    /** Mouse pointer moved: highlight the button under it. */
    fun onPointerMoved(x: Float, y: Float) {
        var index = -1
        for (i in mButtons.indices) {
            val view: View = mButtons[i].view
            val loc = IntArray(2)
            val me = IntArray(2)
            view.getLocationInWindow(loc)
            getLocationInWindow(me)
            val left = (loc[0] - me[0]).toFloat()
            val top = (loc[1] - me[1]).toFloat()
            if (x >= left && x <= left + view.width && y >= top && y <= top + view.height) {
                index = i
                break
            }
        }

        if (index >= 0 && index != mSelected) {
            select(index)
            mSelectedByMouse = true
        } else if (index < 0 && mSelectedByMouse) {
            clearSelection()
        }
    }

    private fun refreshButtons() {
        for (i in mButtons.indices) {
            mButtons[i].refresh(i == mSelected)
        }
    }

    // Button states and channel picture (kept in sync with the normal player buttons)

    fun setButtonState(buttonId: Int, buttonState: Int) {
        for (row in mButtons) {
            if (row.id == buttonId) {
                row.state = buttonState
                row.refresh(mButtons.indexOf(row) == mSelected)
            }
        }
    }

    /** Shows the channel's picture on the Channel button (null = back to the plain icon). */
    fun setChannelIcon(iconUrl: String?) {
        for (row in mButtons) {
            if (row.id != R.id.action_channel) {
                continue
            }

            if (iconUrl == null) {
                row.resetPicture()
                continue
            }

            row.pictureUrl = iconUrl
            Glide.with(context)
                .load(iconUrl)
                .apply(ViewUtil.glideOptions())
                .circleCrop()
                .into(object : SimpleTarget<Drawable>(dp(50), dp(50)) {
                    override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                        // Ignore a late picture from the previous Short
                        if (iconUrl == row.pictureUrl) {
                            row.setPicture(resource)
                        }
                    }
                })
        }
    }

    // Progress line and pause sign

    private fun updateProgress() {
        val host = mHost ?: return

        val duration = host.getShortsDurationMs()
        val progress = if (duration > 0) Math.min(1f, Math.max(0f, host.getShortsPositionMs().toFloat() / duration)) else 0f
        val paused = duration > 0 && !host.isShortsPlaying() // no play sign while the Short is still loading

        if (progress != mProgress || paused != mPaused) {
            mProgress = progress
            mPaused = paused
            invalidate()
        }
    }

    /** Called right after play/pause so the sign changes at once. */
    fun setPaused(paused: Boolean) {
        mPaused = paused
        invalidate()
    }

    // Layout and drawing

    private fun updateHole() {
        if (visibility != View.VISIBLE || width == 0) {
            return
        }

        val height = height.toFloat()
        val width = width.toFloat()

        // Wide screen: the video is a narrow box in the middle. Upright phone: the video takes the whole width.
        val upright = height > width
        val videoView = mVideoView
        if (videoView != null && videoView.width > 0 && (videoView.width < width || upright)) {
            val video = IntArray(2)
            val me = IntArray(2)
            videoView.getLocationInWindow(video)
            getLocationInWindow(me)
            val left = (video[0] - me[0]).toFloat()
            val top = (video[1] - me[1]).toFloat()
            mHole.set(left, top, left + videoView.width, top + videoView.height)
        } else {
            // Not laid out yet: assume a 9:16 video in the middle
            var holeHeight = height - dp(48)
            var holeWidth = holeHeight * 9 / 16
            if (holeWidth > width) { // upright phone: the video cannot be wider than the screen
                holeWidth = width
                holeHeight = Math.min(holeHeight, width * 16 / 9)
            }
            mHole.set((width - holeWidth) / 2, (height - holeHeight) / 2, (width + holeWidth) / 2, (height + holeHeight) / 2)
        }

        mBackgroundPaint.shader = LinearGradient(0f, 0f, width, height,
            Color.parseColor("#0A1424"), Color.parseColor("#163452"), Shader.TileMode.CLAMP)

        // Title, channel and buttons to the right of the video
        val lp = mInfo.layoutParams as LayoutParams
        var leftMargin = (mHole.right + dp(40)).toInt()
        var infoWidth = Math.min(dp(320).toFloat(), width - leftMargin - dp(24)).toInt()
        var gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
        var bottomMargin = 0

        if (infoWidth < dp(160)) {
            // No room beside the video (a phone held upright): title and buttons go over the lower part of
            // the video, to the right of the sidebar icons, like in the YouTube app on a phone.
            leftMargin = Math.max(0f, mHole.left).toInt() + dp(84)
            infoWidth = Math.max(dp(120).toFloat(), Math.min(dp(320).toFloat(), Math.min(width, mHole.right) - leftMargin - dp(16))).toInt()
            gravity = Gravity.LEFT or Gravity.BOTTOM
            bottomMargin = Math.max(0f, height - mHole.bottom).toInt() + dp(28) // above the progress line
        }

        if (lp.leftMargin != leftMargin || lp.width != infoWidth || lp.gravity != gravity || lp.bottomMargin != bottomMargin) {
            lp.leftMargin = leftMargin
            lp.width = infoWidth
            lp.gravity = gravity
            lp.bottomMargin = bottomMargin
            mInfo.layoutParams = lp
        }

        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateHole()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(mTicker)
    }

    override fun onDraw(canvas: Canvas) {
        val radius = dp(16).toFloat()

        // Background around the video
        mPath.reset()
        mPath.fillType = Path.FillType.EVEN_ODD
        mPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
        mPath.addRoundRect(mHole, radius, radius, Path.Direction.CW)
        canvas.drawPath(mPath, mBackgroundPaint)

        // YouNew: the Short's own picture, very blurred and darkened, over the blue background,
        // so the colours around the video follow the Short (like YouTube TV)
        val ambient = mAmbient
        if (ambient != null) {
            canvas.save()
            canvas.clipPath(mPath)
            val scale = Math.max(width / ambient.width.toFloat(), height / ambient.height.toFloat())
            val w = ambient.width * scale
            val h = ambient.height * scale
            mAmbientRect.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
            canvas.drawBitmap(ambient, null, mAmbientRect, mAmbientPaint) // tiny picture stretched = soft blur
            canvas.drawColor(Color.parseColor("#99000000")) // darken so the text stays readable
            canvas.restore()
        }

        // Progress line along the bottom of the video
        val lineLeft = mHole.left + radius
        val lineRight = mHole.right - radius
        val lineTop = mHole.bottom - dp(10)
        val lineBottom = lineTop + dp(4)
        if (lineRight > lineLeft) {
            canvas.drawRect(lineLeft, lineTop, lineRight, lineBottom, mTrackPaint)
            canvas.drawRect(lineLeft, lineTop, lineLeft + (lineRight - lineLeft) * mProgress, lineBottom, mProgressPaint)
        }

        // Play sign while paused
        if (mPaused) {
            val cx = mHole.centerX()
            val cy = mHole.centerY()
            val r = dp(48).toFloat()
            canvas.drawCircle(cx, cy, r, mPausePaint)
            mPath.reset()
            mPath.moveTo(cx - r * 0.3f, cy - r * 0.45f)
            mPath.lineTo(cx + r * 0.5f, cy)
            mPath.lineTo(cx - r * 0.3f, cy + r * 0.45f)
            mPath.close()
            canvas.drawPath(mPath, mPlayIconPaint)
        }

        // White frame
        canvas.drawRoundRect(mHole, radius, radius, mFramePaint)
        super.onDraw(canvas)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val TICK_MS = 250
        private val COLOR_ON = Color.parseColor("#3EA6FF") // liked / disliked / subscribed

        // Sidebar on the left, same icons and order as the main screen's sidebar (Shorts is the current one)
        private val RAIL_SECTIONS = intArrayOf(
            MediaGroup.TYPE_HOME,
            MediaGroup.TYPE_SHORTS,
            MediaGroup.TYPE_NEWS,
            MediaGroup.TYPE_LIVE,
            MediaGroup.TYPE_CHANNEL_UPLOADS,
            MediaGroup.TYPE_SETTINGS)
        private val RAIL_ICONS = intArrayOf(R.drawable.icon_home, R.drawable.icon_shorts, R.drawable.icon_news,
            R.drawable.icon_live, R.drawable.icon_subscriptions, R.drawable.icon_settings)
        private const val RAIL_CURRENT = 1 // Shorts
    }
}
