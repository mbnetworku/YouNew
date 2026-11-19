package com.liskovsoft.smartyoutubetv2.tv.ui.channel

import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

open class ChannelActivity : LeanbackActivity() {
    private var mFragment: ChannelFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_channel)
        mFragment = supportFragmentManager.findFragmentById(R.id.channel_fragment) as ChannelFragment?
    }

    override fun finishReally() {
        super.finishReally()

        mFragment!!.onFinish()
    }
}
