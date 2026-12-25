/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package androidx.leanback.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnLayoutChangeListener;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.R;
import androidx.leanback.widget.ClassPresenterSelector;
import androidx.leanback.widget.DividerPresenter;
import androidx.leanback.widget.DividerRow;
import androidx.leanback.widget.FocusHighlightHelper;
import androidx.leanback.widget.GlassPanelView;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.SectionRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

/**
 * An fragment containing a list of row headers. Implementation must support three types of rows:
 * <ul>
 *     <li>{@link DividerRow} rendered by {@link DividerPresenter}.</li>
 *     <li>{@link Row} rendered by {@link RowHeaderPresenter}.</li>
 *     <li>{@link SectionRow} rendered by {@link RowHeaderPresenter}.</li>
 * </ul>
 * Use {@link #setPresenterSelector(PresenterSelector)} in subclass constructor to customize
 * Presenters. App may override {@link BrowseSupportFragment#onCreateHeadersSupportFragment()}.
 */
public class HeadersSupportFragment extends BaseRowSupportFragment {

    /**
     * Interface definition for a callback to be invoked when a header item is clicked.
     */
    public interface OnHeaderClickedListener {
        /**
         * Called when a header item has been clicked.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderClicked(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    /**
     * Interface definition for a callback to be invoked when a header item is selected.
     */
    public interface OnHeaderViewSelectedListener {
        /**
         * Called when a header item has been selected.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderSelected(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    private OnHeaderViewSelectedListener mOnHeaderViewSelectedListener;
    OnHeaderClickedListener mOnHeaderClickedListener;
    private boolean mHeadersEnabled = true;
    private int mGridPadStart = -1;
    private int mGridPadEnd;
    private boolean mHeadersGone = false;
    private int mBackgroundColor;
    private boolean mBackgroundColorSet;

    private static final PresenterSelector sHeaderPresenter = new ClassPresenterSelector()
            .addClassPresenter(DividerRow.class, new DividerPresenter())
            .addClassPresenter(SectionRow.class,
                    new RowHeaderPresenter(R.layout.lb_section_header, false))
            .addClassPresenter(Row.class, new RowHeaderPresenter(R.layout.lb_header));

    public HeadersSupportFragment() {
        setPresenterSelector(sHeaderPresenter);
        FocusHighlightHelper.setupHeaderItemFocusHighlight(getBridgeAdapter());
    }

    public void setOnHeaderClickedListener(OnHeaderClickedListener listener) {
        mOnHeaderClickedListener = listener;
    }

    public void setOnHeaderViewSelectedListener(OnHeaderViewSelectedListener listener) {
        mOnHeaderViewSelectedListener = listener;
    }

    @Override
    VerticalGridView findGridViewFromRoot(View view) {
        return (VerticalGridView) view.findViewById(R.id.browse_headers);
    }

    @Override
    void onRowSelected(RecyclerView parent, RecyclerView.ViewHolder viewHolder,
            int position, int subposition) {
        if (mOnHeaderViewSelectedListener != null) {
            if (viewHolder != null && position >= 0) {
                ItemBridgeAdapter.ViewHolder vh = (ItemBridgeAdapter.ViewHolder) viewHolder;
                mOnHeaderViewSelectedListener.onHeaderSelected(
                        (RowHeaderPresenter.ViewHolder) vh.getViewHolder(), (Row) vh.getItem());
            } else {
                mOnHeaderViewSelectedListener.onHeaderSelected(null, null);
            }
        }
        markOpenEntry();
    }

    /** YouNew: the entry of the open page keeps a glass pill, also while the focus is on the videos. */
    private void markOpenEntry() {
        VerticalGridView grid = getVerticalGridView();
        if (grid == null) {
            return;
        }
        for (int i = 0; i < grid.getChildCount(); i++) {
            View row = grid.getChildAt(i);
            row.setActivated(grid.getChildAdapterPosition(row) == grid.getSelectedPosition());
        }
    }

    private int mClickedPosition = -1;

    /** YouNew: adapter position of the entry that was clicked or tapped last. */
    int getClickedPosition() {
        return mClickedPosition;
    }

