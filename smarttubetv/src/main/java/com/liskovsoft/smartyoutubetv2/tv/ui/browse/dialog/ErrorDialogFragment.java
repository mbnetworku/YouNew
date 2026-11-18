package com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog;

import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.BrowseSupportFragment.MainFragmentAdapter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoHistoryError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.NoSubscriptionsError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.fragments.ErrorSupportFragment;

public class ErrorDialogFragment extends ErrorSupportFragment implements BrowseSupportFragment.MainFragmentAdapterProvider {
    private static final boolean TRANSLUCENT = true;
    private static final int TIMER_DELAY = 1000;
    // Override style value 'lb_error_message_max_lines'
    private static final int NORMAL_MAX_LINES = 7;
    private static final int EXPANDED_MAX_LINES = 15;

    private final Handler mHandler = new Handler();
    private final ErrorFragmentData mDialogData;
    private final MainFragmentAdapter<Fragment> mMainFragmentAdapter =
            new MainFragmentAdapter<Fragment>(this) {
                @Override
                public void setEntranceTransitionState(boolean state) {
                    //setEntranceTransitionState(state);
                }
            };

    public ErrorDialogFragment() {
        // "could not find Fragment constructor" fix
        this(null);
    }

    public ErrorDialogFragment(ErrorFragmentData dialogData) {
        mDialogData = dialogData;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onStart() {
        super.onStart();

        // YouNew: the main screen already shows the top bar (search button, "Search" pill, account).
        // This screen's own copy of it showed up as a second "Search" pill when the sidebar was open.
        View titleView = getTitleView();
        if (titleView != null) {
            titleView.setVisibility(View.GONE);
        }

        setDialogContent();
    }

    private void setDialogContent() {
        if (mDialogData == null || getActivity() == null) {
            return;
        }

        // YouNew: an empty screen has its own picture in a round badge (History: clock, Subscriptions: subscriptions
        // icon, sign-in: account), not the sad cloud, and a title line over a softer text. Only an error that could not
        // load keeps the cloud.
        int icon = R.drawable.lb_ic_sad_cloud;
        boolean badge = true;
        if (mDialogData instanceof NoHistoryError) {
            icon = R.drawable.icon_history;
        } else if (mDialogData instanceof NoSubscriptionsError) {
            icon = R.drawable.icon_subscriptions;
        } else if (mDialogData instanceof SignInError) {
            icon = R.drawable.younew_ic_accounts;
        } else if (mDialogData instanceof CategoryEmptyError) {
            badge = false;
        }

        if (mDialogData instanceof CategoryEmptyError || mDialogData instanceof SignInError || mDialogData instanceof NoSubscriptionsError
                || mDialogData instanceof NoHistoryError) {
            setImageDrawable(ContextCompat.getDrawable(getActivity(), icon));
        }

        setMessage(styledMessage(mDialogData.getMessage()));

        ImageView badgeView = (ImageView) Helpers.getField(this, "mImageView");
        if (badge && badgeView != null) {
            float density = getResources().getDisplayMetrics().density;
            int pad = (int) (26 * density);
            badgeView.setBackgroundResource(R.drawable.empty_state_circle);
            badgeView.setPadding(pad, pad, pad, pad);
            ViewGroup.LayoutParams lp = badgeView.getLayoutParams();
            if (lp != null) {
                lp.width = (int) (104 * density);
                lp.height = (int) (104 * density);
                badgeView.setLayoutParams(lp);
            }
        }

        TextView mTextView = (TextView) Helpers.getField(this, "mTextView");
        ImageView mImageView = (ImageView) Helpers.getField(this, "mImageView");
        if (mTextView != null && mImageView != null) {
            mTextView.setMaxLines(mImageView.getVisibility() == View.GONE ? EXPANDED_MAX_LINES : NORMAL_MAX_LINES);
        }

        if (mDialogData.getActionText() != null) {
            setButtonText(mDialogData.getActionText());
            setButtonClickListener(v -> mDialogData.onAction());

            // YouNew: after a mouse click Android is in "touch mode", where a plain button can't hold the focus.
            // Then the next remote key jumped to the first menu item (Home). Let the button keep the focus,
            // and keep one mouse click enough to press it.
            Button button = (Button) Helpers.getField(this, "mButton");
            if (button != null) {
                button.setFocusableInTouchMode(true);
                com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil.enableSingleClick(button);

                // YouNew: rounded button, white when focused
                float density = getResources().getDisplayMetrics().density;
                button.setBackgroundResource(R.drawable.empty_state_button);
                button.setAllCaps(false);
                button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17);
                button.setTypeface(button.getTypeface(), android.graphics.Typeface.BOLD);
                button.setPadding((int) (28 * density), (int) (10 * density), (int) (28 * density), (int) (10 * density));
                button.setTextColor(new android.content.res.ColorStateList(
                        new int[][]{{android.R.attr.state_pressed}, {android.R.attr.state_focused}, {}},
                        new int[]{0xFF000000, 0xFF000000, 0xFFFFFFFF}));
            }
        } else {
            Button mButton = (Button) Helpers.getField(this, "mButton");

            if (mButton != null) {
                mButton.setVisibility(View.GONE);
            }
        }
    }

    /** The first line of a message is its title (bold, larger, white); the rest is the softer text under it. */
    private CharSequence styledMessage(String message) {
        if (message == null) {
            return "";
        }

        int cut = message.indexOf('\n');
        if (cut <= 0 || cut >= message.length() - 1) {
            return message;
        }

        android.text.SpannableStringBuilder text = new android.text.SpannableStringBuilder(message);
        text.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, cut, 0);
        text.setSpan(new android.text.style.RelativeSizeSpan(1.35f), 0, cut, 0);
        text.setSpan(new android.text.style.ForegroundColorSpan(0xFFFFFFFF), 0, cut, 0);
        text.setSpan(new android.text.style.ForegroundColorSpan(0xFFB5B5B5), cut, message.length(), 0);
        return text;
    }

    @Override
    public MainFragmentAdapter<Fragment> getMainFragmentAdapter() {
        return mMainFragmentAdapter;
    }
}
