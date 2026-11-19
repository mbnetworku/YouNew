package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat

import android.content.Context
import android.text.TextUtils
import com.liskovsoft.googlecommon.common.helpers.ServiceHelper
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.stfalcon.chatkit.commons.models.IMessage
import java.util.Date
import kotlin.math.max

class ChatItemMessage private constructor() : IMessage {
    private var messageId: String? = null
    private var messageText: CharSequence? = null
    private var author: ChatItemAuthor? = null
    private var createdAt: Date? = null

    var commentItem: CommentItem? = null
        private set

    override fun getId(): String? = messageId

    override fun getText(): CharSequence? = messageText

    override fun getUser(): ChatItemAuthor? = author

    override fun getCreatedAt(): Date? = createdAt

    companion object {
        private const val MAX_LENGTH = 700
        private const val LINE_LENGTH = 30

        @JvmStatic
        fun from(chatItem: ChatItem): ChatItemMessage {
            val message = ChatItemMessage()
            message.messageId = chatItem.id
            val text: String? = chatItem.message
            if (text != null && text.trim().isNotEmpty()) {
                message.messageText = TextUtils.concat(Utils.bold(chatItem.authorName), ": ", text)
            }
            message.author = ChatItemAuthor.from(chatItem)
            message.createdAt = Date()
            return message
        }

        @JvmStatic
        fun from(context: Context, commentItem: CommentItem): ChatItemMessage {
            val message = ChatItemMessage()
            message.messageId = commentItem.id
            val text = commentItem.message
            if (text != null && text.trim().isNotEmpty()) {
                val header = ServiceHelper.combineItems(
                    " " + Video.TERTIARY_TEXT_DELIM + " ",
                    commentItem.authorName,
                    if (commentItem.likeCount != null) String.format("%s %s", commentItem.likeCount, Helpers.THUMB_UP) else null,
                    commentItem.publishedDate,
                    commentItem.replyCount,
                    if (commentItem.isLiked) String.format("(%s)", context.getString(R.string.you_liked)) else null
                )
                message.messageText = TextUtils.concat(Utils.bold(header), "\n", Utils.createSmallNewLine(), text)
            }
            message.author = ChatItemAuthor.from(commentItem)
            message.createdAt = Date()
            message.commentItem = commentItem
            return message
        }

        @JvmStatic
        fun fromSplit(context: Context, commentItem: CommentItem): List<ChatItemMessage> {
            if (shouldSplit(commentItem)) {
                val comments = Helpers.splitStringBySize(commentItem.message, getRealMaxLen(commentItem.message))
                val result = ArrayList<ChatItemMessage>()

                for (i in comments.indices) {
                    val prefix = if (i > 0) "..." else ""
                    val postfix = if (i < comments.size - 1) "..." else ""
                    val comment = prefix + comments[i] + postfix
                    result.add(from(context, object : CommentItem {
                        override fun getId(): String = comment.hashCode().toString()
                        override fun getMessage(): String = comment
                        override fun getAuthorName(): String? = commentItem.authorName
                        override fun getAuthorPhoto(): String? = commentItem.authorPhoto
                        override fun getPublishedDate(): String? = commentItem.publishedDate
                        override fun getNestedCommentsKey(): String? = commentItem.nestedCommentsKey
                        override fun isLiked(): Boolean = commentItem.isLiked
                        override fun getLikeCount(): String? = commentItem.likeCount
                        override fun getReplyCount(): String? = commentItem.replyCount
                        override fun isEmpty(): Boolean = commentItem.isEmpty
                    }))
                }

                return result
            }

            return listOf(from(context, commentItem))
        }

        @JvmStatic
        fun shouldSplit(commentItem: CommentItem?): Boolean {
            val text = commentItem?.message ?: return false
            return text.length > getRealMaxLen(text)
        }

        private fun getRealMaxLen(text: String?): Int {
            if (text == null) {
                return -1
            }

            val split = text.split("\n").dropLastWhile { it.isEmpty() } // like Java's String.split

            if (split.size == 1) {
                return MAX_LENGTH
            }

            val splitNoLongLines = ArrayList<String>()

            for (part in split) {
                var line = part
                while (line.length > LINE_LENGTH) {
                    var breakPoint = line.lastIndexOf(' ', LINE_LENGTH)
                    if (breakPoint == -1) {
                        breakPoint = LINE_LENGTH
                    }
                    splitNoLongLines.add(line.substring(0, breakPoint))
                    line = line.substring(breakPoint).trim()
                }
                splitNoLongLines.add(line)
            }

            var realCount = 0
            var fakeCount = 0

            for (part in splitNoLongLines) {
                realCount += part.length
                fakeCount += max(part.length, LINE_LENGTH)

                if (fakeCount > MAX_LENGTH) {
                    return realCount
                }
            }

            return MAX_LENGTH
        }
    }
}
