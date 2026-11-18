package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

/**
 * YouNew: asks for more videos when the end of a list comes on the screen by touch, mouse drag or mouse wheel.
 * <br>
 * The original app loads the next videos only when the remote's focus reaches one of the last cards. A finger or
 * a mouse wheel scrolls the list without moving the focus, so on a phone or a TV box with a mouse the lists
 * (History, Subscriptions, a channel's videos, Shorts) stopped after the first page.
 */
public final class ListEndWatcher extends RecyclerView.OnScrollListener {
    public interface Source {
        VideoGroupObjectAdapter getAdapter();
    }

    public interface Callback {
        void onListEnd(Video lastItem);
    }

    private final Source mSource;
    private final Callback mCallback;
    private final int mThreshold;
    private static final long RETRY_MS = 5_000; // a page that failed to load is asked for again after a while
    private int mAskedAtSize = -1;
    private long mAskedTimeMs;
    private VideoGroupObjectAdapter mAskedAdapter;

    private ListEndWatcher(Source source, int threshold, Callback callback) {
        mSource = source;
        mThreshold = threshold;
        mCallback = callback;
    }

    /** Watches a vertical grid. threshold: how many cards before the end the next page is asked for. */
    public static void attach(RecyclerView grid, int threshold, Source source, Callback callback) {
        if (grid != null) {
            grid.addOnScrollListener(new ListEndWatcher(source, threshold, callback));
        }
    }

    @Override
    public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
        if (dy > 0 || dx > 0) {
            check(rv);
        }
    }

    @Override
    public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
            check(rv);
        }
    }

    private void check(RecyclerView rv) {
        VideoGroupObjectAdapter adapter = mSource.getAdapter();

        if (adapter == null || rv.getChildCount() == 0) {
            return;
        }

        int size = adapter.size();

        if (adapter != mAskedAdapter) {
            mAskedAdapter = adapter;
            mAskedAtSize = -1;
        }

        if (size == 0 || (size == mAskedAtSize && System.currentTimeMillis() - mAskedTimeMs < RETRY_MS)) {
            return; // already asked for this length of the list
        }

        int last = rv.getChildAdapterPosition(rv.getChildAt(rv.getChildCount() - 1));

        if (last >= size - mThreshold || (!rv.canScrollVertically(1) && !rv.canScrollHorizontally(1))) {
            Object lastItem = adapter.get(size - 1);
            if (lastItem instanceof Video) {
                mAskedAtSize = size;
                mAskedTimeMs = System.currentTimeMillis();
                mCallback.onListEnd((Video) lastItem);
            }
        }
    }
}
