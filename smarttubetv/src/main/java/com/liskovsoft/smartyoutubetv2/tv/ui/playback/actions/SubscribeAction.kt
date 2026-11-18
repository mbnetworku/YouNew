package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying subscribe states.
 */
class SubscribeAction(context: Context) : TwoStateAction(context, R.id.action_subscribe, R.drawable.action_subscribe) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.unsubscribed_from_channel), // INDEX_OFF
            context.getString(R.string.subscribed_to_channel)   // INDEX_ON
        ))
    }
}