    private final ItemBridgeAdapter.AdapterListener mAdapterListener =
            new ItemBridgeAdapter.AdapterListener() {
        @Override
        public void onCreate(final ItemBridgeAdapter.ViewHolder viewHolder) {
            View headerView = viewHolder.getViewHolder().view;
            headerView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // YouNew: remember which entry was tapped (a tap does not move focus, so the selection
                    // would otherwise stay on the old section)
                    mClickedPosition = viewHolder.getAdapterPosition();
                    if (mOnHeaderClickedListener != null) {
                        mOnHeaderClickedListener.onHeaderClicked(
                                (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                (Row) viewHolder.getItem());
                    }
                }
            });
            if (mWrapper != null) {
                viewHolder.itemView.addOnLayoutChangeListener(sLayoutChangeListener);
            } else {
                headerView.addOnLayoutChangeListener(sLayoutChangeListener);
            }
        }

        @Override
        public void onBind(ItemBridgeAdapter.ViewHolder viewHolder) {
            onHeaderBound(viewHolder);
        }
    };

    /**
     * YouNew: gives a new sidebar row its look (icon only or with name, size, gap above the last one). Public, because
     * ExtendedHeadersSupportFragment puts its own listener in place of the one above and has to call this too.
     */
    public void onHeaderBound(ItemBridgeAdapter.ViewHolder viewHolder) {
        applyRailState(viewHolder.itemView);
        viewHolder.itemView.setActivated(viewHolder.getAdapterPosition() == getSelectedPosition());
        applyRowSize(viewHolder.itemView);
        applyLastRowGap(viewHolder.itemView, viewHolder.getAdapterPosition());
        // the number of entries may have changed without a new layout of the list
        viewHolder.itemView.removeCallbacks(mFitRows);
        viewHolder.itemView.post(mFitRows);
    }

    private final Runnable mFitRows = new Runnable() {
        @Override
        public void run() {
            fitRowsToHeight();
        }
    };

