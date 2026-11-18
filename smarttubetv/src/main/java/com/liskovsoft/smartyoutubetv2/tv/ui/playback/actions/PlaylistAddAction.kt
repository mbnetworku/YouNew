package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

class PlaylistAddAction(context: Context) : TwoStateAction(context, R.id.action_playlist_add, R.drawable.action_playlist_add, false) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.action_playlist_add), // INDEX_OFF
            context.getString(R.string.action_playlist_remove)   // INDEX_ON
        ))
    }
}
