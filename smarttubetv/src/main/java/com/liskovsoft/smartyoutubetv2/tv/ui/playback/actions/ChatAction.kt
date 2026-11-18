package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying chat/comments.
 */
class ChatAction(context: Context) : TwoStateAction(context, R.id.action_chat, R.drawable.action_chat) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.open_chat), // INDEX_OFF
            context.getString(R.string.open_chat)   // INDEX_ON
        ))
    }
}
