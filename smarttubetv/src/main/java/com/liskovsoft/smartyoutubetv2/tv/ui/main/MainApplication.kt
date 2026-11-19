package com.liskovsoft.smartyoutubetv2.tv.ui.main

import android.os.Build.VERSION
import androidx.multidex.MultiDexApplication
import androidx.work.Configuration
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView
import com.liskovsoft.smartyoutubetv2.common.app.views.SplashView
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView
import com.liskovsoft.smartyoutubetv2.common.prefs.NetworkData
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData
import com.liskovsoft.smartyoutubetv2.tv.ui.adddevice.AddDeviceActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads.ChannelUploadsActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivityOpaque
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.signin.SignInActivity
import com.liskovsoft.smartyoutubetv2.tv.ui.webbrowser.WebBrowserActivity
import org.conscrypt.Conscrypt
import java.security.Provider
import java.security.Security

open class MainApplication : MultiDexApplication(), Configuration.Provider { // fix: Didn't find class "com.google.firebase.provider.FirebaseInitProvider"
    override fun onCreate() {
        super.onCreate()

        // ByeByeDPI fix
        // https://android-review.googlesource.com/c/platform/external/conscrypt/+/89408/
        // NOTE: Android 10+ (API 29+) uses system Conscrypt TLS; custom Security providers are unnecessary
        // NOTE: May cause 'Unexpected playback error null'
        //if (Build.VERSION.SDK_INT < 29 && Conscrypt.isAvailable()) {
        //    Security.insertProviderAt(Conscrypt.newProvider(), 1);
        //}

        // Important: Initialize the native Conscrypt provider BEFORE reading any configs/SharedPreferences.
        // Otherwise, early disk I/O shifts the ClassLoader on some Android TV devices, causing silent JNI linking errors.
        var conscryptProvider: Provider? = null
        try {
            conscryptProvider = Conscrypt.newProvider()
        } catch (e: Throwable) {
            // UnsatisfiedLinkError
        }

        if (conscryptProvider != null && NetworkData.instance(this).isConscryptEnabled()) {
            try {
                Security.insertProviderAt(conscryptProvider, 1)
            } catch (e: Throwable) {
                // UnsatisfiedLinkError
            }
        }

        setupGlobalExceptionHandler()
        setupViewManager()
    }

