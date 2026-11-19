package com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard

import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.User
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.TagCardView
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class TagPresenter : LongClickPresenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val context = parent.context
        defaultBackgroundColor = ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardDefaultBackground))
        defaultTextColor = ContextCompat.getColor(context, R.color.card_default_text)
        selectedBackgroundColor = ContextCompat.getColor(context, R.color.card_selected_background_white)
        selectedTextColor = ContextCompat.getColor(context, R.color.card_selected_text_grey)

        val cardView = object : TagCardView(context) {
            override fun setSelected(selected: Boolean) {
                updateCardBackgroundColor(this, selected)
                updateCardTextColor(this, selected)
                super.setSelected(selected)
            }
        }

        cardView.isFocusable = true
        cardView.isFocusableInTouchMode = true
        ViewUtil.enableSingleClick(cardView) // one mouse click
        updateCardBackgroundColor(cardView, false)
        updateCardTextColor(cardView, false)
        return ViewHolder(cardView)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        super.onBindViewHolder(viewHolder, item)

        val cardView = viewHolder.view as? TagCardView ?: return

        if (item is Tag) {
            if (item.tag != null) {
                cardView.setCardText(item.tag)
            }
        } else if (item is User) {
            if (item.username != null) {
                cardView.setCardText(item.username)
                cardView.setCardIcon(R.drawable.ic_user)
            }
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}

    private companion object {
        var defaultBackgroundColor = 0
        var defaultTextColor = 0
        var selectedBackgroundColor = 0
        var selectedTextColor = 0

        fun updateCardBackgroundColor(view: TagCardView, selected: Boolean) {
            view.setBackgroundColor(if (selected) selectedBackgroundColor else defaultBackgroundColor)
        }

        fun updateCardTextColor(view: TagCardView, selected: Boolean) {
            view.setTextColor(if (selected) selectedTextColor else defaultTextColor)
        }
    }
}
