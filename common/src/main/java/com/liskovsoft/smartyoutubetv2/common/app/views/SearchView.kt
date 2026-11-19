package com.liskovsoft.smartyoutubetv2.common.app.views

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag

interface SearchView {
    fun updateSearch(group: VideoGroup)
    fun clearSearch()
    fun clearSearchTags()
    fun removeSearchTag(tag: Tag?)
    fun setTagsProvider(provider: MediaServiceSearchTagProvider?)
    fun showProgressBar(show: Boolean)
    fun startSearch(searchText: String?)
    fun getSearchText(): String?
    fun startVoiceRecognition()
    fun finishReally()
}
