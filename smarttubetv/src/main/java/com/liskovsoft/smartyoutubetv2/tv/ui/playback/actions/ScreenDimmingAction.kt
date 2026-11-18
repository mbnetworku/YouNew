package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class ScreenDimmingAction(context: Context) : TwoStateAction(context, R.id.action_screen_dimming, R.drawable.action_screen_timeout_on) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.screen_dimming), // INDEX_OFF
            context.getString(R.string.screen_dimming)   // INDEX_ON
        ))
    }
}
