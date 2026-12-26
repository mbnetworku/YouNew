package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** YouNew: is the device online? And the way to its Wi-Fi settings. */
object InternetStatus {
    private const val WATCH_EVERY_MS = 2_000L
    private const val WATCH_LONGEST_MS = 30_000L
    private const val SOON_AGAIN_MS = 15_000L
    private const val TEST_HOST = "www.youtube.com"
    private const val CONNECT_MS = 4_000

    /** No Wi-Fi and no cable at all. */
    @JvmStatic
    fun isMissing(context: Context?): Boolean {
        val manager = manager(context) ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= 23) {
                val network = manager.activeNetwork
                val abilities = if (network != null) manager.getNetworkCapabilities(network) else null
                abilities == null || !abilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } else {
                @Suppress("DEPRECATION")
                manager.activeNetworkInfo?.isConnected != true
            }
        } catch (e: RuntimeException) { // some boxes answer with an error: don't guess
            false
        }
    }

    /** Connected, and Android itself has reached the internet (Android 5 can only tell the first). */
    @JvmStatic
    fun isOnline(context: Context?): Boolean {
        if (isMissing(context)) {
            return false
        }
        val manager = manager(context)
        return try {
            Build.VERSION.SDK_INT < 23 || manager == null ||
                    manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        } catch (e: RuntimeException) {
            true
        }
    }

    /** Did this fail because the device is not online? An answer of the server, such as "forbidden", is another matter. */
    @JvmStatic
    fun isOffline(context: Context?, error: Throwable?): Boolean {
        if (isMissing(context)) {
            return true
        }

        // Wi-Fi is there, but nothing comes through it
        return !isOnline(context) && causes(error).any {
            it is UnknownHostException || it is SocketException || it is SocketTimeoutException || it is SSLException ||
                    it.message?.contains("result is null") == true || it.message?.contains("net::ERR_") == true
        }
    }

    /** The same, but also when no address could be found: Android needs a while to notice that the internet is gone. */
    @JvmStatic
    fun isLikelyOffline(context: Context?, error: Throwable?): Boolean =
        isOffline(context, error) || causes(error).any { it is UnknownHostException }

    /** The error and what caused it. */
    private fun causes(error: Throwable?): List<Throwable> = generateSequence(error) { it.cause }.take(10).toList()

    /** Opens Android's Wi-Fi page, or the nearest page the device has. */
    @JvmStatic
    fun openSettings(context: Context?) {
        for (page in arrayOf(Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS)) {
            try {
                context?.startActivity(Intent(page))
                return
            } catch (e: ActivityNotFoundException) {
                e.printStackTrace() // try the next one
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }

    /** Android's network service, or null when there is none. */
    private fun manager(context: Context?): ConnectivityManager? =
        context?.applicationContext?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    /**
     * Looks every two seconds whether the device is online again, and calls [onBack] once. Android alone can't tell: it needs
     * minutes to notice that the internet is gone. So YouTube has to answer, too.
     */
    class Watch(private val onBack: Runnable) {
        private var mContext: Context? = null
        private var mTurn = 0 // an answer that comes after stop() is not used
        private var mWaitMs = WATCH_EVERY_MS
        private var mLastBackMs = 0L
        private val mLook = Runnable { look() }

        /** Starts looking. If loading failed again right after the last call of [onBack], it waits longer each time. */
        fun start(context: Context?) {
            stop()
            if (context != null) {
                mContext = context.applicationContext
                val isSoon = mLastBackMs > 0 && SystemClock.elapsedRealtime() - mLastBackMs < SOON_AGAIN_MS + mWaitMs
                mWaitMs = if (isSoon) minOf(mWaitMs * 2, WATCH_LONGEST_MS) else WATCH_EVERY_MS
                Utils.postDelayed(mLook, mWaitMs)
            }
        }

        /** Looks again in two seconds: the page was not in front this time. */
        fun again() {
            Utils.postDelayed(mLook, WATCH_EVERY_MS)
        }

        /** Stops looking. */
        fun stop() {
            mTurn++
            Utils.removeCallbacks(mLook)
        }

        /** One look. YouTube is called beside the screen's own work, because that can take a while. */
        private fun look() {
            if (isMissing(mContext)) {
                Utils.postDelayed(mLook, WATCH_EVERY_MS)
                return
            }

            val turn = mTurn
            Thread {
                val isReached = canReachYouTube()
                Utils.post {
                    if (turn == mTurn) {
                        onLooked(isReached)
                    }
                }
            }.start()
        }

        /** Goes on when YouTube has answered, else looks again. */
        private fun onLooked(isReached: Boolean) {
            if (isReached) {
                mLastBackMs = SystemClock.elapsedRealtime()
                onBack.run()
            } else {
                Utils.postDelayed(mLook, WATCH_EVERY_MS)
            }
        }

        /** Does YouTube answer? The device remembers its address for a while, so finding that alone proves nothing. */
        private fun canReachYouTube(): Boolean =
            try {
                Socket().use { it.connect(InetSocketAddress(TEST_HOST, 443), CONNECT_MS) }
                true
            } catch (e: IOException) {
                false
            } catch (e: SecurityException) { // some devices: no permission without a network
                false
            }
    }
}
