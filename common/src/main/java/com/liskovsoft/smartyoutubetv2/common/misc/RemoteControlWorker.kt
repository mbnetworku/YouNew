package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter

open class RemoteControlWorker(
        context: Context,
        workerParams: WorkerParameters) : Worker(context, workerParams) {

    override fun doWork(): Result {
        Log.d(TAG, "Doing some work...")

        PlaybackPresenter.instance(applicationContext) // init RemoteControlListener

        return Result.success()
    }

    companion object {
        private val TAG = RemoteControlWorker::class.java.simpleName
    }
}
