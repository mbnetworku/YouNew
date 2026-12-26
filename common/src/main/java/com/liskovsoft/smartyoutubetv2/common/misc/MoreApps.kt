package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.okhttp.OldAndroidTrust
import com.liskovsoft.smartyoutubetv2.common.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

/**
 * YouNew: Settings > More apps, the other free apps by the same maker.
 *
 * Nothing is downloaded by itself: the user presses an app, its newest file comes from that app's public GitHub page,
 * the file's name and signing certificate are checked, and Android's own installer asks before anything is installed.
 *
 * The state is read and changed on the main thread only; the network work runs on a thread of its own.
 */
object MoreApps {
    private const val TAG = "MoreApps"
    private const val OWNER = "https://github.com/mbnetworku/"
    private const val HOME_APP = "com.mb.appletvlauncher"
    private const val AIRPLAY_APP = "com.mb.airplayreceiver"
    private const val HOME_CERT = "af66ad5a3d3efe4f1d5d34395295569be49ff049ef2b89d3bf006935b9db3318"
    private const val TIMEOUT_MS = 15_000
    private const val CHECK_EVERY_MS = 5L * 60 * 1000
    private const val CANCEL_AFTER_MS = 800L // a double press must not start and stop a download at once

    /**
     * One app of the list.
     * [cert] is the SHA-256 of the certificate its public files are signed with, [file] names the file for this device.
     */
    class App(
        val pkg: String, val name: String, val about: Int, val icon: Int, val repo: String,
        val minSdk: Int, val minAndroid: String, val cert: String, val file: () -> String
    )

    /** What pressing an app does now. */
    enum class State { GET, UPDATE, OPEN, LOADING, INSTALLING, TOO_OLD, PART_OF_HOME }

    /** Told on the main thread when a row should show something new. */
    fun interface Listener {
        fun onMoreAppsChanged()
    }

    val ALL: List<App> = listOf(
        App("com.mbclone.tvfilemanager", "File Manager Plus", R.string.younew_apps_files, R.drawable.younew_app_files,
            "FileManagerPlus", 21, "5.0", "e10b89209f1c2271701dc03053597c35d7101502b43f201a780dd9ae437bca81") { "MBFileManagerTV.apk" },
        App("com.musicplayer.lite", "Music Player", R.string.younew_apps_music, R.drawable.younew_app_music,
            "MusicPlayer", 26, "8.0", "d7313d2baf2716058ee5da85b7adaab8d7313f65343e80ab127e612ca9fb9157") { "MusicPlayer.apk" },
        App(HOME_APP, "Apple TV Home", R.string.younew_apps_home, R.drawable.younew_app_home,
            "Apple-TV-launcher", 21, "5.0", HOME_CERT) { if (Build.VERSION.SDK_INT >= 29) "AppleTVHome.apk" else "AppleTVHome-Legacy.apk" },
        App(AIRPLAY_APP, "AirPlay TV", R.string.younew_apps_airplay, R.drawable.younew_app_airplay,
            "Apple-TV-launcher", 21, "5.0", HOME_CERT) { "AirPlayTV.apk" }
    )

    private val handler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<Listener>()
    private val latest = ConcurrentHashMap<String, String>() // newest public version of each app, see refresh()

    // The one download that can run at a time
    private var loading: App? = null
    private var installing = false
    private var percent = -1 // -1: size unknown
    private var startedAt = 0L
    private var cancel = AtomicBoolean()
    private var checkedAt = 0L

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    /** Tells the rows to show the current state. */
    private fun changed() {
        listeners.forEach { it.onMoreAppsChanged() }
    }

    /** The window has the focus again: Android's installer was closed, with or without installing. */
    fun onBack() {
        if (installing) {
            installing = false
            loading = null
        }
        changed()
    }

    // ------------------------------------------------------------------ what a row shows

    /** What pressing this app does now. */
    fun state(context: Context, app: App): State {
        if (loading === app) {
            return if (installing) State.INSTALLING else State.LOADING
        }

        val have = installedVersion(context, app)
        if (have == null) {
            return when {
                Build.VERSION.SDK_INT < app.minSdk -> State.TOO_OLD
                // The home screen app has AirPlay inside; two receivers on one TV would show up twice on the phone
                app.pkg == AIRPLAY_APP && installedVersion(context, HOME_APP) != null -> State.PART_OF_HOME
                else -> State.GET
            }
        }

        val newest = latest[app.pkg]
        return if (newest != null && AppUpdater.compareVersions(newest, have) > 0 && hasPublicKey(context, app)) State.UPDATE else State.OPEN
    }

