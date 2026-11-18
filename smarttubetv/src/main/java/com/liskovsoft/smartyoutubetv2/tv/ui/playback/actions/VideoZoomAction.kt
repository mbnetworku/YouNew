package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for changing the video zoom (aspect).
 */
class VideoZoomAction(context: Context) : Action(R.id.action_video_zoom.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_video_zoom)
        label1 = context.getString(R.string.video_aspect)
    }
}
