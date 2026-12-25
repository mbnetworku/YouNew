package com.liskovsoft.smartyoutubetv2.common.misc;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.List;

/**
 * YouNew: "Who's watching?" screen, like YouTube TV.
 * Shows each signed-in account as a large round picture with its name, an "Add account" circle
 * and a "Watch as guest" button. Works with the remote (focus + OK) and with a mouse (one click).
 */
public class AccountChooserActivity extends MotherActivity {
    private static final int AVATAR_DP = 120;
    private static final int AVATAR_SHORT_DP = 84; // a phone held sideways

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildContent());
    }

    private View buildContent() {
        FrameLayout root = new FrameLayout(this);
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {color(R.color.yn_who_start), color(R.color.yn_who_middle), color(R.color.yn_who_end)});
        root.setBackground(background);

        // YouNew: logo, accounts and "Watch as guest" stacked in one centred column that scrolls if the screen is
        // short (a phone held sideways). Before, the three were placed separately and overlapped there. The
        // accounts scroll sideways, so with many accounts none is cut off at the screen edge.
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.setPadding(0, dp(16), 0, dp(16));
        scroll.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // The name at the top, as on Home (the picture that was here still had the app's old name)
        TextView logo = new TextView(this);
        logo.setText(R.string.app_name);
        logo.setTextSize(24);
        logo.setTypeface(AppLook.typeface(this, true));
        logo.setTextColor(color(R.color.yn_text_strong));
        logo.setGravity(Gravity.CENTER_VERTICAL);
        logo.setCompoundDrawablePadding(dp(10));
        logo.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.younew_mark, 0, 0, 0);
        boolean shortScreen = getResources().getConfiguration().screenHeightDp < 480;
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(shortScreen ? 56 : 90));
        logoLp.bottomMargin = dp(shortScreen ? 8 : 24);
        column.addView(logo, logoLp);

        // Accounts in the middle
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        View firstFocus = null;

        List<Account> accounts = YouTubeServiceManager.instance().getSignInService().getAccounts();
        if (accounts != null) {
            for (Account account : accounts) {
                if (account == null) {
                    continue;
                }
                View item = accountItem(account);
                row.addView(item);
                if (firstFocus == null || account.isSelected()) {
                    firstFocus = item;
                }
            }
        }

        View addItem = addAccountItem();
        row.addView(addItem);
        if (firstFocus == null) {
            firstFocus = addItem;
        }

        android.widget.HorizontalScrollView rowScroll = new android.widget.HorizontalScrollView(this);
        rowScroll.setHorizontalScrollBarEnabled(false);
        rowScroll.setClipToPadding(false);
        rowScroll.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        column.addView(rowScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Guest option at the bottom; this skips sign-in.
        TextView guest = new TextView(this);
        guest.setText(R.string.younew_watch_as_guest);
        guest.setTextSize(18);
        guest.setTypeface(AppLook.typeface(this, true));
        guest.setGravity(Gravity.CENTER);
        guest.setPadding(dp(28), dp(10), dp(28), dp(10));
        guest.setFocusable(true);
        guest.setClickable(true);
        guest.setTextColor(color(R.color.yn_text));
        guest.setBackground(pill(color(R.color.yn_veil)));
        guest.setOnFocusChangeListener((v, focused) -> {
            guest.setBackground(pill(focused ? color(R.color.yn_pill) : color(R.color.yn_veil)));
            guest.setTextColor(focused ? color(R.color.yn_on_pill) : color(R.color.yn_text));
        });
        guest.setOnClickListener(v -> choose(null));
        LinearLayout.LayoutParams guestLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        guestLp.topMargin = dp(shortScreen ? 12 : 32);
        column.addView(guest, guestLp);

        View focus = firstFocus;
        root.post(focus::requestFocus);

        return root;
    }

    private View accountItem(Account account) {
        ImageView avatar = new ImageView(this);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(oval(color(R.color.yn_who_picture)));
        Glide.with(this)
                .load(account.getAvatarImageUrl())
                .apply(RequestOptions.circleCropTransform())
                .into(avatar);

        String handle = account.getEmail();
        return item(avatar, account.getName(), handle, v -> choose(account));
    }

    private View addAccountItem() {
        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextSize(64);
        plus.setGravity(Gravity.CENTER);
        plus.setTextColor(color(R.color.yn_text));
        plus.setBackground(oval(color(R.color.yn_who_plus)));
        return item(plus, getString(R.string.younew_add_account), null, v -> {
            YTSignInPresenter.instance(this).start();
            finish();
        });
    }

    /** One choice: round picture (white ring and a little bigger when focused), name, optional second line. */
    private View item(View picture, String name, @Nullable String subtitle, View.OnClickListener onClick) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(dp(18), dp(12), dp(18), dp(12));
        item.setFocusable(true);
        item.setClickable(true);
        item.setOnClickListener(onClick);

        int avatarDp = getResources().getConfiguration().screenHeightDp < 480 ? AVATAR_SHORT_DP : AVATAR_DP;
        FrameLayout frame = new FrameLayout(this);
        frame.addView(picture, new FrameLayout.LayoutParams(dp(avatarDp), dp(avatarDp)));
        LinearLayout.LayoutParams frameLp = new LinearLayout.LayoutParams(dp(avatarDp), dp(avatarDp));
        frameLp.bottomMargin = dp(12);
        item.addView(frame, frameLp);

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(20);
        title.setTypeface(AppLook.typeface(this, true));
        title.setTextColor(color(R.color.yn_text));
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        item.addView(title);

        if (subtitle != null) {
            TextView sub = new TextView(this);
            sub.setText(subtitle);
            sub.setTextSize(14);
            sub.setTextColor(color(R.color.yn_muted));
            sub.setGravity(Gravity.CENTER);
            sub.setSingleLine(true);
            item.addView(sub);
        }

        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(dp(4), color(R.color.yn_ring));
        item.setOnFocusChangeListener((v, focused) -> highlight(frame, ring, v, focused));
        // A mouse (TV box) lights the account under the pointer, the same as the remote's focus
        item.setOnHoverListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_HOVER_ENTER) {
                highlight(frame, ring, v, true);
            } else if (event.getAction() == android.view.MotionEvent.ACTION_HOVER_EXIT) {
                highlight(frame, ring, v, v.isFocused());
            }
            return false;
        });

        return item;
    }

    private static void highlight(FrameLayout frame, GradientDrawable ring, View item, boolean on) {
        frame.setForeground(on ? ring : null); // FrameLayout has a foreground on every Android version
        float scale = on ? 1.08f : 1f;
        item.animate().scaleX(scale).scaleY(scale).setDuration(150).start();
    }

    private void choose(@Nullable Account account) {
        AccountSelectionPresenter.instance(this).selectAccount(account);
        finish();
    }

    private GradientDrawable oval(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        return shape;
    }

    private GradientDrawable pill(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(28));
        return shape;
    }

    /** One of the named colours, dark or white. */
    private int color(int resId) {
        return ContextCompat.getColor(this, resId);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
