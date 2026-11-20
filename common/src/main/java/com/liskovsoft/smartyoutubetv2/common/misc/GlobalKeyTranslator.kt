package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import android.view.KeyEvent
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData

open class GlobalKeyTranslator(private val mContext: Context?) : KeyTranslator() {
    override fun initKeyMapping() {
        val globalKeyMapping = getKeyMapping()

        // Fix rare situations with some remotes. E.g. Shield.
        // NOTE: 'sendKey' won't work with Android 13
        globalKeyMapping[KeyEvent.KEYCODE_BUTTON_B] = KeyEvent.KEYCODE_BACK
        // Fix for the unknown usb remote controller: https://smartyoutubetv.github.io/#comment-3742343397
        globalKeyMapping[KeyEvent.KEYCODE_ESCAPE] = KeyEvent.KEYCODE_BACK
        // Fix long-press of A button. Source: https://github.com/yuliskov/SmartTube/issues/5851#issuecomment-5309139942
        globalKeyMapping[KeyEvent.KEYCODE_BUTTON_A] = KeyEvent.KEYCODE_DPAD_CENTER
        // PowerA Switch Pro controllers over USB map the A button to KEYCODE_BUTTON_C ("the third button
        // on the bottom row of controller buttons"). Source: https://github.com/yuliskov/SmartTube/issues/5851#issuecomment-5309271126
        globalKeyMapping[KeyEvent.KEYCODE_BUTTON_C] = KeyEvent.KEYCODE_DPAD_CENTER

        // Could cause serious 'OK not working' bug (where Enter key is used as OK)
        // See: KeyHelpers#fixEnterKey
        //globalKeyMapping.put(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER); // G20s fix: show keyboard on textview click
        //globalKeyMapping.put(KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_DPAD_CENTER); // G20s fix: show keyboard on textview click

        // May help on buggy firmwares (where Enter key is used as OK)
        if (!getPlaybackPresenter().isInPipMode) {
            globalKeyMapping[KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE] = KeyEvent.KEYCODE_DPAD_CENTER
        } else {
            globalKeyMapping.remove(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }

        // 4pda users have an issues with btn remapping
        //globalKeyMapping.put(KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_UP);
        //globalKeyMapping.put(KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
        //globalKeyMapping.put(KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_LEFT);
        //globalKeyMapping.put(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_DPAD_RIGHT);
    }

    override fun initActionMapping() {
        addSearchAction()
    }

    private fun addSearchAction() {
        val searchAction = Runnable { getSearchPresenter().startSearch(null) }

        val actionMapping = getActionMapping()

        actionMapping[KeyEvent.KEYCODE_AT] = searchAction

        if (getGeneralData().channelUpDownAction == GeneralData.ACTION_SEARCH) {
            actionMapping[KeyEvent.KEYCODE_CHANNEL_UP] = searchAction
            actionMapping[KeyEvent.KEYCODE_CHANNEL_DOWN] = searchAction
        }
    }

    private fun getGeneralData(): GeneralData {
        return GeneralData.instance(mContext)
    }

    private fun getPlaybackPresenter(): PlaybackPresenter {
        return PlaybackPresenter.instance(mContext)
    }

    private fun getSearchPresenter(): SearchPresenter {
        return SearchPresenter.instance(mContext)
    }
}
