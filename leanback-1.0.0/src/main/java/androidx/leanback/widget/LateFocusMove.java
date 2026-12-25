package androidx.leanback.widget;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewParent;

import androidx.recyclerview.widget.RecyclerView;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;

/**
 * YouNew: while a list or the sidebar is still moving, leaving it with an arrow key is not possible, and the press was lost:
 * Down and at once Left on the first video did nothing. Such a press is kept here and done as soon as everything stands still.
 * Only single presses are kept. A key that is held down still stops at the edge and doesn't run into the sidebar.
 */
public final class LateFocusMove {
    private static final long GIVE_UP_MS = 800;
    private static final int MAX_KEPT = 3;
    private static final ArrayDeque<Integer> sKept = new ArrayDeque<>();
    private static WeakReference<View> sRoot = new WeakReference<>(null);
    private static long sLastPressMs;
    private static boolean sIsSinglePress;
    private static boolean sIsRepeating;
    private static boolean sIsLostAgain;
    private static final Runnable sNext = LateFocusMove::doNext;

    private LateFocusMove() {
    }

    /** The screen tells every key before it is used: only then it is known if the key was pressed once or is held down. */
    public static void onKey(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return;
        }

        sIsSinglePress = isArrow(event.getKeyCode()) && event.getRepeatCount() == 0;

        if (!sIsSinglePress) { // OK, Back, or a held key: what was kept no longer fits
            forget();
        }
    }

    /** A list or the sidebar tells that it couldn't let the focus go, because it is moving. */
    public static void onLost(View focused, int direction) {
        if (sIsRepeating) {
            sIsLostAgain = true;
            return;
        }

        if (!sIsSinglePress || focused == null || sKept.size() >= MAX_KEPT) {
            return;
        }

        sIsSinglePress = false; // one press, one move
        sLastPressMs = SystemClock.uptimeMillis();
        sRoot = new WeakReference<>(focused.getRootView());
        sKept.add(direction);
        waitForNext();
    }

    /** Does the oldest kept move if everything stands still, or waits a little more. */
    private static void doNext() {
        View root = sRoot.get();
        Integer direction = sKept.peek();
        View focused = root != null && root.hasWindowFocus() ? root.findFocus() : null;

        if (direction == null || focused == null || SystemClock.uptimeMillis() - sLastPressMs > GIVE_UP_MS) {
            forget();
            return;
        }

        if (!isMoving(focused) && move(focused, direction)) {
            sKept.poll();
        }

        if (!sKept.isEmpty()) {
            waitForNext();
        }
    }

    /** Moves the focus like the system does it for an arrow key. False if the press was lost again. */
    private static boolean move(View focused, int direction) {
        sIsRepeating = true;
        sIsLostAgain = false;
        View next = focused.focusSearch(direction);
        sIsRepeating = false;

        if (sIsLostAgain) {
            return false;
        }

        if (next != null && next != focused) {
            Rect place = new Rect();
            focused.getFocusedRect(place);

            if (focused.getRootView() == next.getRootView()) {
                ((android.view.ViewGroup) focused.getRootView()).offsetDescendantRectToMyCoords(focused, place);
                ((android.view.ViewGroup) focused.getRootView()).offsetRectIntoDescendantCoords(next, place);
            }

            next.requestFocus(direction, place);
        }

        return true;
    }

    /** Whether one of the lists around the view is still sliding. */
    private static boolean isMoving(View view) {
        for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof RecyclerView && ((RecyclerView) parent).getScrollState() != RecyclerView.SCROLL_STATE_IDLE) {
                return true;
            }
        }

        return false;
    }

    /** Looks again with the next picture. */
    private static void waitForNext() {
        View root = sRoot.get();

        if (root != null) {
            root.removeCallbacks(sNext);
            root.postOnAnimation(sNext);
        }
    }

    /** Throws the kept moves away. */
    private static void forget() {
        sKept.clear();
    }

    private static boolean isArrow(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                || keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN;
    }
}
