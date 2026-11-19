package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.leanback.widget.VerticalGridView
import androidx.preference.ListPreference
import androidx.recyclerview.widget.RecyclerView
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.preference.LeanbackListPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.preference.LeanbackPreferenceDialogFragment
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class RadioListPreferenceDialogFragment : LeanbackListPreferenceDialogFragment() {
    private var isTransparent = false

    override fun onCreateAdapter(): RecyclerView.Adapter<LeanbackListPreferenceDialogFragment.ViewHolder> {
        return AdapterRadio(mEntries, mEntryValues, mInitialSelection)
    }

    /**
     * MOD: Set focus on selected radio item
     */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = super.onCreateView(inflater, container, savedInstanceState)

        if (view != null) {
            if (isTransparent) {
                ViewUtil.enableTransparentDialog(activity, view)
            }

            view.findViewById<VerticalGridView>(android.R.id.list)?.scrollToPosition(findSelectedPosition())
        }

        return view
    }

    fun enableTransparent(enable: Boolean) {
        isTransparent = enable
    }

    private fun findSelectedPosition(): Int {
        val values = mEntryValues ?: return 0

        for (i in values.indices) {
            if (values[i] == mInitialSelection) {
                return i
            }
        }

        return 0
    }

    /**
     * MOD: Don't exit from dialog after selection has been set
     */
    inner class AdapterRadio(entries: Array<CharSequence>?, entryValues: Array<CharSequence>?, selectedValue: CharSequence?) :
        AdapterSingle(entries, entryValues, selectedValue) {
        override fun onItemClick(viewHolder: LeanbackListPreferenceDialogFragment.ViewHolder) {
            val index = viewHolder.adapterPosition
            if (index == RecyclerView.NO_POSITION) {
                return
            }
            val entryValues = this@RadioListPreferenceDialogFragment.mEntryValues
            val entry = entryValues[index]
            val preference = preference as ListPreference?
            if (index >= 0 && preference != null) {
                val value = entryValues[index].toString()
                if (preference.callChangeListener(value)) {
                    preference.value = value
                    mSelectedValue = entry
                }
            }

            notifyDataSetChanged()
        }
    }

    companion object {
        @JvmStatic
        fun newInstanceSingle(key: String?): RadioListPreferenceDialogFragment {
            val args = Bundle(1)
            args.putString(LeanbackPreferenceDialogFragment.ARG_KEY, key)

            val fragment = RadioListPreferenceDialogFragment()
            fragment.arguments = args

            return fragment
        }
    }
}
