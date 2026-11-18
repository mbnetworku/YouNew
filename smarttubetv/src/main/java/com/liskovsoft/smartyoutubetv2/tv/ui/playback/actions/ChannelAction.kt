package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying a channel icon.
 */
class ChannelAction(context: Context) : PaddingAction(R.id.action_channel.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_channel)
        label1 = context.getString(R.string.action_channel)
    }
}
