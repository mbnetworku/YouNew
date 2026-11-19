package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.bumptech.glide.Glide
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import com.stfalcon.chatkit.commons.ImageLoader
import com.stfalcon.chatkit.messages.MessagesList
import com.stfalcon.chatkit.messages.MessagesListAdapter

class LiveChatView : MessagesList {
    private var chatReceiver: ChatReceiver? = null
    private var chatAdapter: MessagesListAdapter<ChatItemMessage>? = null

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    override fun requestLayout() {
        super.requestLayout()
        setFocusable(false)
    }

    fun setChatReceiver(chatReceiver: ChatReceiver?) {
        this.chatReceiver?.setCallback(null)
        this.chatReceiver = null

        chatAdapter?.clear()

        this.chatReceiver = chatReceiver

        if (chatReceiver == null) {
            visibility = View.GONE
            return
        }

        alignChat()
        visibility = View.VISIBLE

        val listAdapter = chatAdapter ?: MessagesListAdapter<ChatItemMessage>(SENDER_ID, ImageLoader { imageView, url, _ ->
            Glide.with(context)
                .load(url)
                .apply(ViewUtil.glideOptions())
                .circleCrop() // resize image
                .into(imageView)
        }).also {
            it.setMaxItemsCount(20)
            setAdapter(it)
            chatAdapter = it
        }

        chatReceiver.setCallback { chatItem -> listAdapter.addToStart(ChatItemMessage.from(chatItem), true) }
    }

    private fun alignChat() {
        var gravity = Gravity.RIGHT
        if (PlayerTweaksData.instance(context).isChatPlacedLeft) {
            gravity = Gravity.LEFT
        }
        ((parent as ViewGroup).layoutParams as FrameLayout.LayoutParams).gravity = gravity
    }

    private companion object {
        val SENDER_ID: String = LiveChatView::class.java.simpleName
    }
}
