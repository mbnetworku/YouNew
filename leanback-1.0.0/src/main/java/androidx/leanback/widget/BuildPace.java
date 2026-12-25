package androidx.leanback.widget;

import android.view.animation.AnimationUtils;

/**
 * YouNew: the time that the lists may spend on building new cards for one picture of the screen. All lists on the screen share
 * it. What does not fit in is built for the next picture. Otherwise a new page makes all its cards at once, and the screen
 * stands still meanwhile.
 */
final class BuildPace {
    private static final long TIME_PER_PICTURE_NS = 6_000_000;
    private static long sPictureMs = -1;
    private static long sStartNs;
    private static boolean sIsOneBuilt;

    private BuildPace() {
    }

    /** A list begins to place its items: from now on the time of this picture counts, unless another list has begun before. */
    static void start() {
        long pictureMs = AnimationUtils.currentAnimationTimeMillis(); // stands still as long as one picture is made
        if (pictureMs != sPictureMs) {
            sPictureMs = pictureMs;
            sStartNs = System.nanoTime();
            sIsOneBuilt = false;
        }
    }

    /** Is there time for one more item in this picture? The first one that asks always gets it, so it goes on in any case. */
    static boolean hasTime() {
        start();
        if (!sIsOneBuilt) {
            sIsOneBuilt = true;
            return true;
        }
        return System.nanoTime() - sStartNs < TIME_PER_PICTURE_NS;
    }
}
