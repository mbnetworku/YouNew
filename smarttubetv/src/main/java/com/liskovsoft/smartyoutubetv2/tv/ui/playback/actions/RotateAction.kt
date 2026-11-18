package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for toggle between 0 and 90 degrees rotation.
 */
class RotateAction(context: Context) : TwoStateAction(context, R.id.action_rotate, R.drawable.action_rotate) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.video_rotate), // INDEX_OFF
            context.getString(R.string.video_rotate)   // INDEX_ON
        ))
    }
}
