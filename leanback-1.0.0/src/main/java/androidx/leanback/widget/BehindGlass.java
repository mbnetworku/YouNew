package androidx.leanback.widget;

import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.Arrays;

/**
 * YouNew: knows what lies behind a glass panel. The page changes with nearly every picture (rows move, images arrive on the other
 * side of the screen), but only a small part of it is behind the glass. The glass asks here if that part looks different now.
 * <br/>
 * Everything that is seen there goes into one number: which views, where they are, how strong they are drawn. A view that
 * wants to be drawn again (a picture has arrived, a text moves) counts as a change too.
 * <br/>
 * It also paints that part for the glass. The usual way only links to the parts of the page, and then the glass is worked out again
 * with every step that any of them moves.
 */
class BehindGlass {
    private final Rect mArea = new Rect();
    private final RectF mPlace = new RectF();
    private final int[] mWindowPlace = new int[2];
    private final Path mShape = new Path();
    private long mLook;
    private long mNewLook;
    private boolean mIsRepainted;

    /** Looks at the page and remembers it. True when this part of it (place in the window) is not the same as the last time. */
    boolean hasChanged(View page, Rect part) {
        mArea.set(part);
        mNewLook = 31L * mArea.hashCode() + 17;
        mIsRepainted = false;

        page.getLocationInWindow(mWindowPlace);
        look(page, mWindowPlace[0], mWindowPlace[1]);

        boolean hasChanged = mIsRepainted || mNewLook != mLook;
        mLook = mNewLook;
        return hasChanged;
    }

