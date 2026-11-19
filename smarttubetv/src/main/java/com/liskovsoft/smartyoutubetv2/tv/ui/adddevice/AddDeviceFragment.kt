package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice

import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView
import com.liskovsoft.smartyoutubetv2.tv.R

open class AddDeviceFragment : GuidedStepSupportFragment(), AddDeviceView {
    private var mAddDevicePresenter: AddDevicePresenter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mAddDevicePresenter = AddDevicePresenter.instance(context)
        mAddDevicePresenter?.setView(this)
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mAddDevicePresenter?.onViewInitialized()
    }

    override fun onDestroy() {
        super.onDestroy()
        mAddDevicePresenter?.onViewDestroyed()
    }

    override fun showCode(userCode: String?) {
        setTitle(userCode)
    }

    private fun setTitle(userCode: String?) {
        guidanceStylist.titleView.text = userCode
    }

    override fun close() {
        activity?.finish()
    }

    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance {
        val title = getString(R.string.signin_view_title)
        val description = getString(R.string.add_device_view_description)
        return GuidanceStylist.Guidance(title, description, "", null)
    }

    override fun onCreateActions(actions: MutableList<GuidedAction>, savedInstanceState: Bundle?) {
        val login = GuidedAction.Builder()
            .id(CONTINUE.toLong())
            .title(getString(R.string.signin_view_action_text))
            .build()
        actions.add(login)
    }

    override fun onGuidedActionClicked(action: GuidedAction) {
        if (action.id == CONTINUE.toLong()) {
            mAddDevicePresenter?.onActionClicked()
        }
    }

    companion object {
        private const val CONTINUE = 2
    }
}
