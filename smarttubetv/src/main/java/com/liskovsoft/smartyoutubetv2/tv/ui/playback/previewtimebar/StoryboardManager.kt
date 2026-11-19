package com.liskovsoft.smartyoutubetv2.tv.ui.playback.previewtimebar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.collection.ArraySet
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import io.reactivex.Observable
import io.reactivex.disposables.Disposable

open class StoryboardManager(private val mContext: Context) {
    private val mMediaItemService: MediaItemService = YouTubeServiceManager.instance().mediaItemService
    private var mLengthMs: Long = 0
    private var mStoryboard: MediaItemStoryboard? = null
    private var mFormatAction: Disposable? = null
    private var mSeekPositions: LongArray? = null
    private var mCurrentImgNum = -1
    private val mCachedImageNums: MutableSet<Int> = ArraySet()
    private var mSeekDirection = DIRECTION_RIGHT

    fun interface Callback {
        fun onBitmapLoaded(bitmap: Bitmap)
    }

    fun init(video: Video?, lengthMs: Long) {
        mLengthMs = lengthMs
        mSeekPositions = null
        mStoryboard = null
        mCachedImageNums.clear()

        RxHelper.disposeActions(mFormatAction)

        if (video == null || video.isUpcoming) {
            return
        }

        val storyboardObserve: Observable<MediaItemStoryboard> = if (video.mediaItem != null) {
            mMediaItemService.getStoryboardObserve(video.mediaItem)
        } else {
            mMediaItemService.getStoryboardObserve(video.videoId)
        }

        mFormatAction = storyboardObserve
            .subscribe(
                { storyboard ->
                    mStoryboard = storyboard
                    initSeekPositions()
                },
                { error -> Log.e(TAG, "Error obtaining format info: %s", error.message) }
            )
    }

    private fun initSeekPositions() {
        if (mLengthMs <= 0 || mStoryboard == null) {
            return
        }

        val frameDurationMS = getFrameDurationMsAlt()

        if (frameDurationMS <= 100) {
            return
        }

        val size = (mLengthMs / frameDurationMS).toInt()
        val positions = LongArray(size)
        for (i in positions.indices) {
            positions[i] = i * (mLengthMs / positions.size)
        }
        mSeekPositions = positions
    }

    private fun getFrameDurationMs(): Long = FRAME_DURATION_MS

    private fun getFrameDurationMsAlt(): Long {
        val storyboard = mStoryboard ?: return -1

        val groupSize = storyboard.groupSize

        return storyboard.groupDurationMS / (groupSize.rowCount.toLong() * groupSize.colCount)
    }

    fun getSeekPositions(): LongArray? {
        val positions = mSeekPositions
        if (positions == null || positions.size < 10) {
            // Preventing from video being skipped fully
            return null
        }

        return positions
    }

    fun getBitmap(index: Int, callback: Callback) {
        val positions = mSeekPositions
        if (mStoryboard == null || positions == null || index >= positions.size) {
            return
        }

        loadPreview(positions[index], callback)
    }

    private fun loadPreview(currentPosition: Long, callback: Callback) {
        val storyboard = mStoryboard
        if (storyboard == null || storyboard.groupDurationMS == 0) {
            return
        }

        val groupNum = currentPosition.toInt() / storyboard.groupDurationMS
        val realPosMS = currentPosition % storyboard.groupDurationMS
        val size = storyboard.groupSize
        val transformation =
            GlideThumbnailTransformation(realPosMS, size.width, size.height, size.rowCount, size.colCount, size.durationEachMS)

        //Log.d(TAG, "Loading preview. Position: %s, groupNum: %s, groupDurationMS: %s, groupSize", currentPosition, groupNum, mStoryboard.getGroupDurationMS(), size);

        Glide.with(mContext)
            .asBitmap()
            .load(storyboard.getGroupUrl(groupNum))
            .apply(ViewUtil.glideOptions())
            .override(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL)
            .transform(transformation)
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    //Log.d(TAG, "onPreviewLoaded: image hashCode: %s", resource.hashCode());
                    callback.onBitmapLoaded(resource)
                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    // NOP
                }
            })

        if (mCurrentImgNum != groupNum) {
            mSeekDirection = if (mCurrentImgNum < groupNum) DIRECTION_RIGHT else DIRECTION_LEFT
            mCachedImageNums.add(groupNum)
            mCurrentImgNum = groupNum

            preloadNextImage()
        }
    }

    private fun preloadNextImage() {
        if (mStoryboard == null) {
            return
        }

        for (i in 1..MAX_PRELOADED_IMAGES) {
            val imgNum = if (mSeekDirection == DIRECTION_RIGHT) mCurrentImgNum + i else mCurrentImgNum - i // get next image
            preloadImage(imgNum)
        }
    }

    private fun preloadImage(imgNum: Int) {
        if (mCachedImageNums.contains(imgNum) || imgNum < 0) {
            return
        }

        Log.d(TAG, "Oops, image #$imgNum didn't cached yet")

        mCachedImageNums.add(imgNum)

        val link = mStoryboard!!.getGroupUrl(imgNum)

        Glide.with(mContext)
            .load(link)
            .preload()
    }

    companion object {
        private val TAG = StoryboardManager::class.java.simpleName
        private const val FRAME_DURATION_MS: Long = 10_000
        private const val MAX_PRELOADED_IMAGES = 3
        private const val DIRECTION_RIGHT = 0
        private const val DIRECTION_LEFT = 1
    }
}
