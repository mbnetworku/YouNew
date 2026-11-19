package com.liskovsoft.smartyoutubetv2.common.app.models.data

open class SettingsGroup {
    var items: List<SettingsItem>? = null
        private set
    var category: BrowseSection? = null
        private set

    val isEmpty: Boolean
        get() = items.isNullOrEmpty()

    val title: String?
        get() = category!!.title

    companion object {
        @JvmStatic
        fun from(items: List<SettingsItem>?, category: BrowseSection?): SettingsGroup {
            val settingsGroup = SettingsGroup()
            settingsGroup.items = items
            settingsGroup.category = category

            return settingsGroup
        }
    }
}
