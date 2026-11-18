package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying the video info.
 */
class VideoInfoAction(context: Context) : Action(R.id.action_info.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_info)
        label1 = context.getString(R.string.action_video_info)
    }
}
