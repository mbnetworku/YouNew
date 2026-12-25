package androidx.leanback.widget;

import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.animation.AnimationUtils;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.leanback.R;

/**
 * YouNew: a rounded panel that looks like dark glass. What lies behind it shines through blurred and a little stronger in
 * colour, the middle is darkened so that white icons stay easy to read, and a thin light line runs along the edge.
 * <br/>
 * The blur is made by the graphics chip (Android 12 and newer), in a small copy of the picture, so it costs little. Older
 * or very small devices get the same panel without the blur, a bit less see-through.
 */
public class GlassPanelView extends View {
    private static final float RADIUS_DP = 29f;
    private static final float RIM_DP = 1f;
    /** So much of the page around the panel is painted too: the bent edge of the glass shows it. */
    private static final float AROUND_DP = 20f;
    /** The outermost part of that is only a faint glow on the edge: it doesn't follow every movement, but is right when the page rests. */
    private static final float GLOW_DP = 3f;
    /** A little less than two pictures at 60 pictures a second. */
    private static final long TWO_PICTURES_MS = 25;
    private static final long REST_MS = 120;
    private static final long LAST_LOOK_MS = 700;

    private final Paint mTint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final float mDensity;
    private int mBaseColor;
    @Nullable
    private Backdrop mBackdrop;
    @Nullable
    private View mBehind;

    private final BehindGlass mBehindGlass = new BehindGlass();
    private final int[] mPlace = new int[2];
    /** The part of the page (place in the window) that the glass shows now, and the one it has a painting of. */
    private final Rect mSeen = new Rect();
    private final Rect mPainted = new Rect();
    private final Rect mWatched = new Rect();
    private boolean mIsPaintingOld = true;
    private long mDrawnAtMs;
    private boolean mIsPlanned;
    private long mPageMovedAtMs;
    private long mLastLookAskedMs;
    private boolean mIsLastLookPlanned;

    /** The page has changed: if that can be seen through the glass, the glass has to be drawn again too. */
    private final ViewTreeObserver.OnPreDrawListener mOnPreDraw = () -> {
        if (mBackdrop != null && mBehind != null && mBehind.isDirty() && isShown()) {
            followPage();
        }
        return true;
    };

    /** Draws the glass in the picture after the next one. */
    private final Runnable mPlanned = () -> {
        mIsPlanned = false;
        drawAgain();
    };

    /** A last time when the page has come to rest: for the glow, and in case something was not noticed. */
    private final Runnable mLastLook = this::lookWhenAtRest;

    /** Draws the glass if nothing has moved for a moment (or it takes too long), otherwise waits a little more. */
    private void lookWhenAtRest() {
        long now = SystemClock.uptimeMillis();
        if (now - mPageMovedAtMs < REST_MS && now - mLastLookAskedMs < LAST_LOOK_MS) {
            postDelayed(mLastLook, REST_MS);
        } else {
            mIsLastLookPlanned = false;
            drawAgain();
        }
    }

    /** Finds the part of the page that is seen in a panel of this width. */
    private void findSeen(int width) {
        getLocationInWindow(mPlace);
        int around = Math.round(AROUND_DP * mDensity);
        mSeen.set(mPlace[0] - around, mPlace[1] - around, mPlace[0] + width + around, mPlace[1] + getHeight() + around);
    }

    /** The width the panel has when it has finished opening or closing. */
    private int finalWidth() {
        ViewGroup.LayoutParams lp = getLayoutParams();
        return lp != null && lp.width > 0 ? lp.width : getWidth();
    }

    /** Draws the glass again if something behind it looks different, in every second picture at most: a blurred page needs no more. */
    private void followPage() {
        int width = finalWidth();
        findSeen(Math.max(getWidth(), width));
        boolean isAtRest = getWidth() == width;
        mWatched.set(isAtRest || !mPainted.contains(mSeen) ? mSeen : mPainted);
        int glow = Math.round(GLOW_DP * mDensity);
        mWatched.inset(glow, glow);
        boolean hasChanged = mBehindGlass.hasChanged(mBehind, mWatched);
        mIsPaintingOld |= hasChanged;
        mPageMovedAtMs = SystemClock.uptimeMillis();

        if (isDirty()) {
            return; // it is drawn in this picture anyway
        }

        if (!hasChanged) {
            if (!mIsLastLookPlanned) {
                mIsLastLookPlanned = true;
                mLastLookAskedMs = mPageMovedAtMs;
                postDelayed(mLastLook, REST_MS);
            }
        } else if (AnimationUtils.currentAnimationTimeMillis() - mDrawnAtMs < TWO_PICTURES_MS) {
            if (!mIsPlanned) {
                mIsPlanned = true;
                postOnAnimation(mPlanned);
            }
        } else {
            drawAgain();
        }
    }

