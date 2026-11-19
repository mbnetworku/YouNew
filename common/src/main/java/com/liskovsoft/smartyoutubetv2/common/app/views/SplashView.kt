package com.liskovsoft.smartyoutubetv2.common.app.views

import android.content.Intent

interface SplashView {
    fun getNewIntent(): Intent?
    fun finishView()
}
