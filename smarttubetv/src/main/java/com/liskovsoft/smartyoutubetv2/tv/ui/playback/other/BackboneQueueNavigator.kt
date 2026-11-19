package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other

import android.os.Bundle
import android.os.ResultReceiver
import com.google.android.exoplayer2.ControlDispatcher
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector.QueueNavigator

open class BackboneQueueNavigator : QueueNavigator {
    override fun getSupportedQueueNavigatorActions(player: Player?): Long = 0

    override fun onTimelineChanged(player: Player?) {
    }

    override fun onCurrentWindowIndexChanged(player: Player?) {
    }

    override fun getActiveQueueItemId(player: Player?): Long = 0

    override fun onSkipToPrevious(player: Player?, controlDispatcher: ControlDispatcher?) {
    }

    override fun onSkipToQueueItem(player: Player?, controlDispatcher: ControlDispatcher?, id: Long) {
    }

    override fun onSkipToNext(player: Player?, controlDispatcher: ControlDispatcher?) {
    }

    override fun onCommand(player: Player?, controlDispatcher: ControlDispatcher?, command: String?, extras: Bundle?, cb: ResultReceiver?): Boolean = false
}
