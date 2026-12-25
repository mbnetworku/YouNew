package com.liskovsoft.smartyoutubetv2.common.misc;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.R;

/**
 * YouNew: the background of every menu and pop-up: dark glass with round corners, like the side menu. The page behind
 * it shines through blurred (see {@link GlassPicture}) and a thin light line runs along the edge. As long as there is
 * no picture of the page, it is a plain dark panel.
 */
public class GlassDrawable extends Drawable {
    private static final int PANEL_RADIUS_DP = 24;
    private static final int DIALOG_RADIUS_DP = 24;
    private static final int DIALOG_INSET_DP = 16;
    private static final float STRONGER_COLOURS = 1.6f;
    /** A little less light than the page itself: white texts stay easy to read over a white picture. */
    private static final float LIGHT = 0.85f;
    /** The edge bends the light in steps: from this far inside, the page is seen from so far outside. */
    private static final float[] STEP_INSIDE_DP = {0f, 2.5f, 5f, 8f};
    private static final float[] STEP_BEND_DP = {17f, 10f, 4.5f, 0f};

    private final Paint mBase = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint[] mSteps = new Paint[STEP_INSIDE_DP.length];
    private final BitmapShader[] mStepShaders = new BitmapShader[STEP_INSIDE_DP.length];
    private final RectF mRect = new RectF();
    private final Matrix mMatrix = new Matrix();
    private final int[] mPlace = new int[2];
    private final Context mContext;
    private final View mHost;
    private final float mDensity;
    private final float mRadius;
    @Nullable
    private Bitmap mPicture;
    private int mScreenWidth;
    private int mScreenHeight;

    private GlassDrawable(View host, int radiusDp) {
        mContext = host.getContext();
        mHost = host;
        mDensity = mContext.getResources().getDisplayMetrics().density;
        mRadius = radiusDp * mDensity;
        mBase.setColor(ContextCompat.getColor(mContext, R.color.yn_glass_menu_base));
        mTint.setColor(ContextCompat.getColor(mContext, R.color.yn_glass_menu_plain));
        mRim.setStyle(Paint.Style.STROKE);
        mRim.setStrokeWidth(mDensity);

        MotherActivity page = MotherActivity.getPage();
        View root = page != null ? page.getWindow().peekDecorView() : null;
        if (root != null) {
            mScreenWidth = root.getWidth();
            mScreenHeight = root.getHeight();
            GlassPicture.take(page, this::setPicture);
        }
    }

    /** Makes the view a floating glass panel; what is in it is cut off at the round corners. */
    public static void applyTo(View panel) {
        panel.setBackground(new GlassDrawable(panel, PANEL_RADIUS_DP));
        panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        panel.setClipToOutline(true);
    }

    /** Makes a small window glass, with some room around it. */
    public static void applyTo(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window != null) {
            int inset = Math.round(DIALOG_INSET_DP * dialog.getContext().getResources().getDisplayMetrics().density);
            window.setBackgroundDrawable(new InsetDrawable(new GlassDrawable(window.getDecorView(), DIALOG_RADIUS_DP), inset));
        }
    }

    /** The picture of the page has arrived. */
    private void setPicture(@NonNull Bitmap picture) {
        ColorMatrix colours = new ColorMatrix();
        colours.setSaturation(STRONGER_COLOURS);
        ColorMatrix light = new ColorMatrix();
        light.setScale(LIGHT, LIGHT, LIGHT, 1);
        colours.postConcat(light);

        for (int i = 0; i < mSteps.length; i++) { // a shader for each step: older Android keeps only the last place of a shared one
            mStepShaders[i] = new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            mSteps[i] = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            mSteps[i].setShader(mStepShaders[i]);
            mSteps[i].setColorFilter(new ColorMatrixColorFilter(colours));
        }

        mPicture = picture;
        mTint.setColor(ContextCompat.getColor(mContext, R.color.yn_glass_menu_tint));
        mHost.invalidate();
        invalidateSelf();
    }

    /** The light at the top and at the bottom, and the line along the edge, run over the whole height. */
    @Override
    protected void onBoundsChange(Rect bounds) {
        if (bounds.isEmpty()) {
            return;
        }

        int light = ContextCompat.getColor(mContext, R.color.yn_glass_menu_sheen);
        int none = light & 0x00FFFFFF;
        float reach = Math.min(0.5f, 90 * mDensity / bounds.height());
        mSheen.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                new int[]{light, none, none}, new float[]{0, reach, 1}, Shader.TileMode.CLAMP));

        int bright = ContextCompat.getColor(mContext, R.color.yn_glass_menu_rim_bright);
        int soft = ContextCompat.getColor(mContext, R.color.yn_glass_menu_rim_soft);
        float end = Math.min(0.5f, 40 * mDensity / bounds.height());
        mRim.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                new int[]{soft, bright, bright, soft}, new float[]{0, end, 1 - end, 1}, Shader.TileMode.CLAMP));
    }

    private float radius() {
        return Math.min(mRadius, Math.min(getBounds().width(), getBounds().height()) / 2f);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (getBounds().isEmpty()) {
            return;
        }

        float radius = radius();
        mRect.set(getBounds());
        canvas.drawRoundRect(mRect, radius, radius, mBase);

        if (mPicture != null) {
            mHost.getLocationOnScreen(mPlace);
            for (int i = 0; i < mSteps.length; i++) {
                drawStep(canvas, i, radius);
            }
        }

        mRect.set(getBounds());
        canvas.drawRoundRect(mRect, radius, radius, mTint);
        canvas.drawRoundRect(mRect, radius, radius, mSheen);
        float inset = mRim.getStrokeWidth() / 2;
        mRect.inset(inset, inset);
        canvas.drawRoundRect(mRect, radius - inset, radius - inset, mRim);
    }

    /** One step of the bent edge (the last one is the flat middle): the page, pressed together towards the centre. */
    private void drawStep(Canvas canvas, int step, float radius) {
        float inside = STEP_INSIDE_DP[step] * mDensity;
        float bend = STEP_BEND_DP[step] * mDensity;
        mRect.set(getBounds());
        float halfW = mRect.width() / 2;
        float halfH = mRect.height() / 2;
        if (mPicture == null || inside >= halfW || inside >= halfH) {
            return;
        }

        mMatrix.setScale((float) mScreenWidth / mPicture.getWidth(), (float) mScreenHeight / mPicture.getHeight());
        mMatrix.postTranslate(-mPlace[0], -mPlace[1]); // the part of the page that lies behind the panel
        mMatrix.postScale(halfW / (halfW + bend), halfH / (halfH + bend), mRect.centerX(), mRect.centerY());
        mStepShaders[step].setLocalMatrix(mMatrix);
        mSteps[step].setShader(mStepShaders[step]);

        mRect.inset(inside, inside);
        float corner = Math.max(0, radius - inside);
        canvas.drawRoundRect(mRect, corner, corner, mSteps[step]);
    }

    @Override
    public void getOutline(@NonNull Outline outline) {
        if (!getBounds().isEmpty()) {
            outline.setRoundRect(getBounds(), radius());
        }
    }

    @Override
    public void setAlpha(int alpha) {
        // always the same
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // not used
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
