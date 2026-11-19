package com.liskovsoft.smartyoutubetv2.common.app.models.search

import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag

open class PrefsSearchTagsProvider : SearchTagsProvider {
    override fun search(query: String?, callback: SearchTagsProvider.ResultsCallback) {
        val tags: MutableList<Tag> = ArrayList()
        tags.add(Tag("One"))
        tags.add(Tag("Two"))
        tags.add(Tag("Three"))
        tags.add(Tag("Four"))
        tags.add(Tag("Five"))

        callback.onResults(tags)
    }
}
