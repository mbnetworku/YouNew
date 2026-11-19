package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.util.Pair
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper

open class ShortsCardPresenter : VideoCardPresenter() {
    override fun getCardDimensPx(context: Context): Pair<Int, Int> {
        return GridFragmentHelper.getCardDimensPx(context, R.dimen.shorts_card_width, R.dimen.shorts_card_height,
            MainUIData.instance(context).videoGridScale)
    }
}
