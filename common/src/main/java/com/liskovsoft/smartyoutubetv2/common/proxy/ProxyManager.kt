package com.liskovsoft.smartyoutubetv2.common.proxy

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ProxyInfo
import android.os.Build
import android.os.Parcelable
import android.util.ArrayMap
import androidx.annotation.RequiresApi
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.BuildConfig
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs
import java.lang.reflect.InvocationTargetException
import java.net.Authenticator
import java.net.PasswordAuthentication
import java.net.URISyntaxException

/**
 * Manages web proxy settings, to enable web view and http client using web proxy.
 * This implementation is based on the discussion here:
 * https://stackoverflow.com/questions/4488338/webview-android-proxy
 *
 * Note that the implementation uses non-public Android API that subject to
 * uninformed change in the future.
 *
 * DONE: Support SOCKS proxy
 * TODO: Support API level 14 ~ 18
 * TODO: Support exclusion list (?)
 * TODO: Support PAC (Proxy Auto-Configuration)
 */
open class ProxyManager(context: Context) {
    private val mContext: Context = context.applicationContext
    private val mPrefs: AppPrefs = AppPrefs.instance(mContext)
    private var mProxy: Proxy? = null
    private var mEnabled = false

    init {
        loadProxyInfoFromPrefs()
    }

    /**
     * Get the string representation of current proxy settings.
     * @return String representation of current proxy settings.
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    open fun getProxyUriString(): String {
        val proxy = mProxy
        return if (proxy == null || proxy.type() == Proxy.Type.DIRECT) {
            ""
        } else {
            val proxyAddr = proxy.address() as PasswdInetSocketAddress
            var usernameAndPasswd = ""
            if (proxyAddr.getUsername() != null && proxyAddr.getPassword() != null) {
                usernameAndPasswd = proxyAddr.getUsername() + ":" + proxyAddr.getPassword() + "@"
            }
            proxy.type().name.lowercase() + "://" + usernameAndPasswd + proxyAddr.getHostString() + ":" + proxyAddr.getPort()
        }
    }

    /**
     * Check if proxy is enabled in preference settings.
     * This doesn't reflect the status whether the proxy is in use, use
     * [isProxyConfigured] to check if the proxy is effectively configured.
     * @return True if proxy setting is enabled in preference. Otherwise false.
     */
    open fun isProxyEnabled(): Boolean = isProxySupported() && mEnabled

