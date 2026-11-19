package com.liskovsoft.smartyoutubetv2.common.app.views

interface WebBrowserView {
    fun loadUrl(url: String?)
    fun close()
}
