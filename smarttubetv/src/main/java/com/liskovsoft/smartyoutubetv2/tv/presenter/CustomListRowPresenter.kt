package com.liskovsoft.smartyoutubetv2.tv.presenter

import androidx.leanback.widget.FocusHighlight
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.RowHeaderPresenter
import androidx.leanback.widget.RowPresenter
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

// Shelf thumbnails keep a steady size while the focus ring provides selection feedback.
open class CustomListRowPresenter : ListRowPresenter(FocusHighlight.ZOOM_FACTOR_NONE, ViewUtil.FOCUS_DIMMER_ENABLED) {
    init {
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED)
        shadowEnabled = false // YouNew: it was a dark box around the chosen card (and work for the graphics chip)
        headerPresenter = RowTitlePresenter()
    }

    /** The usual effect is switched off (it dims whole rows); only the title follows the focus. */
    override fun onSelectLevelChanged(holder: RowPresenter.ViewHolder) {
        super.onSelectLevelChanged(holder)
        holder.headerViewHolder?.let { headerPresenter?.setSelectLevel(it, holder.selectLevel) }
    }

    /** YouNew: the title of the row with the focus is white, the others are grey (like on YouTube). */
    private class RowTitlePresenter : RowHeaderPresenter() {
        init {
            isNullItemVisibilityGone = true
        }

        override fun onSelectLevelChanged(holder: ViewHolder) {
            holder.view.alpha = GREY + holder.selectLevel * (1 - GREY)
        }
    }

    private companion object {
        const val GREY = 0.68f
    }
}
