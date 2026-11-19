package com.liskovsoft.smartyoutubetv2.tv.adapter.vineyard

import android.content.Context
import androidx.leanback.widget.Presenter
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard.TagPresenter

open class TagAdapter : PaginationAdapter {
    constructor(context: Context, tag: String?) : super(context, TagPresenter(), tag)

    constructor(context: Context, presenter: Presenter?, tag: String?) : super(context, presenter, tag)

    override fun addAllItems(items: List<*>?) {
        addPosts(items)
    }

    override fun getAllItems(): List<*> {
        return getItems().filterIsInstance<Tag>()
    }
}
