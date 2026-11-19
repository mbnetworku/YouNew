package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class WebBrowserPresenter private constructor(context: Context?) : BasePresenter<WebBrowserView>(context) {
    private var mUrl: String? = null

    override fun onViewInitialized() {
        val url = mUrl
        if (url != null) {
            getView()!!.loadUrl(url)
        }
    }

    /** YouNew: closes the page (for example after a successful sign-in). */
    open fun close() {
        getView()?.close()
    }

    /**
     * YouNew: the page can't be shown here (no WebView on the box, or Google refuses sign-in inside apps):
     * open the same address in the box's own web browser.
     */
    open fun openInBrowser(url: String?) {
        Utils.openLinkExt(getContext(), url ?: mUrl)
    }

    open fun loadUrl(url: String?) {
        mUrl = url

        getViewManager()!!.startView(WebBrowserView::class.java)

        getView()?.loadUrl(url)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: WebBrowserPresenter? = null

        @JvmStatic
        fun instance(context: Context?): WebBrowserPresenter {
            var instance = sInstance
            if (instance == null) {
                instance = WebBrowserPresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }

        @JvmStatic
        fun unhold() {
            sInstance = null
        }
    }
}