    /** Adds one view and, if it is a group, everything in it. left and top: its place in the window. */
    private void look(View view, float left, float top) {
        float width = view.getWidth();
        float height = view.getHeight();

        if (!isStraight(view)) { // zoomed or turned: taken as one piece
            mPlace.set(0, 0, width, height);
            view.getMatrix().mapRect(mPlace);
            mPlace.offset(left, top);
            if (isInArea(mPlace.left, mPlace.top, mPlace.right, mPlace.bottom)) {
                add(System.identityHashCode(view));
                add(mPlace.hashCode());
                add(Float.floatToIntBits(strength(view)));
                mIsRepainted |= view.isDirty();
            }
            return;
        }

        if (!isInArea(left, top, left + width, top + height)) {
            return;
        }

        Drawable background = view.getBackground();
        Drawable foreground = Build.VERSION.SDK_INT >= 23 ? view.getForeground() : null;
        boolean isGroup = view instanceof ViewGroup;

        if (!isGroup || isSeen(background) || isSeen(foreground)) { // a group that paints nothing may move as it likes
            add(System.identityHashCode(view));
            add(Float.floatToIntBits(left));
            add(Float.floatToIntBits(top));
            add(Float.floatToIntBits(width));
            add(Float.floatToIntBits(height));
            addDrawable(background);
            addDrawable(foreground);
        }

        add(Float.floatToIntBits(strength(view)));

        if (!isGroup) {
            if (view instanceof ImageView) {
                add(System.identityHashCode(((ImageView) view).getDrawable()));
            }
            mIsRepainted |= view.isDirty();
            return;
        }

        ViewGroup group = (ViewGroup) view;

        // a group is also marked when only something in it has changed, so the mark counts only for groups that paint something themselves
        if (group.isDirty() && paintsItself(group)) {
            mIsRepainted = true;
        }

        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE && strength(child) > 0) {
                look(child, left + child.getLeft() - group.getScrollX() + (isStraight(child) ? child.getTranslationX() : 0),
                        top + child.getTop() - group.getScrollY() + (isStraight(child) ? child.getTranslationY() : 0));
            }
        }
    }

    /** Paints this part of the page. Its upper left corner comes to the corner of the canvas. */
    void paint(Canvas canvas, View page, Rect part) {
        mArea.set(part);
        page.getLocationInWindow(mWindowPlace);
        canvas.translate(mWindowPlace[0] - part.left, mWindowPlace[1] - part.top);
        paint(canvas, page, mWindowPlace[0], mWindowPlace[1], true);
    }

    /** Paints one view. left and top: its place in the window. */
    private void paint(Canvas canvas, View view, float left, float top, boolean isClipped) {
        if (view instanceof SurfaceView) {
            return; // a video lies under the page; here it would only cut a hole
        }

        if (isClipped) {
            canvas.clipRect(0, 0, view.getWidth(), view.getHeight());
        }
        clipToOutline(canvas, view);

        if (!isStraight(view) || !(view instanceof ViewGroup) || view instanceof BaseCardView || paintsItself((ViewGroup) view)) {
            canvas.translate(-view.getScrollX(), -view.getScrollY());
            view.draw(canvas); // in a card only the picture and the texts are linked, and those don't move in it
            return;
        }

        if (view.getBackground() != null) {
            view.getBackground().draw(canvas);
        }

        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE && strength(child) > 0) {
                paintChild(canvas, group, child, left, top);
            }
        }

        if (Build.VERSION.SDK_INT >= 23 && view.getForeground() != null) {
            view.getForeground().draw(canvas);
        }
    }

    /** Paints a child of a group at its place, if it can be seen in the area. left and top: the place of the group in the window. */
    private void paintChild(Canvas canvas, ViewGroup group, View child, float left, float top) {
        float x = child.getLeft() - group.getScrollX();
        float y = child.getTop() - group.getScrollY();
        float childLeft = left + x + child.getTranslationX();
        float childTop = top + y + child.getTranslationY();

        if (isStraight(child) && !isInArea(childLeft, childTop, childLeft + child.getWidth(), childTop + child.getHeight())) {
            return;
        }

        int saved = canvas.save();
        canvas.translate(x, y);
        canvas.concat(child.getMatrix());
        if (strength(child) < 1) {
            canvas.saveLayerAlpha(0, 0, child.getWidth(), child.getHeight(), Math.round(strength(child) * 255));
        }
        paint(canvas, child, childLeft, childTop, group.getClipChildren());
        canvas.restoreToCount(saved);
    }

    /** Round corners belong to the view, not to what it paints. */
    private void clipToOutline(Canvas canvas, View view) {
        if (Build.VERSION.SDK_INT < 24 || !view.getClipToOutline() || view.getOutlineProvider() == null) {
            return;
        }

        Outline outline = new Outline();
        view.getOutlineProvider().getOutline(view, outline);
        Rect box = new Rect();
        if (outline.getRect(box)) {
            mPlace.set(box);
            mShape.rewind();
            mShape.addRoundRect(mPlace, outline.getRadius(), outline.getRadius(), Path.Direction.CW);
            canvas.clipPath(mShape);
        }
    }

    /** A group that paints more than its children and its background. */
    private static boolean paintsItself(ViewGroup group) {
        return !group.willNotDraw() && !(group instanceof RecyclerView) && !(group instanceof RowContainerView);
    }

    /** How strong a view is drawn: its own setting, and the one of a page that fades in or out. */
    private static float strength(View view) {
        return Build.VERSION.SDK_INT >= 29 ? view.getAlpha() * view.getTransitionAlpha() : view.getAlpha();
    }

    /** False for no drawable, or a colour that is fully see-through. */
    private static boolean isSeen(Drawable drawable) {
        return drawable != null && !(drawable instanceof ColorDrawable && ((ColorDrawable) drawable).getAlpha() == 0);
    }

    /** Neither zoomed nor turned. */
    private static boolean isStraight(View view) {
        return view.getScaleX() == 1 && view.getScaleY() == 1
                && view.getRotation() == 0 && view.getRotationX() == 0 && view.getRotationY() == 0;
    }

    /** Does a box (place in the window) reach into the area? */
    private boolean isInArea(float left, float top, float right, float bottom) {
        return right > mArea.left && left < mArea.right && bottom > mArea.top && top < mArea.bottom;
    }

    /** A colour counts by its value, any other drawable by which one it is and the state it is in. */
    private void addDrawable(Drawable drawable) {
        if (drawable == null) {
            add(0);
        } else if (drawable instanceof ColorDrawable) {
            add(((ColorDrawable) drawable).getColor());
        } else {
            add(System.identityHashCode(drawable));
            add(Arrays.hashCode(drawable.getState()));
            add(drawable.getLevel());
        }
    }

    /** Adds one value to the number that stands for the look of the part. */
    private void add(int value) {
        mNewLook = mNewLook * 31 + value;
    }
}
