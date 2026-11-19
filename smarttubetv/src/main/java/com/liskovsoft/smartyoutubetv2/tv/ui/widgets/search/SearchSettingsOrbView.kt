package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.search

import android.content.Context
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import androidx.leanback.widget.SearchOrbView
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * Not used<br/>
 * A subclass of [SearchOrbView] that invokes dialog with search query params.
 */
class SearchSettingsOrbView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : SearchOrbView(context, attrs, defStyle) {
    init {
        // You need to create different icon sizes (leanback overscale bug)
        setOrbIcon(ContextCompat.getDrawable(getContext(), R.drawable.search_bar_settings_orb))
    }
}
