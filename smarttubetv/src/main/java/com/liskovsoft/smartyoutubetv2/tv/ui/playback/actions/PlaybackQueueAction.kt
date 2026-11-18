package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying the playback queue.
 */
class PlaybackQueueAction(context: Context) : Action(R.id.action_playback_queue.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_queue)
        label1 = context.getString(R.string.action_playback_queue)
    }
}
