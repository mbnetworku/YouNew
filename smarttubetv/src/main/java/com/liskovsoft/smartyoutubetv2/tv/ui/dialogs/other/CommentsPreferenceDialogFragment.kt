package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other

import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.bumptech.glide.Glide
import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver.Backup
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver.Callback
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.preference.LeanbackPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat.ChatItemMessage
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import com.stfalcon.chatkit.commons.models.IMessage
import com.stfalcon.chatkit.messages.MessagesList
import com.stfalcon.chatkit.messages.MessagesListAdapter

open class CommentsPreferenceDialogFragment : LeanbackPreferenceDialogFragment() {
    private var isTransparent = false
    private var commentsReceiver: CommentsReceiver? = null
    private var dialogTitle: CharSequence? = null
    private var currentGroup: CommentGroup? = null
    private var backupMessages: List<ChatItemMessage>? = null
    private var focusedMessage: ChatItemMessage? = null

    private class CommentsBackup(
        @JvmField val backupMessages: List<ChatItemMessage>?,
        @JvmField val focusedMessage: ChatItemMessage?,
        @JvmField val currentGroup: CommentGroup?
    ) : Backup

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

        val receiver = commentsReceiver ?: return view

        val messagesList = view.findViewById<MessagesList>(R.id.messagesList)
        val adapter = MessagesListAdapter<ChatItemMessage>(SENDER_ID) { imageView, url, _ ->
            Glide.with(view.context)
                .load(url)
                .apply(ViewUtil.glideOptions())
                .circleCrop() // resize image
                .into(imageView)
        }
        adapter.setLoadMoreListener { _, _ -> receiver.onLoadMore(currentGroup) }
        adapter.setOnMessageViewClickListener { _, message -> receiver.onCommentClicked(message.commentItem) }
        adapter.setOnMessageViewLongClickListener { _, message -> receiver.onCommentLongClicked(message.commentItem) }
        adapter.setOnMessageViewFocusListener { _, message -> focusedMessage = message }
        messagesList.setAdapter(adapter)
        messagesList.requestFocus() // hold focus even when there's no messages
        adapter.enableStackFromEnd(true)
        adapter.setLoadingMessage(receiver.loadingMessage)

        receiver.setCallback(object : Callback {
            override fun onCommentGroup(commentGroup: CommentGroup?) {
                val comments = commentGroup?.comments
                if (commentGroup == null || comments == null) {
                    adapter.setLoadingMessage(receiver.errorMessage)
                    return
                }

                for (commentItem in comments) {
                    if (ChatItemMessage.shouldSplit(commentItem)) {
                        for (splitItem in ChatItemMessage.fromSplit(view.context, commentItem)) {
                            appendMessage(adapter, splitItem)
                        }
                    } else {
                        appendMessage(adapter, ChatItemMessage.from(view.context, commentItem))
                    }
                }
                if (adapter.messagesCount == 0) { // No comments under the video
                    adapter.setLoadingMessage(receiver.errorMessage)
                }
                if (currentGroup?.nextCommentsKey == null) {
                    adapter.scrollToTop()
                }
                currentGroup = commentGroup

                // Fix small replies list that can be continued (Show more replies link).
                // On the such list 'onLoadMore' isn't called.
                if (adapter.itemCount <= 10 && commentGroup.nextCommentsKey != null) {
                    receiver.onLoadMore(commentGroup)
                }
            }

            override fun onBackup(backup: Backup?) {
                val commentsBackup = backup as CommentsBackup
                backupMessages = commentsBackup.backupMessages
                focusedMessage = commentsBackup.focusedMessage
                currentGroup = commentsBackup.currentGroup
                adapter.addToEnd(backupMessages, false)
                adapter.setFocusedMessage(focusedMessage)
                if (adapter.messagesCount == 0) { // No comments under the video
                    adapter.setLoadingMessage(receiver.errorMessage)
                }
                adapter.scrollToPosition(adapter.getMessagePosition(focusedMessage))
            }

            override fun onSync(commentItem: CommentItem?) {
                syncMessage(adapter, ChatItemMessage.from(view.context, commentItem!!))
            }
        })

        val backup = backupMessages
        if (backup == null) {
            receiver.onStart()
        } else {
            adapter.addToEnd(backup, false)
            adapter.setFocusedMessage(focusedMessage)
        }

        if (isTransparent) {
            // Enable transparent shadow outline on parent (R.id.settings_preference_fragment_container)
            ViewUtil.enableTransparentDialog(activity, parentFragment?.view)
            // Enable transparency on child fragment itself (isn't attached to parent yet)
            ViewUtil.enableTransparentDialog(activity, view)
        }

        if (PlayerTweaksData.instance(activity).isCommentsPlacedLeft) {
            ViewUtil.enableLeftDialog(activity, container)
        }

        return view
    }

    private fun appendMessage(adapter: MessagesListAdapter<ChatItemMessage>, message: ChatItemMessage) {
        adapter.addToStart(message, false)

        if (focusedMessage == null && IMessage.checkMessage(message)) {
            focusedMessage = message
            adapter.setFocusedMessage(message)
        }
    }

    private fun syncMessage(adapter: MessagesListAdapter<ChatItemMessage>, message: ChatItemMessage) {
        adapter.update(message)

        val focused = focusedMessage
        if ((focused == null || Helpers.equals(focused.id, message.id)) && IMessage.checkMessage(message)) {
            focusedMessage = message
            adapter.setFocusedMessage(message)
        }
    }

    fun enableTransparent(enable: Boolean) {
        isTransparent = enable
    }

    override fun onDestroyView() {
        super.onDestroyView()
        backupMessages()
    }

    override fun onDestroy() {
        super.onDestroy()
        val receiver = commentsReceiver
        val focused = focusedMessage
        if (receiver != null && focused != null) {
            receiver.onFinish(CommentsBackup(backupMessages, focused, currentGroup))
        }
    }

    private fun backupMessages() {
        val messagesList = view?.findViewById<MessagesList>(R.id.messagesList)

        @Suppress("UNCHECKED_CAST")
        val adapter = messagesList?.adapter as MessagesListAdapter<ChatItemMessage>?

        backupMessages = adapter?.messages
    }

    companion object {
        private val SENDER_ID: String = CommentsPreferenceDialogFragment::class.java.simpleName

        @JvmStatic
        fun newInstance(commentsReceiver: CommentsReceiver?, key: String?): CommentsPreferenceDialogFragment {
            val args = Bundle(1)
            args.putString(LeanbackPreferenceDialogFragment.ARG_KEY, key)

            val fragment = CommentsPreferenceDialogFragment()
            fragment.arguments = args
            fragment.commentsReceiver = commentsReceiver

            return fragment
        }
    }
}
