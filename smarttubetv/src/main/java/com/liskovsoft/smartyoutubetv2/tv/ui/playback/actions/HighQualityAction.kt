package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying a HQ (High Quality) icon.
 */
class HighQualityAction(context: Context) : Action(R.id.lb_control_high_quality.toLong()) {
    init {
        icon = ActionHelpers.getStyledDrawable(context,
                R.styleable.lbPlaybackControlsActionIcons_high_quality) as BitmapDrawable?
        label1 = context.getString(R.string.playback_settings)
    }
}
