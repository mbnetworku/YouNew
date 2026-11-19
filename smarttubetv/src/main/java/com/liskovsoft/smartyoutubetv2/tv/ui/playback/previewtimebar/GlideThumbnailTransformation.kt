package com.liskovsoft.smartyoutubetv2.tv.ui.playback.previewtimebar

import android.graphics.Bitmap
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.BuildConfig
import java.nio.ByteBuffer
import java.security.MessageDigest

open class GlideThumbnailTransformation(
    position: Long,
    private val mWidth: Int,
    private val mHeight: Int,
    private val mMaxLines: Int,
    private val mMaxColumns: Int,
    private val mThumbDurationMS: Int // duration of each thumbnail in milliseconds
) : BitmapTransformation() {
    private val mX: Int
    private val mY: Int

    constructor(position: Long) : this(position, 0, 0, 7, 7, 5000)

    init {
        val thumbPos = position.toInt() / mThumbDurationMS
        mY = thumbPos / mMaxLines
        mX = thumbPos % mMaxColumns

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Thumbnail coordinates (%sx%s): pos: %s, line: %s, col: %s", mMaxColumns, mMaxLines, thumbPos + 1, mY + 1, mX + 1)
        }
    }

    private fun getX(): Int = mX

    private fun getY(): Int = mY

    override fun transform(pool: BitmapPool, groupBitmap: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        val width = if (mWidth == 0) groupBitmap.width / mMaxColumns else mWidth
        val height = if (mHeight == 0) groupBitmap.height / mMaxLines else mHeight
        return Bitmap.createBitmap(groupBitmap, mX * width, mY * height, width, height)
    }

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        val data = ByteBuffer.allocate(8).putInt(mX).putInt(mY).array()
        messageDigest.update(data)
    }

    override fun hashCode(): Int = (mX.toString() + mY.toString()).hashCode()

    override fun equals(other: Any?): Boolean {
        if (other !is GlideThumbnailTransformation) {
            return false
        }
        return other.getX() == mX && other.getY() == mY
    }

    companion object {
        private val TAG = GlideThumbnailTransformation::class.java.simpleName
    }
}
