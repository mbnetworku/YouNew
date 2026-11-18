package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class VideoStatsAction(context: Context) : TwoStateAction(context, R.id.action_video_stats, R.drawable.action_video_stats, false) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.player_tweaks), // INDEX_OFF
            context.getString(R.string.player_tweaks)   // INDEX_ON
        ))
    }
}
