@file:Suppress("DEPRECATION")

package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs

import android.app.Fragment
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.leanback.preference.LeanbackPreferenceFragment
import androidx.leanback.preference.LeanbackSettingsFragment
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragment
import androidx.preference.PreferenceScreen
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView
import com.liskovsoft.smartyoutubetv2.common.misc.GlassDrawable
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.ChatPreference
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.ChatPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.CommentsPreference
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.CommentsPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.RadioListPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.StringListPreference
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.StringListPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.preference.LeanbackListPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class AppDialogFragment : LeanbackSettingsFragment(), AppDialogView {
    private var presenter: AppDialogPresenter? = null
    private var manager: AppPreferenceManager? = null
    private var isTransparentDialog = false
    private var isOverlayDialog = false
    private var isPausedDialog = false
    private var dialogId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val newPresenter = AppDialogPresenter.instance(activity)
        presenter = newPresenter
        newPresenter.setView(this)
        manager = AppPreferenceManager(activity)
    }

    /** YouNew: the menu is a floating glass panel, with a little room between it and the edges of the screen. */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = super.onCreateView(inflater, container, savedInstanceState)

        view?.findViewById<View>(R.id.settings_preference_fragment_container)?.let { panel ->
            val margin = resources.getDimensionPixelSize(R.dimen.younew_menu_margin)
            (panel.layoutParams as? ViewGroup.MarginLayoutParams)?.setMargins(margin, margin, margin, margin)
            GlassDrawable.applyTo(panel)
        }

        return view
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause")
        // Workaround for dialog that are destroyed with the delay (e.g. transparent dialogs)
        isPausedDialog = true
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
        // Workaround for dialog that are destroyed with the delay (e.g. transparent dialogs)
        isPausedDialog = false
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
        val presenter = presenter
        if (presenter != null && presenter.getView() === this) {
            presenter.onViewDestroyed()
        }
    }

    override fun onPreferenceStartInitialScreen() {
        // FIX: Can not perform this action after onSaveInstanceState
        // Possible fix: Unable to add window -- token android.os.BinderProxy is not valid; is your activity running?
        if (!Utils.checkActivity(activity)) {
            return
        }

        try {
            // Fix mPresenter in null after init stage.
            // Seems concurrency between dialogs.
            presenter?.setView(this)

            presenter?.onViewInitialized()
        } catch (e: IllegalStateException) {
            // NOP
        }
    }

    override fun onPreferenceStartFragment(preferenceFragment: PreferenceFragment?, preference: Preference?): Boolean {
        // Contains only child fragments.
        return false
    }

    override fun onPreferenceStartScreen(preferenceFragment: PreferenceFragment?, preferenceScreen: PreferenceScreen?): Boolean {
        // Contains only child fragments.
        return false
    }

    private fun buildPreferenceFragment(categories: List<OptionCategory>?, title: CharSequence?): AppPreferenceFragment {
        val fragment = AppPreferenceFragment()
        fragment.setCategories(categories)
        fragment.setTitle(title)
        fragment.enableTransparent(isTransparentDialog)
        return fragment
    }

    override fun show(categories: List<OptionCategory>?, title: CharSequence?, isExpandable: Boolean, isTransparent: Boolean,
                      isOverlay: Boolean, id: Int) {
        if (!Utils.checkActivity(activity)) {
            return
        }

        // Only root fragment could make other fragments in the stack transparent
        val stackIsEmpty = childFragmentManager != null && childFragmentManager.backStackEntryCount == 0
        isTransparentDialog = if (stackIsEmpty) isTransparent else isTransparentDialog
        isOverlayDialog = isOverlay
        dialogId = id

        if (isExpandable && categories != null && categories.size == 1) {
            val category = categories[0]
            if (category.options != null) {
                val preference = manager!!.createPreference(category)
                if (preference != null) {
                    displayDialog(null, preference)
                }
            }
        } else {
            startPreferenceFragment(buildPreferenceFragment(categories, title))
        }
    }

    override fun onPreferenceDisplayDialog(caller: PreferenceFragment, pref: Preference): Boolean = displayDialog(caller, pref)

    private fun displayDialog(caller: PreferenceFragment?, pref: Preference): Boolean {
        // Fix: IllegalStateException: Activity has been destroyed
        // Possible fix: Unable to add window -- token android.os.BinderProxy is not valid; is your activity running?
        if (!Utils.checkActivity(activity)) {
            return false
        }

        when (pref) {
            is StringListPreference -> {
                val f = StringListPreferenceDialogFragment.newInstanceStringList(pref.key)
                f.enableTransparent(isTransparentDialog)
                f.setTargetFragment(caller, 0)
                f.setPreference(pref)
                startPreferenceFragment(f)
            }
            is ListPreference -> {
                val f = RadioListPreferenceDialogFragment.newInstanceSingle(pref.key)
                f.enableTransparent(isTransparentDialog)
                f.setTargetFragment(caller, 0)
                f.setPreference(pref)
                startPreferenceFragment(f)
            }
            is ChatPreference -> {
                val f = ChatPreferenceDialogFragment.newInstance(pref.chatReceiver, pref.key)
                f.enableTransparent(isTransparentDialog)
                f.setTargetFragment(caller, 0)
                f.setPreference(pref)
                startPreferenceFragment(f)
            }
            is CommentsPreference -> {
                (activity as MotherActivity).enableThrottleKeyDown(true)
                val f = CommentsPreferenceDialogFragment.newInstance(pref.commentsReceiver, pref.key)
                f.enableTransparent(isTransparentDialog)
                f.setTargetFragment(caller, 0)
                f.setPreference(pref)
                startPreferenceFragment(f)
            }
            is MultiSelectListPreference -> {
                val f = LeanbackListPreferenceDialogFragment.newInstanceMulti(pref.key)
                f.setTargetFragment(caller, 0)
                f.setPreference(pref)
                startPreferenceFragment(f)
            }
            else -> {
                // Single button item. Imitate click on it (expandable = true).
                pref.onPreferenceClickListener?.onPreferenceClick(pref)

                return false
            }
        }

        // NOTE: Transparent CheckedList should be placed here (just in case you'll need it).
        return true
    }

    /**
     * Fix possible state loss!!!
     */
    override fun startPreferenceFragment(fragment: Fragment) {
        val transaction = childFragmentManager.beginTransaction()
        val prevFragment = childFragmentManager.findFragmentByTag(PREFERENCE_FRAGMENT_TAG)
        if (prevFragment != null) {
            transaction
                .addToBackStack(null)
                .replace(R.id.settings_preference_fragment_container, fragment, PREFERENCE_FRAGMENT_TAG)
        } else {
            transaction
                .add(R.id.settings_preference_fragment_container, fragment, PREFERENCE_FRAGMENT_TAG)
        }
        // Fix possible state loss!!!
        transaction.commitAllowingStateLoss()
    }

    override fun finish() {
        activity?.finish()
    }

    override fun goBack() {
        if (canGoBack()) {
            childFragmentManager.popBackStack()
        } else {
            finish()
        }
    }

    override fun clearBackstack() {
        // this manager holds entire back stack
        Helpers.setField(this, "mChildFragmentManager", null)
    }

    override fun canGoBack(): Boolean = childFragmentManager != null && childFragmentManager.backStackEntryCount > 0

    override fun isShown(): Boolean = isVisible && userVisibleHint

    override fun isTransparent(): Boolean = isTransparentDialog

    override fun isOverlay(): Boolean = isOverlayDialog

    override fun isPaused(): Boolean = isPausedDialog

    override fun getViewId(): Int = dialogId

    fun onFinish() {
        presenter?.onFinish()
    }

    open class AppPreferenceFragment : LeanbackPreferenceFragment() {
        private var categories: List<OptionCategory>? = null
        private var extractedContext: Context? = null
        private var manager: AppPreferenceManager? = null
        private var screenTitle: CharSequence? = null
        private var isTransparent = false

        override fun onCreatePreferences(bundle: Bundle?, s: String?) {
            // Note, place in field with different name to avoid field overlapping
            val context = Helpers.getField(this, "mStyledContext") as Context
            extractedContext = context
            // Note, don't use external manager (probable focus lost and visual bugs)
            manager = AppPreferenceManager(context)

            initPrefs(context)

            Log.d(TAG, "onCreatePreferences")
        }

        override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
            val view = super.onCreateView(inflater, container, savedInstanceState)

            if (isTransparent && view != null) {
                // Enable transparent shadow outline on parent (R.id.settings_preference_fragment_container)
                ViewUtil.enableTransparentDialog(activity, parentFragment?.view)
                // Enable transparency on child fragment itself (isn't attached to parent yet)
                ViewUtil.enableTransparentDialog(activity, view)
            }

            return view
        }

        private fun initPrefs(context: Context) {
            val screen = preferenceManager.createPreferenceScreen(context)
            preferenceScreen = screen

            screen.title = screenTitle

            addPreferences(screen)
        }

        private fun addPreferences(screen: PreferenceScreen) {
            val manager = manager ?: return
            categories?.forEach { category ->
                if (category.options != null) {
                    screen.addPreference(manager.createPreference(category))
                }
            }
        }

        fun setCategories(categories: List<OptionCategory>?) {
            this.categories = categories
        }

        override fun setTitle(title: CharSequence?) {
            super.setTitle(title)

            screenTitle = title
        }

        fun enableTransparent(enable: Boolean) {
            isTransparent = enable
        }

        private companion object {
            val TAG: String = AppPreferenceFragment::class.java.simpleName
        }
    }

    private companion object {
        val TAG: String = AppDialogFragment::class.java.simpleName
        const val PREFERENCE_FRAGMENT_TAG = "androidx.leanback.preference.LeanbackSettingsFragment.PREFERENCE_FRAGMENT"
    }
}
