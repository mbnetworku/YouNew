package com.liskovsoft.smartyoutubetv2.tv.util;

import android.view.View;

/**
 * YouNew: the real size of the window a view is in.
 * <br>
 * Resources.getDisplayMetrics() can report the size the screen had when the activity's resources were made, for
 * example the upright size of a phone that the app then turns sideways (the app is landscape only). A panel that
 * trusted it was cut to the width of the upright screen: Settings used only the left half of a sideways phone.
 * The window's own width and height are what is really on the screen.
 */
public final class WindowSize {
    private WindowSize() {
    }

    public static int width(View view) {
        View root = view.getRootView();
        int width = root != null ? root.getWidth() : 0;
        return width > 0 ? width : view.getResources().getDisplayMetrics().widthPixels;
    }

    public static int height(View view) {
        View root = view.getRootView();
        int height = root != null ? root.getHeight() : 0;
        return height > 0 ? height : view.getResources().getDisplayMetrics().heightPixels;
    }
}
