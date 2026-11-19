package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other

import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.bumptech.glide.Glide
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.preference.LeanbackPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat.ChatItemMessage
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import com.stfalcon.chatkit.messages.MessagesList
import com.stfalcon.chatkit.messages.MessagesListAdapter

open class ChatPreferenceDialogFragment : LeanbackPreferenceDialogFragment() {
    private var isTransparent = false
    private var chatReceiver: ChatReceiver? = null
    private var dialogTitle: CharSequence? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            dialogTitle = preference.dialogTitle
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.chat_preference_fragment, container, false)

        val title = dialogTitle
        if (!TextUtils.isEmpty(title)) {
            view.findViewById<TextView>(R.id.decor_title).text = title
        }

        val messagesList = view.findViewById<MessagesList>(R.id.messagesList)
        val adapter = MessagesListAdapter<ChatItemMessage>(SENDER_ID) { imageView, url, _ ->
            Glide.with(view.context)
                .load(url)
                .apply(ViewUtil.glideOptions())
                .circleCrop() // resize image
                .into(imageView)
        }
        messagesList.setAdapter(adapter)

        chatReceiver?.setCallback { chatItem -> adapter.addToStart(ChatItemMessage.from(chatItem), true) }

        if (isTransparent) {
            ViewUtil.enableTransparentDialog(activity, view)
        }

        return view
    }

    fun enableTransparent(enable: Boolean) {
        isTransparent = enable
    }

    companion object {
        private val SENDER_ID: String = ChatPreferenceDialogFragment::class.java.simpleName

        @JvmStatic
        fun newInstance(chatReceiver: ChatReceiver?, key: String?): ChatPreferenceDialogFragment {
            val args = Bundle(1)
            args.putString(LeanbackPreferenceDialogFragment.ARG_KEY, key)

            val fragment = ChatPreferenceDialogFragment()
            fragment.arguments = args
            fragment.chatReceiver = chatReceiver

            return fragment
        }
    }
}
