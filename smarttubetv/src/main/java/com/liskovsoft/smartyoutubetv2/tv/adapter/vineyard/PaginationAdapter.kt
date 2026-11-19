package com.liskovsoft.smartyoutubetv2.tv.adapter.vineyard

import android.content.Context
import android.os.Handler
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.PresenterSelector
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Option
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard.IconItemPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard.LoadingPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.LoadingCardView

abstract class PaginationAdapter(
    private val context: Context,
    private val presenter: Presenter?,
    private var rowTag: String?
) : ArrayObjectAdapter() {
    private var nextPage: Int = 1
    private val loadingPresenter = LoadingPresenter()
    private val iconItemPresenter = IconItemPresenter()
    private var anchor: String? = null
    private var loadingIndicatorPosition = -1

    init {
        setPresenterSelector()
    }

    fun setTag(tag: String?) {
        rowTag = tag
    }

    fun setNextPage(page: Int) {
        nextPage = page
    }

    fun setPresenterSelector() {
        setPresenterSelector(object : PresenterSelector() {
            override fun getPresenter(item: Any?): Presenter? {
                return when (item) {
                    is LoadingCardView -> loadingPresenter
                    is Option -> iconItemPresenter
                    else -> presenter
                }
            }
        })
    }

    fun getItems(): List<Any> = unmodifiableList()

    fun shouldShowLoadingIndicator(): Boolean = loadingIndicatorPosition == -1

    fun showLoadingIndicator() {
        Handler().post {
            loadingIndicatorPosition = size()
            add(loadingIndicatorPosition, LoadingCardView(context))
            notifyItemRangeInserted(loadingIndicatorPosition, 1)
        }
    }

    fun removeLoadingIndicator() {
        removeItems(loadingIndicatorPosition, 1)
        notifyItemRangeRemoved(loadingIndicatorPosition, 1)
        loadingIndicatorPosition = -1
    }

    fun setAnchor(anchor: String?) {
        this.anchor = anchor
    }

    fun addPosts(posts: List<*>?) {
        if (posts == null) {
            return
        }

        if (posts.isNotEmpty()) {
            addAll(size(), posts)
        } else {
            nextPage = 0
        }
    }

    fun shouldLoadNextPage(): Boolean = shouldShowLoadingIndicator() && nextPage != 0

    fun getAdapterOptions(): Map<String, String?> {
        return hashMapOf(
            KEY_TAG to rowTag,
            KEY_ANCHOR to anchor,
            KEY_NEXT_PAGE to nextPage.toString()
        )
    }

    fun showReloadCard() {
        add(Option(
            context.getString(R.string.title_no_videos),
            context.getString(R.string.message_check_again),
            R.drawable.ic_refresh_white))
    }

    fun showTryAgainCard() {
        add(Option(
            context.getString(R.string.title_oops),
            context.getString(R.string.message_try_again),
            R.drawable.ic_refresh_white))
    }

    fun removeReloadCard() {
        if (isRefreshCardDisplayed()) {
            removeItems(0, 1)
            notifyItemRangeRemoved(size(), 1)
        }
    }

    fun isRefreshCardDisplayed(): Boolean {
        val item = get(size() - 1)
        if (item is Option) {
            val noVideosTitle = context.getString(R.string.title_no_videos)
            val oopsTitle = context.getString(R.string.title_oops)
            return item.title == noVideosTitle || item.title == oopsTitle
        }
        return false
    }

    abstract fun addAllItems(items: List<*>?)

    abstract fun getAllItems(): List<*>?

    companion object {
        const val KEY_TAG = "tag"
        const val KEY_ANCHOR = "anchor"
        const val KEY_NEXT_PAGE = "next_page"
    }
}
