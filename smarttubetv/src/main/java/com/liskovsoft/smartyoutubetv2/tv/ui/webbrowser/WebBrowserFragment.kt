package com.liskovsoft.smartyoutubetv2.tv.ui.webbrowser

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.Fragment
import com.liskovsoft.smartyoutubetv2.common.app.presenters.WebBrowserPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView
import com.liskovsoft.smartyoutubetv2.tv.R

open class WebBrowserFragment : Fragment(), WebBrowserView {
    private var mWebView: WebView? = null
    private var mWebBrowserPresenter: WebBrowserPresenter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mWebBrowserPresenter = WebBrowserPresenter.instance(context)
        mWebBrowserPresenter?.setView(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        try {
            return inflater.inflate(R.layout.webbrowser, null)
        } catch (e: Exception) { // Failed to load WebView provider: No WebView installed
            e.printStackTrace()
        }

        return null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val webView = view.findViewById<WebView?>(R.id.webview) ?: return
        mWebView = webView

        webView.setBackgroundColor(Color.TRANSPARENT)
        val webSettings = webView.settings
        webSettings.javaScriptEnabled = true
        // YouNew: sign-in pages need these, and links must open inside this page, not in another app
        webSettings.domStorageEnabled = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webViewClient = WebViewClient()

        // No caching
        //webSettings.setAppCacheEnabled(false);
        webSettings.cacheMode = WebSettings.LOAD_NO_CACHE
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mWebBrowserPresenter?.onViewInitialized()
    }

    override fun loadUrl(url: String?) {
        val webView = mWebView
        if (webView == null) { // No WebView on this box
            openInBrowserAndClose(url)
            return
        }

        webView.loadUrl(url ?: return)
    }

    override fun close() {
        activity?.finish()
    }

    private fun openInBrowserAndClose(url: String?) {
        mWebBrowserPresenter?.openInBrowser(url)
        close()
    }
}
