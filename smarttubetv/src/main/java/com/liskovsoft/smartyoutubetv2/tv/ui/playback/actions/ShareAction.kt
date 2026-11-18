package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for sharing a video link.
 */
class ShareAction(context: Context) : Action(R.id.action_share.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_share)
        label1 = context.getString(R.string.share_link)
    }
}
