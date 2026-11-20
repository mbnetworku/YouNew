package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context

/**
 * YouNew: which build of the app this is. The same source makes three kinds of file:
 * the normal (legacy) build, the "modern" build (Android 8+), and the "Fast" test build (own app id, installs next to
 * the others; shrunk code, faster video start, no self-update). The app module sets the bool resources.
 */
object BuildKind {
    @JvmStatic
    fun isModern(context: Context?): Boolean {
        return flag(context, "younew_modern")
    }

    @JvmStatic
    fun isFast(context: Context?): Boolean {
        return flag(context, "younew_fast")
    }

    private fun flag(context: Context?, name: String): Boolean {
        if (context == null) {
            return false
        }

        return try {
            val id = context.resources.getIdentifier(name, "bool", context.packageName)
            id != 0 && context.resources.getBoolean(id)
        } catch (e: Exception) {
            false
        }
    }
}
