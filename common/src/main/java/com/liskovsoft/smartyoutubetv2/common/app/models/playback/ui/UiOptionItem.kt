package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem

open class UiOptionItem : OptionItem {
    private var mId = 0
    private var mTitle: CharSequence? = null
    private var mDescription: CharSequence? = null
    private var mIsSelected = false
    private var mFormat: FormatItem? = null
    private var mCallback: OptionCallback? = null
    private var mData: Any? = null
    private var mRequiredItems: Array<out OptionItem>? = null
    private var mRadioItems: Array<out OptionItem>? = null
    private var mChatReceiver: ChatReceiver? = null
    private var mCommentsReceiver: CommentsReceiver? = null

    override val id: Int
        get() = mId

    override val title: CharSequence?
        get() = mTitle

    override val description: CharSequence?
        get() = mDescription

    override val isSelected: Boolean
        get() = mIsSelected

    override fun onSelect(isSelected: Boolean) {
        mIsSelected = isSelected

        mCallback?.onSelect(this)
    }

    override val data: Any?
        get() = mData

    override fun setRequired(vararg items: OptionItem) {
        mRequiredItems = items
    }

    override val required: Array<out OptionItem>?
        get() = mRequiredItems

    override fun setRadio(vararg items: OptionItem) {
        mRadioItems = items
    }

    override val radio: Array<out OptionItem>?
        get() = mRadioItems

    override val chatReceiver: ChatReceiver?
        get() = mChatReceiver

    override val commentsReceiver: CommentsReceiver?
        get() = mCommentsReceiver

    companion object {
        @JvmStatic
        fun from(formats: List<FormatItem>?, callback: OptionCallback?): List<OptionItem?>? {
            return from(formats, callback, null)
        }

        @JvmStatic
        fun from(formats: List<FormatItem>?, callback: OptionCallback?, defaultTitle: String?): List<OptionItem?>? {
            if (formats == null) {
                return null
            }

            val options: MutableList<OptionItem?> = ArrayList()

            for (format in formats) {
                options.add(from(format, callback, defaultTitle))
            }

            return options
        }

        @JvmStatic
        fun from(format: FormatItem?, callback: OptionCallback?): OptionItem? {
            return from(format, callback, null)
        }

        @JvmStatic
        fun from(format: FormatItem?, callback: OptionCallback?, defaultTitle: String?): OptionItem? {
            if (format == null) {
                return null
            }

            val uiOptionItem = UiOptionItem()
            uiOptionItem.mTitle = if (format.isDefault) defaultTitle else format.title
            uiOptionItem.mIsSelected = format.isSelected
            uiOptionItem.mFormat = format
            uiOptionItem.mCallback = callback

            return uiOptionItem
        }

        @JvmStatic
        fun from(title: CharSequence?): OptionItem {
            return from(title, null as OptionCallback?)
        }

        @JvmStatic
        fun from(title: CharSequence?, callback: OptionCallback?): OptionItem {
            return from(title, callback, false)
        }

        @JvmStatic
        fun from(title: CharSequence?, description: CharSequence?, callback: OptionCallback?): OptionItem {
            return from(title, description, callback, false)
        }

        @JvmStatic
        fun from(title: CharSequence?, callback: OptionCallback?, isChecked: Boolean): OptionItem {
            return from(title, callback, isChecked, null)
        }

        @JvmStatic
        fun from(title: CharSequence?, description: CharSequence?, callback: OptionCallback?, isChecked: Boolean): OptionItem {
            return from(title, description, callback, isChecked, null)
        }

        @JvmStatic
        fun from(title: CharSequence?, callback: OptionCallback?, isChecked: Boolean, data: Any?): OptionItem {
            return from(title, null, callback, isChecked, data)
        }

        @JvmStatic
        fun from(title: CharSequence?, description: CharSequence?, callback: OptionCallback?, isChecked: Boolean, data: Any?): OptionItem {
            val uiOptionItem = UiOptionItem()
            uiOptionItem.mTitle = title
            uiOptionItem.mDescription = description
            uiOptionItem.mIsSelected = isChecked
            uiOptionItem.mCallback = callback
            uiOptionItem.mData = data

            return uiOptionItem
        }

        @JvmStatic
        fun from(title: CharSequence?, chatReceiver: ChatReceiver?): OptionItem {
            val uiOptionItem = UiOptionItem()
            uiOptionItem.mTitle = title
            uiOptionItem.mChatReceiver = chatReceiver

            return uiOptionItem
        }

        @JvmStatic
        fun from(title: CharSequence?, commentsReceiver: CommentsReceiver?): OptionItem {
            val uiOptionItem = UiOptionItem()
            uiOptionItem.mTitle = title
            uiOptionItem.mCommentsReceiver = commentsReceiver

            return uiOptionItem
        }

        @JvmStatic
        fun toFormat(option: OptionItem?): FormatItem? {
            return if (option is UiOptionItem) option.mFormat else null
        }
    }
}
