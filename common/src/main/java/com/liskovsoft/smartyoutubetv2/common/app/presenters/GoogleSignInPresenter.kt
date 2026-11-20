package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.googleapi.oauth2.impl.GoogleSignInService
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import io.reactivex.disposables.Disposable

open class GoogleSignInPresenter private constructor(context: Context?) : SignInPresenter(context) {
    private val mSignInService: GoogleSignInService = GoogleSignInService.instance()
    private var mSignInAction: Disposable? = null
    private var mCallback: Runnable? = null

    override fun unhold() {
        RxHelper.disposeActions(mSignInAction)
        sInstance = null
    }

    override fun onViewDestroyed() {
        super.onViewDestroyed()
        unhold()
    }

    override fun onViewInitialized() {
        super.onViewInitialized()
        RxHelper.disposeActions(mSignInAction)
        updateUserCode()
    }

    override fun onActionClicked() {
        getView()?.close()
    }

    private fun updateUserCode() {
        mSignInAction = mSignInService.signInObserve()
                .subscribe(
                        { code -> getView()!!.showCode(code.getSignInCode(), code.getSignInUrl()) },
                        { error ->
                            Log.e(TAG, "Sign in error: %s", error.message)
                            getView()?.showCode(error.message, "")
                        },
                        {
                            // Success
                            getView()?.close()

                            mCallback?.run()
                        }
                )
    }

    override fun start() {
        super.start()
        RxHelper.disposeActions(mSignInAction)
    }

    open fun start(onSuccess: Runnable?) {
        super.start()
        mCallback = onSuccess
        RxHelper.disposeActions(mSignInAction)
    }

    companion object {
        private val TAG = GoogleSignInPresenter::class.java.simpleName
        @SuppressLint("StaticFieldLeak")
        private var sInstance: GoogleSignInPresenter? = null

        @JvmStatic
        fun instance(context: Context?): GoogleSignInPresenter {
            var instance = sInstance
            if (instance == null) {
                instance = GoogleSignInPresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }
    }
}
