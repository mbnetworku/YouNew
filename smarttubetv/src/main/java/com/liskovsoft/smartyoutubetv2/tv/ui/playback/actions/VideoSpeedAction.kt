package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class VideoSpeedAction(context: Context) : TwoStateAction(context, R.id.action_video_speed, R.drawable.action_video_speed) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.action_video_speed), // INDEX_OFF
            context.getString(R.string.action_video_speed)   // INDEX_ON
        ))
    }
}