    /**
     * Lazy WorkManager init (auto-init is removed in the manifest).<br/>
     * Fix: 'IllegalStateException: Cannot initialize WorkManager in direct boot mode' thrown at process start on some Android 9 devices.
     * With the lazy init the exception is thrown from WorkManager.getInstance() where it's caught by SafeWorkManager.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    private fun setupViewManager() {
        val viewManager = ViewManager.instance(this)

        val dialogClass = getDialogClass()

        viewManager.setRoot(BrowseActivity::class.java)
        viewManager.register(SplashView::class.java, SplashActivity::class.java) // no parent, because it's root activity
        viewManager.register(BrowseView::class.java, BrowseActivity::class.java) // no parent, because it's root activity
        viewManager.register(PlaybackView::class.java, PlaybackActivity::class.java, BrowseActivity::class.java)
        viewManager.register(AppDialogView::class.java, dialogClass, BrowseActivity::class.java)
        viewManager.register(SearchView::class.java, SearchTagsActivity::class.java, BrowseActivity::class.java)
        viewManager.register(SignInView::class.java, SignInActivity::class.java, BrowseActivity::class.java)
        viewManager.register(AddDeviceView::class.java, AddDeviceActivity::class.java, BrowseActivity::class.java)
        viewManager.register(ChannelView::class.java, ChannelActivity::class.java, BrowseActivity::class.java)
        viewManager.register(ChannelUploadsView::class.java, ChannelUploadsActivity::class.java, BrowseActivity::class.java)
        viewManager.register(WebBrowserView::class.java, WebBrowserActivity::class.java, BrowseActivity::class.java)
    }

    private fun setupGlobalExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler() ?: return

        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            if (shouldIgnore(e)) {
                MessageHelpers.showLongMessage(this, e.message)
                return@setDefaultUncaughtExceptionHandler
            }

            applyCrashFixes(e)
            //e = wrapWithAdditionalInfo(e);

            defaultHandler.uncaughtException(t, e)
        }
    }

    private fun shouldIgnore(e: Throwable): Boolean {
        // IllegalStateException: Not allowed to start service Intent { act=android.service.voice.VoiceInteractionService
        // cmp=com.google.android.katniss/.search.serviceapi.KatnissVoiceInteractionService (has extras) }:
        // app is in background uid UidRecord{40e7240 u0a19 CEM idle change:cached procs:1 seq(0,0,0)}

        // java.lang.NoSuchMethodError: No interface method addListener(Ljava/lang/Runnable;Ljava/util/concurrent/Executor;)V
        // in class Lcom/google/common/util/concurrent/ListenableFuture; or its super classes
        // (declaration of 'com.google.common.util.concurrent.ListenableFuture' appears in /system/framework/libsetting.jar)

        // org.chromium.base.JniAndroid$UncaughtExceptionException
        // 1) Caused by java.lang.InterruptedException
        // 2) Caused by java.lang.SecurityException: The calling process has already registered an InputDevicesChangedListener.

        // IllegalArgumentException: Missing android.support.FILE_PROVIDER_PATHS meta-data (Shield Android TV 95%, MiTV-AFKR0 5%)

        // RuntimeException: Error receiving broadcast Intent { act=android.hardware.usb.action.USB_DEVICE_ATTACHED flg=0x10 }
        // Caused by NullPointerException: Attempt to invoke virtual method 'int android.hardware.usb.UsbDevice.getInterfaceCount()' on a null object reference

        return Helpers.containsAny(e.message,
            "KatnissVoiceInteractionService", "ListenableFuture", "Missing android.support.FILE_PROVIDER_PATHS meta-data",
            "Error receiving broadcast Intent { act=android.hardware.usb.action.USB_DEVICE_ATTACHED flg=0x10 }") ||
            e.javaClass.name.startsWith("org.chromium")
    }

    private fun wrapWithAdditionalInfo(e: Throwable): Throwable {
        if (Helpers.equalsAny(e.message,
                "parameter must be a descendant of this view",
                "Attempt to invoke virtual method 'android.view.ViewGroup\$LayoutParams android.view.View.getLayoutParams()' on a null object reference")) {
            val view = ViewManager.instance(applicationContext).topView
            var section: BrowseSection? = null

            if (view == BrowseView::class.java) {
                section = BrowsePresenter.instance(applicationContext).currentSection
            }

            return RuntimeException("A crash in the view " + view?.simpleName + ", section id " + (section?.id ?: "-1"), e)
        }
        return e
    }

    private fun applyCrashFixes(e: Throwable) {
        if (e is OutOfMemoryError || e.cause is OutOfMemoryError) {
            val view = ViewManager.instance(applicationContext).topView
            if (view == PlaybackView::class.java) {
                val tweaksData = PlayerTweaksData.instance(applicationContext)
                val playerData = PlayerData.instance(applicationContext)
                val playerDataSource = tweaksData.playerDataSource
                val videoBufferType = playerData.videoBufferType
                if (playerDataSource == PlayerTweaksData.PLAYER_DATA_SOURCE_OKHTTP) {
                    tweaksData.playerDataSource = PlayerTweaksData.PLAYER_DATA_SOURCE_DEFAULT
                    tweaksData.persistNow()
                } else if (videoBufferType == PlayerConstants.BUFFER_HIGH || videoBufferType == PlayerConstants.BUFFER_HIGHEST) {
                    playerData.videoBufferType = PlayerConstants.BUFFER_MEDIUM
                    playerData.persistNow()
                }
            }
        }
    }

    companion object {
        init {
            // fix YouTube bandwidth throttling (best - false)???
            // false is better for streams (less buffering)
            System.setProperty("http.keepAlive", "false")
            // fix ipv6 infinite video buffering???
            // Better to remove this fix at all. Users complain about infinite loading.
            //System.setProperty("java.net.preferIPv6Addresses", "true");
            // Another IPv6 fix (no effect)
            // https://stackoverflow.com/questions/1920623/sometimes-httpurlconnection-getinputstream-executes-too-slowly
            //System.setProperty("java.net.preferIPv4Stack" , "true");
        }

        /**
         * Fix for the 'IllegalStateException: Only fullscreen opaque activities can request orientation'
         */
        private fun getDialogClass(): Class<out AppDialogActivity> {
            return if (VERSION.SDK_INT == 26 &&
                Helpers.equalsAny(Helpers.getCrashlyticsDeviceName(),
                    "4S806_Z51S1 (Panasonic)",
                    "5S72Z_G20S (Panasonic)",
                    "9S60Z_ZQ21S (Panasonic)",
                    "Android Smart TV (MStar)",
                    "Xgimi TV (Xgimi Technology Co.,Ltd)"
                )) {
                // The fix: Only fullscreen opaque activities can request orientation
                AppDialogActivityOpaque::class.java
            } else {
                AppDialogActivity::class.java
            }
        }
    }
}