    /** Paints the page behind the glass anew, in the next picture. */
    private void drawAgain() {
        mIsPaintingOld = true;
        mDrawnAtMs = AnimationUtils.currentAnimationTimeMillis();
        invalidate();
    }

    public GlassPanelView(Context context) {
        this(context, null);
    }

    public GlassPanelView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        mDensity = getResources().getDisplayMetrics().density;
        mBaseColor = ContextCompat.getColor(context, R.color.younew_glass_base);
        mRim.setStyle(Paint.Style.STROKE);
        mRim.setStrokeWidth(RIM_DP * mDensity);

        if (canBlur(context)) {
            mBackdrop = new Backdrop(mDensity);
        }

        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadius());
            }
        });
        setClipToOutline(true);
    }

    /** True when the graphics chip can blur (Android 12) and the device is not a very small one. */
    private static boolean canBlur(Context context) {
        if (Build.VERSION.SDK_INT < 31) {
            return false;
        }

        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        return manager == null || !manager.isLowRamDevice();
    }

    /** The view whose content shines through. It has to be drawn before the glass, and must not contain it. */
    public void setBehind(@Nullable View behind) {
        mBehind = behind;
        mIsPaintingOld = true;
        invalidate();
    }

    /** The colour of the page, where nothing else lies behind the glass. */
    public void setBaseColor(int color) {
        mBaseColor = color | 0xFF000000;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(mOnPreDraw);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(mOnPreDraw);
        removeCallbacks(mPlanned);
        removeCallbacks(mLastLook);
        mIsPlanned = false;
        mIsLastLookPlanned = false;
        super.onDetachedFromWindow();
    }

    private float cornerRadius() {
        return Math.min(RADIUS_DP * mDensity, Math.min(getWidth(), getHeight()) / 2f);
    }

    /** The colours run over the whole panel, so they are made again for a new size (also while the menu opens). */
    @SuppressLint("DrawAllocation")
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        if (w <= 0 || h <= 0) {
            return;
        }

        int edge = color(mBackdrop != null ? R.color.younew_glass_edge : R.color.younew_glass_plain);
        int middle = color(mBackdrop != null ? R.color.younew_glass_middle : R.color.younew_glass_plain);
        float band = Math.min(0.5f, 16 * mDensity / w); // clearer glass along the two long sides
        mTint.setShader(new LinearGradient(0, 0, w, 0,
                new int[]{edge, middle, middle, edge}, new float[]{0, band, 1 - band, 1}, Shader.TileMode.CLAMP));

        if (h == oldh && mSheen.getShader() != null) {
            return; // the other two run from top to bottom: nothing new while the menu gets wider
        }

        int light = color(R.color.younew_glass_sheen);
        int none = light & 0x00FFFFFF;
        float reach = Math.min(0.5f, 90 * mDensity / h); // a soft shine at the top and, weaker, at the bottom
        mSheen.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{light, none, none, half(light)}, new float[]{0, reach, 1 - reach, 1}, Shader.TileMode.CLAMP));

        int bright = color(R.color.younew_glass_rim_bright);
        int soft = color(R.color.younew_glass_rim_soft);
        float end = Math.min(0.5f, 40 * mDensity / h); // the light line is bright along the sides and fades at both ends
        mRim.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{soft, bright, bright, soft}, new float[]{0, end, 1 - end, 1}, Shader.TileMode.CLAMP));
    }

    private int color(int resId) {
        return ContextCompat.getColor(getContext(), resId);
    }

    /** The same colour, half as strong. */
    private static int half(int color) {
        return (color & 0x00FFFFFF) | (((color >>> 24) / 2) << 24);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();

        if (w <= 0 || h <= 0) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 31 && mBackdrop != null && mBehind != null && canvas.isHardwareAccelerated()) {
            findSeen(w);
            if (mIsPaintingOld || !mPainted.contains(mSeen)) {
                // while the menu opens, the page is painted once, as wide as it will be seen in the end
                findSeen(Math.max(w, finalWidth()));
                mPainted.set(mSeen);
                mBackdrop.paintPage(mBehind, mBehindGlass, mPainted);
                mIsPaintingOld = false;
                findSeen(w);
            }
            mBackdrop.draw(canvas, this, mSeen, mPainted, mBaseColor, cornerRadius());
        }

        float radius = cornerRadius();
        mRect.set(0, 0, w, h);
        canvas.drawRoundRect(mRect, radius, radius, mTint);
        canvas.drawRoundRect(mRect, radius, radius, mSheen);

        float inset = mRim.getStrokeWidth() / 2;
        mRect.inset(inset, inset);
        canvas.drawRoundRect(mRect, radius - inset, radius - inset, mRim);
    }

    /** The blurred picture of what is behind the glass, kept in a sixth of its size. */
    @RequiresApi(31)
    private static class Backdrop {
        private static final float SMALLER = 6f;
        private static final float BLUR_DP = 6.5f;
        private static final float STRONGER_COLOURS = 1.7f;
        /** A little less light than the page itself: white names stay easy to read over a white picture. */
        private static final float LIGHT = 0.85f;
        /** The edge bends the light in steps: from this far inside, the page is seen from so far outside. */
        private static final float[] STEP_INSIDE_DP = {0f, 2.5f, 5f, 8f};
        private static final float[] STEP_BEND_DP = {17f, 10f, 4.5f, 0f};

        /** The part of the page behind the glass, in its own size. */
        private final RenderNode mPage = new RenderNode("younew_glass_page");
        private final RenderNode mNode = new RenderNode("younew_glass");
        /** The same picture with the blur done: it is shown four times (see the steps), and the blur is only worked out once. */
        private final RenderNode mFinished = new RenderNode("younew_glass_done");
        private final Path mShape = new Path();
        private final float mDensity;

        Backdrop(float density) {
            mDensity = density;
            ColorMatrix colours = new ColorMatrix();
            colours.setSaturation(STRONGER_COLOURS);
            ColorMatrix light = new ColorMatrix();
            light.setScale(LIGHT, LIGHT, LIGHT, 1);
            colours.postConcat(light);
            float radius = BLUR_DP * density / SMALLER;
            mNode.setRenderEffect(RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(colours),
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)));
            mFinished.setUseCompositingLayer(true, null);
        }

        /** Paints this part of the page anew. */
        void paintPage(View behind, BehindGlass page, Rect part) {
            mPage.setPosition(0, 0, part.width(), part.height());
            RecordingCanvas canvas = mPage.beginRecording(part.width(), part.height());
            try {
                page.paint(canvas, behind, part);
            } finally {
                mPage.endRecording();
            }
        }

        /** Draws what is seen of the painted part, small and blurred, and stretches it to the panel's size. */
        void draw(Canvas canvas, View panel, Rect seen, Rect painted, int baseColor, float radius) {
            int around = Math.round(AROUND_DP * mDensity);
            int smallW = (int) Math.ceil(seen.width() / SMALLER);
            int smallH = (int) Math.ceil(seen.height() / SMALLER);

            mNode.setPosition(0, 0, smallW, smallH);
            RecordingCanvas small = mNode.beginRecording(smallW, smallH);
            try {
                small.drawColor(baseColor); // the page itself has no background of its own
                small.scale(1 / SMALLER, 1 / SMALLER);
                small.translate(painted.left - seen.left, painted.top - seen.top);
                small.drawRenderNode(mPage);
            } finally {
                mNode.endRecording();
            }

            mFinished.setPosition(0, 0, smallW, smallH);
            RecordingCanvas finished = mFinished.beginRecording(smallW, smallH);
            try {
                finished.drawRenderNode(mNode);
            } finally {
                mFinished.endRecording();
            }

            for (int i = 0; i < STEP_INSIDE_DP.length; i++) {
                drawStep(canvas, panel, STEP_INSIDE_DP[i] * mDensity, STEP_BEND_DP[i] * mDensity, around, radius);
            }
        }

        /** One step of the bent edge (the last one is the flat middle): the page, pressed together towards the centre. */
        private void drawStep(Canvas canvas, View panel, float inside, float bend, float around, float radius) {
            float halfW = panel.getWidth() / 2f;
            float halfH = panel.getHeight() / 2f;
            if (inside >= halfW || inside >= halfH) {
                return;
            }

            int saved = canvas.save();
            if (inside > 0) {
                float corner = Math.max(0, radius - inside);
                mShape.rewind();
                mShape.addRoundRect(inside, inside, 2 * halfW - inside, 2 * halfH - inside, corner, corner, Path.Direction.CW);
                canvas.clipPath(mShape);
            }
            canvas.scale(halfW / (halfW + bend), halfH / (halfH + bend), halfW, halfH);
            canvas.translate(-around, -around);
            canvas.scale(SMALLER, SMALLER);
            canvas.drawRenderNode(mFinished);
            canvas.restoreToCount(saved);
        }
    }
}
