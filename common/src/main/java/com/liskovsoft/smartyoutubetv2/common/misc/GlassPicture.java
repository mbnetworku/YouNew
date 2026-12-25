package com.liskovsoft.smartyoutubetv2.common.misc;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

/**
 * YouNew: a small, blurred picture of the page a menu opens over. A menu is a window of its own, so it cannot look
 * through itself at the page below: the page is copied once, in an eighth of its size, when the menu opens.
 */
final class GlassPicture {
    private static final int SMALLER = 8;
    private static final int BLUR_REACH = 2; // in points of the small picture
    private static final int BLUR_ROUNDS = 3; // three plain rounds look like one soft blur

    /** Gets the finished picture, on the main thread. Never called when there is nothing to copy. */
    interface OnReady {
        void onReady(@NonNull Bitmap picture);
    }

    private GlassPicture() {
    }

    /** Copies the page (with the video in it, on Android 8 and newer) and blurs the copy. */
    static void take(@Nullable Activity page, @NonNull OnReady onReady) {
        View root = page != null && page.getWindow() != null ? page.getWindow().peekDecorView() : null;

        if (root == null || root.getWidth() < SMALLER || root.getHeight() < SMALLER) {
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= 26) {
                copyVideo(page, root, onReady);
            } else {
                Bitmap picture = newPicture(root);
                Canvas canvas = new Canvas(picture);
                canvas.scale(1f / SMALLER, 1f / SMALLER);
                root.draw(canvas);
                finish(picture, onReady);
            }
        } catch (RuntimeException e) { // the page has no surface (any more): the menu stays plain
            e.printStackTrace();
        }
    }

    /** An empty black picture, as large as the page needs. */
    private static Bitmap newPicture(View root) {
        Bitmap picture = Bitmap.createBitmap(root.getWidth() / SMALLER, root.getHeight() / SMALLER, Bitmap.Config.ARGB_8888);
        picture.eraseColor(Color.BLACK);
        return picture;
    }

    /** First the video, if there is one: it lies in a surface of its own under the page. Then the page above it. */
    @RequiresApi(26)
    private static void copyVideo(Activity page, View root, OnReady onReady) {
        Bitmap picture = newPicture(root);
        SurfaceView video = findVideo(root);

        if (video == null || !video.getHolder().getSurface().isValid() || video.getWidth() < SMALLER || video.getHeight() < SMALLER) {
            copyPage(page, picture, onReady);
            return;
        }

        Bitmap frame = Bitmap.createBitmap(video.getWidth() / SMALLER, video.getHeight() / SMALLER, Bitmap.Config.ARGB_8888);
        int[] place = new int[2];
        video.getLocationInWindow(place);
        PixelCopy.request(video, frame, result -> {
            if (result == PixelCopy.SUCCESS) {
                drawOver(picture, frame, (float) place[0] / SMALLER, (float) place[1] / SMALLER);
            }
            try {
                copyPage(page, picture, onReady);
            } catch (RuntimeException e) { // the page went away meanwhile
                e.printStackTrace();
            }
        }, new Handler(Looper.getMainLooper()));
    }

    /** Copies the page itself over what is in the picture already, and finishes it. */
    @RequiresApi(26)
    private static void copyPage(Activity page, Bitmap picture, OnReady onReady) {
        Bitmap copy = Bitmap.createBitmap(picture.getWidth(), picture.getHeight(), Bitmap.Config.ARGB_8888);
        PixelCopy.request(page.getWindow(), copy, result -> {
            if (result == PixelCopy.SUCCESS) {
                drawOver(picture, copy, 0, 0);
                finish(picture, onReady);
            }
        }, new Handler(Looper.getMainLooper()));
    }

    private static void drawOver(Bitmap picture, Bitmap part, float x, float y) {
        RectF place = new RectF(x, y, x + part.getWidth(), y + part.getHeight());
        new Canvas(picture).drawBitmap(part, null, place, new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    private static void finish(Bitmap picture, OnReady onReady) {
        blur(picture);
        onReady.onReady(picture);
    }

    /** The video of the player, when it is drawn in a surface of its own. */
    @Nullable
    private static SurfaceView findVideo(View view) {
        if (view instanceof SurfaceView) {
            return view.isShown() ? (SurfaceView) view : null;
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                SurfaceView video = findVideo(group.getChildAt(i));
                if (video != null) {
                    return video;
                }
            }
        }

        return null;
    }

    /** Blurs the small picture in place. */
    private static void blur(Bitmap picture) {
        int w = picture.getWidth();
        int h = picture.getHeight();
        int[] from = new int[w * h];
        int[] to = new int[w * h];
        picture.getPixels(from, 0, w, 0, 0, w, h);

        for (int round = 0; round < BLUR_ROUNDS; round++) {
            blurLines(from, to, w, h, 1, w); // along the rows
            blurLines(to, from, h, w, w, 1); // along the columns
        }

        picture.setPixels(from, 0, w, 0, 0, w, h);
    }

    /** Every point becomes the middle value of its neighbours on the same line. */
    private static void blurLines(int[] from, int[] to, int length, int lines, int step, int nextLine) {
        int count = 2 * BLUR_REACH + 1;

        for (int line = 0; line < lines; line++) {
            int start = line * nextLine;
            for (int i = 0; i < length; i++) {
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int d = -BLUR_REACH; d <= BLUR_REACH; d++) {
                    int at = Math.max(0, Math.min(length - 1, i + d));
                    int color = from[start + at * step];
                    red += (color >> 16) & 0xFF;
                    green += (color >> 8) & 0xFF;
                    blue += color & 0xFF;
                }
                to[start + i * step] = 0xFF000000 | (red / count) << 16 | (green / count) << 8 | (blue / count);
            }
        }
    }
}
