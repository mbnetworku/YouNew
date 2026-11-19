package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData

interface BrowseView {
    fun addSection(index: Int, section: BrowseSection?)
    fun removeSection(category: BrowseSection?)
    fun removeAllSections()
    fun selectSection(index: Int, focusOnContent: Boolean)
    fun updateSection(group: VideoGroup?)
    fun updateSection(group: SettingsGroup?)
    fun clearSection(section: BrowseSection?)
    fun selectSectionItem(index: Int)
    fun selectSectionItem(item: Video?)
    fun showError(data: ErrorFragmentData?)
    fun showProgressBar(show: Boolean)
    fun isProgressBarShowing(): Boolean
    fun focusOnContent()
    fun isEmpty(): Boolean
    fun updateBadge()
}
