package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.misc.MoreApps

/**
 * YouNew: Settings > More apps. One row for each of the maker's other apps (see [MoreApps]); the Settings panel draws
 * them with the app's picture and shows the download in the row.
 */
class MoreAppsSettingsPresenter(context: Context?) : BasePresenter<Void>(context) {
    /** Lists the apps and looks up their newest versions. */
    fun show() {
        val context = getContext() ?: return
        val dialog = AppDialogPresenter.instance(context)

        dialog.appendStringsCategory(
            context.getString(R.string.younew_apps_title),
            listOf(UiOptionItem.from(context.getString(R.string.younew_apps_intro)))
        )
        for (app in MoreApps.ALL) {
            dialog.appendSingleButton(
                UiOptionItem.from(app.name, context.getString(app.about), { MoreApps.press(context, app) }, false, app)
            )
        }

        dialog.showDialog(context.getString(R.string.younew_apps_title))
        MoreApps.refresh(context)
    }

    companion object {
        @JvmStatic
        fun instance(context: Context?): MoreAppsSettingsPresenter = MoreAppsSettingsPresenter(context)
    }
}
