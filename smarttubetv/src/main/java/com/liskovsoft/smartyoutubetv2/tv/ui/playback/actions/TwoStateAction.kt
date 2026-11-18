package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.leanback.widget.PlaybackControlsRow.MultiAction
import com.liskovsoft.sharedutils.helpers.Helpers

/**
 * A player button with two states (off and on), for example Like or Subscribe.
 */
open class TwoStateAction(
    context: Context,
    actionId: Int,
    offIconResId: Int,
    highlightColor: Int,
    @Suppress("unused") private val enableLongPressMsg: Boolean
) : MultiAction(actionId) {
    /**
     * The other button of a pair (Like and Dislike): switching this one on switches that one off.
     */
    var boundAction: TwoStateAction? = null

    constructor(context: Context, actionId: Int, offIconResId: Int) :
            this(context, actionId, offIconResId, true)

    constructor(context: Context, actionId: Int, offIconResId: Int, enableLongPressMsg: Boolean) :
            this(context, actionId, offIconResId, ActionHelpers.getIconHighlightColor(context), enableLongPressMsg)

    /**
     * Constructor
     * @param context Context used for loading resources.
     */
    constructor(context: Context, actionId: Int, offIconResId: Int, highlightColor: Int) :
            this(context, actionId, offIconResId, highlightColor, true)

    init {
        val offDrawable = ContextCompat.getDrawable(context, offIconResId) as BitmapDrawable?
        val drawables = arrayOfNulls<Drawable>(2)
        drawables[INDEX_OFF] = offDrawable
        drawables[INDEX_ON] = if (offDrawable == null) null
            else BitmapDrawable(context.resources, ActionHelpers.createBitmap(offDrawable.bitmap, highlightColor))
        setDrawables(drawables)

        // Note, labels denote the action taken when clicked
        val simpleName = Helpers.getSimpleClassName(javaClass.simpleName)
        val labels = arrayOfNulls<String>(drawables.size)
        labels[INDEX_OFF] = "$simpleName Off"
        labels[INDEX_ON] = "$simpleName On"
        setLabels(labels)
        setIndex(INDEX_OFF) // default state
    }

    override fun setIndex(index: Int) {
        super.setIndex(index)

        if (index == INDEX_ON) {
            boundAction?.setIndex(INDEX_OFF)
        }
    }

    companion object {
        /**
         * Action index for the outline thumb icon.
         */
        const val INDEX_OFF = 0

        /**
         * Action index for the solid thumb icon.
         */
        const val INDEX_ON = 1
    }
}
