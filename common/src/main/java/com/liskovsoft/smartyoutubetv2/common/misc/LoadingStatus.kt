package com.liskovsoft.smartyoutubetv2.common.misc

/**
 * YouNew: a short line the loading picture shows under its ring (for example "Trying again... (2 of 8)").
 * When nothing is set, the picture shows its own "Loading..." text, which changes to a slow-connection hint when
 * the wait gets long. Whoever sets a line must clear it when the wait is over.
 */
object LoadingStatus {
    @Volatile
    private var sText: String? = null

    @JvmStatic
    fun set(text: String?) {
        sText = text
    }

    @JvmStatic
    fun clear() {
        sText = null
    }

    @JvmStatic
    fun get(): String? {
        return sText
    }
}
