package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.util.Pair
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the cards in the rows under the player, as large as in YouTube's player on a TV. One row and the top of the next one
 * fit into the lower part of the screen, so the video stays in sight above them. A Shorts card is a tall picture with its title and as high as the other cards.
 */
class PlayerCardPresenter(private val mIsShorts: Boolean) : VideoCardPresenter() {
    /** Makes a usual card and takes the size out of its text. */
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val holder = super.onCreateViewHolder(parent)
        val card = holder.view

        setTextSize(card.findViewById(R.id.title_text), TITLE_SP)
        setTextSize(card.findViewById(R.id.content_text), DETAILS_SP)
        (card.findViewById<View>(R.id.title_text)?.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin = 0
        card.findViewById<View>(R.id.info_field)?.let { info ->
            val top = info.resources.getDimensionPixelSize(R.dimen.player_card_text_top)
            info.setPadding(info.paddingLeft, top, info.paddingRight, 0)
        }

        return holder
    }

    private fun setTextSize(view: TextView?, size: Float) {
        view?.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        view?.includeFontPadding = false
    }

    /** Always the same size: with larger cards the rows would cover the whole video. */
    override fun getCardDimensPx(context: Context): Pair<Int, Int> {
        val resources = context.resources

        return if (mIsShorts) {
            Pair(resources.getDimensionPixelSize(R.dimen.player_shorts_card_width), resources.getDimensionPixelSize(R.dimen.player_shorts_card_height))
        } else {
            Pair(resources.getDimensionPixelSize(R.dimen.player_card_width), resources.getDimensionPixelSize(R.dimen.player_card_height))
        }
    }

    /** A Shorts card is too narrow for a second line with channel and views. */
    override fun isContentEnabled(): Boolean = !mIsShorts

    private companion object {
        const val TITLE_SP = 15f
        const val DETAILS_SP = 12f
    }
}
