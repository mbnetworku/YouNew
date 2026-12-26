package com.liskovsoft.smartyoutubetv2.common.app.models.errors

interface ErrorFragmentData {
    fun onAction()
    val message: String?
    val actionText: String?

    /** YouNew: what a second button does. */
    fun onSecondAction() {
        // NOP
    }

    /** YouNew: the text of a second button, or null for one button only. */
    val secondActionText: String?
        get() = null
}
