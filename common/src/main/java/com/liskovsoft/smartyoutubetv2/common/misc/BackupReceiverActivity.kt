package com.liskovsoft.smartyoutubetv2.common.misc

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import com.liskovsoft.sharedutils.helpers.AppInfoHelpers
import com.liskovsoft.sharedutils.helpers.PermissionHelpers

open class BackupReceiverActivity : Activity() {
    private var mRestoreHelper: BackupAndRestoreHelper? = null
    private var mPendingHandler: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mRestoreHelper = BackupAndRestoreHelper(this)

        // Android 11+ (API 30+) removed the need for storage permission
        // when accessing files via content:// URIs. Apps are granted temporary
        // access to the URI by the sender, so you can read the file without
        // READ_EXTERNAL_STORAGE.
        if (PermissionHelpers.hasStoragePermissions(this) || AppInfoHelpers.getRealSdkVersion(this) > 29) {
            restoreData()
            finish()
        } else {
            mPendingHandler = Runnable { restoreData() }
            PermissionHelpers.verifyStoragePermissions(this)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        mRestoreHelper?.handleIncomingZip(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (requestCode == PermissionHelpers.REQUEST_EXTERNAL_STORAGE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                mPendingHandler?.let {
                    it.run()
                    mPendingHandler = null
                }
            }
            finish()
        }
    }

    private fun restoreData() {
        mRestoreHelper?.handleIncomingZip(intent)
    }
}
