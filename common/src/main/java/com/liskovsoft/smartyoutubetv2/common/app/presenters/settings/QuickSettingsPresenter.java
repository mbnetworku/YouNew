package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.AppUpdater;
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

/**
 * YouNew: "Often used", the first page of Settings: the options people look for most, together in one place.
 * Each of them is also on its own page; both places change the same setting.
 */
public class QuickSettingsPresenter extends BasePresenter<Void> {
    private QuickSettingsPresenter(Context context) {
        super(context);
    }

    public static QuickSettingsPresenter instance(Context context) {
        return new QuickSettingsPresenter(context);
    }

    /** Builds the page. */
    public void show() {
        AppDialogPresenter settingsPresenter = AppDialogPresenter.instance(getContext());
        LanguageSettingsPresenter language = LanguageSettingsPresenter.instance(getContext());

        appendAccountButton(settingsPresenter);
        settingsPresenter.appendCategory(AppDialogUtil.createVideoQualityCategory(getContext()));
        settingsPresenter.appendCategory(AppDialogUtil.createPlaybackModeCategory(getContext()));
        PlayerSettingsPresenter.appendSkipSponsorsSwitch(getContext(), settingsPresenter);
        GeneralSettingsPresenter.appendPreviews(getContext(), settingsPresenter);
        settingsPresenter.appendCategory(AppDialogUtil.createAudioLanguageCategory(getContext()));
        settingsPresenter.appendCategory(AppDialogUtil.createSubtitleSizeCategory(getContext()));
        language.appendLanguageCategory(settingsPresenter);
        GeneralSettingsPresenter.appendClearButtons(getContext(), settingsPresenter);
        settingsPresenter.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.younew_update_check),
                option -> AppUpdater.checkNow(getContext())));

        settingsPresenter.showDialog(getContext().getString(R.string.younew_settings_quick), language.getOnFinish());
    }

    /** "Sign in", or the name of the account that is used and a way to change it. */
    private void appendAccountButton(AppDialogPresenter settingsPresenter) {
        Account account = YouTubeServiceManager.instance().getSignInService().getSelectedAccount();

        if (account == null) {
            settingsPresenter.appendSingleButton(UiOptionItem.from(
                    getContext().getString(R.string.dialog_add_account),
                    getContext().getString(R.string.younew_signin_subtitle),
                    option -> YTSignInPresenter.instance(getContext()).start()));
        } else {
            settingsPresenter.appendSingleButton(UiOptionItem.from(
                    getContext().getString(R.string.younew_switch_account),
                    account.getName() != null ? account.getName() : account.getEmail(),
                    option -> AccountSelectionPresenter.instance(getContext()).nextAccountOrDialog()));
        }
    }
}
