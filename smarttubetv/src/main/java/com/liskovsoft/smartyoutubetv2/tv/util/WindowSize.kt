package com.liskovsoft.smartyoutubetv2.tv.util

import android.view.View

/**
 * YouNew: the real size of the window a view is in.
 * <br>
 * Resources.getDisplayMetrics() can report the size the screen had when the activity's resources were made, for
 * example the upright size of a phone that the app then turns sideways (the app is landscape only). A panel that
 * trusted it was cut to the width of the upright screen: Settings used only the left half of a sideways phone.
 * The window's own width and height are what is really on the screen.
 */
object WindowSize {
    @JvmStatic
    fun width(view: View): Int {
        val root: View? = view.rootView
        val width = root?.width ?: 0
        return if (width > 0) width else view.resources.displayMetrics.widthPixels
    }

    @JvmStatic
    fun height(view: View): Int {
        val root: View? = view.rootView
        val height = root?.height ?: 0
        return if (height > 0) height else view.resources.displayMetrics.heightPixels
    }
}
