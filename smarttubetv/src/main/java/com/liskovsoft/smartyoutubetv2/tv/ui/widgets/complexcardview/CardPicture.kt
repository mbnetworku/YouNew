package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.widget.ImageView

/**
 * YouNew: the picture of a video card. Its size is fixed, so a new picture never changes the page. The usual view asks for a new
 * layout with every picture that comes in, and then all rows of the page were placed again, in the middle of a movement too.
 */
@SuppressLint("AppCompatCustomView")
class CardPicture @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ImageView(context, attrs) {
    private var isOnlyPicture = false

    override fun setImageDrawable(drawable: Drawable?) {
        isOnlyPicture = hasItsSize()
        super.setImageDrawable(drawable)
        isOnlyPicture = false
        hideGrey(drawable)
    }

    /** The grey box is only seen until the picture is there. A picture that fills the card covers it, so it isn't painted then. */
    private fun hideGrey(picture: Drawable?) {
        val isCovered = picture != null && scaleType == ScaleType.CENTER_CROP && picture.opacity == PixelFormat.OPAQUE
        val alpha = if (isCovered) 0 else 255

        background?.let { if (it.alpha != alpha) it.alpha = alpha }
    }

    override fun requestLayout() {
        if (!isOnlyPicture) {
            super.requestLayout()
        }
    }

    /** Has the view been placed with the size that the card has set? */
    private fun hasItsSize(): Boolean {
        val size = layoutParams ?: return false

        return size.width > 0 && size.height > 0 && size.width == width && size.height == height
    }
}
