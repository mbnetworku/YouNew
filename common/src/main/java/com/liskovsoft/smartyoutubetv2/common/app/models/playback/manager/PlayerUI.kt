package com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment

interface PlayerUI {
    fun updateSuggestions(group: VideoGroup?)
    fun removeSuggestions(group: VideoGroup?)
    fun getSuggestionsIndex(group: VideoGroup?): Int
    fun getSuggestionsByIndex(index: Int): VideoGroup?
    fun focusSuggestedItem(index: Int)
    fun focusSuggestedItem(video: Video?)
    fun resetSuggestedPosition()
    fun isSuggestionsEmpty(): Boolean
    fun clearSuggestions()
    fun showOverlay(show: Boolean)
    fun isOverlayShown(): Boolean
    fun showSuggestions(show: Boolean)
    fun isSuggestionsShown(): Boolean
    fun showControls(show: Boolean)
    fun isControlsShown(): Boolean
    fun getButtonState(buttonId: Int): Int
    fun setButtonState(buttonId: Int, buttonState: Int)
    fun setChannelIcon(iconUrl: String?)
    fun setSeekPreviewTitle(title: String?)
    fun setNextTitle(nextVideo: Video?)
    fun showDebugInfo(show: Boolean)
    fun showSubtitles(show: Boolean)
    fun loadStoryboard()
    fun setTitle(title: String?)
    fun showProgressBar(show: Boolean)
    fun setSeekBarSegments(segments: List<SeekBarSegment>?)
    fun updateEndingTime()
    fun setChatReceiver(chatReceiver: ChatReceiver?)

    companion object {
        const val BUTTON_OFF = 0
        const val BUTTON_ON = 1
        const val BUTTON_DISABLED = -1
    }
}
