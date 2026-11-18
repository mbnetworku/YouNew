package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class ThumbsUpAction(context: Context) : TwoStateAction(context, R.id.action_thumbs_up, R.drawable.lb_ic_thumb_up, false) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.action_like), // INDEX_OFF
            context.getString(R.string.action_like)   // INDEX_ON
        ))
    }
}
