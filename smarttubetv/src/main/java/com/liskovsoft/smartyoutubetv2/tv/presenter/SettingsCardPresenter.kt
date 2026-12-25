package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.Presenter
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

/**
 * One row in the settings category list (YouTube TV style): icon + name.
 * Normal row = light text on the dark page. Focused row = white pill with dark bold text.
 * The pill shape itself comes from the settings_category_bg drawable.
 */
open class SettingsCardPresenter : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val context = parent.context

        val container = LayoutInflater.from(context).inflate(R.layout.settings_card, parent, false)

        val textView = container.findViewById<TextView>(R.id.settings_title)
        val imageView = container.findViewById<ImageView>(R.id.settings_image)
        val normal = ContextCompat.getColor(context, R.color.yn_text)
        val focused = ContextCompat.getColor(context, R.color.yn_on_pill)
        textView.setTextColor(normal)
        imageView.setColorFilter(normal)

        ViewUtil.setTextScrollSpeed(textView, getCardTextScrollSpeed(context))
        ViewUtil.enableSingleClick(container) // one mouse click opens the category

        container.setOnFocusChangeListener { _, hasFocus ->
            val color = if (hasFocus) focused else normal

            textView.setTextColor(color)
            textView.typeface = AppLook.typeface(context, hasFocus)
            imageView.setColorFilter(color)

            if (hasFocus) {
                ViewUtil.enableMarquee(textView)
            } else {
                ViewUtil.disableMarquee(textView)
            }
        }

        return ViewHolder(container)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val settingsItem = item as SettingsItem

        viewHolder.view.findViewById<TextView>(R.id.settings_title).text = settingsItem.title
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}

    protected open fun isCardTextAutoScrollEnabled(context: Context): Boolean =
        MainUIData.instance(context).isCardTextAutoScrollEnabled

    protected open fun getCardTextScrollSpeed(context: Context): Float = MainUIData.instance(context).cardTextScrollSpeed
}
