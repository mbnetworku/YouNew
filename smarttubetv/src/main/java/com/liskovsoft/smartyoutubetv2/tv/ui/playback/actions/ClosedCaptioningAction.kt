package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying a CC (Closed Captioning) icon.
 */
class ClosedCaptioningAction(context: Context) : TwoStateAction(context, R.id.lb_control_closed_captioning, R.drawable.lb_ic_cc) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.lb_playback_controls_closed_captioning_enable), // INDEX_OFF
            context.getString(R.string.lb_playback_controls_closed_captioning_disable)   // INDEX_ON
        ))
    }
}
