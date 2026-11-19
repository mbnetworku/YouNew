package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager

open class CrashRestorer(context: Context?, savedState: Bundle?) {
    private var mSelectedHeaderIndex = -1
    private var mSelectedVideo: Video? = null
    private var mIsPlayerInForeground = false
    private val mContext: Context = context!!.applicationContext

    fun interface OnRestoreHeader {
        fun onRestore(selectedHeaderIndex: Int, selectedVideo: Video?)
    }

    init {
        init(savedState)
    }

    private fun init(savedState: Bundle?) {
        if (savedState == null) {
            return
        }

        mSelectedHeaderIndex = savedState.getInt(SELECTED_HEADER_INDEX, -1)
        mSelectedVideo = Video.fromString(savedState.getString(SELECTED_VIDEO))
        mIsPlayerInForeground = savedState.getBoolean(IS_PLAYER_IN_FOREGROUND, false)
    }

    open fun persistHeaderIndex(outState: Bundle?, selectedPosition: Int) {
        var position = selectedPosition
        if (position == -1) { // multiple crashes without user interaction
            position = mSelectedHeaderIndex
        }

        outState!!.putInt(SELECTED_HEADER_INDEX, position)
    }

    open fun persistVideo(outState: Bundle?, currentVideo: Video?) {
        var video = currentVideo
        if (video == null) { // multiple crashes without user interaction
            video = mSelectedVideo
        }

        if (video != null) {
            outState!!.putString(SELECTED_VIDEO, video.toString())
        }
        outState!!.putBoolean(IS_PLAYER_IN_FOREGROUND, ViewManager.instance(mContext).isPlayerInForeground)
    }

    open fun restorePlayback() {
        if (mIsPlayerInForeground && PlaybackPresenter.instance(mContext).player == null) {
            val stateService = VideoStateService.instance(mContext)!!
            val selectedVideo = mSelectedVideo
            val isVideoStateSynced = selectedVideo == null || stateService.getByVideoId(selectedVideo.videoId) != null
            val lastState = stateService.getLastState()
            openVideo(if (lastState != null && isVideoStateSynced) lastState.video else selectedVideo)
        }

        // Restore can be called only once
        mIsPlayerInForeground = false
    }

    open fun restoreHeader(onRestoreHeader: OnRestoreHeader) {
        if (mSelectedHeaderIndex != -1) {
            onRestoreHeader.onRestore(mSelectedHeaderIndex, mSelectedVideo)
        }

        // Restore can be called only once
        mSelectedHeaderIndex = -1
    }

    private fun openVideo(video: Video?) {
        if (video != null) {
            video.fromCrashRestorer = true // tell the state controller to not reset the position
        }

        PlaybackPresenter.instance(mContext).openVideo(video)
    }

    companion object {
        private const val SELECTED_HEADER_INDEX = "SelectedHeaderIndex"
        private const val SELECTED_VIDEO = "SelectedVideo"
        private const val IS_PLAYER_IN_FOREGROUND = "IsPlayerInForeground"
    }
}
