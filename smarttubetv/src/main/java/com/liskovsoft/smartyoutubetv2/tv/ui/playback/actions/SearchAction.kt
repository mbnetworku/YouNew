package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

class SearchAction(context: Context) : Action(R.id.action_search.toLong()) {
    init {
        icon = ContextCompat.getDrawable(context, R.drawable.action_search)
        label1 = context.getString(R.string.action_search)
    }
}
