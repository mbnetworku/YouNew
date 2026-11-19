package com.liskovsoft.smartyoutubetv2.tv.ui.signin

import android.os.Bundle
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity

open class SignInActivity : LeanbackActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(android.R.id.content, SignInFragment()).commit()
        }
    }

    override fun onBackPressed() {
        // YouNew: Back first closes Google's page inside the sign-in screen
        val fragment = supportFragmentManager.findFragmentById(android.R.id.content)
        if (fragment is SignInFragment && fragment.onBack()) {
            return
        }

        super.onBackPressed()
    }

    override fun finish() {
        super.finish()

        finishReally()
    }
}
