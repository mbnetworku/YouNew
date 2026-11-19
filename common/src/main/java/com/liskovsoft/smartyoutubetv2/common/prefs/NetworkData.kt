package com.liskovsoft.smartyoutubetv2.common.prefs

import android.content.Context
import android.os.Build.VERSION
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataSaverBase

open class NetworkData private constructor(context: Context) : DataSaverBase(context, true) {
    open fun isConscryptEnabled(): Boolean {
        // Android 4.x: no TLS 1.2 by default, no GCM/SHA-2 suites -> GitHub rejects the handshake
        // (breaks "Check for updates"). Other hosts work fine. Not needed on Android 5.0+.
        return getBoolean(0, VERSION.SDK_INT < 21)
    }

    open fun setConscryptEnabled(enable: Boolean) {
        setBoolean(0, enable)
    }

    companion object {
        private var sInstance: NetworkData? = null

        @JvmStatic
        fun instance(context: Context?): NetworkData {
            var instance = sInstance
            if (instance == null) {
                instance = NetworkData(context!!)
                sInstance = instance
            }

            return instance
        }
    }
}
