package com.liskovsoft.smartyoutubetv2.tv.presenter

import androidx.leanback.widget.FocusHighlight
import androidx.leanback.widget.ListRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

// Shelf thumbnails keep a steady size while the focus ring provides selection feedback.
open class CustomListRowPresenter : ListRowPresenter(FocusHighlight.ZOOM_FACTOR_NONE, ViewUtil.FOCUS_DIMMER_ENABLED) {
    init {
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED)
    }
}
