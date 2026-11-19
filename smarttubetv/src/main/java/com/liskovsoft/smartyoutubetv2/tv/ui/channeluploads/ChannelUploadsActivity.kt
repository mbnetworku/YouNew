package com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads

import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

open class ChannelUploadsActivity : LeanbackActivity() {
    private var mFragment: ChannelUploadsFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_channel_uploads)
        mFragment = supportFragmentManager.findFragmentById(R.id.channel_uploads_fragment) as ChannelUploadsFragment?
    }

    override fun finishReally() {
        super.finishReally()

        mFragment!!.onFinish()
    }
}
