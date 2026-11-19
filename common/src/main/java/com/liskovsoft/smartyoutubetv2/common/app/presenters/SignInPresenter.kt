package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView

open class SignInPresenter protected constructor(context: Context?) : BasePresenter<SignInView>(context) {
    private var mPresenter: SignInPresenter? = null
    private var mIsWaiting = false

    open fun unhold() {
        sInstance = null
    }

    override fun onViewDestroyed() {
        super.onViewDestroyed()
        unhold()
    }

    override fun onViewInitialized() {
        if (this.javaClass != SignInPresenter::class.java) {
            doWait(false)
            return
        }

        if (YTSignInPresenter.instance(getContext()).isWaiting()) {
            mPresenter = YTSignInPresenter.instance(getContext())
        } else if (GoogleSignInPresenter.instance(getContext()).isWaiting()) {
            mPresenter = GoogleSignInPresenter.instance(getContext())
        }

        val presenter = mPresenter ?: YTSignInPresenter.instance(getContext())
        //throw new IllegalStateException("At least one nested sign in presenter should be initialized.");
        mPresenter = presenter

        presenter.setView(getView())
        presenter.onViewInitialized()
    }

    open fun onActionClicked() {
        mPresenter?.onActionClicked()
    }

    private fun doWait(doWait: Boolean) {
        mIsWaiting = doWait
    }

    protected fun isWaiting(): Boolean {
        return mIsWaiting
    }

    open fun start() {
        getViewManager()!!.startView(SignInView::class.java)
        doWait(true)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var sInstance: SignInPresenter? = null

        @JvmStatic
        fun instance(context: Context?): SignInPresenter {
            var instance = sInstance
            if (instance == null) {
                instance = SignInPresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }
    }
}
