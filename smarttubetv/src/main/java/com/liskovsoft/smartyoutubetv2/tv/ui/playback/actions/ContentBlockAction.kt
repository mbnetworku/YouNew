package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * An action for enable/disable sponsored content.
 */
class ContentBlockAction(context: Context) : TwoStateAction(context, R.id.action_content_block, R.drawable.action_content_block) {
    init {
        // Note, labels denote the action taken when clicked
        setLabels(arrayOf(
            context.getString(R.string.content_block_provider), // INDEX_OFF
            context.getString(R.string.content_block_provider)   // INDEX_ON
        ))
    }
}
