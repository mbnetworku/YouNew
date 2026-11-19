package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.ServiceManager
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.disposables.Disposable

open class YTSignInPresenter private constructor(context: Context?) : SignInPresenter(context) {
    private val mService: ServiceManager = YouTubeServiceManager.instance()
    private var mSignInAction: Disposable? = null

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
        mSignInAction = mService.getSignInService().signInObserve()
                .subscribe(
                        { userCode ->
                            getView()!!.showCode(userCode, SIGN_IN_URL, QR_SIGN_IN_URL + userCode.replace(" ", "-"))
                        },
                        { error ->
                            Log.e(TAG, "Sign in error: %s", error.message)
                            getView()?.showCode(error.message, "")
                        },
                        {
                            // Success
                            getView()?.close()

                            WebBrowserPresenter.instance(getContext()).close() // YouNew: close the sign-in page too

                            AccountSelectionPresenter.instance(getContext()).show(true)
                        }
                )
    }

    override fun start() {
        super.start()
        RxHelper.disposeActions(mSignInAction)
    }

    companion object {
        private val TAG = YTSignInPresenter::class.java.simpleName
        private const val SIGN_IN_URL = "https://yt.be/activate" // 18+, no search history
        private const val QR_SIGN_IN_URL = "https://youtube.com/qr/activate/"
        //private static final String SIGN_IN_URL = "https://youtube.com/tv/activate"; // 18+, no search history
        //private static final String SIGN_IN_URL = "https://youtube.com/activate"; // age restricted, supports search history
        @SuppressLint("StaticFieldLeak")
        private var sInstance: YTSignInPresenter? = null

        @JvmStatic
        fun instance(context: Context?): YTSignInPresenter {
            var instance = sInstance
            if (instance == null) {
                instance = YTSignInPresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }
    }
}
