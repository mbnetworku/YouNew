package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.util.Pair
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper

open class TinyCardPresenter : VideoCardPresenter() {
    override fun getCardDimensPx(context: Context): Pair<Int, Int> {
        return GridFragmentHelper.getCardDimensPx(context, R.dimen.tiny_card_width, R.dimen.tiny_card_height,
            MainUIData.instance(context).videoGridScale)
    }

    override fun isCardMultilineTitleEnabled(context: Context): Boolean = false

    override fun isContentEnabled(): Boolean = false
}
