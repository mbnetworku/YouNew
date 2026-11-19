package com.liskovsoft.smartyoutubetv2.tv.ui.common

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.graphics.Point
import android.media.MediaMetadataRetriever
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.VideoView

class DisplayUtils private constructor() {
    interface MediaDimensions {
        companion object {
            const val MEDIA_HEIGHT = 0.95
            const val MEDIA_WIDTH = 0.95
            const val MEDIA_TOP_MARGIN = 0.025
            const val MEDIA_RIGHT_MARGIN = 0.025
            const val MEDIA_BOTTOM_MARGIN = 0.025
            const val MEDIA_LEFT_MARGIN = 0.025
        }
    }

    /**
     * Example for handling resizing content for overscan.  Typically you won't need to resize when
     * using the Leanback support library.
     */
    fun overScan(activity: Activity, videoView: VideoView) {
        val metrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(metrics)
        val w = (metrics.widthPixels * MediaDimensions.MEDIA_WIDTH).toInt()
        val h = (metrics.heightPixels * MediaDimensions.MEDIA_HEIGHT).toInt()
        val marginLeft = (metrics.widthPixels * MediaDimensions.MEDIA_LEFT_MARGIN).toInt()
        val marginTop = (metrics.heightPixels * MediaDimensions.MEDIA_TOP_MARGIN).toInt()
        val marginRight = (metrics.widthPixels * MediaDimensions.MEDIA_RIGHT_MARGIN).toInt()
        val marginBottom = (metrics.heightPixels * MediaDimensions.MEDIA_BOTTOM_MARGIN).toInt()
        val lp = FrameLayout.LayoutParams(w, h)
        lp.setMargins(marginLeft, marginTop, marginRight, marginBottom)
        videoView.layoutParams = lp
    }

    companion object {
        /**
         * Returns the screen/display size.
         */
        @JvmStatic
        fun getDisplaySize(context: Context): Point {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val display = wm.defaultDisplay
            val size = Point()
            display.getSize(size)

            // You can get the height & width like such:
            // int width = size.x;
            // int height = size.y;
            return size
        }

        @JvmStatic
        fun convertDpToPixel(ctx: Context, dp: Int): Int = convertDpToPixel(ctx.resources, dp)

        @JvmStatic
        fun convertDpToPixel(res: Resources, dp: Int): Int {
            val density = res.displayMetrics.density
            return Math.round(dp.toFloat() * density)
        }

        @JvmStatic
        fun getDuration(videoUrl: String?): Long {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(videoUrl, HashMap())
            return mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        }
    }
}