    static OnLayoutChangeListener sLayoutChangeListener = new OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
            int oldLeft, int oldTop, int oldRight, int oldBottom) {
            v.setPivotX(v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? v.getWidth() : 0);
            v.setPivotY(v.getMeasuredHeight() / 2);
        }
    };

    @Override
    int getLayoutResourceId() {
        return R.layout.lb_headers_fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final VerticalGridView listView = getVerticalGridView();
        if (listView == null) {
            return;
        }
        if (mBackgroundColorSet) {
            setGlassColor();
            updateFadingEdgeToBrandColor(mBackgroundColor);
        } else {
            Drawable d = listView.getBackground();
            if (d instanceof ColorDrawable) {
                updateFadingEdgeToBrandColor(((ColorDrawable) d).getColor());
            }
        }
        updateListViewVisibility();

        mTopView = onCreateTopView(view.getContext());
        if (mTopView != null) {
            ((ViewGroup) view.findViewById(R.id.younew_menu_top)).addView(mTopView);
            applyRailState(mTopView);
        }

        // YouNew: fit the rows to the height of the sidebar (and again when it changes, e.g. the phone is turned)
        listView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                fitRowsBeforeDraw();
            }
        });
    }

    private boolean mIsFitPlanned;

    /** YouNew: fits the rows after the layout has finished and before anything is drawn. In the middle of a layout it cost a second one. */
    private void fitRowsBeforeDraw() {
        final VerticalGridView list = getVerticalGridView();
        if (list == null || mIsFitPlanned) {
            return;
        }
        mIsFitPlanned = true;
        list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                list.getViewTreeObserver().removeOnPreDrawListener(this);
                mIsFitPlanned = false;
                int height = mLastFitHeight;
                int count = mLastFitCount;
                fitRowsToHeight();
                return height == mLastFitHeight && count == mLastFitCount; // new sizes: lay out first, then draw
            }
        });
    }

    @Nullable
    private View mTopView;

    /** YouNew: a view that stands above the first entry, on the same glass. Null: there is none. */
    @Nullable
    protected View onCreateTopView(Context context) {
        return null;
    }

    /** YouNew: the view above the first entry, if there is one. */
    @Nullable
    View getTopView() {
        return getView() != null ? mTopView : null;
    }

    private void updateListViewVisibility() {
        final VerticalGridView listView = getVerticalGridView();
        if (listView != null) {
            getView().setVisibility(mHeadersGone ? View.GONE : View.VISIBLE);
            if (!mHeadersGone) {
                if (mHeadersEnabled) {
                    listView.setChildrenVisibility(View.VISIBLE);
                } else {
                    listView.setChildrenVisibility(View.VISIBLE); // icon rail stays visible
                }
            }
        }
    }

    void setHeadersEnabled(boolean enabled) {
        mHeadersEnabled = enabled;
        updateListViewVisibility();
        // Rail mode: narrow the pane to an icon strip when collapsed, full width when expanded.
        if (getView() != null) {
            float density = getResources().getDisplayMetrics().density;
            int side = GLASS_START_DP + GLASS_AROUND_DP;
            int width = (int) (((enabled ? OPEN_PILL_DP : RAIL_PILL_DP) + 2 * side) * density);
            ViewGroup.LayoutParams rootLp = getView().getLayoutParams();
            rootLp.width = width;
            getView().setLayoutParams(rootLp);
            getView().setPaddingRelative(0, 0, 0, 0); // YouNew: the pill stands in the middle of the glass
            placeGlass();
            VerticalGridView grid = getVerticalGridView();
            if (grid != null) {
                if (mGridPadStart < 0) {
                    mGridPadStart = grid.getPaddingStart();
                    mGridPadEnd = grid.getPaddingEnd();
                }
                int top = mGridTopPx > 0 ? mGridTopPx : (int) (96 * density); // YouNew: the fitted gap, if known
                grid.setPaddingRelative((int) (side * density), top, (int) (side * density), grid.getPaddingBottom());
                grid.setClipToPadding(false); // the focused pill grows a little: let it draw outside the padding
                grid.setClipChildren(false);
                ViewGroup.LayoutParams gridLp = grid.getLayoutParams();
                gridLp.width = width;
                grid.setLayoutParams(gridLp);
            }
            android.widget.TextView brand = (android.widget.TextView) getView().findViewById(R.id.younew_brand);
            if (brand != null) {
                // YouNew: one logo on the screen is enough: the top bar has it on the right
                brand.setVisibility(View.GONE);
            }
        }
        final VerticalGridView grid = getVerticalGridView();
        if (grid != null) {
            for (int i = 0; i < grid.getChildCount(); i++) {
                applyRailState(grid.getChildAt(i));
            }
        }
        if (getTopView() != null) {
            applyRailState(mTopView);
        }
        markOpenEntry();
    }

    // Keep the short menu list at the top of the sidebar instead of scrolling the selected item to a fixed offset.
    @Override
    public void setAlignment(int windowAlignOffsetTop) {
        VerticalGridView grid = getVerticalGridView();
        if (grid != null) {
            grid.setItemAlignmentOffset(0);
            grid.setItemAlignmentOffsetPercent(VerticalGridView.ITEM_ALIGN_OFFSET_PERCENT_DISABLED);
            grid.setWindowAlignmentOffset(0);
            grid.setWindowAlignmentOffsetPercent(VerticalGridView.WINDOW_ALIGN_OFFSET_PERCENT_DISABLED);
            grid.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
        }
    }

    void setHeadersGone(boolean gone) {
        mHeadersGone = gone;
        updateListViewVisibility();
    }

    // ---- YouNew: the rows size themselves to the screen height, so every entry fits without scrolling ----
    private int mItemHeightPx = -1;   // height of one row (without its 2 + 2 dp margins)
    private int mIconPx;
    private float mLabelSp;
    private int mGridTopPx = -1;
    private int mGlassTopPx;
    private int mGlassHeightPx;
    // The side menu, open and closed: the pill of an entry, 5 dp of glass around it, 10 dp from the edge of the screen
    private static final int OPEN_PILL_DP = 150;
    private static final int RAIL_PILL_DP = 40;
    private static final int GLASS_AROUND_DP = 5;
    private static final int GLASS_START_DP = 10;
    private int mLastFitHeight = -1;
    private int mLastFitCount = -1;

    private static float clampF(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    /**
     * Works out the size of the rows from the height of the sidebar and the number of entries, and applies it.
     * TV (about 540 dp high): the same big rows as before. Phone held sideways (about 360 dp): smaller rows and icons,
     * so all entries are on the screen at once. The decision is made again when the height or the entries change.
     */
    void fitRowsToHeight() {
        final VerticalGridView grid = getVerticalGridView();
        if (grid == null || getView() == null || grid.getHeight() <= 0) {
            return;
        }

        int count = getAdapter() != null ? Math.max(1, getAdapter().size()) : 8;
        if (grid.getHeight() == mLastFitHeight && count == mLastFitCount) {
            for (int i = 0; i < grid.getChildCount(); i++) { // the entries can have changed places
                applyLastRowGap(grid.getChildAt(i), grid.getChildAdapterPosition(grid.getChildAt(i)));
            }
            return;
        }
        mLastFitHeight = grid.getHeight();
        mLastFitCount = count;

        float density = getResources().getDisplayMetrics().density;
        float heightDp = grid.getHeight() / density;

        boolean isTall = heightDp >= 480f;                               // a TV, not a phone held sideways
        float topDp = clampF(heightDp * 0.135f, 44f, 73f);               // below the top bar
        float glassTopDp = topDp - 3f;
        if (mTopView != null) { // the glass begins at the top of the screen, with the account above the first entry
            glassTopDp = isTall ? 14f : 4f;
            float accountDp = isTall ? 44f : 34f;
            topDp = glassTopDp + GLASS_AROUND_DP + accountDp + (isTall ? 3f : 0f);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) ((View) mTopView.getParent()).getLayoutParams();
            lp.topMargin = Math.round((glassTopDp + GLASS_AROUND_DP) * density);
            lp.height = Math.round(accountDp * density);
            ((View) mTopView.getParent()).setLayoutParams(lp);
        }
        float brandTopDp = clampF((topDp - 40f) * 0.5f, 6f, 20f);
        float bottomDp = isTall ? 18f : 8f;
        float gapDp = isTall ? 14f : 0f;                       // Settings (the last entry) stands apart
        float perRowDp = clampF((heightDp - topDp - bottomDp - gapDp) / count, 28f, 40f); // row + its 4 dp of margins
        mLastRowGapPx = Math.round(gapDp * density);
        float rowDp = perRowDp - 4f;

        mItemHeightPx = Math.round(rowDp * density);
        mIconPx = Math.round(clampF(rowDp * 0.52f, 14f, 19f) * density);
        mLabelSp = clampF(rowDp * 0.4f, 10f, 14f);
        mGridTopPx = Math.round(topDp * density);
        // 2 dp of margin above and below every pill, 5 dp of glass around them; never past the screen
        mGlassTopPx = Math.round(glassTopDp * density);
        mGlassHeightPx = Math.round((topDp - glassTopDp - 3f + Math.min(count * perRowDp + gapDp + 6f, heightDp - topDp)) * density);
        placeGlass();

        grid.setPaddingRelative(grid.getPaddingStart(), mGridTopPx, grid.getPaddingEnd(), Math.round(bottomDp * density));

        View brand = getView().findViewById(R.id.younew_brand);
        if (brand != null && brand.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) brand.getLayoutParams()).topMargin = Math.round(brandTopDp * density);
            brand.requestLayout();
        }

        for (int i = 0; i < grid.getChildCount(); i++) {
            applyRowSize(grid.getChildAt(i));
            applyLastRowGap(grid.getChildAt(i), grid.getChildAdapterPosition(grid.getChildAt(i)));
        }
        grid.requestLayout();
    }

    private int mLastRowGapPx;

    /** Leaves some space above the last entry (Settings), as YouTube does on TV. */
    void applyLastRowGap(View row, int position) {
        int count = getAdapter() != null ? getAdapter().size() : 0;
        int gap = position >= 0 && position == count - 1 ? mLastRowGapPx : 0;
        if (row.getPaddingTop() != gap) {
            row.setPadding(row.getPaddingLeft(), gap, row.getPaddingRight(), row.getPaddingBottom());
        }
    }

    /** Sets the height of the row, the size of its icon and the size of its text (see fitRowsToHeight). */
    void applyRowSize(View view) {
        if (mItemHeightPx <= 0) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;

        if (view instanceof android.widget.ImageView) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            if (lp != null) {
                lp.width = mIconPx;
                lp.height = mIconPx;
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    // keep the icon in the middle of the narrow pill of the rail
                    ((ViewGroup.MarginLayoutParams) lp).setMarginStart(Math.max(0, Math.round((RAIL_PILL_DP * density - mIconPx) / 2f)));
                }
                view.setLayoutParams(lp);
            }
        } else if (view instanceof android.widget.TextView) {
            ((android.widget.TextView) view).setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, mLabelSp);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            boolean isRow = false;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i) instanceof android.widget.ImageView) {
                    isRow = true;
                }
            }
            if (isRow) {
                ViewGroup.LayoutParams lp = group.getLayoutParams();
                if (lp != null && lp.height != mItemHeightPx) {
                    lp.height = mItemHeightPx;
                    group.setLayoutParams(lp);
                }
            }
            for (int i = 0; i < group.getChildCount(); i++) {
                applyRowSize(group.getChildAt(i));
            }
        }
    }

    // Rail mode: only icons show; text labels appear when the header list is expanded.
    void applyRailState(View view) {
        if (view instanceof android.widget.TextView) {
            boolean wasHidden = view.getVisibility() != View.VISIBLE;
            view.setVisibility(mHeadersEnabled ? View.VISIBLE : View.GONE); // collapsed sidebar = icons only
            view.animate().cancel();
            view.setAlpha(1f);
            view.setTranslationX(0f);
            if (mHeadersEnabled && wasHidden && view.isAttachedToWindow()) { // the names slide and fade in as the bar opens
                view.setAlpha(0f);
                view.setTranslationX(-10 * getResources().getDisplayMetrics().density);
                view.animate().alpha(1f).translationX(0f).setDuration(200).start();
            }
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyRailState(group.getChildAt(i));
            }
        }
    }

    static class NoOverlappingFrameLayout extends FrameLayout {

        public NoOverlappingFrameLayout(Context context) {
            super(context);
        }

        /**
         * Avoid creating hardware layer for header dock.
         */
        @Override
        public boolean hasOverlappingRendering() {
            return false;
        }
    }

    // Wrapper needed because of conflict between RecyclerView's use of alpha
    // for ADD animations, and RowHeaderPresenter's use of alpha for selected level.
    final ItemBridgeAdapter.Wrapper mWrapper = new ItemBridgeAdapter.Wrapper() {
        @Override
        public void wrap(View wrapper, View wrapped) {
            ((FrameLayout) wrapper).addView(wrapped);
        }

        @Override
        public View createWrapper(View root) {
            NoOverlappingFrameLayout wrapper = new NoOverlappingFrameLayout(root.getContext());
            // YouNew: full-width rows, so the selected pill is as wide as the sidebar
            wrapper.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return wrapper;
        }
    };
    @Override
    void updateAdapter() {
        super.updateAdapter();
        ItemBridgeAdapter adapter = getBridgeAdapter();
        adapter.setAdapterListener(mAdapterListener);
        adapter.setWrapper(mWrapper);
    }

    void setBackgroundColor(int color) {
        mBackgroundColor = color;
        mBackgroundColorSet = true;

        if (getVerticalGridView() != null) {
            setGlassColor();
            updateFadingEdgeToBrandColor(mBackgroundColor);
        }
    }

    /** YouNew: the colour goes to the glass; the list on it is see-through (its style has a colour of its own). */
    private void setGlassColor() {
        getVerticalGridView().setBackgroundColor(Color.TRANSPARENT);
        glass().setBaseColor(mBackgroundColor);
    }

    private GlassPanelView glass() {
        return getView().findViewById(R.id.younew_glass);
    }

    /** YouNew: the page that shines through the glass of the menu. */
    void setGlassBehind(View page) {
        if (getView() != null) {
            glass().setBehind(page);
        }
    }

    /** YouNew: the glass is 5 dp larger than the pills on every side, from the first entry to the last. */
    private void placeGlass() {
        float density = getResources().getDisplayMetrics().density;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) glass().getLayoutParams();
        int width = getView().getLayoutParams().width - Math.round(2 * GLASS_START_DP * density);
        int height = Math.max(0, mGlassHeightPx);
        if (lp.width != width || lp.height != height || lp.topMargin != mGlassTopPx) {
            lp.width = width;
            lp.height = height;
            lp.topMargin = mGlassTopPx;
            glass().setLayoutParams(lp);
        }
    }

    private void updateFadingEdgeToBrandColor(int backgroundColor) {
        View fadingView = getView().findViewById(R.id.fade_out_edge);
        Drawable background = fadingView.getBackground();
        if (background instanceof GradientDrawable) {
            background.mutate();
            ((GradientDrawable) background).setColors(
                    new int[] {Color.TRANSPARENT, backgroundColor});
        }
    }

    @Override
    public void onTransitionStart() {
        super.onTransitionStart();
        if (!mHeadersEnabled) {
            // When enabling headers fragment,  the RowHeaderView gets a focus but
            // isShown() is still false because its parent is INVISIBLE, accessibility
            // event is not sent.
            // Workaround is: prevent focus to a child view during transition and put
            // focus on it after transition is done.
            final VerticalGridView listView = getVerticalGridView();
            if (listView != null) {
                listView.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
                if (listView.hasFocus()) {
                    listView.requestFocus();
                }
            }
        }
    }

    @Override
    public void onTransitionEnd() {
        if (mHeadersEnabled) {
            final VerticalGridView listView = getVerticalGridView();
            if (listView != null) {
                listView.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
                if (listView.hasFocus()) {
                    listView.requestFocus();
                }
            }
        }
        super.onTransitionEnd();
    }

    public boolean isScrolling() {
        return getVerticalGridView().getScrollState()
                != HorizontalGridView.SCROLL_STATE_IDLE;
    }
}
