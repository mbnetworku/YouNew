package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs

import android.content.Context
import android.text.TextUtils
import androidx.preference.DialogPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreference
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.ChatPreference
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.CommentsPreference
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.StringListPreference

open class AppPreferenceManager @JvmOverloads constructor(
    private val context: Context,
    private val onChange: Runnable? = null
) {
    class ListPreferenceData(
        @JvmField val entries: Array<CharSequence>,
        @JvmField val values: Array<CharSequence>,
        @JvmField val defaultValue: String?,
        @JvmField val defaultValues: Set<String>
    )

    fun createPreference(category: OptionCategory): Preference? {
        return when (category.type) {
            OptionCategory.TYPE_CHECKBOX_LIST -> createCheckedListPreference(category)
            OptionCategory.TYPE_RADIO_LIST -> createRadioListPreference(category)
            OptionCategory.TYPE_STRING_LIST -> createStringListPreference(category)
            OptionCategory.TYPE_SINGLE_SWITCH -> createSwitchPreference(category)
            OptionCategory.TYPE_SINGLE_BUTTON -> createButtonPreference(category)
            OptionCategory.TYPE_LONG_TEXT -> createLongTextPreference(category)
            OptionCategory.TYPE_CHAT -> createChatPreference(category)
            OptionCategory.TYPE_COMMENTS -> createCommentsPreference(category)
            else -> throw IllegalStateException("Can't find matched preference for type: " + category.type)
        }
    }

    private fun createStringListPreference(category: OptionCategory): Preference {
        val pref = StringListPreference(context)

        initMultiSelectListPreference(category, pref)

        return pref
    }

    private fun createLongTextPreference(category: OptionCategory): Preference {
        val pref = StringListPreference(context)

        pref.dialogMessage = category.items[0].title

        initMultiSelectListPreference(category, pref)

        return pref
    }

    private fun createChatPreference(category: OptionCategory): Preference {
        val pref = ChatPreference(context)

        pref.chatReceiver = category.items[0].chatReceiver

        initDialogPreference(category, pref)

        return pref
    }

    private fun createCommentsPreference(category: OptionCategory): Preference {
        val pref = CommentsPreference(context)

        pref.commentsReceiver = category.items[0].commentsReceiver

        initDialogPreference(category, pref)

        return pref
    }

    fun createButtonPreference(category: OptionCategory): Preference? {
        if (category.items.size != 1) {
            return null
        }

        val item = category.items[0]
        val preference = Preference(context)
        preference.isPersistent = false
        preference.title = item.title
        preference.setOnPreferenceClickListener {
            item.onSelect(true)
            true
        }

        return preference
    }

    fun createSwitchPreference(category: OptionCategory): Preference? {
        if (category.items.size != 1) {
            return null
        }

        val item = category.items[0]
        val preference: Preference = SwitchPreference(context)
        preference.isPersistent = false
        preference.title = item.title
        preference.setDefaultValue(item.isSelected)
        preference.setOnPreferenceChangeListener { _, newValue ->
            item.onSelect(newValue as Boolean)
            true
        }

        return preference
    }

    fun createRadioListPreference(category: OptionCategory): Preference {
        val pref = ListPreference(context)

        initSingleSelectListPreference(category, pref)

        return pref
    }

    fun createCheckedListPreference(category: OptionCategory): Preference {
        val pref = MultiSelectListPreference(context)

        initMultiSelectListPreference(category, pref)

        return pref
    }

    private fun initSingleSelectListPreference(category: OptionCategory, pref: ListPreference) {
        initDialogPreference(category, pref)

        val prefData = createListPreferenceData(category.items)

        pref.entries = prefData.entries
        pref.entryValues = prefData.values
        pref.value = prefData.defaultValue

        pref.setOnPreferenceChangeListener { _, newValue ->
            for (optionItem in category.items) {
                if (newValue == optionItem.toString()) {
                    optionItem.onSelect(true)
                    break
                }
            }

            true
        }
    }

    private fun initMultiSelectListPreference(category: OptionCategory, pref: MultiSelectListPreference) {
        initDialogPreference(category, pref)

        val prefData = createListPreferenceData(category.items)

        pref.entries = prefData.entries
        pref.entryValues = prefData.values
        pref.values = prefData.defaultValues

        pref.setOnPreferenceChangeListener { _, newValue -> onMultiSelectChange(category, newValue) }
    }

    private fun onMultiSelectChange(category: OptionCategory, newValue: Any?): Boolean {
        if (newValue !is Set<*>) {
            return false
        }

        // All checked items. That don't means that this items is pressed recently.
        for (item in category.items) {
            val isSelected = newValue.any { it == item.toString() }

            if (item.isSelected != isSelected) {
                if (isSelected) {
                    item.required?.forEach { requiredItem ->
                        if (!requiredItem.isSelected) {
                            MessageHelpers.showMessage(context, context.getString(R.string.require_checked, requiredItem.title))
                        }
                    }

                    val radioItems = item.radio

                    if (radioItems != null) {
                        for (radioItem in radioItems) {
                            radioItem.onSelect(false)
                        }

                        onChange?.run()
                    }
                }

                item.onSelect(isSelected)

                return true
            }
        }

        return false
    }

    fun createListPreferenceData(items: List<OptionItem>): ListPreferenceData {
        val titles = arrayOfNulls<CharSequence>(items.size)
        val hashes = arrayOfNulls<CharSequence>(items.size)
        var defaultValue: String? = null
        val defaultValues: MutableSet<String> = HashSet() // used in multi set lists

        for ((i, optionItem) in items.withIndex()) {
            var title: CharSequence? = optionItem.title
            val value = optionItem.toString()

            // Note, multi lists don't have individual (per item) descriptions. So, append description to title.
            if (optionItem.description != null) {
                title = TextUtils.concat(title, "\n", Utils.italic(optionItem.description))
            }

            titles[i] = title
            hashes[i] = value

            if (optionItem.isSelected) {
                defaultValue = value
                defaultValues.add(value)
            }
        }

        @Suppress("UNCHECKED_CAST")
        return ListPreferenceData(titles as Array<CharSequence>, hashes as Array<CharSequence>, defaultValue, defaultValues)
    }

    private fun initDialogPreference(category: OptionCategory, pref: DialogPreference) {
        pref.isPersistent = false
        pref.title = category.title
        pref.dialogTitle = category.title
        pref.key = category.toString()
    }

    // Every caller checks that the options are there first
    private val OptionCategory.items: List<OptionItem>
        get() = options!!
}
