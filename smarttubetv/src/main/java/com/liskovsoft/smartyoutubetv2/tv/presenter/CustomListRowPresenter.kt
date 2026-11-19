package com.liskovsoft.smartyoutubetv2.tv.presenter

import androidx.leanback.widget.ListRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class CustomListRowPresenter : ListRowPresenter(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED) {
    init {
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED)
    }
}
