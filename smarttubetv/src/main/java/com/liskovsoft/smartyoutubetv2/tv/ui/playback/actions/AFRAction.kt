package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class AFRAction(context: Context) : TwoStateAction(context, R.id.action_afr, R.drawable.action_afr) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.auto_frame_rate), // INDEX_OFF
            context.getString(R.string.auto_frame_rate)   // INDEX_ON
        ))
    }
}
