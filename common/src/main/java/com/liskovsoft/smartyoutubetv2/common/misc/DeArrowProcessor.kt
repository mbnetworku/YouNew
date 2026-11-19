package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.misc.BrowseProcessor.OnItemReady
import com.liskovsoft.smartyoutubetv2.common.prefs.DeArrowData
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.disposables.Disposable
import java.util.ArrayList

open class DeArrowProcessor(context: Context?, private val mOnItemReady: OnItemReady?) : OnDataChange, BrowseProcessor {
    private val mItemService: MediaItemService = YouTubeServiceManager.instance().getMediaItemService()
    private val mDeArrowData: DeArrowData = DeArrowData.instance(context)
    private var mIsReplaceTitlesEnabled = false
    private var mIsReplaceThumbnailsEnabled = false
    private var mResult: Disposable? = null

    init {
        mDeArrowData.setOnChange(this)
        initData()
    }

    override fun onDataChange() {
        initData()
    }

    private fun initData() {
        mIsReplaceTitlesEnabled = mDeArrowData.isReplaceTitlesEnabled()
        mIsReplaceThumbnailsEnabled = mDeArrowData.isReplaceThumbnailsEnabled()
    }

    override fun process(videoGroup: VideoGroup?) {
        if ((!mIsReplaceTitlesEnabled && !mIsReplaceThumbnailsEnabled) || videoGroup == null || videoGroup.isEmpty) {
            return
        }

        val videoIds = getVideoIds(videoGroup)
        mResult = mItemService.getDeArrowDataObserve(videoIds)
                .subscribe({ deArrowData ->
                    val video = videoGroup.findVideoById(deArrowData.videoId)!!
                    if (mIsReplaceTitlesEnabled) {
                        video.deArrowTitle = deArrowData.title
                    }
                    if (mIsReplaceThumbnailsEnabled) {
                        video.altCardImageUrl = deArrowData.thumbnailUrl
                    }
                    mOnItemReady?.onItemReady(video)
                },
                {
                    Log.d(TAG, "DeArrow cannot process the video")
                })
    }

    override fun dispose() {
        RxHelper.disposeActions(mResult)
    }

    private fun getVideoIds(videoGroup: VideoGroup): List<String> {
        val result: MutableList<String> = ArrayList()

        for (video in videoGroup.videos) {
            if (video.deArrowProcessed) {
                continue
            }
            video.deArrowProcessed = true
            result.add(video.videoId)
        }

        return result
    }

    companion object {
        private val TAG = DeArrowProcessor::class.java.simpleName
    }
}
