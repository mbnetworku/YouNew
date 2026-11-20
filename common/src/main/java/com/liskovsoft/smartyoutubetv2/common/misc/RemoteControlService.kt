package com.liskovsoft.smartyoutubetv2.common.misc

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager
import com.liskovsoft.smartyoutubetv2.common.utils.Utils

open class RemoteControlService : Service() {
    override fun onBind(intent: Intent?): IBinder? {
        Log.d(TAG, "onBind: %s", Helpers.toString(intent))

        return null
    }

    override fun onCreate() {
        super.onCreate()

        // https://stackoverflow.com/questions/46445265/android-8-0-java-lang-illegalstateexception-not-allowed-to-start-service-inten
        // NOTE: it's impossible to hide notification on Android 9 and above
        // https://stackoverflow.com/questions/10962418/how-to-startforeground-without-showing-notification
        try {
            startForeground(NOTIFICATION_ID, createNotification())
        } catch (e: Exception) {
            // NullPointerException: Attempt to read from field 'int com.android.server.am.UidRecord.curProcState' on a null object reference
            // ForegroundServiceStartNotAllowedException: Service.startForeground() not allowed due to mAllowStartForeground false (Android 14)
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: %s", Helpers.toString(intent))

        PlaybackPresenter.instance(applicationContext) // init RemoteControlListener
        StreamReminderService.instance(applicationContext).startStop() // init reminder service

        return START_STICKY
    }

    private fun createNotification(): Notification {
        val remoteControl = getString(R.string.settings_remote_control)
        val serviceStarted = getString(R.string.background_service_started)

        return Utils.createNotification(
                applicationContext,
                applicationInfo.icon,
                String.format("%s: %s", remoteControl, serviceStarted),
                ViewManager.instance(applicationContext).rootActivity)
    }

    companion object {
        private val TAG = RemoteControlService::class.java.simpleName
        private val NOTIFICATION_ID = RemoteControlService::class.java.hashCode()
    }
}
