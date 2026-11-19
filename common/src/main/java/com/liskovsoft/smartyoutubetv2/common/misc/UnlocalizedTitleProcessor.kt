package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import android.util.Pair
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.misc.BrowseProcessor.OnItemReady
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.Observable
import io.reactivex.disposables.Disposable
import java.util.ArrayList

open class UnlocalizedTitleProcessor(context: Context?, private val mOnItemReady: OnItemReady?) : OnDataChange, BrowseProcessor {
    private val mItemService: MediaItemService = YouTubeServiceManager.instance().getMediaItemService()
    private val mMainUIData: MainUIData = MainUIData.instance(context)
    private var mIsUnlocalizedTitlesEnabled = false
    private var mResult: Disposable? = null

    init {
        mMainUIData.setOnChange(this)
        initData()
    }

    override fun onDataChange() {
        initData()
    }

    private fun initData() {
        mIsUnlocalizedTitlesEnabled = mMainUIData.isUnlocalizedTitlesEnabled
    }

    override fun process(videoGroup: VideoGroup?) {
        if (!mIsUnlocalizedTitlesEnabled || videoGroup == null || videoGroup.isEmpty) {
            return
        }

        val videoIds = getVideoIds(videoGroup)
        mResult = Observable.fromIterable(videoIds)
                .flatMap { videoId ->
                    mItemService.getUnlocalizedTitleObserve(videoId)
                            .map { newTitle -> Pair(videoId, newTitle) }
                }
                .subscribe({ title ->
                    val video = videoGroup.findVideoById(title.first) ?: return@subscribe
                    video.deArrowTitle = title.second // sometimes player titles localized while cards not
                    if (!Helpers.equals(video.title, video.deArrowTitle)) {
                        mOnItemReady?.onItemReady(video)
                    }
                },
                {
                    Log.d(TAG, "Unlocalized title: Cannot process the video")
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
        private val TAG = UnlocalizedTitleProcessor::class.java.simpleName
    }
}
