package com.liskovsoft.smartyoutubetv2.common.app.models.data

open class SettingsItem @JvmOverloads constructor(
        @JvmField val title: String?,
        @JvmField val onClick: Runnable?,
        @JvmField var imageResId: Int = -1)
