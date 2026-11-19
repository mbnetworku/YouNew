package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video

import android.content.Context
import android.os.Build.VERSION
import android.util.Pair
import android.view.WindowManager
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter

object GridFragmentHelper {
    private val sCardDimensPx: MutableMap<Int, Pair<Int, Int>> = HashMap()
    private val sMaxColsNum: MutableMap<Int, Float> = HashMap()
    private val sInvalidate = Runnable { invalidate() }
    private const val MIN_ADAPTER_SIZE = 6

    private fun invalidate() {
        sCardDimensPx.clear()
        sMaxColsNum.clear()
    }

    /**
     * Max number of cards that could fit horizontally
     */
    @JvmStatic
    @JvmOverloads
    fun getMaxColsNum(context: Context, cardWidthResId: Int, cardScale: Float = 1.0f): Int {
        return getMaxColsNumFloat(context, cardWidthResId, cardScale).toInt()
    }

    private fun getMaxColsNumFloat(context: Context, cardWidthResId: Int, cardScale: Float): Float {
        sMaxColsNum[cardWidthResId]?.let { return it }

        ViewManager.instance(context).addOnFinish(sInvalidate)

        val maxColsNum = getMaxColsNumFloatInt(context, cardWidthResId, cardScale)

        sMaxColsNum[cardWidthResId] = maxColsNum

        return maxColsNum
    }

    private fun getMaxColsNumFloatInt(context: Context, cardWidthResId: Int, cardScale: Float): Float {
        val uiScale = MainUIData.instance(context).uiScale

        val res = context.resources
        val displayWidthPx: Int

        // Take into the account screen orientation (e.g. when running on phone)
        if (VERSION.SDK_INT >= 30 && Helpers.isCutoutMode(context)) {
            // Take into the account screen cutout/notch area
            val bounds = context.getSystemService(WindowManager::class.java)
                .currentWindowMetrics.bounds

            displayWidthPx = Math.max(bounds.width(), bounds.height())
        } else {
            // Use regular display metrics
            val displayMetrics = res.displayMetrics
            displayWidthPx = Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels)
        }

        val cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale
        val cardSpacingPx = res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing).toFloat()

        // Get into consideration space from grid sides
        return (displayWidthPx - displayWidthPx * 0.1f * uiScale) / (cardWidthPx + cardSpacingPx)
    }

    @JvmStatic
    @JvmOverloads
    fun getCardDimensPx(context: Context, cardWidthResId: Int, cardHeightResId: Int, cardScale: Float, isSingleColumn: Boolean = false): Pair<Int, Int> {
        sCardDimensPx[cardWidthResId]?.let { return it }

        val cardDimensPx = getCardDimensPxInt(context, cardWidthResId, cardHeightResId, cardScale, isSingleColumn)

        sCardDimensPx[cardWidthResId] = cardDimensPx

        return cardDimensPx
    }

    /**
     * Calculate card dimension depending on card scale param<br/>
     * Trying to not leave empty space (useful in grids).
     */
    private fun getCardDimensPxInt(context: Context, cardWidthResId: Int, cardHeightResId: Int, cardScale: Float, isSingleColumn: Boolean): Pair<Int, Int> {
        val res = context.resources

        val cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale
        val cardHeightPx = res.getDimensionPixelSize(cardHeightResId) * cardScale

        // Get into consideration the space from the grid sides
        val colsNum = getMaxColsNumFloat(context, cardWidthResId, cardScale)
        val colsNumRounded = colsNum.toInt()
        val colsReminder = (colsNum - colsNumRounded) / colsNumRounded

        var width = cardWidthPx + cardWidthPx * colsReminder
        val height = cardHeightPx + cardHeightPx * colsReminder

        if (isSingleColumn) { // single column grids have a huge margin
            width -= res.getDimensionPixelSize(R.dimen.grid_horizontal_margin)
        }

        return Pair(width.toInt(), height.toInt())
    }

    fun interface RowFreezer {
        fun freeze(freeze: Boolean)
    }

    @JvmStatic
    fun findRelatedAdapter(mediaGroupAdapters: Map<Int, VideoGroupObjectAdapter>?, group: VideoGroup?, freezer: RowFreezer): VideoGroupObjectAdapter? {
        if (group == null || mediaGroupAdapters == null) {
            return null
        }

        val mediaGroupId = group.id

        var existingAdapter = mediaGroupAdapters[mediaGroupId]

        // Find out could we continue an existing one (vertical scroll YouTube layout)
        if (existingAdapter == null) {
            val value = sMaxColsNum[if (group.isShorts) R.dimen.shorts_card_width else R.dimen.card_width]
            val minAdapterSize = value?.toInt() ?: MIN_ADAPTER_SIZE

            for (adapter in mediaGroupAdapters.values) {
                if (canMergeWithGroup(adapter, group)) {
                    // Remain other rows of the same type untitled (usually the such rows share the same titles)
                    group.title = null

                    if (adapter.size() < minAdapterSize && group.size < minAdapterSize) {
                        val missingCount = minAdapterSize - adapter.size()
                        if (group.size > missingCount) {
                            // Split the group to match 'minAdapterSize'
                            val missingGroup = VideoGroup.from(group.videos.subList(0, missingCount))
                            missingGroup.id = missingGroup.hashCode()
                            group.removeAllBefore(missingCount)
                            freezer.freeze(true)
                            adapter.add(missingGroup)
                            freezer.freeze(false)
                        } else {
                            existingAdapter = adapter // continue inside a caller
                        }
                        break
                    }
                }
            }
        }

        return existingAdapter
    }

    private fun canMergeWithGroup(adapter: VideoGroupObjectAdapter, group: VideoGroup): Boolean {
        if (adapter.isEmpty()) {
            return false
        }

        val lastGroup = adapter.getAll()[adapter.size() - 1].group
        return lastGroup != null &&
            lastGroup.mediaGroup != null &&
            lastGroup.mediaGroup.nextPageKey == null &&
            group.mediaGroup != null &&
            group.mediaGroup.nextPageKey == null &&
            lastGroup.type == group.type &&
            lastGroup.isShorts == group.isShorts &&
            (Helpers.equals(lastGroup.title, group.title) ||
                lastGroup.title == null) // we could set title to null in the previous iteration
    }
}
