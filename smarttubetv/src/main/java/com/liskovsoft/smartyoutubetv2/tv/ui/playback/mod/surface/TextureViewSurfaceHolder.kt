package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod.surface

import android.graphics.Canvas
import android.graphics.Rect
import android.view.Surface
import android.view.SurfaceHolder

open class TextureViewSurfaceHolder(private val mSurface: Surface) : SurfaceHolder {
    override fun addCallback(callback: SurfaceHolder.Callback?) {
    }

    override fun removeCallback(callback: SurfaceHolder.Callback?) {
    }

    override fun isCreating(): Boolean = false

    override fun setType(type: Int) {
    }

    override fun setFixedSize(width: Int, height: Int) {
    }

    override fun setSizeFromLayout() {
    }

    override fun setFormat(format: Int) {
    }

    override fun setKeepScreenOn(screenOn: Boolean) {
    }

    override fun lockCanvas(): Canvas? = null

    override fun lockCanvas(dirty: Rect?): Canvas? = null

    override fun unlockCanvasAndPost(canvas: Canvas?) {
    }

    override fun getSurfaceFrame(): Rect? = null

    override fun getSurface(): Surface = mSurface
}
