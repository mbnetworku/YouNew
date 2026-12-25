package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.leanback.widget.Presenter
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class GridItemPresenter(private val mainFragment: Fragment?) : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = TextView(parent.context)

        val res = parent.resources
        val width = res.getDimensionPixelSize(R.dimen.settings_card_width)
        val height = res.getDimensionPixelSize(R.dimen.settings_card_height)

        view.layoutParams = ViewGroup.LayoutParams(width, height)
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        ViewUtil.enableSingleClick(view) // one mouse click
        view.setBackgroundColor(ContextCompat.getColor(parent.context, R.color.card_default_background))
        view.setTextColor(ContextCompat.getColor(parent.context, R.color.yn_text_strong))
        view.gravity = Gravity.CENTER
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        (viewHolder.view as TextView).text = item as String?
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}
}
