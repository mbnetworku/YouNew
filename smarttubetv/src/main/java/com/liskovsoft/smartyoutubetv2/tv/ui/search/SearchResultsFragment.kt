package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.os.Bundle
import android.view.View
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment

/** YouNew: the rows of search results inside the Search page. The same rows and cards as on Home. */
class SearchResultsFragment : MultipleRowsFragment() {
    /** Presses, long presses and "more videos" go to the search loader. */
    override fun getMainPresenter(): VideoGroupPresenter = SearchPresenter.instance(context)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setExpand(true) // titles visible
        setAlignment((TOP_DP * resources.displayMetrics.density).toInt()) // the chosen row stays near the top
    }

    private companion object {
        const val TOP_DP = 40
    }
}