    /** The short text at the end of a row. */
    fun action(context: Context, app: App): String = when (state(context, app)) {
        State.GET -> context.getString(R.string.younew_apps_download)
        State.UPDATE -> context.getString(R.string.younew_apps_update)
        State.OPEN -> context.getString(R.string.younew_apps_have)
        State.LOADING -> if (percent >= 0) "$percent%" else "…"
        State.INSTALLING -> "…"
        State.TOO_OLD -> context.getString(R.string.younew_apps_needs, app.minAndroid)
        State.PART_OF_HOME -> context.getString(R.string.younew_apps_part_of_home)
    }

    /** The small text under the name: what the app does, or what is happening with it now. */
    fun line(context: Context, app: App): String = when (state(context, app)) {
        State.LOADING -> context.getString(R.string.younew_apps_loading)
        State.INSTALLING -> context.getString(R.string.younew_apps_installing)
        State.UPDATE -> context.getString(R.string.younew_apps_new_version, latest[app.pkg], installedVersion(context, app))
        else -> context.getString(app.about)
    }

    /** Version of the installed app without endings like "-legacy", or null when it is not installed. */
    private fun installedVersion(context: Context, app: App): String? = installedVersion(context, app.pkg)

    private fun installedVersion(context: Context, pkg: String): String? = try {
        (context.packageManager.getPackageInfo(pkg, 0).versionName ?: "").substringBefore('-')
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** SHA-256 of the certificate that signed a package, in small hex letters. */
    @Suppress("DEPRECATION")
    private fun certOf(info: PackageInfo?): String? {
        val signature = info?.signatures?.firstOrNull() ?: return null
        return MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    /** False for a private test copy: Android would refuse the public file over it, so no update is offered. */
    @Suppress("DEPRECATION", "PackageManagerGetSignatures")
    private fun hasPublicKey(context: Context, app: App): Boolean = try {
        certOf(context.packageManager.getPackageInfo(app.pkg, PackageManager.GET_SIGNATURES)) == app.cert
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    // ------------------------------------------------------------------ newest versions

    /** Looks up the newest public version of the installed apps, in the background. Called when the page opens, asks at most every 5 minutes. */
    fun refresh(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (checkedAt > 0 && now - checkedAt < CHECK_EVERY_MS) {
            return
        }
        checkedAt = now

        val appContext = context.applicationContext
        val installed = ALL.filter { installedVersion(appContext, it) != null }

        Thread({
            var found = false
            for (app in installed) {
                val version = latestVersion(app) ?: continue
                if (latest.put(app.pkg, version) != version) {
                    found = true
                }
            }
            if (found) {
                handler.post { changed() }
            }
        }, "younew-more-apps-check").start()
    }

    /** The "latest" page answers with a redirect to .../releases/tag/v1.2.3: this address holds the version. */
    private fun latestVersion(app: App): String? = try {
        val connection = open("$OWNER${app.repo}/releases/latest")
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = "HEAD"
            connection.getHeaderField("Location")?.substringAfter("/tag/", "")?.trimStart('v', 'V')?.ifBlank { null }
        } finally {
            connection.disconnect()
        }
    } catch (e: Exception) {
        Log.e(TAG, "Version check error: %s", e.message)
        null
    }

    private fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        OldAndroidTrust.apply(connection) // GitHub's certificates are unknown to Android 7.0 and older
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        return connection
    }

    // ------------------------------------------------------------------ press, download, install

    /** True when the app is installed: then the row offers Open, Update and Uninstall instead of doing something at once. */
    fun isInstalled(context: Context, app: App): Boolean = state(context, app).let { it == State.OPEN || it == State.UPDATE }

    /** OK or a click on an app: downloads it, opens it, or stops the download. */
    fun press(context: Context, app: App) {
        when (state(context, app)) {
            State.GET -> get(context, app)
            State.UPDATE, State.OPEN -> launch(context, app)
            State.LOADING -> if (SystemClock.elapsedRealtime() - startedAt > CANCEL_AFTER_MS) cancel.set(true)
            State.INSTALLING -> {}
            State.TOO_OLD -> MessageHelpers.showLongMessage(context, context.getString(R.string.younew_apps_needs_long, app.name, app.minAndroid))
            State.PART_OF_HOME -> MessageHelpers.showLongMessage(context, context.getString(R.string.younew_apps_airplay_inside))
        }
    }

    /** Downloads the app or its update, then opens Android's installer. */
    fun get(context: Context, app: App) {
        download(context.applicationContext, app)
    }

    /** Asks Android to remove an app. Android shows its own question first, so nothing is removed without the user's yes. */
    fun uninstall(context: Context, app: App) {
        try {
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:" + app.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: RuntimeException) {
            Log.e(TAG, "Uninstall error: %s", e.message)
            MessageHelpers.showMessage(context, context.getString(R.string.younew_apps_not_removed, app.name))
        }
    }

    /** Starts an installed app. */
    fun launch(context: Context, app: App) {
        val manager = context.packageManager
        val intent = manager.getLeanbackLaunchIntentForPackage(app.pkg) ?: manager.getLaunchIntentForPackage(app.pkg)

        try {
            context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: RuntimeException) {
            Log.e(TAG, "Start error: %s", e.message)
            MessageHelpers.showMessage(context, context.getString(R.string.younew_apps_not_opened, app.name))
        }
    }

    /** Downloads the newest file, checks it and opens Android's installer. */
    private fun download(context: Context, app: App) {
        loading?.let {
            MessageHelpers.showMessage(context, context.getString(R.string.younew_apps_wait, it.name))
            return
        }
        if (AppUpdater.askForInstallPermission(context, R.string.younew_apps_allow)) {
            return // asked before the download, not after it
        }

        val stop = AtomicBoolean()
        cancel = stop
        loading = app
        installing = false
        percent = -1
        startedAt = SystemClock.elapsedRealtime()
        changed()

        Thread({
            val file = AppUpdater.downloadFile(context, "more-app.apk")
            try {
                file.delete()
                val complete = fetch("$OWNER${app.repo}/releases/latest/download/${app.file()}", file, stop)
                when {
                    !complete -> finish(context, null)
                    !isGenuine(context, app, file) -> {
                        file.delete()
                        finish(context, context.getString(R.string.younew_apps_not_genuine, app.name))
                    }
                    else -> handler.post { install(context, file) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Download error: %s", e.message)
                file.delete()
                finish(context, context.getString(R.string.younew_apps_error, app.name))
            }
        }, "younew-more-apps-download").start()
    }

    /** Saves an address to a file and keeps [percent] up to date. False when the user stopped it. */
    private fun fetch(url: String, target: File, stop: AtomicBoolean): Boolean {
        val connection = open(url)
        try {
            val total = connection.contentLength
            var done = 0L
            var shown = -1
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (stop.get()) {
                            break
                        }
                        val read = input.read(buffer)
                        if (read < 0) {
                            break
                        }
                        output.write(buffer, 0, read)
                        done += read

                        val now = if (total > 0) (done * 100 / total).toInt().coerceAtMost(100) else -1
                        if (now != shown) {
                            shown = now
                            handler.post {
                                percent = now
                                changed()
                            }
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }

        if (stop.get()) {
            target.delete()
            return false
        }
        return true
    }

    /** True only when the file is the expected app, signed with the maker's own certificate. */
    @Suppress("DEPRECATION", "PackageManagerGetSignatures")
    private fun isGenuine(context: Context, app: App, file: File): Boolean {
        val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNATURES)
        return info?.packageName == app.pkg && certOf(info) == app.cert
    }

    /** Opens Android's installer. The row says so until the user comes back, see [onBack]. */
    private fun install(context: Context, file: File) {
        try {
            AppUpdater.openInstaller(context, file)
            installing = true
            changed()
        } catch (e: Exception) {
            Log.e(TAG, "Install error: %s", e.message)
            finish(context, context.getString(R.string.younew_apps_no_installer))
        }
    }

    /** The download is over without an installer: the row goes back to normal, with a message if something went wrong. */
    private fun finish(context: Context, message: String?) {
        handler.post {
            loading = null
            installing = false
            changed()
            if (message != null) {
                MessageHelpers.showLongMessage(context, message)
            }
        }
    }
}
