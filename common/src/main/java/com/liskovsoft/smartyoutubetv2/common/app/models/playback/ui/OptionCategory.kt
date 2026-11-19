package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui

import java.util.Collections

class OptionCategory private constructor(
    @JvmField val title: CharSequence?,
    @JvmField val options: List<OptionItem>?,
    @JvmField val type: Int,
    @JvmField val id: Int
) {
    private constructor(title: CharSequence?, options: List<OptionItem>?, type: Int) : this(title, options, type, -1)

    companion object {
        const val TYPE_RADIO_LIST = 0
        const val TYPE_CHECKBOX_LIST = 1
        const val TYPE_SINGLE_SWITCH = 2
        const val TYPE_SINGLE_BUTTON = 3
        const val TYPE_STRING_LIST = 4
        const val TYPE_LONG_TEXT = 5
        const val TYPE_CHAT = 6
        const val TYPE_COMMENTS = 7

        // Java callers may pass a null item, as before
        @Suppress("UNCHECKED_CAST")
        private fun nonNullItems(items: List<OptionItem?>): List<OptionItem> = items as List<OptionItem>

        private fun single(item: OptionItem?): List<OptionItem> = nonNullItems(Collections.singletonList(item))

        @JvmStatic
        fun radioList(title: CharSequence?, items: List<OptionItem>?): OptionCategory {
            return OptionCategory(title, items, TYPE_RADIO_LIST)
        }

        @JvmStatic
        fun checkedList(title: CharSequence?, items: List<OptionItem>?): OptionCategory {
            return OptionCategory(title, items, TYPE_CHECKBOX_LIST)
        }

        @JvmStatic
        fun stringList(title: CharSequence?, items: List<OptionItem>?): OptionCategory {
            return OptionCategory(title, items, TYPE_STRING_LIST)
        }

        @JvmStatic
        fun longText(title: CharSequence?, item: OptionItem?): OptionCategory {
            return OptionCategory(title, single(item), TYPE_LONG_TEXT)
        }

        @JvmStatic
        fun chat(title: CharSequence?, item: OptionItem?): OptionCategory {
            return OptionCategory(title, single(item), TYPE_CHAT)
        }

        @JvmStatic
        fun comments(title: CharSequence?, item: OptionItem?): OptionCategory {
            return OptionCategory(title, single(item), TYPE_COMMENTS)
        }

        @JvmStatic
        fun singleSwitch(item: OptionItem?): OptionCategory {
            val items = ArrayList<OptionItem?>()
            items.add(item)
            return OptionCategory(null, nonNullItems(items), TYPE_SINGLE_SWITCH)
        }

        @JvmStatic
        fun singleButton(item: OptionItem?): OptionCategory {
            val items = ArrayList<OptionItem?>()
            items.add(item)
            return OptionCategory(null, nonNullItems(items), TYPE_SINGLE_BUTTON)
        }

        @JvmStatic
        fun from(id: Int, type: Int, title: CharSequence?, options: List<OptionItem>?): OptionCategory {
            return OptionCategory(title, options, type, id)
        }

        @JvmStatic
        fun from(id: Int, type: Int, title: CharSequence?, option: OptionItem?): OptionCategory {
            return OptionCategory(title, single(option), type, id)
        }
    }
}
