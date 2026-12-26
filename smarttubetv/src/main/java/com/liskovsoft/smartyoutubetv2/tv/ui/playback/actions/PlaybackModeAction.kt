package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.leanback.widget.PlaybackControlsRow.MultiAction
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for the playback modes (close, repeat one, repeat all, pause, list, shuffle, reverse list).
 */
class PlaybackModeAction
/**
 * Constructor
 * @param context Context used for loading resources
 * @param selectionColor Color to display the repeat-all icon.
 */
@JvmOverloads constructor(
    context: Context,
    selectionColor: Int = ActionHelpers.getIconHighlightColor(context)
) : MultiAction(R.id.action_repeat) {
    init {
        // YouNew: white like the other buttons; only "repeat this video" is coloured
        fun icon(resId: Int): Drawable? = ActionHelpers.createDrawable(
            context, ContextCompat.getDrawable(context, resId) as BitmapDrawable?,
            if (resId == R.drawable.action_mode_one) selectionColor else Color.WHITE)

        val drawables = arrayOfNulls<Drawable>(7)
        drawables[INDEX_NONE] = icon(R.drawable.action_mode_none)
        drawables[INDEX_ONE] = icon(R.drawable.action_mode_one)
        drawables[INDEX_ALL] = icon(R.drawable.action_mode_all)
        drawables[INDEX_PAUSE] = icon(R.drawable.action_mode_pause)
        drawables[INDEX_LIST] = icon(R.drawable.action_mode_list)
        drawables[INDEX_SHUFFLE] = icon(R.drawable.action_mode_shuffle)
        drawables[INDEX_REVERSE_LIST] = icon(R.drawable.action_mode_reverse_list)
        setDrawables(drawables)

        // Note, labels denote the action taken when clicked
        val labels = arrayOfNulls<String>(drawables.size)
        labels[INDEX_NONE] = context.getString(R.string.younew_autoplay_off)
        labels[INDEX_ONE] = context.getString(R.string.repeat_mode_one)
        labels[INDEX_ALL] = context.getString(R.string.younew_autoplay_on)
        labels[INDEX_PAUSE] = context.getString(R.string.repeat_mode_pause)
        labels[INDEX_LIST] = context.getString(R.string.repeat_mode_pause_alt)
        labels[INDEX_SHUFFLE] = context.getString(R.string.repeat_mode_shuffle)
        labels[INDEX_REVERSE_LIST] = context.getString(R.string.repeat_mode_reverse_list)
        setLabels(labels)
    }

    private companion object {
        const val INDEX_NONE = PlayerConstants.PLAYBACK_MODE_CLOSE
        const val INDEX_ONE = PlayerConstants.PLAYBACK_MODE_ONE
        const val INDEX_ALL = PlayerConstants.PLAYBACK_MODE_ALL
        const val INDEX_PAUSE = PlayerConstants.PLAYBACK_MODE_PAUSE
        const val INDEX_LIST = PlayerConstants.PLAYBACK_MODE_LIST
        const val INDEX_SHUFFLE = PlayerConstants.PLAYBACK_MODE_SHUFFLE
        const val INDEX_REVERSE_LIST = PlayerConstants.PLAYBACK_MODE_REVERSE_LIST
    }
}