    /**
     * Check if proxy setting is configured and is being used by app.
     * @return Whether the proxy is being used, i.e. system properties are configured according to proxy settings.
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    open fun isProxyConfigured(): Boolean {
        val proxy = mProxy
        if (proxy == null || proxy.type() == Proxy.Type.DIRECT) {
            return System.getProperty("http.proxyHost") == null &&
                    System.getProperty("https.proxyHost") == null &&
                    System.getProperty("socksProxyHost") == null
        }
        val proxyAddr = proxy.address() as PasswdInetSocketAddress
        val proxyHost = proxyAddr.getHostString()
        val proxyPort = proxyAddr.getPort().toString()
        return when (proxy.type()) {
            Proxy.Type.HTTP -> proxyHost == System.getProperty("http.proxyHost") &&
                    proxyPort == System.getProperty("http.proxyPort") &&
                    proxyHost == System.getProperty("https.proxyHost") &&
                    proxyPort == System.getProperty("https.proxyPort")
            Proxy.Type.SOCKS -> proxyHost == System.getProperty("socksProxyHost") &&
                    proxyPort == System.getProperty("socksProxyPort")
            else -> false
        }
    }

    open fun getCurrentProxy(): Proxy? = mProxy

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    open fun getProxyHost(): String? = mProxy?.let { (it.address() as PasswdInetSocketAddress).getHostString() } ?: ""

    open fun getProxyPort(): Int = mProxy?.let { (it.address() as PasswdInetSocketAddress).getPort() } ?: 0

    open fun getProxyType(): Proxy.Type = mProxy?.type() ?: Proxy.Type.DIRECT

    open fun getProxyUsername(): String? {
        val proxy = mProxy ?: return ""
        return (proxy.address() as PasswdInetSocketAddress).getUsername()
    }

    open fun getProxyPassword(): String? {
        val proxy = mProxy ?: return ""
        return (proxy.address() as PasswdInetSocketAddress).getPassword()
    }

    protected open fun loadProxyInfoFromPrefs() {
        try {
            val proxyUriString: String = mPrefs.webProxyUri ?: ""

            Log.d(TAG, "Web Proxy URI from preferences: \"$proxyUriString\"; $mEnabled")
            if (proxyUriString.isEmpty() || proxyUriString.equals(Proxy.Type.DIRECT.name, ignoreCase = true)) {
                mProxy = Proxy.NO_PROXY
            } else {
                val proxyURI = PasswdURI(proxyUriString)
                mProxy = Proxy(Proxy.Type.valueOf(proxyURI.getScheme()!!.uppercase()),
                        PasswdInetSocketAddress.createUnresolved(proxyURI.getHost(), proxyURI.getPort(), proxyURI.getUsername(), proxyURI.getPassword()))
            }

            mEnabled = mPrefs.isWebProxyEnabled
        } catch (e: URISyntaxException) {
            onInvalidPrefs(e)
        } catch (e: IllegalArgumentException) {
            onInvalidPrefs(e)
        } catch (e: NullPointerException) { // no scheme in the uri
            onInvalidPrefs(e)
        }
    }

    private fun onInvalidPrefs(e: Exception) {
        Log.e(TAG, e)
        mProxy = Proxy.NO_PROXY
        mEnabled = false // invalid settings found. disable proxy.
    }

    /**
     * Save proxy settings to preferences.
     * This method only save the settings, it doesn't actually configure the system to use the proxy.
     * Use [configureSystemProxy] to configure system proxy settings.
     *
     * @param proxy Specify new proxy settings, if null, current proxy setting will be saved.
     * @param enable Set proxy enabled/disabled.
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    open fun saveProxyInfoToPrefs(proxy: Proxy?, enable: Boolean) {
        if (proxy != null)
            mProxy = Proxy(proxy.type(), proxy.address())
        mEnabled = enable
        val proxyUriString = getProxyUriString()

        mPrefs.webProxyUri = proxyUriString
        mPrefs.isWebProxyEnabled = mEnabled

        Log.d(TAG, "Saved Web Proxy URI to preferences: $proxyUriString; Enabled: $mEnabled")
    }

    /**
     * Create proxy info object required by [android.net.Proxy.PROXY_CHANGE_ACTION] intent.
     * Before API 21, it is an android.net.ProxyProperties object.
     * Since API 21, it is an [ProxyInfo] object.
     *
     * Note: this may NOT work in future if Android's internal implementation changes.
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    @Throws(ClassNotFoundException::class, NoSuchMethodException::class, IllegalAccessException::class,
            InvocationTargetException::class, InstantiationException::class)
    protected open fun createProxyChangeInfo(proxyAddr: PasswdInetSocketAddress?): Any? {
        return if (Build.VERSION.SDK_INT < 21) {
            // https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-4.4.4_r2.0.1/core/java/android/net/ProxyProperties.java#65
            @SuppressLint("PrivateApi") val proxyPropClazz = Class.forName("android.net.ProxyProperties")
            val proxyPropCtor = proxyPropClazz.getDeclaredConstructor(String::class.java, String::class.java, Array<String>::class.java)
            proxyPropCtor.newInstance(proxyAddr!!.getHostString(), proxyAddr.getPort().toString(), null)
        } else {
            ProxyInfo.buildDirectProxy(proxyAddr!!.getHostString(), proxyAddr.getPort())
        }
    }

    /**
     * Configure web proxy for the app.
     *
     * The implementation is based on:
     * [this StackOverflow discussion](https://stackoverflow.com/questions/4488338/webview-android-proxy).
     *
     * Also refer to Chromium source code of
     * [ProxyChangeListener.java](https://chromium.googlesource.com/chromium/src/net/+/master/android/java/src/org/chromium/net/ProxyChangeListener.java)
     *
     * @return true if proxy is successfully enabled/disabled, otherwise false.
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    @Throws(NoSuchFieldException::class, IllegalAccessException::class, NoSuchMethodException::class,
            InstantiationException::class, InvocationTargetException::class, ClassNotFoundException::class)
    private fun setWebProxyAPI19Plus(): Boolean {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT < 19) {
            throw AssertionError("API level must >= 19")
        }
        val currentProxy = mProxy
        val proxy: Proxy = if (isProxyEnabled() && currentProxy != null) currentProxy else Proxy.NO_PROXY
        val appContext = mContext.applicationContext
        val proxyAddr = proxy.address() as PasswdInetSocketAddress?
        val username = proxyAddr?.getUsername()
        val password = proxyAddr?.getPassword()

        if (username != null && password != null) {
            Authenticator.setDefault(object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(username, password.toCharArray())
                }
            })
        }

        when (proxy.type()) {
            Proxy.Type.HTTP -> {
                System.setProperty("http.proxyHost", proxyAddr!!.getHostString()!!)
                System.setProperty("http.proxyPort", proxyAddr.getPort().toString())
                System.setProperty("https.proxyHost", proxyAddr.getHostString()!!)
                System.setProperty("https.proxyPort", proxyAddr.getPort().toString())
                System.clearProperty("socksProxyHost")
                System.clearProperty("socksProxyPort")

                if (username != null && password != null) {
                    System.setProperty("http.proxyUser", username)
                    System.setProperty("http.proxyPassword", password)
                    System.setProperty("https.proxyUser", username)
                    System.setProperty("https.proxyPassword", password)
                } else {
                    System.clearProperty("http.proxyUser")
                    System.clearProperty("http.proxyPassword")
                    System.clearProperty("https.proxyUser")
                    System.clearProperty("https.proxyPassword")
                }
                System.clearProperty("socksProxyUser")
                System.clearProperty("socksProxyPassword")
            }
            Proxy.Type.SOCKS -> {
                System.setProperty("socksProxyHost", proxyAddr!!.getHostString()!!)
                System.setProperty("socksProxyPort", proxyAddr.getPort().toString())
                System.clearProperty("http.proxyHost")
                System.clearProperty("http.proxyPort")
                System.clearProperty("https.proxyHost")
                System.clearProperty("https.proxyPort")

                if (username != null && password != null) {
                    System.setProperty("socksProxyUser", username)
                    System.setProperty("socksProxyPassword", password)
                } else {
                    System.clearProperty("socksProxyUser")
                    System.clearProperty("socksProxyPassword")
                }
                System.clearProperty("http.proxyUser")
                System.clearProperty("http.proxyPassword")
                System.clearProperty("https.proxyUser")
                System.clearProperty("https.proxyPassword")
            }
            Proxy.Type.DIRECT -> {
                System.clearProperty("socksProxyHost")
                System.clearProperty("socksProxyPort")
                System.clearProperty("http.proxyHost")
                System.clearProperty("http.proxyPort")
                System.clearProperty("https.proxyHost")
                System.clearProperty("https.proxyPort")

                System.clearProperty("socksProxyUser")
                System.clearProperty("socksProxyPassword")
                System.clearProperty("http.proxyUser")
                System.clearProperty("http.proxyPassword")
                System.clearProperty("https.proxyUser")
                System.clearProperty("https.proxyPassword")
            }
            else -> {}
        }
        val loadedApkField = appContext.javaClass.getField("mLoadedApk")
        loadedApkField.isAccessible = true
        val loadedApk = loadedApkField.get(appContext)
        @SuppressLint("PrivateApi") val loadedApkCls = Class.forName("android.app.LoadedApk")
        val receiversField = loadedApkCls.getDeclaredField("mReceivers")
        receiversField.isAccessible = true
        val receivers = receiversField.get(loadedApk) as ArrayMap<*, *>
        for (receiverMap in receivers.values) {
            for (rec in (receiverMap as ArrayMap<*, *>).keys) {
                val clazz = rec!!.javaClass
                if (clazz.name.contains("ProxyChangeListener")) {
                    val onReceiveMethod = clazz.getDeclaredMethod("onReceive", Context::class.java, Intent::class.java)
                    val intent = Intent(android.net.Proxy.PROXY_CHANGE_ACTION)
                    val proxyInfo = createProxyChangeInfo(proxyAddr)
                    intent.putExtra("android.intent.extra.PROXY_INFO", proxyInfo as Parcelable?)
                    onReceiveMethod.invoke(rec, appContext, intent)
                }
            }
        }
        Log.d(TAG, "Web Proxy set to: " + getProxyUriString())
        return true
    }

    open fun configureSystemProxy(): Boolean {
        try {
            if (isProxySupported()) {
                return setWebProxyAPI19Plus()
            }
        } catch (e: Exception) {
            Log.e(TAG, e)
        }

        return false
    }

    open fun isProxySupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT

    companion object {
        @JvmField
        val TAG: String = ProxyManager::class.java.simpleName
    }
}
