package com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces

import android.content.Context

interface Presenter<T> {
    fun setView(view: T?)
    fun getView(): T?
    fun setContext(context: Context?)
    fun getContext(): Context?
    fun onViewInitialized()
    fun onViewDestroyed()
    fun onViewPaused()
    fun onViewResumed()
    fun onFinish()
}
