package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem

interface CommentsReceiver {
    interface Callback {
        fun onCommentGroup(commentGroup: CommentGroup?)
        fun onBackup(backup: Backup?)
        fun onSync(commentItem: CommentItem?)
    }

    interface Backup

    fun addCommentGroup(commentGroup: CommentGroup?)
    fun loadBackup(backup: Backup?)
    fun sync(commentItem: CommentItem?)
    fun setCallback(callback: Callback?)
    fun onLoadMore(commentGroup: CommentGroup?)
    fun onStart()
    fun onCommentClicked(commentItem: CommentItem?)
    fun onCommentLongClicked(commentItem: CommentItem?)
    fun onFinish(backup: Backup?)
    val loadingMessage: String?
    val errorMessage: String?
}
