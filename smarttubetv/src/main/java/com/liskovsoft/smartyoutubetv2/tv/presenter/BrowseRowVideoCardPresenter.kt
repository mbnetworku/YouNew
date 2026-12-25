package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.util.Pair
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import kotlin.math.roundToInt

/** Uses one consistent 16:9 size for every horizontal video shelf. */
class BrowseRowVideoCardPresenter : VideoCardPresenter() {
    /** Keeps shelf cards at their chosen size while still honoring the user's card scale setting. */
    override fun getCardDimensPx(context: Context): Pair<Int, Int> {
        val resources = context.resources
        val scale = MainUIData.instance(context).videoGridScale
        val width = (resources.getDimension(R.dimen.browse_row_card_width) * scale).roundToInt()
        val height = (resources.getDimension(R.dimen.browse_row_card_height) * scale).roundToInt()

        return Pair(width, height)
    }
}
