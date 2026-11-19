package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.view.SurfaceHolder
import android.view.View

interface SurfaceWrapper {
    fun setSurfaceHolderCallback(callback: SurfaceHolder.Callback?)
    fun getSurfaceView(): View

    companion object {
        const val SURFACE_NOT_CREATED = 0
        const val SURFACE_CREATED = 1
    }
}
