package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer

import android.content.Context
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.Renderer
import com.google.android.exoplayer2.audio.MediaCodecAudioRenderer
import com.google.android.exoplayer2.video.MediaCodecVideoRenderer

abstract class CustomRenderersFactoryBase(context: Context?) : DefaultRenderersFactory(context) {
    protected open fun replaceVideoRenderer(renderers: ArrayList<Renderer>?, videoRenderer: MediaCodecVideoRenderer?) {
        if (renderers != null && videoRenderer != null) {
            replaceRenderer(renderers, videoRenderer) { it is MediaCodecVideoRenderer }
        }
    }

    protected open fun replaceAudioRenderer(renderers: ArrayList<Renderer>?, audioRenderer: MediaCodecAudioRenderer?) {
        if (renderers != null && audioRenderer != null) {
            replaceRenderer(renderers, audioRenderer) { it is MediaCodecAudioRenderer }
        }
    }

    private fun replaceRenderer(renderers: ArrayList<Renderer>, newRenderer: Renderer, isOrigin: (Renderer?) -> Boolean) {
        val index = renderers.indexOfFirst(isOrigin)

        if (index != -1) {
            // replace origin with custom
            renderers.removeAt(index)
            renderers.add(index, newRenderer)
        }
    }
}
