package com.liskovsoft.smartyoutubetv2.tv.ui.browse

import androidx.leanback.widget.HeaderItem
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection

open class SectionHeaderItem(private val mSection: BrowseSection) : HeaderItem(mSection.id.toLong(), mSection.title) {
    fun getType(): Int = mSection.type

    fun getResId(): Int = mSection.resId

    fun getIconUrl(): String? = mSection.iconUrl

    fun getSection(): BrowseSection = mSection
}
