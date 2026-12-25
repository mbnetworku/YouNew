package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for enable/disable sponsored content.
 */
class ContentBlockAction(context: Context) : TwoStateAction(context, R.id.action_content_block, R.drawable.action_content_block) {
    init {
        // YouNew: says in plain words what it does and whether it is on
        setLabels(arrayOf(
            context.getString(R.string.younew_skip_sponsors_off), // INDEX_OFF
            context.getString(R.string.younew_skip_sponsors_on)   // INDEX_ON
        ))
    }
}
