package com.liskovsoft.smartyoutubetv2.tv.ui.main

import android.content.Intent
import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SplashPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.SplashView
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity

open class SplashActivity : MotherActivity(), SplashView {
    private var mNewIntent: Intent? = null
    private lateinit var mPresenter: SplashPresenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mNewIntent = intent

        mPresenter = SplashPresenter.instance(this)
        mPresenter.setView(this)
        mPresenter.onViewInitialized()

        //finish();
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        mNewIntent = intent

        mPresenter.onViewInitialized()
    }

    override fun onDestroy() {
        super.onDestroy()
        mPresenter.onViewDestroyed()
    }

    override fun getNewIntent(): Intent? = mNewIntent

    override fun finishView() {
        try {
            finish()
        } catch (e: NullPointerException) {
            // NullPointerException: Attempt to invoke virtual method 'void com.android.server.wm.DisplayContent.moveStack(com.android.server.wm.TaskStack, boolean)'
            e.printStackTrace()
        }
    }
}
