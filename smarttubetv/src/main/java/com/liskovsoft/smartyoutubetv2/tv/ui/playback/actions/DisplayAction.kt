package com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.leanback.widget.Action
import com.liskovsoft.smartyoutubetv2.tv.R

/** YouNew: opens the choice between the video and the music player (the eye button of YouTube's TV player). */
class DisplayAction(context: Context) : Action(R.id.action_display.toLong()) {
    init {
        icon = drawEye(context)
        label1 = context.getString(R.string.younew_display)
    }

    /** Draws the eye (a drawing works on all Android versions, a vector file needs Android 5). */
    private fun drawEye(context: Context): Drawable {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        paint.strokeJoin = Paint.Join.ROUND
        val eye = Path()
        eye.moveTo(8f, 48f)
        eye.cubicTo(24f, 12f, 72f, 12f, 88f, 48f)
        eye.cubicTo(72f, 84f, 24f, 84f, 8f, 48f)
        eye.close()
        canvas.drawPath(eye, paint)
        canvas.drawCircle(48f, 48f, 13f, paint)
        return BitmapDrawable(context.resources, bitmap)
    }
}
