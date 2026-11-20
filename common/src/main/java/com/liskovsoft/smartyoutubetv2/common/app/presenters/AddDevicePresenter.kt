package com.liskovsoft.smartyoutubetv2.common.app.presenters

import android.annotation.SuppressLint
import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.ServiceManager
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.disposables.Disposable

open class AddDevicePresenter private constructor(context: Context?) : BasePresenter<AddDeviceView>(context) {
    private val mService: ServiceManager = YouTubeServiceManager.instance()
    private var mDeviceCodeAction: Disposable? = null

    open fun unhold() {
        RxHelper.disposeActions(mDeviceCodeAction)
        sInstance = null
    }

    override fun onViewDestroyed() {
        super.onViewDestroyed()
        unhold()
    }

    override fun onViewInitialized() {
        RxHelper.disposeActions(mDeviceCodeAction)
        updateDeviceCode()
    }

    open fun onActionClicked() {
        getView()?.close()
    }

    private fun updateDeviceCode() {
        mDeviceCodeAction = mService.getRemoteControlService().getPairingCodeObserve()
                .subscribe(
                        { deviceCode -> getView()!!.showCode(deviceCode) },
                        { error ->
                            Log.e(TAG, "Get pairing code error: %s", error.message)
                            getView()?.showCode(error.message)
                        }
                )
    }

    open fun start() {
        RxHelper.disposeActions(mDeviceCodeAction)
        getViewManager()!!.startView(AddDeviceView::class.java)
    }

    companion object {
        private val TAG = AddDevicePresenter::class.java.simpleName
        @SuppressLint("StaticFieldLeak")
        private var sInstance: AddDevicePresenter? = null

        @JvmStatic
        fun instance(context: Context?): AddDevicePresenter {
            var instance = sInstance
            if (instance == null) {
                instance = AddDevicePresenter(context)
                sInstance = instance
            }

            instance.setContext(context)

            return instance
        }
    }
}
