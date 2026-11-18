package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class SoundOffAction(context: Context) : TwoStateAction(context, R.id.action_sound_off, R.drawable.action_sound_off) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.action_sound_off), // INDEX_OFF
            context.getString(R.string.action_sound_off)   // INDEX_ON
        ))
    }
}
