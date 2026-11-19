package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui

interface OptionItem {
    val id: Int
    val title: CharSequence?
    val description: CharSequence?
    val isSelected: Boolean
    fun onSelect(isSelected: Boolean)
    val data: Any?
    fun setRequired(vararg items: OptionItem)
    val required: Array<out OptionItem>?
    fun setRadio(vararg items: OptionItem)
    val radio: Array<out OptionItem>?
    val chatReceiver: ChatReceiver?
    val commentsReceiver: CommentsReceiver?
}
