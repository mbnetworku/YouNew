package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat

import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.stfalcon.chatkit.commons.models.IUser

class ChatItemAuthor private constructor(
    private val authorId: String?,
    private val authorName: String?,
    private val authorAvatar: String?
) : IUser {
    override fun getId(): String? = authorId

    override fun getName(): String? = authorName

    override fun getAvatar(): String? = authorAvatar

    companion object {
        @JvmStatic
        fun from(chatItem: ChatItem): ChatItemAuthor {
            return ChatItemAuthor(chatItem.authorName, chatItem.authorName, chatItem.authorPhoto)
        }

        @JvmStatic
        fun from(commentItem: CommentItem): ChatItemAuthor {
            return ChatItemAuthor(commentItem.authorName, commentItem.authorName, commentItem.authorPhoto)
        }
    }
}
