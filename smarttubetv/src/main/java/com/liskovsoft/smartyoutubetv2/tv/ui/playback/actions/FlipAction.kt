package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for toggling horizontal flip (between -1 and 1 scaleX)
 */
class FlipAction(context: Context) : TwoStateAction(context, R.id.action_flip, R.drawable.action_flip) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.video_flip), // INDEX_OFF
            context.getString(R.string.video_flip)   // INDEX_ON
        ))
    }
}
