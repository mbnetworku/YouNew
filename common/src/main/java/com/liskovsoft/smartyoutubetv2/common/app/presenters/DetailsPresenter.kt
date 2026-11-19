package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.DetailsView

open class DetailsPresenter private constructor(context: Context?) : BasePresenter<DetailsView>(context) {
    private var mVideo: Video? = null

    override fun onViewInitialized() {
        getView()!!.openVideo(mVideo)
    }

    open fun openVideo(item: Video?) {
        mVideo = item
        getViewManager()!!.startView(DetailsView::class.java)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: DetailsPresenter? = null

        @JvmStatic
        fun instance(context: Context?): DetailsPresenter {
            var instance = sInstance
            if (instance == null) {
                instance = DetailsPresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }
    }
}
