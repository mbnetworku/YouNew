package com.liskovsoft.smartyoutubetv2.tv.ui.common

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.autoframerate.ModeSyncManager
import com.liskovsoft.smartyoutubetv2.common.misc.GlobalKeyTranslator
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.misc.PlayerKeyTranslator
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.ui.common.keyhandler.DoubleBackManager2
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity

/**
 * This parent class contains common methods that run in every activity such as search.
 */
abstract class LeanbackActivity : MotherActivity() {
    private lateinit var mBackgroundManager: UriBackgroundManager
    private lateinit var mModeSyncManager: ModeSyncManager
    private lateinit var mDoubleBackManager: DoubleBackManager2
    private lateinit var mGlobalKeyTranslator: GlobalKeyTranslator
    private val sOnFinish = Runnable { Utils.forceFinishTheApp(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBackgroundManager = UriBackgroundManager(this)
        mModeSyncManager = ModeSyncManager.instance()
        mDoubleBackManager = DoubleBackManager2(this)
        mGlobalKeyTranslator = if (this is PlaybackActivity) PlayerKeyTranslator(this) else GlobalKeyTranslator(this)
        mGlobalKeyTranslator.apply()
    }

    override fun onSearchRequested(): Boolean {
        SearchPresenter.instance(this).startSearch(null)
        return true
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        Log.d(TAG, event)

        val newEvent = mGlobalKeyTranslator.translate(event) ?: return true // handled by an action
        return super.dispatchKeyEvent(newEvent)
    }

    val backgroundManager: UriBackgroundManager
        get() = mBackgroundManager

    override fun onStart() {
        super.onStart()

        mBackgroundManager.onStart()
    }

    override fun onResume() {
        super.onResume()

        // PIP fix: While entering/exiting PIP mode only Pause/Resume is called

        mGlobalKeyTranslator.apply() // adapt to state changes (like enter/exit from PIP mode)

        mModeSyncManager.restore(this)

        viewManager.addTop(this)
    }

    override fun onStop() {
        super.onStop()
        mBackgroundManager.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        mBackgroundManager.onDestroy()
    }

    override fun finish() {
        // user pressed back key
        if (!viewManager.hasParentView(this)) {
            when (generalData.appExitShortcut) {
                GeneralData.EXIT_DOUBLE_BACK -> mDoubleBackManager.enableDoubleBackExit { finishTheApp() }
                GeneralData.EXIT_SINGLE_BACK -> finishTheApp()
            }
        } else if (this is PlaybackActivity) {
            when (generalData.playerExitShortcut) {
                GeneralData.EXIT_DOUBLE_BACK -> mDoubleBackManager.enableDoubleBackExit { finishReally() }
                GeneralData.EXIT_SINGLE_BACK -> finishReally()
            }
        } else if (this is SearchTagsActivity) {
            when (generalData.searchExitShortcut) {
                GeneralData.EXIT_DOUBLE_BACK -> mDoubleBackManager.enableDoubleBackExit { finishReally() }
                GeneralData.EXIT_SINGLE_BACK -> finishReally()
            }
        } else {
            finishReally()
        }
    }

    override fun finishReally() {
        // Mandatory line. Fix un-proper view order (especially for playback view).
        viewManager.startParentView(this)
        super.finishReally()
    }

    private fun finishTheApp() {
        viewManager.addOnFinish(sOnFinish)

        Utils.properlyFinishTheApp(this)
    }

    companion object {
        private val TAG = LeanbackActivity::class.java.simpleName
    }
}
