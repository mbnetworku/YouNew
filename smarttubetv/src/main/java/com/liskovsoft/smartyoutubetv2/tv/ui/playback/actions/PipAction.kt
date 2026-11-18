package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for displaying a PIP icon.
 */
class PipAction(context: Context) : Action(R.id.action_pip.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_pip)
        label1 = context.getString(R.string.run_in_background)
    }
}
