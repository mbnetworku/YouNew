package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui

import com.liskovsoft.mediaserviceinterfaces.data.ChatItem

open class ChatReceiverImpl : ChatReceiver {
    private var mCallback: ChatReceiver.Callback? = null

    override fun addChatItem(chatItem: ChatItem?) {
        if (chatItem != null) {
            mCallback?.onChatItem(chatItem)
        }
    }

    override fun setCallback(callback: ChatReceiver.Callback?) {
        mCallback = callback
    }
}
