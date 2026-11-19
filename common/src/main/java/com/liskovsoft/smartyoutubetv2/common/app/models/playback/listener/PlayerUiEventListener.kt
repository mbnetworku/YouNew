package com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video

interface PlayerUiEventListener {
    fun onSuggestionItemClicked(item: Video?)
    fun onSuggestionItemLongClicked(item: Video?)
    fun onScrollEnd(item: Video?)
    fun onPreviousClicked(): Boolean
    fun onNextClicked(): Boolean
    fun onPlayClicked()
    fun onPauseClicked()
    fun onKeyDown(keyCode: Int): Boolean
    fun onButtonClicked(buttonId: Int, buttonState: Int)
    fun onButtonLongClicked(buttonId: Int, buttonState: Int)
    fun onControlsShown(shown: Boolean)
}
